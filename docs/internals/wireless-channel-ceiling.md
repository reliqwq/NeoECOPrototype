# AE2 频道上限机制与三家上游的实现对比

📌 文档说明
基于 AE2 19.2.17、eco 21.2.17 与 MC 1.21.1 实测。
起因：无线链路接了 11 台设备，却只有 8 台吃到频道；以及玩家常问的"为什么数据能源（DE）能做成均分塔，我们做不到？"

## 核心结论

AE2 的频道上限写死在 GridNode 上。GridConnection 里的 32 只是一个死数（全 Jar 0 处调用），无法通过加线缆突破。
想要一条边 > 32 频道，必须修改 GridNode 的上限。AE2 没给 setter，只能上 Mixin。
想要总容量 > 32，不用碰 AE2 底层。多开几条边，只要每一条边的落点（端节点）足够宽就行。

## 1. AE2 原生的分配逻辑

AE2 的频道分配只有两套逻辑，分别对应有控制器和无控制器：

### 有控制器网络（看节点宽度）

拒绝发生在 PathingCalculation.tryUseChannel(GridNode)。它会顺着祖先链找，如果某一层达到了 getMaxChannels() 的上限，就整条拒绝。
GridNode.getMaxChannels() 的规则：普通节点 8，密线节点 32，乘以 cableCapacityFactor。
没有全网络频道池。网络总容量只是所有节点宽度的总和。

### 无控制器网络（看设备台数）

在 PathingService.onServerEndTick 里，如果网络没有控制器，AE2 会直接数"吃频道的设备台数"。
如果台数 > adHocNetworkChannels（默认 8），整个网络直接 0 频道（所有人一起掉线）。这就是玩家常说的"第 9 台设备连不上"。

## 2. 三家上游是怎么绕过去的？

| 模组 | 是否改了 AE2 底层 | 核心实现思路 |
| --- | --- | --- |
| EAE Plus | ❌ 没有 | 多开边：每台设备自己开一条独立的边，落点始终是那个 32 宽的密线收发器。 |
| AE2CS | ✅ 有 | 改上限：用 Mixin 打进 GridNode.getMaxChannels，并造 N 只虚拟节点把多出来的额度占住。 |
| Data Energistics | ❌ 没有 | 自建账本：读 AE2 的 ChannelMode，自己按"6 面 × 32"算出一份预算，扣掉物理占用，花在自己的虚拟频道台账上。 |

(注：由于 DE 使用了 AGPL-3.0 协议，我们只能借鉴其"建模思路"，绝不能直接复制其源码逻辑。)

## 3. 我们的现状与路线选择

现状：我们目前的无线模块 = 一只 REQUIRE_CHANNEL | DENSE_CAPACITY 节点（上限 32），且两端都是模块时实测可以跑满 12/12。
痛点：如果远端设备接在普通接口（上限 8）后面，那整条支线依然只能分到 8 个频道。

未来的四条路线：

路线 A（维持现状）：一只模块 = 一条边 = 32 频道。不够就再摆一对模块。
路线 B（照抄 AE2CS 的思路）：Mixin 改 GridNode 上限。风险极高，属于 AE2 最热路径，且需要自己写一套复杂的配额机制。
路线 C（照抄 EAE Plus 的思路）：加线。把每条边分散到不同设备上。
路线 D（照抄 DE 的建模思路）：模块按照贴着的控制器面数，造 N 只虚拟节点，每只独立 createConnection 到控制器。这种做法不碰 AE2 底层，就能让一只模块同时服务多个远端网、总量突破 32。 且我们的读数闸（endpoint_full）可以直接接住落点满载。

最终判断依据：
要不要"一条边喂一个超过 32 台的远端网"？只有 B 办得到。
要不要"一只模块服务多个远端网、总量超 32"？D 就够，且不碰上游。

(目前 GameTest 已经证明了 D 的前提：3 只端口、36 台设备，36/36 全部吃到频道。)

## 4. 附录：调试与排查的宝贵经验

这里记录了我们在使用 GameTest 和底层 API 时踩过的坑，留给未来的维护者：

不要相信 getControllerState()：这是一个缓存字段，虚拟合并之后会晚一拍才更新。判断网络有没有控制器，必须去数 grid.getNodes() 里的 ControllerBlockEntity。
无控制器的 8 是台数：不要误以为是落点宽度。如果没放控制器，读到 max=8 是正常的。
虚拟节点的销毁：AE2 会把失去连接的节点推进孤立网，它不会消失，只是搬了家。要验证销毁，必须抓 IManagedGridNode 句柄，用 isReady() 判断。
try...finally 是测试陷阱：在异步测试里，外层回调返回后 finally 可能立刻清空环境，导致内层断言读到的是"刚清完"的世界。清理逻辑请放在最内层成功动作里。
使用 javap -c 验证上限：确认 GridConnection.hasFlag 是 iconst_0; ireturn（永远不报 REQUIRE_CHANNEL），所以那个 32 不参与任何拒绝逻辑。

**Watchdog 崩溃先看栈顶，不要看 mod 列表**：2026-12-05 和 12-06 的两份 `ServerHangWatchdog` 报告里都列了 `neoecoprototype-1.4.11.jar`，但栈顶分别是 sophisticatedcore 的 `InventoryHandler.updateSlotNbt → CompoundTag.equals`（AE2 合成任务从存储抽料）和 molecularmanipulator 的 `SingularityMotionState.blockedAhead → LongOpenHashSet.add`（经 jdte 时间加速）。neoecoprototype 只在 mod 列表和 mixin 声明里出现，卡死栈上没有它。归因只认 `-- Head --` 下的栈帧；mixin 进上游类的调用挂在对方名下，raw 数据更容易看错。

两次卡死的完整因果链（从触发端往栈顶念）：

