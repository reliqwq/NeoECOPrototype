# 升格迁移期间的外观：档位跟波次走，formed 交给 eco 的替换会话

升格盘点下去，玩家同时看到两件事：晶阵的档位显示、线缆是否亮着。这两件事的来源不同，混在一起谈就会得出"等成型"这种错结论。

## 替换时收到旧主机菜单

服务端在 `BlockUIMenuType.openUI` 前查 `ECOMultiblockReplacement.isActive(level, pos)`，但已经发出的包还会抵达。eco 21.3.1 的 `HostDiskMenu.read` 用包里的旧方块状态选界面，`createUI` 查的却是客户端当前位置的实体。两者可能对不上。LDLib2 2.2.40 的 `ModularUIContainerMenu` 构造器在字节码偏移 24 创建 UI，40 直接绑定，传 null 会触发玩家在 2.2.48 遇到的空指针。

`ExpiredHostUI` 只用来撑过菜单构造。NeoForge 21.1.251 的 `ClientPayloadHandler` 先赋值 `player.containerMenu` 再调 `setScreen`。在 `ScreenEvent.Opening` 核对标记和菜单实例后取消开屏并调用 `closeContainer()`，这样 `handleContainerContent` 处理旧的非零容器编号时就匹配不上。单独取消开屏仍会留下空菜单接收槽位包。该顺序来自源码核对，多人服连续升格还需实测。

## 档位：跟着延伸逐格匹配

eco 的 `ECOComputationDriveBlockEntity.updateState(boolean)` 原本只在 `cluster != null` 时从 `NEComputationCluster.getController().getTier()` 读 tier 写进 drive；cluster 为 null 就把 tier 清成 null。按这个原生时机，档位是在机器成型那一刻才匹配的。

迁移期间不能让那条清 tier 的分支跑，否则波次设进去的值下一 tick 就被清掉。以前靠 `MigrationPartAppearanceMixin` 在 `updateState` 的 HEAD 取消方法；接入 `ECOMultiblockReplacement` 之后改由 eco 自己在 `updateState` 入口查 `isMultiblockReplacementInProgress()` 提前返回（补丁 jar 里 `NEBlockEntity` 上这个方法内部调 `ECOMultiblockReplacement.isActive(level, pos)`）。我们这一侧不再写冻结逻辑，只负责把 session 开在对的位置、开够时间。

`MigrationManager` 里 `showComputationConnection` 的调用分两类：

- `start()` 创建任务和 `tick()` 里 `age == 0` 的全量扫，传 `null`：只把 formed 点亮（#21 的防闪烁），档位保持原样
- 波次每替换一格时调 `matchTierUpTo(level, step.pos.distSqr(anchor))`：按距 anchor 的距离扫 `displayed`，波前刚够到那只 drive 才 `setTier`

这里有个坑：drive 根本不在 `steps` 里。`classify` 看到 4→6 的 target shape 仍要 `COMPUTATION_DRIVE`（eco 只注册这一只，档位写在 BE 的 tier 字段而不是方块 id），`standing.getBlock() == want.getBlock()` 就把它归进 `reusedAsIs` 而不是 `moved`。所以挂在 step 上的 tier 写入永远等不到 drive，第一次跑守卫就红在"waited until the final rebuild"。改成按波前距离扫 `displayed` 才真正跟着延伸走。

`tierMatched` 集合去重，免得每个 step 都重写一遍同步包；它不进存档，重载后再扫一遍只是把同一个 tier 写回去，幂等。`targetTier()` 读的是 `anchorState`——由 `anchorTarget(host, level, pos, target)` 给出的目标主机方块，不是点击时站在那里的旧主机。`COMPUTATION_SYSTEM_L4/L6/L9` 分别映射到 `ECOTier.L4/L6/L9`。

`dueTick(index) = 1 + index * (DURATION_TICKS - 1) / (steps.size() - 1)`，`DURATION_TICKS` 是 40；只有一格时固定在 tick 40。`age >= 40 && next == steps.size()` 才 `finish()`。

