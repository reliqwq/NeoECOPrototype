# 多方块成型判定审计（2026-12-11 第五轮）

前四轮审了线程/同步/IO、架构与发布面、资源闭合、配方与算术。这一轮专做多方块成型判定：`multiblock/` 下 25 个文件、约 3374 行，覆盖 definition、四个 calculator、cluster、Trinity 的快照/预检/执行链，以及 off-table 成员表。**不改代码**。

## 结论

没有确认新的缺陷。判定链的形状在四个子系统间是一致的，而且把"读世界"和"写状态"分得很干净：

**四个 calculator 同构**（computation / crafting / storage / trinity）：`verifyInternalStructure` 只做两件事——调无副作用的 `validateStructure`，再把结果交给 `applyValidationState` 写表现状态。`validateStructure` 自己正反手各试一次（镜像摆放），返回 `StructureValidation` record；`applyValidationState` 在 AE2 的重算栈里只写 `setMirrored` 和 `publishShape` 这类延迟动作，不在栈里改方块。预览与实建共用同一个 `validateStructure`——GameTest `formedComputationHostAppearsInTheCpuList` 附近的用例（`:8238`）直接对同一台机器分别调无副作用的 validator 和有副作用的 verify，就是钉这件事。

**computation 判定的几个细节**：一个 energized core 只允许站在 controller 背后那一格（`energizedCoreCell` 用 AE2 的 `IOrientationStrategy` 算，正反手同一格）；shell 校验里只有这一格接受 core，其余全是 casing，所以"恰好一个"靠几何拒绝而不是事后计数；host 上下两格也补了 casing 校验（注释写明那是唯一没被 shell walk 访问、以前会被偷偷塞进 threading core 的洞）；六条 expansion 线的尾端要求同一平面，再补尾 casing。缓存方面 `PENDING_SHAPE` 的闭合完整：`publishShape` 入表并调度 tick，`tick` 消费后删除，`onRemove` 清条目（MC 会跳过方块已变的 tick），`ServerStoppingEvent` 清整表——与 AGENTS §6 记的有界例外一致。

**Trinity**：`validateStructure` 要求严格 3×3×3，中心是 controller、三个模块各占固定角、其余全 casing，问题描述收集成 `List.copyOf` 不可变快照。`structureValidation` 由 AE2 每次重算成型时的 `verifyInternalStructure`、玩家右键、开 UI、改目标文本这几条路径刷新；`preflight()` 是 read-only 快照，`refreshServices()` 只重连网格和读 adapter，不写状态。镜像开关被有意做成惰性（`isMirrorBuild()` 恒 false），因为布局不对称——注释说得很清楚，这不是漏实现。

**执行中断路径**：`TrinityCraftingExecutor.tick` 在网格消失、plan 丢失/超时/异常、link 丢失/取消/超时、产物不足时全部走 `fail()` → `cancelPendingWork()`（取消 Future 与 AE2 link）。`Future.get()` 只在 `isDone()` 后、服务端 tick 上调用，超时 `cancel(true)` 是有意的。

**off-table 成员**：`SimplifyOffTableMembers` 是两张手工配平的表（`alternatesFor` 按 wanted 分类、`isOffTableMember` 按 standing 身份），给升格卡在"calulator 接受但 definition 表写不出"的方块上用。现有守卫有正例（`expansionCardGrowsAFormedHostWearingAnOffTableInterface`，网络接口）和反例（`expansionCardStillStopsForABlockThatIsNotAMember`，塞进鹅卵石），防止放宽成"任何站在那的方块都算成员"。

## 观察项（不是缺陷）

- **off-table 两张表手工配平**。注释自己承认漏配的后果（"卡在交换路径"，而交换路径正好是装着内容的那条），并标了一个已知的洞：`NECraftingClusterCalculator` 还接受 `NEBlocks.FX_MONITOR_CORE`，但没人量过它站哪格，所以带这个块的 L4 crafting host 仍会让卡停下。判定链本身没问题，是表的覆盖范围靠人记。
- **`structureValidation` 的刷新没有明确的有效期**。它靠 AE2 重算事件被动刷新，正常成型/解构都会触发；`tickCraftingExecutor` 每秒也会重跑一次 preflight。没有发现"结构变了但没人通知"的路径，但这条依赖上游事件覆盖，属于需要实机盯的地方，不是静态能证伪的缺陷。

## 验证

- `JAVA_HOME=F:/java ./gradlew runGameTestServer --offline`：`385 GAME TESTS COMPLETE IN 10.63 s`，385/385 required tests passed，BUILD SUCCESSFUL。跑前把 `run-gametest/world` 改名备份，跑后原样放回，本轮生成的世界留在 `world.audit-mb-run`，没删东西；跑前后 `java.exe` 进程数都是 1。
- 本轮没改源码、资源、构建脚本；没有控制组——结论是"实现已覆盖"，不是"修了什么"，按 AGENTS §9 不构造假红。
- 静态扫描里一次按 definition 抽 wanted 方块的正则只抓到 Trinity 三块（其余 definition 用局部变量 `casing`），结果不可用，没有据此下任何结论。