12-05：玩家点「开始合成」→ `ECOForceCraftStartFlagC2SPacket`（主线程包）→ `CraftConfirmMenu` → AE2 `CraftingService` → neoecoae `NEComputationCluster.submitJob → ECOCraftingCPULogic.trySubmitJob` → `extractInitialItems` 从网格抽初始料 → `NetworkStorage.extract`（eco 与 appliedenhancements 都在这里 mixin）→ storage bus 的 `StorageBusInventory.extract` → 外置存储指向 sophisticatedcore 的 `ControllerBlockEntityBase.extractItem` → `InventoryHandler.extractItemInternal → setSlotStack → onContentsChanged → updateSlotNbt` → `CompoundTag.equals` 卡死。卡点是抽取完成后写回槽位时比较 NBT，sophisticatedcore 1.4.89 这一版在超大/异常 NBT 上的比较没有上限。链条经过 neoecoae，但 neoecoae 只是提交合成的那一段，栈顶和写回都是 sophisticatedcore 的代码。

12-06：jdte `ExtendedTimeAccelerationManager.onServerTickPost → runAccelerationFrame` 在一个服务端 tick 里反复执行加速目标 → `UltimateTimeWandTargetRuntime.executeBlockEntity` 把目标的方块实体 tick 塞进这一帧 → molecularmanipulator `SingularityControllerBlock.getTicker → SingularityBlockEntity.serverTick → SingularityMotionState.serverTick → blockedAhead` → `LongOpenHashSet.add` 卡死。加速倍数叠在奇点方块的每 tick 扫描上，`blockedAhead` 的 set 写入成了热点。两次报告里 `took 60000004.00 / 60001388.00 seconds` 是 Watchdog 的假数（tick 没在阈值内回应），按「超过 max-tick-time」理解，不能当真实耗时。

给玩家的处置方向：这两条都要到各自上游去修——12-05 看 sophisticatedcore 是否新版修了 `updateSlotNbt` 的大 NBT 比较，或先把那台 storage bus 指向的 sophisticatedcore 控制器从合成抽料路径上摘掉；12-06 把奇点方块从 jdte 时间加速目标里移出，或降低加速倍数。换我们的 jar 只解决日志刷屏，不解决这两次卡死。

**临时诊断日志不许留在高频事件路径**：`queueAutoConnect` 曾给每个出口打 INFO，注释写着「复现后删除」，结果从 11-16 留到 12-06。`WIRELESS_LINKS` 默认 true，玩家关掉后每次 `EntityPlaceEvent` 都命中 `config is off` 那条 INFO，时间加速把放置事件放大，一个会话刷出 23776 行，全在主线程。诊断日志要么用 `debug` 级闸门、要么复现完立刻删；放在放置/ tick 这种每格每帧都走的路径上，等于给玩家送一个写盘放大器。2026-12-06 已把 `queueAutoConnect` 与 `processAutoConnect` 的 8 处诊断 INFO 全删，控制流原样保留。

**修复版要按玩家实际版本出，不是当前 main**：这次两份 crash 里玩家跑的是 `neoecoprototype-1.4.11`（v1.4.11，2026-11-18）+ `neoecoae-21.2.18` + `appliedenergistics2-19.2.18`，而 main 已是 `1.5.3-beta1` / eco 21.3.0。诊断日志在 11-16 的 `cedddbd` 就进了 1.4.11（在 v1.4.11 之前），所以只在 main 上删够不到玩家。做法：`git worktree add ../neoecoSimplify-1.4.11-hotfix v1.4.11`，只删那 8 处日志、build.gradle 版本改 `1.4.11-hotfix1`，neoecobeta/ 补 eco 21.2.18 jar（在 `参考模组/最新eco/`），libs/ 从主工作区复制（gitignore，worktree 不带）。jar 里 `@mod_version@` 由 processResources 替换，不用改 mods.toml。校验：jar 内 `wireless auto-connect` 字符串 0 条、gametest 已排除、GameTest 317/317 全绿。产物 `build/libs/neoecoprototype-1.4.11-hotfix1.jar`。

**主线程大量 IO 复查**：把扫描从日志扩到文件、网络、JSON、数据库、NBT 持久化和全局遍历，没有第二处同类隐患。生产代码里真实磁盘/网络 IO 为 0——文件 IO 只有 6 处 `java.io` import，JSON 解析 5 处全在客户端 GUI：`EnergizedMEChestScreen` 的 `STYLE` 是静态字段、`ProcessorAssemblerScreen` 有 `cachedStyle`，都只加载一次；`GuiGrooveAlignment` 的两个 `JsonParser.parseString` 只被 gametest 调用，运行时不触发。备份驱动/结构卡/能量单元只操作内存 NBT（`stack.save`），落盘交给 MC 自己的 `saveAdditional`/`saveChanges`。剩余 57 处日志全带闸：`billIsWorthAWord` 状态变化、`lastMountDiagnostic`/`lastLoggedBridgeState`/`refusedOutput` 去重、`REBUILD_COOLDOWN_TICKS=100` + `MAX_REBUILD_ATTEMPTS=5` 冷却、error 级 `failureLogged` 一生一次。`WirelessLinks` 里 10 处 `getAllLevels()` 全在玩家动作或面板查询路径；唯一可能被时间加速放大的 `noteBlockBroken`（拆方块每格都走）有 `claims` 预检——先用 `linksByEndpoint.containsKey` 确认这格有配对，没有就直接 return，这正是上次刷屏那条缺的闸。唯一理论上还能高频的是 `rebuilt ...` INFO（sweep/wake 路径），但靠 100 tick 冷却和 `isStillBetween` 挡着，频率由玩家实际拆装决定，不会被配置开关静默放大，保持稳定比降 debug 更合适。