## formed：全程亮着，靠 session 保住

档位改成跟波次走之后，formed 还是要全程亮着——那是 #21 的核心诉求：替换期间保持外观 formed=true，否则模型闪烁、混搭。

`showComputationConnection` 的每次调用都主动 `setFormed(true)`，但它只管那一瞬。eco 的 `updateState(false)` 一旦跑一遍就会把 `formedState` 刷成 `cluster != null` 的值——迁移期间 cluster 是 null。以前三只 Mixin（`MigrationHostTick` / `MigrationHostState` / `MigrationPartAppearance`）拦掉那几条重算路径；现在补丁 jar 在 `updateState` / `tick` / `updateMultiBlock` / `rebuildMultiblock` 入口加了 `isMultiblockReplacementInProgress()` 守卫，session 开着就等价于那三只 Mixin 的效果。三只 Mixin 已从源码和 `neoecoprototype.mixins.json` 删除。`migrationKeepsComputationCellsAndCableDisplayUntilRebuild` 每 tick 手动调一次 `drive.updateState(false)`，再断言 formed 仍 true、cluster 仍 null，钉的就是这个。

三处写入的分工：

| 外观项 | 谁写 | 时机 |
|---|---|---|
| 晶阵档位 tier | 我们，`matchTierUpTo` 在波前扫到该 drive 时 | 延伸刚到该格的距离 |
| 线缆 formed | 我们主动 `setFormed(true)` + eco 的 session 守卫 | 迁移全程 |
| 最终一致性 | eco 的 `updateState`，从 controller 读 | tick 40 重建后 |

`upperComputationRungsKeepTheirCablePartsVisible` 钉三条判据：tick 0 任何 drive 都不得等于目标档（抓点击抢跑）；迁移期内至少有一只 drive 已经等于目标档（抓憋到最终重建）；完成后必须全部等于目标档。

## 替换会话怎么接：三个坑都是实测踩出来的

杨的 API 是 `ECOMultiblockReplacement.begin(level, anchor, positions, timeout)` → `session.replace(pos, expected, display)` → `session.close()`，session 实现 `AutoCloseable`。签名简单，但字节码里有几条硬约束，接的时候按顺序踩过：

**begin 的时机和 footprint。** `begin()` 要求 anchor 处有 loaded 且未 removed 的 `NEBlockEntity`，并且是 `MultiBlockBuildController.Host` 且 `!isBuildInProgress()`；还要求 `MBCalculator.isModificationInProgress() == false`。它自己会 `cluster.destroy()`，所以原来 `start()` 里手动 destroy 那段必须删，否则重复。`begin()` 在 `setBuildInProgress(true)` **之前**调，晚了就撞 idle 检查。footprint 传 `displayed`（anchor + 全部 shape）再加所有 `steps` 的位置——只传 displayed 不够，step 里被替换的方块不在 footprint 内 `replace()` 会抛 `IllegalArgumentException`。timeout 用 `DURATION_TICKS + 60 = 100`，API 上限 1200。

**session 必须跨 SavedData reload 存活。** 这是上一轮接入失败的根因。GameTest 中途会 `reloadMigrationData`：把 `MigrationData` 序列化再反序列化塞回去，`MigrationTask` 是全新对象。要是把 session 存在 task 实例字段里，重载后就没了，续跑 tick 里 `replace()` 找不到 session、`begin()` 又因 host 已经 buildInProgress 而拒绝重开，于是报 `Replacement requires a loaded, idle ECO host`（当时现场 `host=null chunk=true`)——这就是报告里 `the restored migration did not finish on tick 40` 的来历。现在把 session 放在 `MigrationManager.SESSIONS` 这张 `Map<BlockPos, Session>` 里，独立于 SavedData，重载只换 SavedData 不动它。为了不违反 §6 的静态状态约束，`NeoECOPrototype` 的 `ServerStoppingEvent` 里调 `clearSessions()`，免得同一客户端进程连开两个存档时串味——API 自己也会在 stop / unload 时 release session，我们这里只是把自己的引用丢掉，不重复 close。

