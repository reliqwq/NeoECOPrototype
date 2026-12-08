# 已知陷阱与底层机制推演史 (Known Pitfalls & Internal Mechanisms)

📌 阅读须知：
本文档记录了 Neo ECO Prototype 开发过程中遇到的各种致命陷阱、Mixin 撤销原因、以及底层字节码级别的推演证据。
给未来维护者的忠告：如果你觉得某段代码写得很怪、某个功能没生效、或者你想“优化”一下某些逻辑，请先查阅本文档。这里记录的每一个坑，都是拿血泪换来的。

## 1. 线程、生命周期与 UI 交互

**LDLib2 RPC 为什么跑在服务端主线程？**

通过 javap 确认：PayloadRegistrar(String) 构造子将字段赋值为 HandlerThread.MAIN；LDLNetworking.registerPayloads 没有 executesOn；PacketRPCBlockEntity.handle 直接执行无异步。因此 RPC 路径在主线程读 level.getBlockState(worldPosition) 是合法的。

**ChunkEvent.Load 的互锁死锁**

ChunkStatusTasks.full 在区块工作线程触发钩子。此时主线程正卡在 BlockableEventLoop.waitForTasks 等区块池。如果在工作线程调用 getBlockEntity（就算 hasChunk 为 true），会导致客户端永久停在 0%。

解法：WirelessLinks.mayReadBlocks 作为纯内存闸，离线返回 ASLEEP/null；唤醒事件只标紧急，真正重建交给主线程的 serverTick burst。

**LDLib2 的 UIEvent.button 编号**

不要用 GLFW 直觉。button == 1 实际是右键（LEFT=0, RIGHT=1, MIDDLE=2）。StorageCellGrid$CellSlot.onMouseDown 只接 0 和 1，中键(2)被忽略。

**启动 bat 的换行符与残留进程**

Windows .bat 文件必须是 CRLF 换行，否则 cmd 解析会碎（报 'A_HOME' 不是内部或外部命令）。

同一天连跑 JUnit/GameTest 导致 Gradle 启动阶段挂起（journal-1.lock 拒绝访问），是因为残留 daemon 锁住了文件，先跑清理脚本停掉 daemon 即可。

## 2. Mixin、API 注入与版本兼容

**已撤销的四条 Mixin**

NEBlockEntityPowerMixin / ECOComputationSystemBlockEntityMixin / ECOComputationDriveRendererMixin 等。

idle power 的陷阱：getComponentIdlePower() 只在 role == COMPONENT && tier != null 时替换基数。当时 32 台机器里 20 台 tier == null，单靠 tier 覆写会退回 eco 的 16.0。现改为 ECOPowerProfiles provider + 两只 tier 覆写，用 addonMachineIdlePowerInventory 钉死。

驱动器缆线渲染改走 ECOComputationModels.registerCableModel(...)，Mixin 已撤。

**CPU 角标：接口接上了，为什么仍显示 EC0？**

第一层：守卫只扫了 SimplifyTier，而实际问的是 SimplifyCraftingTier。

第二层：eco 的 Mixin 是用 NERegistries.ECO_TIER.getId(tier) 转 int 的，我们的普通枚举不在注册表里，返回 -1。

解法：用 RegisterEvent 把 5 只 tier 注册进去，守卫先断言 byId(getId(tier)) == tier 再断 glyph。

**CraftingServiceMixin.onGetRequestedAmount (上游死钩子)**

已修复（21.2.10+ 形状变为 @WrapOperation），不再是我们的账。

**FixedBlockEntityRenderersMixin**

保留不撤。标准 RenderChunkRegion 路径已在调用前预检 3x3 缓存原点，catch 只兜底非标准 BlockAndTintGetter。

## 3. 机器实现与 GUI 踩坑

**L1 流体输入仓装不进「网络拉取卡」**

原因：只拿到了拉取逻辑（tick 中 hasNetworkPullCard()），没拿到升级关联。AE2 的 Upgrades.add 是靠 ItemLike.asItem() 做 key 的，我们的方块是另一个 BlockItem，查无登记即上限 0。

解法：在 commonSetup 补一行 Upgrades.add(NEItems.NETWORK_PULL_CARD, SIMPLIFY_FLUID_INPUT_HATCH_ITEM, 1)。

**L1 流体输入仓的面板与 eco 漂开**

eco 21.2.11 把 UI 决定权挪进了 BE。我们果断删掉了自己的 createUI 覆写，直接调 eco 的（FluidHatchUI.createInputHatchUI）。

输出仓没动：eco 在 21.2.15 仍写死旧工厂，我们保留了同形状的覆写（并用 FluidHatchPanelTitleContractTest 守卫钉住）。

**L1 装配室的「显示用」格子其实可写**

