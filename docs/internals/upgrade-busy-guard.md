# 升格卡与合成任务的忙态防护

2026-12-16。起因是"正在跑的合成主机被升格，任务被吞，玩家卡死"。

## 为什么升格会吞任务

两类升格入口最终都会拆掉主机所在的多方块集群：

- 扩容卡 / 升档：`SimplifyStructureExpansionCardItem.upgradeTier()` 走 eco 的 `buildInstant`，主机格被 `level.setBlock` 换掉，集群重建。
- 迁移磁盘：`swapInPlace()` → `MigrationManager.start()` → `ECOMultiblockReplacement.begin()`。反编译 21.3.1 的 `begin()`，它的 idle 判据只有 `isBuildInProgress()`（外加 server 在跑、区块已加载、BE 未被移除、无 reservation 重叠），**不检查合成任务**。一台满负荷合成的主机照样开 session，随后 `MigrationTask.tick()` 把整片方块改写。

拆集群这一步直接打到正在跑的任务。eco 21.3.1 的 `ECOCraftingWorkerBlockEntity.breakCluster()` 会调 `terminateRunningJobs()`，但 `NECluster.destroy()` 只逐成员 `updateCluster(null)`，不碰 `breakCluster()`；worker 的 `setRemoved()` 也只 `unregisterLoadedWorker()`。任务线程被丢在原地，而提交它的 AE2 CPU 还占着一个 crafting job 等结果——终端里那一单永远转圈，玩家的动作就卡在这。这是eco 与 AE2 的执行层，本仓不改 eco 源码，做的是在源头不让这一刀落到正在跑的机器上。

## 拦在哪、用什么判

拦截点在 `SimplifyStructureExpansionCardItem.grow()` 的入口。扩容卡和迁移磁盘都继承这个方法（磁盘的 `chargesParts()` 为 false，最终也回到 `upgradeTier()`），一处就覆盖两条路径。判定用 `hasCraftingWork(host)`：host 是 `ECOCraftingSystemBlockEntity` 且 `getRunningThreadCount() > 0`，命中就弹 `card.neoecoprototype.expansion.crafting_busy`，卡不消耗、方块不动，任务跑完后重试即可。

判据里有个坑，值得记死：**只能用 `getRunningThreadCount()`，不能用 `getThreadCount()`**。21.3.1 里前者读的是 `NECraftingNetworkCluster.getRunningThreadCount()` → `CraftingCapabilitySnapshot.runningBatchCount()`，是真正执行的批次数；后者读的是同一 snapshot 的 `ftParallelCapacity()`，是并行容量，任何成型的合成主机都是非零。第一版把两个都算进来，结果四条正常的升格 GameTest 全红——它们搭的成型主机没跑任务但有并行容量，被误判成忙。`UpgradeBusyGuardTest.parallelCapacityAloneIsNotBusy` 钉住这一点。

排队但尚未起线程的任务不在防护范围：那些批次还在 AE2 CPU 队列里，集群拆掉后 CPU 会重新派发，不会被吞。真正被吞的只是已经落到 worker 线程上的批次，那正是 running 计数覆盖的窗口。

## 控制组与验证

`UpgradeBusyGuardTest` 用 mock 的 `ECOCraftingSystemBlockEntity` 覆盖两种 getter：

- running>0 → 拦；running=0 但 threadCount=64（成型空闲主机）→ 不拦。
- 把判据改成 `getRunningThreadCount() > 0 || getThreadCount() > 0`，`parallelCapacityAloneIsNotBusy` 立刻红，控制组成立。

JUnit 254/254，GameTest 386/386（eco 21.3.1）。GameTest 里 `wirelesschunkwakefromworkerisappliedonserverthread` 连着两轮偶发超时，彻底清掉旧 world 后全绿；这条与本次改动无代码交集，是测试间/世界残留干扰。

## 2026-12-21：mock 全绿但游戏里不拦，最后查到是加载版本

用户反馈"开发环境验证过，主机正在合成，用升格卡点还是照样升格"。这条排查值得记死，因为每一步单看都成立。

先排除了几处怀疑：迁移磁盘 `SimplifyMigrationDriveItem` 继承升格卡、没覆盖 `useOn`，走同一个 `grow()`；`SimplifyCraftingSystemBlockEntity extends ECOCraftingSystemBlockEntity`，判据第一行 instanceof 成立；没有 mixin 改 `getCluster` / `getRunningBatchCount`；计数链在字节码里一路通（worker `onBatchStarted` → `runningThreads`+1 → `onThreadAvailabilityChanged` → cluster `onWorkerAvailabilityChanged` → `runningBatches`+1，fastpath/virtual 批次也走 `dispatchToThread` → `onBatchStarted`）。

真正的问题在测试口径：`UpgradeBusyGuardTest` 全是 mock，只喂 `getRunningBatchCount()=1` 看分支，从没证明过"一个真实 formed 主机、真实 cluster、真实点击走过来"能拦住。补了 GameTest `busyGuardRefusesCardOnRealFormedCraftingHost`：搭 L1 合成主机 → 反射给真实 cluster 的 `runningBatches` 注入 1 → 真用升格卡 shift 右键点它 → 断言卡没消耗、方块没变。这条 2026-12-21 全绿（387 GAME TESTS COMPLETE，BUILD SUCCESSFUL）。

也就是说工作区判据代码、编译产物、真实点击路径都正确。用户那边不生效，只能是**实际跑的不是这份代码**：IDE 的旧编译缓存、加载了别的 jar，或装的是发布版 1.5.8——`git show v1.5.8:...SimplifyStructureExpansionCardItem.java` 里根本没有 `hasCraftingWork`，判据从头到尾没进过发布 jar。本地 `build/libs/1.5.8.jar` 被 12-16 debug 构建覆盖过、里面有判据，不能拿它当发布版证据。