**close 与回退。** `session.close()` 内部做三件事：`rebuildAfterBuild()` + `buildStateChanged()`，再把 footprint 里所有 cluster 为 null 或已 destroyed 的成员 `updateCluster(null)`。所以 `finish()` 里原来手写的 `rebuildAfterBuild()` 要删。但 session 可能因重载/重启丢失，`SESSIONS.remove()` 返回 null 时仍要补一次 `host.rebuildAfterBuild()`，否则完成后的主机不会成型——这条是加固时补的。`replace()` 同理：session 为 null 或 `isOpen()` 为 false 时回退到普通 `setBlock`，让波次能继续走完；`begin()` 抛 `IllegalStateException` / `IllegalArgumentException`（footprint 撞到别的 host、host 忙）时也不让异常冒到玩家右键——玩家已经付过钱，吞掉异常走手动 detach 回退。

## 为什么这次能删 Mixin，PR #200 那次不行

上一版文档写过"formed 这条仍然离不开 Mixin——撤掉它就退回闪烁，#21 的诉求没有被满足。eco 的 PR #200 只改了 `getGridConnectableSides` / `onChunkUnloaded` / `isServerStopping`，`setFormed` / `updateState` / `updateCluster` 的字节码一字未动，重算路径仍不读 `isBuildInProgress()`"。那句话在当时是对的，现在被杨的新 API 解掉了：补丁 jar 对比原版 beta4，多出 `api/multiblock/ECOMultiblockReplacement` 三个 class，`NEBlockEntity` 及各系统 BE 的方法入口插了 `isMultiblockReplacementInProgress()` 守卫。这是上游真正补上的冻结口子，不是我们换个写法绕过。

实测判据：补丁 jar 换上去、代码一字不动跑 GameTest，381/381 全过——证明 jar 本身没坏。然后分三步接：只接 begin/close（381/381）、把 4 处 `setBlock` 换成 `session.replace`（381/381）、从配置删掉三只 Mixin 再删源文件（第一次 1 项失败，是 `mixinlistmatchesshippedmixinclasses` 发现 json 13 项对目录 16 个 class，删掉源文件后 381/381）。中途那两个上轮失败的用例——`migrationKeepsMountedStorageCellsVisibleThroughoutReplacement` 的 "the mounted matrix disappeared at tick 9" 和 wave 用例的 "did not finish on tick 40"——这轮都绿了，差别就在 session 跨 reload 存活和 replace 回退。最后在 wave 用例里钉两条新断言：点击后 `isActive(level, anchor)` 必须为 true，完成后必须为 false，防止以后有人误删 begin 或 close。

**当前状态：已落到正式版 eco 21.3.1。** 杨在 21.3.1 合进了 `ECOMultiblockReplacement`，签名和守卫与验证用的补丁 jar 一致（`begin`/`replace`/`close` 三个方法、六只 BE 上共 8+1+1+2+2+2 处 `isMultiblockReplacementInProgress` 守卫）。换成正式 jar 重编，三把尺的类级由 javac 通过证明、构造子级 71 个描述符 0 缺、成员级只剩审计工具自带的 `<init>`/`getClass` 假阳性；GameTest 381/381（`faceledgerreportsae2sownceiling` 偶发过一次，重跑即绿，与迁移无关）。地板从 `[21.3.0,)` 抬到 `[21.3.1,)`——`MigrationManager.SESSIONS` 的字段类型点名了 `ECOMultiblockReplacement.Session`，21.3.0 用户第一次用升格卡就会 NoClassDefFoundError。上轮给杨的"API 有问题"结论早就撤回了，问题一直在我们自己的改造代码里。