JEI 的 ghost 填充走的是 Slot.set，完全绕过 mayPlace。原本的 FakeSlot 被越权写入了真格子 INV_MAIN，拆机就掉物品。

解法：换成 menu/DisplayOnlyGridSlot，堵死 set 与 setFilterTo 两条写路。

**装配室推导被批量压印配方污染**

DE 3.4.0 把 1:1 的压印改成了 x6 批量，导致推导机重新推出已存在的产物。

解法：只让 count == 1 的配方进材料表，同产物有两条 1:1 来源就整条丢弃。

**我们的存储盘/矩阵收不收 AE2 的卡，只有 AE2 关联表一道闸**

升级卡上限 = getInstalledUpgrades < getMaxInstalled。不登记就是 0。扫描谓词必须用 ICellWorkbenchItem + getConfigInventory != null。

销毁卡政策：小宗六只与无限源不收（防止删掉看不见位置的货），其余全收。

## 4. 测试设计与控制组 (Case Study)

**容量家族：为什么漏了五只？**

旧版 smallRungsFillToTheirSurchargedBytes 抬 25% 时只扫了物品/流体/化学，漏了 FE 与 omni。

教训：断言扫的是你“记得”的家族，不是注册表里实际存在的。现已改为从注册族收集，measured.size() < 10 直接 fail。

**客户端资源的 GameTest 边界**

getLevel().getServer().getResourceManager() 只装 SERVER_DATA。模型、贴图、语言必须走 mod classpath 的 getResourceAsStream("/assets/<ns>/<path>")。

**GameTest 进程与冻结**

Gradle 退出 ≠ JVM 退出。残留 JVM 会攥住 run-gametest/world，导致 AccessDeniedException 和空转。跑前后必须按命令行数 java 进程。

## 5. 已知的“待决”与“不会再改”的条目

integration/beyond/：物品注册了但 0 配方，生存拿不到。待决：照 grette 先例只进创造栏，或补全。

BeyondStorageCellItem.EXTERNAL_TYPES：Integer.MAX_VALUE 可能溢出，未复核。

机器不跑时无提示：缺电/缺流体/输出满在界面上不可见。已量到 eco 21.2.11 的 ECOProcessingStatusRegistry，但 ECOProcessingProgress$Machine 在内部包，附属能否造样本未证。

解离表没有 JEI/EMI 页：待做。

L1 存储主机的“一键大宗标记”：已结案，取向已定：我们不做大宗。别再找借口加回来。

allowsPatternMigrationSource() 迁移源开关：落过又撤了。因为如果附属开了 true，同一只容器在两处都在，报告路径不排除来源格，会自匹配吞样板。现已提 Issue #136，等上游彻底解决再开。

L1 装配室的「显示用」格子：已修，勿动。

「配置（元件工作台）」点了没反应：已接（#156），用 IECOConfigurableCellHost。注意：openMenu 不会把窗口换进假玩家，只能客户端眼验。

「工作站」模块卡的外观停在 21.2.15：eco 21.2.16 重画了，我们的是照旧代复制/改色的。待决：需要美术按新分层重画，不是改常量。

KubeJS 合成子系统的 worker / parallel core 自定义数值：已结案，不恢复。12-07 实现过（`33ae29bd3`）又按三步进撤干净（`f204eeeb` 撤守卫、`8f9294885` 撤功能）。硬障碍有两条：全包只注册一台 `SimplifyCraftingSystemBlockEntity`、档位写死 `SimplifyCraftingTier.L1`（内部 0），eco 的 L4/L6/L9 合成主机没在本包注册，`.tier(4/6/9)` 填了也没机器收；而且 eco calculator 的 `matchingWorker` 写死 `NEBlocks.CRAFTING_WORKER` 方块身份、没有 Role 兜底，脚本 worker 进不了成型判定，parallel 倒是能靠 BE 类兜底过。恢复 builder 前得先做"注册 eco L4/L6/L9 合成主机 + calculator 认脚本 worker"这一摊，不是把旧代码捡回来就行。KJS block builder 现在只剩计算核心三个（线程/并行/冷却），它们的 tier/threads/accelerators/bytes/idlePower 自定义是好的、留着。

合成树可视化（`ECOCraftingGraphClient` / `ECOCraftingGraphPlan`）：目前不接。21.3.1 把这条链公开了，但全 jar 只有 `CraftingGraphSnapshotFactory` 产出、`integration/thunderbolt/ThunderboltCraftingGraph` 消费，现成用户是时轮 CPU 执行链；我们不用那条，闪电自产矩阵只是苍穹转换配方。`ECOPlanningService.begin` 返回 AE2 标准 `ICraftingPlan`，不直接给 graph plan。哪天要做合成树可视化，先确认目标是不是"接时轮那套"，再谈实现。日志里合成树那三条修复都在 eco 求解器内部，我们直接受益。