判断自己加载的是哪份：看拦截提示。新代码弹 `card.neoecoprototype.expansion.crafting_busy`（中文："这台主机还有合成任务在跑，等任务做完再来升格或扩容 —— 现在动它会把任务吞掉"）；旧代码不弹这句、直接升格。dev 跑 `runClient` 用的是 `build/classes/java/main`，改完源码必须重编译；装 jar 的必须换成带判据的新包。

## 2026-12-21 续：真正漏的是计算主机，OOM 已在实机复现

同日晚些时候用户启动开发客户端实测，`run/logs/latest.log` 给出了真正的原因，前面那句"加载版本不对"的判断也一并作废——加载的确实是工作区新代码（`migration drive highlight scan` 是新的悬停逻辑）。

事实链：21:16:52 玩家用 `STRAIGHT_TO_NINE` 迁移磁盘点了 `x=-8,y=-59,z=4` 的**计算主机**，21:17:08 崩 `OutOfMemoryError: Java heap space`。栈底清清楚楚：`Containers.dropItemStack` ← `AEBaseEntityBlock.onRemove` ← `ECOMultiblockReplacement$Session.replace` ← `MigrationManager.replace`(169) ← `MigrationTask.tick`(440)。存档里 `entities\c.-1.0.mcc` 写到 31 MB——迁移逐格替换时把计算主机在跑的任务在制品全洒成掉落物，堆爆堆内存。全程没有 `crafting_busy` 拒绝提示。

根因：判据 `hasCraftingWork` 第一行只 `instanceof ECOCraftingSystemBlockEntity`，**只认合成主机**。计算主机 `ECOComputationSystemBlockEntity` 直接返回 false，迁移照常启动。12-16 那次验证搭的是合成主机，所以 mock 和真实 GameTest 全绿，恰好没覆盖这次崩的那一类。

修法：`hasCraftingWork` 扩成两类都认。

- 合成主机不变：`cluster.getRunningBatchCount() > 0`，回退 `getLocalRunningThreadCount()`。
- 计算主机新增：`getCluster().getActiveCPUCount() > 0`。`NEComputationCluster.getActiveCPUCount()` 无网络时读本机 `activeCpus.size()`，联网时遍历所有成员累加；`getActiveCPUs()` 筛的是 `hasJob()` 或有剩余物品的 CPU——正是拆集群会 kill 掉、会洒在制品的那些。日志里那台是 `CONTROLLER_ONLINE` + `gridNodes=398`，联网分支保证能读到它的活 CPU。
- 存储主机不跑这类任务，不进判据。

提示文案改成通用措辞（合成或计算任务都提醒），zh_cn / en_us 都写了，写盘前过了 JSON 解析。

验证：`UpgradeBusyGuardTest` 加了 `computationHostWithActiveCpuIsBusy`（active=1 → 拦）和 `idleComputationHostIsNotBusy`（active=0 → 不拦），单测全绿。全套 GameTest 387 条，`f1_busy_guard_click` 通过；唯一红的 `wirelesslinkcardjoinstwodeviceswithoutacable` 是无线批次并行共享全局状态的既有干扰，与本改动无交集。

**教训**：mock 测试 + 只搭一类主机的真实测试，会给人一种"全覆盖了"的错觉。忙态判据这种跨多主机家族的东西，每一类能拆集群的主机都要单独搭一次真实场景。

## 判据读的是实时计数，不是缓存

第一版判据用 `host.getRunningThreadCount()`，第二版改成 cluster 的 `getRunningBatchCount()`。差别在缓存：host 那个方法走 `NECraftingNetworkCluster.getCapabilitySnapshot()`，读的是 `capabilitySnapshotCache`，只在 eco 调 `invalidateCapabilitySnapshot()` 时重建，任务刚起来时可能还停在 0。`NECraftingCluster.getRunningBatchCount()` 读的是自己维护的 long，由 `recountWorkerBatches()` 更新，没有缓存隔着。cluster 为空时回退到 `getLocalRunningThreadCount()`（直接读 host 的字段）。

也别用 `getThreadCount()`——那是 FT 并行容量，成型空闲主机也非零，用它会把所有升格都拒掉（四条 GameTest 当场红给用户看）。

AE2 CPU 队列里还没派发的任务不在防护范围：那时没有 worker 批次，也没有在制品落在机器上，拆集群不会洒东西；CPU 会重新派发。要把 `ICraftingCPU.isBusy()` 也算进来是错的——一个 ME 网络常驻 CPU 在跑别的自动合成，合成主机就永远升不了格。

## 关于"整服卡死"/掉落物爆炸

用户后来把现象定性了：升格没卡，是合成任务里的物品在集群被拆时洒成满地掉落物，把客户端渲染炸了（OpenJDK 未响应弹窗）。这与吞任务是同一个根因的两个表现——worker 批次被丢弃时，在制品没有回到网络而是留在了世界里。忙时拒绝升格把这一刀堵在源头，任务物品不会被洒出来，这个现象随本修复一起消失。不需要单独的掉落物清理逻辑，也不需要玩家日志。

一开始给的 OpenJDK 未响应截图里看不出这一层，`run/logs/latest.log` 也没有 watchdog 报告或崩溃栈顶；本仓历史上的两次卡死（见 `_internal/mechanism-sources/wireless-channel-ceiling.md`）栈顶分别在 sophisticatedcore 和 molecularmanipulator，都不在本模组。日志中 10:21:07 附近的 19 条 `LowDragLib2: Block entity type mismatch in managed payload packet!` 是升格后旧 BE 的同步包迟到，与掉落物无关。
