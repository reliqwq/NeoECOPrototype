# 已知陷阱（结案行的原始推演）

> 从 `AGENTS.md` §15 移出来，2026-11-16。正文每行只留"现状 + 守卫名 + 控制组红法 + 撤销条件"。
> **这里没有新约束**；要复原某条判断当时是怎么下的、或要重开一条已结案的线，来这个文件查。
> 逐字未改，其中的"现量"是当时那一次的读数。

---

## 15. 已知陷阱清单（现状）

| 位置 | 问题 | 状态 |
|---|---|---|
| LDLib2 的 `UIEvent.button` 编号 | 我按 GLFW 直觉把 `button == 1` 读成"中键"，实际 **1 = 右键**（GLFW 是 LEFT=0、RIGHT=1、MIDDLE=2）。eco 的 `StorageCellGrid$CellSlot.onMouseDown` 只接 0 和 1，中键(2)整个被忽略 ⇒ 存储盘的动作菜单（含"优先级"那行）是**右键**点开，不是中键 | 2026-11-06 实机纠正（reliqwq）。`Window` 的常量不在本仓那两个 artifact 里，别指望从 jar 引到；读上游 UI 手势时先问"哪些值被处理"，再对实机，不要按编号表猜 |
| `integration/beyond/` | 物品注册了、`registerCellHandler` 也挂了、**创造栏也进了**（`ModRegistration:1484` 在 BD 在场时 `output.accept`），但**0 配方** ⇒ 生存拿不到，只有创造模式能拿。（旧版本这一行写"没有创造栏条目"，与 1484 行冲突，2026-10-22 现读改掉） | 待决：照 grette 一族先例处置（注册 + 不进栏），或补全。**已定的一半：成就标签 `tags/item/storage_matrices.json` 不收它**——不给没交付的支持发成就 |
| `BeyondStorageCellItem.EXTERNAL_TYPES` | `Integer.MAX_VALUE` 可能在 eco 内部溢出 | 未复核 |
| 装配室推导被别的模组的"批量压印"配方污染（11-09 现量） | DE 3.4.0 的 `data/data_energistics/recipe/ae2/inscriber/printed_silicon.json` 是一条 `result=ae2:printed_silicon ×6` 的 INSCRIBE（从它自己的陨石晶体），把 vanilla 那条 1:1 的材料痕迹顶掉了 ⇒ `ProcessorAssemblerRecipes.derived()` 重新推出 `ae2:logic_processor`，守卫 `processorrecipesderivefrominscribermaterials` 红在"derivation re-added…the bundled JSON already provides"。**修法是只让 count==1 的压印配方进材料表，同一产物有两条 1:1 来源就整条丢弃**（多对一没有整数成本可摊）。判据面：这类冲突只在**装了对应模组**的运行时出现，dev 与玩家环境都可能带，别把它当一次性的数据包差异 | 已修（11-09）；再遇到同类失败先看那个产物的压印配方是不是被别的包改写成了批量 |
| `CraftingServiceMixin.onGetRequestedAmount`（上游） | ~~死钩子~~ **10-27 现量：上游已修**，21.2.10 与 21.2.11 两颗 jar 里它都是 `@WrapOperation` 形状并且真把累加值 `lreturn` 回去（旧那条判据来自 `knowledge/` 那份检出的 `@At("RETURN")` + `LocalLongRef` 写法） | 不再是我们的账，形状读数细节见 §13 |
| 我们的 L1 流体输入仓装不进 ECO 的网络拉取卡（2026-12-05 reliqwq 报） | 继承 `ECOFluidInputHatchBlock` / `ECOFluidInputHatchBlockEntity` 只拿到了拉取逻辑（`tick` 里 `hasNetworkPullCard()` → `FluidHatchNetworkPull.sync` 走 ME 存储），**没拿到升级关联**：ECO 在 `NeoECOAE.lambda$initUpgrades$10` 里只 `Upgrades.add(NETWORK_PULL_CARD, NEBlocks.INPUT_HATCH, 1)`，我们的方块是另一个 `BlockItem`，AE2 的 `ASSOCIATIONS` 按 `ItemLike.asItem()` 做 key（`Upgrades.add` 偏移 27/42 两次 `asItem`；`getMaxInstallable` 偏移 5/8 同理），查无登记即上限 0 ⇒ 卡装不进、`hasNetworkPullCard()` 恒 false、ME 侧拉取永远不跑。面板由 eco 的 `createUI` 自己画，槽位看着在，但放卡被拒 | **已修（12-05）**：`NeoECOPrototype.commonSetup` 补一行 `Upgrades.add(NEItems.NETWORK_PULL_CARD.asItem(), SIMPLIFY_FLUID_INPUT_HATCH_ITEM.get(), 1)`，与 ECO 对齐只给 1 张。守卫 `fluidInputHatchAcceptsTheNetworkPullCard`（batch `fluid_hatch_pull_card`）双侧断言：eco 自己的 INPUT_HATCH 与我们的仓都必须 `getMaxInstallable==1`——前者是控制组，证明卡和 API 都活着；只钉我们的那一侧无法区分"注册丢了"和"上游把卡删了"。GameTest 368/368 绿 |
| 机器不跑时没有任何提示 | 缺电 / 缺流体 / 输出满在界面上都不可见 | 待决：要不要 AE2 那种红字警告。**10-27 上游给了口子（eco 21.2.11）**：`api/me/diagnostics/ECOProcessingStatusRegistry.register(ResourceLocation, ECOProcessingStatusReader)` 是公开注册口、按 `ResourceLocation` 键（§6 允许的静态表形状），`ECOProcessingStatusReader` 两参 `supports(BlockEntity)` / `read(BlockEntity, Context(AEKey output, UUID jobId))` 返 `Observation(ECOProcessingProgress$Machine sample, List<ECOProcessingTargetProvider$Target> links)`；eco 自己的母线已经 implements `ECOProcessingTargetProvider`。**没量的**：`ECOProcessingProgress$Machine` 那只 sample 在 `crafting/display/processing`（不是 `api/`），附属能不能自己造一个还没验 —— 造不出来这条口子对我们就是半开的（同批新增里有个 `crafting/display/processing/ECOProcessingSamples`，名字像是给附属造样本的便利件，**成员我没读**，别当已证）。另两族同轮量到、都还没接：`api/me/menu/ECOCpuListPageHost`（`neoecoae$getCpuPage()` / `neoeco$requestCpuPage(ScrollRequest)`）+ `ECOCpuListPage`（record，implements AE2 的 `guisync.PacketWritable`，带 `ROWS`/`EMPTY`/`sample(...)`）；`api/storage/IECOStorageCell` 多了 `default int getStoragePriority()`（加默认方法不破坏我们那 11 处实现）。 |
| ~~L1 流体输入仓的面板与 eco 新一代已漂开~~ —— **10-27 已换过去** | eco 21.2.11 把 UI 决定权从方块挪进方块实体（`ECOFluidInputHatchBlock.createUI` 转调 `ECOFluidInputHatchBlockEntity.createUI(holder)`），而那只 BE 同时长出 21 个 public 成员：`getUpgrades()`、`hasNetworkPullCard()`、`getMarkedFluid()/setMarkedFluid()`、`getTargetAmount()/setTargetAmount()`、`getPriority()/setPriority()`、`getInterfaceLogic()/getStorage()/getConfig()/getConfigManager()`、`openMenu()/returnToMainMenu()`，并 implements `IUpgradeableObject, InterfaceLogicHost` ⇒ **旧面板不是"视觉代差"，是把这台机器已有的功能整块藏住** | 落法 = **把我们的 `createUI` 覆写整段删掉**（先 javap 过 eco 自己那段：`getBlockEntity` → `instanceof` → `be.createUI(holder)` → 否则 `aconst_null`，与我们手写的形状逐条相同，所以留着只会多一处会漂的码）。代价当时是量出来的：`FluidHatchUI.createInputHatchUI(BlockUIHolder, BE)` 没有标题参数 ⇒ 面板标题归 eco 的键，`block.neoecoprototype.simplify_fluid_input_hatch` 不再出现在那里（方块名仍用我们的键）。**这半条代价 11-06 已经付掉了（#155 落地，见下面那条追记），别照这句再去加覆写。****输出仓没动**：21.2.11 里 `ECOFluidOutputHatchBlockEntity` 仍点名旧工厂，我们那半与它同形状、标题还是我们的。守卫 `fluidHatchesBuildTheirUI`（batch `fluid_hatch_ui`）断的是"点得开、不返回 null"，1/1 绿；**它看不见新面板画得对不对**（服务端不解析 LDLib2 的 screen JSON/贴图）。**10-29 追记**：输出仓那半的 `.tank` 字段读已换成 `getFluidTankHandler()`（见 §2 那一条），`FluidHatchUI` 拿到的还是同一个对象；同批新增 batch `fluid_hatch_faces` 断能力面交回的是机器自己在用的那一只罐。**10-27 真机验过**：切过去之后**我们那只与 eco 自己的输入仓面板完全一致**（同一句标题、同一套槽位）——这本身就是 A/B：改之前我们是"旧面板 + 我们的标题"，与 eco 那只必然不同，现在两者一样，说明生效、且没有第三处分歧。**11-06 追记（#155 落地了，只落在正式版）**：eco 把我们提的 #155 做进输入仓——`gui/common/FluidInputHatchUI.createRoot` 现在是 `host.getFluidTankHandler()` + `host.getBlockState().getBlock().getDescriptionId()` 再交给 `FluidHatchUI.createRoot(FluidTank,String,ZZ)`（21.2.15 现量，偏移 11/15/21/26）⇒ **我们那只输入仓的面板标题就是 `block.neoecoprototype.simplify_fluid_input_hatch`，附属侧一行代码都不用写**。**版本面必须分开说**：同尺扫四颗 jar = 21.2.13 / 21.2.14 / **21.2.15-beta 仍是 `ldc "block.neoecoae.input_hatch"`**，只有正式版 21.2.15 换成方块名 ⇒ 当时地板 `[21.2.15-beta,)` 同时放行两颗，同一份附属在 beta 玩家那里显示 eco 的名字、在正式版玩家那里显示我们的。**11-06 地板摘到 `[21.2.15,)` 之后这一段变成历史**：1.4.6 的玩家只会看到我们那句名字，CHANGELOG 变更 5 已按这个口径改过（旧文写的是"跟装的 eco 版本有关"）。**输出仓那一半仍然没有入口**：`ECOFluidOutputHatchBlockEntity.createUI` 到 21.2.15 还是 `getfield tank`（偏移 2）+ `ldc "block.neoecoae.output_hatch"`（偏移 5），同一台机器两只仓取标题的方式不一致；稿子 `上游请求稿/NEO_ECO_AE_PR_FLUID_OUTPUT_HATCH_TITLE.md`（**未发**）请的就是同一行改动，**不要**用重新手抄 `createUI` 把标题换回来（11-04 刚因为它会漂而删掉）。新增守卫 `FluidHatchPanelTitleContractTest`（4 条，纯 JUnit + ASM 读**上游** class，走 `build.gradle:338` 那条 `-Dneoecoprototype.test.ecoJar` 通道）：① 输入仓从方块取名且类内不残留 `block.neoecoae.*` 字面量 ② 罐子仍走 #143 的访问器、不直接读字段 ③ **故意钉住"输出仓标题仍是 eco 的"**——上游一修它就红，消息要求同时撤稿、删变更 5 那句、把这条翻成"两只仓同源"（不许只翻断言留旧文案）④ 那两个方块名键在 en/zh 两份语言文件里都有非空值（它现在就是面板标题，空串会把点号键直接画在屏上）。**控制组已跑**：同一份测试指向 `neoecobeta/neoecoae-21.2.15-beta.jar` ⇒ 4 条里**正好红第①条**（报的就是"没有 getDescriptionId 调用"那句），其余 3 条在 beta 上照绿——尺子只在该说话的那件事上说话。 |
| 玩偶 CPU 到底走不走 eco 的"快速规划/快速派发" | AE2 19.2.17 **没有** fast-path（0 个类），那一族是 eco 的：`crafting/execution/fastpath/` 70 个类 + 混进 AE2 CPU 的 `mixins/ae2/crafting/Ae2CraftingCpuFastPathMixin`。真机读数：yang 咪"还是原版规划器" | **现量的三道闸**：① 状态挂在哪儿——mixin 把 `neoecoae$fastPath`（类型 `ECOExternalCpuFastPath`，带 `read/write(CompoundTag)`）注入 **`appeng.crafting.execution.CraftingCpuLogic`**（不是 `CraftingCPUCluster`；第一版断言写错对象就是红在这儿），从 `cluster.craftingLogic`（public final 字段）可达；守卫 `plushieCpuCarriesEcosExternalCpuFastPath`（batch `doll_cpu`，2/2 绿，负对照是同一次找不到的字段名）。② 提供方闸——`isEcoFastPathProvider(Object)` 就是 `instanceof ECOFastPathDispatchProvider`，我们 F1 母线用的正是 eco 的 `ECOCraftingPatternBusBlockEntity` ⇒ 天然过。③ **作业闸——`ECOCraftingNetworkSettings.shouldUseFastPlanner()` 的体是 `isFastPlannerEnabled() && hasComputationHost()`（字节码 offset 1/10/15）**，所以"用哪套规划"是**网络级两把开关**，不是玩偶的属性；另有 `ECOExternalCpuSupport`（`crafting/execution/`，两个静态口 `supportsPlan(ICraftingPlan)` / `accepts(ICraftingCPU, ICraftingPlan)`）。**10-27 现量把它判成"不是闸门"了**：在我们网络里 AE2 原生规划出来的 `appeng.crafting.CraftingPlan` 两个口都答 true，而且**连一张根本做不出来的样板（missing=diamond_block×1）也答 true** ⇒ 它报的是能力不是质量，别拿它的 true 当"这单会走快速规划"的证据；走不走由下面那两把开关决定。同轮还有 `isPlanningLogEnabled()` / `isSubmissionLogEnabled()` 两把日志旗子——上一轮我说"eco 那边没有日志文本"就是因为没看到它们 | **已落两条无头守卫（10-27 晚）**：`formedComputationHostIsTheGateForEcosFastPlanner`（batch `doll_cpu`）断"成型且在线的 C1 ⇒ `hasComputationHost()` 翻 true、`shouldUseFastPlanner()==isFastPlannerEnabled()`"，拆掉主机那一半是控制组（临时把拆除关掉 ⇒ 3 条里正好红 1 条、报的就是预测那句），读数 `hasComputationHost=true isFastPlannerEnabled=true shouldUseFastPlanner=true` ⇒ **认我们的 C1，那条待拍结案，不用客户端**；`ecoPlanEligibilityReadsTheSameJobPlannedBothWays`（batch `fast_planner_contract`）断"直接规划与套 `ECOPlannerRequester` 规划出来是同一张 plan（同类同 bytes）且 eco 两口都收下"。**仍未证**：一次真作业确实由 eco 的快速规划器算出（`isPlanningLogEnabled()`/`isSubmissionLogEnabled()` 两把日志旗 default 都是 `iconst_0`，要在客户端手动开才有这句话）；以及真实存档里那把 `isFastPlannerEnabled` 的默认值与落点。**2026-12-03 两件都结了**：日志旗是死代码（default 恒 false、setter 空、`ECOPlannerOptions.from` 走三参数构造子），改用 fallback 计数证路由，守卫 `aRealCalculationRoutesThroughEcosFastPlanner`（batch `fast_planner_route`，控制组验过）；默认值 true，落点是计算主机 BE 的 `fastCraftingPlannerEnabled` NBT 键。全过程与偏移见 [fast-planner-route.md](../internals/fast-planner-route.md) |
| L1 装配室的「显示用」格子其实可写：JEI 标记进去的物品会随 BE 存盘，拆机就掉出来 | **已修（2026-11-04）**：菜单九个格子原本是 AE2 的 `FakeSlot`——`mayPlace`/`mayPickup` 都是 false（所以光标经过不亮、手放不进去），但它的 `set()` 只问 `canSetFilterTo`（= 格子的 `isItemValid`）就转给 `AppEngSlot.set`，而后者是 `inventory.setItemDirect`；JEI 的 ghost 填充走的正是 `Slot.set`，完全绕过 `mayPlace` ⇒ 写进的是真格子 `INV_MAIN`。现在换成 `menu/DisplayOnlyGridSlot`（`set` 与 `setFilterTo` 两条写路都堵掉，`getItem` 不动 ⇒ 仍然显示真内容）。**故意保留「不亮」**：这台机器只吃样板驱动，手塞进去的料没有样板会消耗它，只会躺在格子里等到拆机掉出来。守卫 `assembler_ghost_write` 走的是菜单真实槽位（`getSlots(MACHINE_CRAFTING_GRID)`），断言类名 + `mayPlace`/`mayPickup` 仍为 false（**手放被明确否决，所以把它钉住，免得下次有人把「不亮」当 bug 去修**）+ 两条写路 + 显示仍镜像；控制组 = 菜单改回 `FakeSlot` 或换成 `RestrictedInputSlot`，红在前两条。AE2 自己的分子装配室用 `RestrictedInputSlot`（真格子、能亮能放），那是它的正确行为，不是我们的目标 |
| 两条 eco 注入没有任何服务端面（`ECOClientUIBridgeMixin` 只有间接面） | 它们补的是上游缺的一次检查：`ClientUIBridge.call` 缺**侧别**检查（它的异常表只收 `ReflectiveOperationException` 与 `LinkageError`，而 NeoForge 在服务端解析客户端类抛的是普通 `RuntimeException` ⇒ eco 自己那个 `fallback` 参数在服务端根本走不到），`FixedBlockEntityRenderers.render` 缺**边界**检查（偏移 59 那一处 `BlockAndTintGetter.getBlockEntity`） | **保留、不撤**（2026-11-04 逐条重核于 21.2.15-beta，读数与撤销判据已写进两个类头）。跟版必须客户端起一遍（见 §8 新那几条）；要撤它得等 eco 自己补上检查，条件是可测的 |
| 解离表没有 JEI/EMI 页 | 玩家看不见一颗核心能出什么 | 待做 |
| ~~L1 存储主机的**一键大宗标记没有入口**~~ | **这条已结案，别再当待拍。** 整块功能早在 `c5241b8`（"cells: cut the bulk-backend tie, and measure a host off the machine"）就随 `autoMarkBulkCells` 一起删了，配置 `mega_bulk_auto_mark_threshold` 也一起没了 —— CHANGELOG 第 254 与 277 行记的就是那次撤除（"移除"节第 2 条）。11-06 现量：全仓 `autoMark` / `bulkMark` / `isBulk` / `mega_bulk_auto_mark` **0 命中**。取向也已定：**我们不做大宗**。（本行旧文案写"我们的 autoMarkBulkCells 与链规则断言都还在，只是没人调" —— 那是删码之前的说法，11-06 抄它时没核，所以 §15 的行也要按现量重读，别照抄。） |
| issue #128 那条 `allowsPatternMigrationSource()` 一直没落 | eco 侧已交付（默认 false，`PatternCatalog.beginExternalPatternIndexBuild` 125-151 处：`instanceof PatternStorageHost` 且答 false ⇒ 不进迁移源列表），eco 自己没有任何类覆写它。**我 10-25 早上写"我们 0 处 implements 该接口、无处可覆写"是错的**：我们的 F1 母线用的就是 eco 的 `ECOCraftingPatternBusBlockEntity`，它 implements 了那个接口，所以继承的是 false ⇒ 症状"子系统迁移看不见母线里的样板" | **落过又撤了（10-25）**：先按这个形状落地（子类 `SimplifyCraftingPatternBusBlockEntity` 只覆写那一个方法返回 true，`BlockEntityType` 泛型与 `setBlockEntity` 的参数仍留 eco 的父类），当晚玩家（整合包 Beebeeblock – The Skyhive 3.7，72 张样板）实测**丢样板** ⇒ **1.4.1 已撤回**：子类整只删除、注册回到 eco 自己的类（备份逐字节存 `_removed_sources/`，md5 `3e7cd28b…`），守卫改名 `addonPatternBusStaysOutOfTheMigrationSourcePool`（batch `pattern_bus_migration_source_closed`）断言我们那只答 false、eco 自己那只仍答 false。**为什么附属没有安全的开法（这是机制，不是保守）**：可写目标缓存 `rebuildWritablePatternStorageCache`（偏移 3088:42-53）收的就是 `PatternStorageHost`，源池闸门收的也是它 ⇒ eco 自己两只都答 false 所以两张表本来不相交，附属一答 true 同一只容器就两处都在；而报告路径 `insertPreparedPatternReporting` 偏移 58-68 用的 `containsPatternInDomain(domain, key)` **不排除来源那一格**，于是"全网唯一副本"匹配到自己 ⇒ `ALREADY_PRESENT` ⇒ `tickPatternTransfer` 第 2 支（偏移 498 起）退一张 `ae2:blank_pattern`、清源、还把 `migrationInsertedThisTick` +1（界面显示"迁进去了"）。**已提上游 issue #136**（三条请求：来源排除——现成的 `containsPatternOtherThan` 偏移 68-86 就是那段排除、候选丢弃要 release claim、失败要出声）；#136 落地后立刻开回去，并把守恒测试装回（整块存在 `C:/tmp/repro_bus_migration_block.java.txt`）。**原先"仍未拍的一半"（那四只 `ECOMachineInterfaceBlockEntity` 要不要一起开门）现在不用拍了：同一把锁，开了同样吞。** **10-27 现量（编译基线抬到 21.2.11 那天）：#136 三条都已经在上游落了** —— `grid/PatternCatalog` 多出 `containsPatternOtherThanSource(Object,AEItemKey,ECOPatternSourceSlot)` 与 `containsPatternExceptSlot(Object,int,AEItemKey,Object)`、`claimExternalPatternCandidates(IGrid,UUID,int,Set)` 返回 `IECOPatternStorageService$ExternalPatternClaim`、`insertPreparedPatternReporting` 有了带 `ECOPatternSourceSlot` 的三参重载（旧的二参还在）；**而且吞样板那条路径自己就用上了**：`tickPatternTransfer` 住在 `ECOMachineInterfaceBlockEntity`，21.2.11 里这个类同时点名 `insertPreparedPatternReporting` / `claimExternalPatternCandidates` / `ECOPatternSourceSlot`，并新增 `$PatternTransferTask`、`$PatternTransferStep` 两只内部类。**仍然没量的**：行为面一条没跑，守恒那条要重落（整块存在 `C:/tmp/repro_bus_migration_block.java.txt`）——开回去的动作是四件事：子类装回（备份逐字节在 `_removed_sources/`，md5 `3e7cd28b…`）、覆写返回 true、守恒测试装上、守卫 `addonPatternBusStaysOutOfTheMigrationSourcePool` 一起翻。**门仍是我们那一行**：全 jar 只有 `api/PatternStorageHost`（默认 false）与 `grid/PatternCatalog`（闸）点名 `allowsPatternMigrationSource`，eco 自己 0 处覆写；我们的母线用的 `ECOCraftingPatternBusBlockEntity` 到 21.2.11 仍 `implements PatternStorageHost`。**第三条"失败要出声"也有对应**：`api/ECOPatternInsertionResult` 多出常量 `UNCHANGED`（21.2.10 没有）—— 不过我们源码与产物 0 处点名这个枚举（控制组：`IECOStorageCell` 11 份源文件命中，同一把尺），所以它对我们既不构成破坏也帮不上忙。**上游自己的 release note（21.2.11，@Yang120231）写的是**"修复大宗盘迁移自匹配时可能清空来源、标记未正确保护和小于自动阈值的显式迁移被跳过的问题"—— 这是**他们的声明**，与我们量到的形状是两件事，守恒那条还是得自己跑一遍才算。**11-04 客户端补一条读数**：空手右键我们的通讯接口会引出 eco 的 `Pattern migration at BlockPos{…}` INFO 共 **6 条 / 13 秒**，计数全 0（`inserted=0 … unavailable=false`）⇒ 我们的接口不在迁移源池里，却仍然跑了一次迁移并汇报空结果；不是每刻空转，但记在 #136 这条线上。 |
| 我们的存储盘/矩阵**收不收 AE2 的卡**，只有 AE2 关联表这一道闸 | 闸链现量于 AE2 19.2.17：`UpgradeInventory$UpgradeInvFilter.allowInsert` = `getInstalledUpgrades(card) < getMaxInstalled(card)`，而 `getMaxInstalled` 偏移 2/5 是 `getfield item` + `Upgrades.getMaxInstallable(...)`，那只 `item` 由 `ItemUpgradeInventory` 构造子从 `stack.getItem()` 传入 ⇒ **不登记就是上限 0，插不进**，附属这边没有覆写点。读数（batch `cell_card_policy`，9 张卡 × 全族）：带分区表的全族只出现 `ae2:fuzzy_card=1` 与 `ae2:inverter_card=1`；**溢出销毁卡全族 0**；三只没有分区表的（两只自产盘 + 无限混凝土源）本来就在登记循环之外。**11-06 reliqwq 报「omni 全族放不进反向/模糊卡」= 真 bug**：旧扫描认 eco 的 `IBasicECOCellItem`，而 omni 八只只 implements `IECOStorageCellItem`（真正带分区表与升级槽的是基类 `AEUniversalCellItem`，它才是 AE2 的 `ICellWorkbenchItem`：`getUpgrades` 返 4 槽、`getConfigInventory` 非空）⇒ 整族被 `continue` 掉、关联表无记录、工作台标红"与单元格不兼容"。已把注册那圈与守卫改成同一条谓词 `ICellWorkbenchItem` + `getConfigInventory(EMPTY) != null`。eco 的 `AE2OmniCellsIntegration` add 的是模糊/反转/**销毁**三张。**销毁卡政策 11-06 翻了**（reliqwq 拍：小宗跟无限矩阵不算，其余收）：按 id 路径前缀 `simplify_small_bulk_` 排除那六只小宗（3/10 类上限，删掉的是玩家还看得见位置、只被类型上限挡住的货），无限源因 `getConfigInventory` 返回 null 本来就在循环外，其余矩阵（含 omni 八只）各收一张 ⇒ 与 eco 自己那族对齐。用 id 前缀而不是 `instanceof`：化学小宗仓在 `integration/mekanism`，核心层不能为了一次判断去解析可选 mod 的类（§4.2）。`BasicCellInventory` 偏移 345 读那只卡，登记了就真会删货，所以这半边的读数不是"能插进去"而是"插进去真的删"。| 已现量并钉住（守卫 `everyPartitionedCellTakesTheFilterCardsAndVoidSkipsSmallBulk`，11-06 从 `omniMatricesTakeNoCardsAndNothingInL1TakesVoid` 翻过来、同日又按新政策翻一次；控制组 A = 注册那圈改回 `IBasicECOCellItem` ⇒ 守卫报 `missingFilters` 且正好是 omni 那八只；控制组 B = 去掉小宗前缀判断 ⇒ 报 `voidOnSmallBulk` 且正好小宗那六只。撤法是反向改回去，别用 `git checkout`）。**客户端复验（11-06 reliqwq 验过）**：往 omni 盘插模糊/反转卡成功；销毁卡在普通/omni 盘上插得进、小宗那六只标红 |
| 「配置（元件工作台）」那一行点了没反应（1.4.9 里写明的已知空位） | 根因是 eco 的 `menu/StorageCellWorkbenchLocator` 把宿主绑死 `ECOStorageSystemBlockEntity`，且 `StorageCellWorkbench` 是 public final ⇒ 附属既接不上、也造不出 locator 认的宿主（稿子 `上游请求稿/NEO_ECO_AE_PR_CELL_WORKBENCH_HOST_API.md` = issue #156，`2026-11-10T16:00:33Z` CLOSED，交付在 eco main `fc7b9bd7`，随 21.2.16 发布） | **已接（11-12，代码在 `21aa9b1`）**：`SimplifyStorageHostBlockEntity implements IECOConfigurableCellHost`（`getCellWorkbenchBlockEntity()` 答 `this`——locator 认的是"交给它的那只 BE 就是宿主"，不是邻居；`getStorageDrivesForIntegration()` 转给 cluster），`SimplifyDriveBlockEntity implements IECOCellWorkbenchDrive`（`reloadCellConfiguration()` = release → 掉缓存 → 重挂 → `setChanged`/`markForUpdate`，抄 eco `ECODriveBlockEntity` 同形方法，少了 `DeferredCellPersistence` 那两步，因为我们没实现它），面板第五个动作由 `panelCellActions(player)` 交 `openCellConfiguration`（其余四个仍取自 `CellActions.NONE` ⇒ eco 改"空动作"的含义会变成编译错误，不是静默换行为）。**GameTest 只走到"locator 接受我们的安装"**：守卫 `ecosWorkbenchLocatorAcceptsOurInstalledCell`（batch `cell_workbench`，模板 `l1_room`）；11-12 实测 `ServerPlayer#openMenu` 不会把窗口换进假玩家的 `containerMenu`（那次所有闸都绿、locator 也交回了活的 `StorageCellWorkbench`，玩家身上仍是原版背包菜单）⇒ "窗口真的出现"只有客户端读数。**发版时必须改的文案**：`CHANGELOG.md` 1.4.9 那节第 14 条写着"配置点下去没有反应、已提 #156"，下一节要整条翻成"现在能打开元件工作台"，不许只加一句而留着旧句。**客户端读数（11-12，reliqwq 点开过）**：这一下在日志里**一行都不留**，别去找日志证据——`IECOConfigurableCellHost.openCellConfiguration` 的默认实现体里没有 logger，`MenuOpener.open(...)` 的 boolean 返回值直接 `pop` 掉（21.2.16 javap 现量），实测点击后 `latest.log` 仍是 3402 行、532 134 B、时间戳停在点击前的 11:51:15 ⇒ 判"开没开"只能靠眼睛，套件那一侧只到"locator 接受安装" |
| 「工作站」模块卡装上去之后的外观停在 eco 21.2.15 那一代 | eco 21.2.16 把整个 `working_station/controller_formed/` 重画：单张两帧动画条（`controller_formed_light.png` / `controller_formed_light_on.png`）与八对 `controller_formed_light_compat/<family>` 全部消失，换成静态分层（`controller_formed_light_normal.png` + `colored/normal/controller_formed_light/{dark,light}` 每家族一对）+ `colored/normal/controller_formed_screen_on/{dark,middle,light}`；模型元素 12→14（idle）/12→16（working），`controller_formed.png` 掉了它那两个紫（17→14 色、不透明像素 7308→7284）。我们的 `controller_body.png`（逐像素 = 21.2.15 那张）、`controller_light*`、`controller_screen_on`、两只 `controller_on/off.json` 都是照那一代复制/改色的（11-12 现量，CRC 对比 + 逐元素 slot 表） | 待决：**不会崩，只是看着是上一代形状**——模型与纹理都是我们自己的，不引用 eco 的模型。`tools/make_workstation_controller_textures.py` 因此**故意钉在 `neoecobeta/neoecoae-21.2.15.jar`**（拿 21.2.16 跑，第一句 `read_png` 就 SystemExit），那颗旧 jar 要留着；跟上新形状 = 按新分层重画模块外观（归美术，走 §17），不是改个常量。**同批的 `tools/make_processor_assembly_panel_icons.py` 已换到 21.2.16 且像素全等**：`integrated_working_station_widget.png` 两版 CRC 相同，`WorkstationTextures.moduleColumn`（5/6/7）与 15×15 / 28×28 两个矩形在两颗 jar 里指令相同，重跑像素全等、只有 PNG 编码字节变 ⇒ 按 md5 回拷原图（`24c28c9e…` / `07c76026…`），不提交编码 churn |

**下面这些已经修了，别再照旧说法改一遍**：

- `KJSPlugin.registerBuilderTypes` 的类级闸 —— 已改成无条件注册 + `ChemicalMatrixSupport` / `OmniMatrixSupport`。
- `storage_matrix` 绑死 OmniCells —— 已降到功能级。
- `SimplifyStorageHostBlockEntity` 的 `panelRowOf` / `createStorageTypeLines` —— OmniCells 引用被同方法内的 `isLoaded` 闸包住，实测够用（见 §4.2）。
- L1 高密度能量单元重进世界掉电 —— 已实现 `ISyncPersistRPCBlockEntity` 并落盘。
- `SimplifyCraftingClusterCalculator` 的并行核心谓词 —— eco 21.2.10 把基底类同签名的 `matchingParallelCore` 由 `private` 改成 `protected`，我们那颗私有静态方法改名 `matchingOwnParallelCore`（它查的是自家方块集，不是上游那条几何路径的覆写；同名同签名会让静态方法遮蔽实例方法，javac 直接拒绝）。
- `ECOComputationDriveRendererMixin` 的三条 `@Redirect` —— 先跟到 21.2.10 的双参描述符（`getCable{Connected,Disconnected}Model(IECOTier, Block)`），**10-25 整条撤掉**：改成 `registerCableModel(我们的四个 tier, NEBlocks.COMPUTATION_DRIVE.get(), UPPER_DISCONNECTED, UPPER_CONNECTED)`。服务端套件不加载渲染器，这条只有客户端能验。
- **2026-10-25 撤掉的三条 mixin（`NEBlockEntityPowerMixin` / `ECOComputationSystemBlockEntityMixin` / `ECOComputationDriveRendererMixin`）不是"换个写法"，idle 那条有实测陷阱**：`IECOTier.getComponentIdlePower()` 只在 `role==COMPONENT && tier!=null` 时替换基数，而我们 32 台机器里 **20 台的 BE `tier==null`**（36 个工厂里 14 个不传 tier），单靠 tier 覆写会把它们放回 eco 的 16.0。落法 = `ECOPowerProfiles` 的命名空间 provider（`role==COMPONENT`）+ 两个 tier 的 `getComponentIdlePower()`（eco 把它当**主机那一档的基数**再问一次）。尺子是新增的 `addonMachineIdlePowerInventory`：它把每个我们命名空间的 BE 打成一行 `beClass | tier | idle`，任何一台退回 16.0 就红，改法前后 32 行逐行相同才算等价。
- `ECOComputationSystemBlockEntityMixin` 的 `@Inject(HEAD, cancellable)` —— 换成 `ECOMultiblockDefinitions` 的 provider（`resolve` 顺序：provider → `tier.getBuildDefinition(kind)` → 调用方 supplier）。**别改回 tier 覆写**：那条要把 `SimplifyComputationDefinition`（它引 `registration.ModRegistration`）拖进 `api/`。

---

## 6. 静态状态与加载期线程：原始证据（2026-11-29 从 AGENTS §6 分层）

> 以下是从正文移出的机制证据，不是新增约束。当前规则见 AGENTS §6；要判断某条线程守卫能不能撤、某段查询能不能迁回工作线程时来查。

### LDLib2 RPC 为什么跑在服务端主线程

三段读数必须连着看：

1. NeoForge `PayloadRegistrar(String)` 的构造子把私有字段 `thread` 赋成 `getstatic HandlerThread.MAIN`；`HandlerThread` 只有 `MAIN` / `NETWORK`。
2. LDLib2 `LDLNetworking.registerPayloads` 只走 `registrar → playToClient / playBidirectional`，整个 jar **0 处 `executesOn`**。先在 `PayloadRegistrar` 自己的 javap 里确认它看得见这个词，才能把 LDLib2 的 0 命中当证据。
3. `PacketRPCBlockEntity.handle` 直接 `invokeinterface IRPCBlockEntity.handleRPCPacket(RPCSender, [B)`，没有 `enqueueWork`。LDLib2 里唯一引用 `PacketRPCBlockEntity` 的是 `client/ClientProxy`。

所以现仓 7 只 BE 的 RPC 路径在主线程读 `level.getBlockState(worldPosition)` 是读自己那一格，合法。`neoforge-*-sources.jar` 只含 NeoForge 打过补丁的类，`PayloadContext` 不在其中；当时看的是 `build/moddev/artifacts/neoforge-21.1.251.jar`。

### `ChunkEvent.Load` 的互锁死锁

现量机制：

- `ChunkStatusTasks.full` 里 `EventBus.post` ⇒ 我们的 `ChunkEvent.Load` 钩子在区块工作线程，不在主线程。
- `ServerChunkCache.getChunk(...)` 开头判断“不是主线程？”后，把读排到主线程再 `join`。
- 世界加载时主线程正卡在 `BlockableEventLoop.waitForTasks` 等区块池 ⇒ 工作线程等主线程、主线程等工作线程，客户端永久停在“准备生成区域中：0%”。
- `getChunkNow` 不是出口，它自己写着“非主线程返回 null”。
- `hasChunk(x,z)` 是 holder 查询，本身合法，也确实可能答 true；骗人的是它后面那一次 `getBlockEntity`。

`WirelessLinks.mayReadBlocks` 是纯内存闸：离线答 `ASLEEP / null`，不答“没了”，因此一条记录也不掉。唤醒事件只标紧急，真正重建交给随后主线程 burst。守卫 `wirelessLinkWakeFromAnotherThreadNeverReadsBlocks` 让主线程在 `latch.await` 里故意不排队列：摘掉闸，6 条里正好 1 条红在“5 秒答不上来”；装上闸 6/6 绿。GameTest 世界一开始就在 tick，看不见这个死锁，必须起客户端。

---

## 8. Mixin 跟版历史：原始证据（2026-11-29 从 AGENTS §8 分层）

> 当前 Mixin 数、客户端命令与撤销条件见 AGENTS §8。这里保留已经撤掉的注入、失效形式和当时的读数，防止旧结论被重新搬回代码。

### 已撤的四条 Mixin

- `NEBlockEntityPowerMixin`、`ECOComputationSystemBlockEntityMixin`、`ECOComputationDriveRendererMixin` 在 2026-10-25 **不是换写法，而是整条撤掉**。
- idle power 的陷阱：`getComponentIdlePower()` 只在 `role == COMPONENT && tier != null` 时替换基数，而当时 32 台机器里 **20 台 BE 的 `tier == null`**（36 个工厂里 14 个不传 tier）。只靠 tier 覆写会把它们放回 eco 的 16.0。落法是 `ECOPowerProfiles` provider + 两只 tier 覆写。
- `addonMachineIdlePowerInventory` 把每个 addon 命名空间 BE 打成一行 `beClass | tier | idle`；改法前后 32 行逐行相同才算等价。任何一台退回 16.0 就红。
- 计算系统成型定义改走 `ECOMultiblockDefinitions.register(...Provider)`，resolve 顺序是 provider → `tier.getBuildDefinition(kind)` → 调用方 supplier。不要改回 tier 覆写，否则会把 `SimplifyComputationDefinition` 与 `registration.ModRegistration` 拖进 `api/`。
- 驱动器缆线渲染改走 `ECOComputationModels.registerCableModel(...)`。这条只有客户端能验，服务端套件不加载渲染器。

### 其他已撤 / 已结 Mixin

- `ECOClientUIBridgeMixin` 随 `ECOModularUI` 接入删除，不是现役。
- `MolecularAssemblerFluidOutputMixin` 的 4 条在 2026-11-20 撤掉：L1 装配室已重写为独立机器，周期引擎与纯流体产出不再经过 AE2 物品完成路径。
- 同轮撤掉了自己的状态角标 Mixin；CPU 角标现在由两只 tier 枚举覆写 + 注册进 `NERegistries.ECO_TIER`。
- `FixedBlockEntityRenderersMixin` **保留、不撤**：标准 `RenderChunkRegion` 路径已在调用前按真实 3×3 缓存原点预检；catch 只留给其他 mod 的非标准 `BlockAndTintGetter`。上游若改缓存索引布局，预检可能漏，仍须实机。

### 客户端 Mixing 读数的时间层次

- 2026-11-27 eco 21.3.0：verbose 客户端启动 **9 行 `Mixing`、9/9 命中、0 apply failed**。
- 同组 9 个 Mixin 不变，之后一次无 verbose 客户端进入现有世界并正常退出。用户实机连续 Resize L1 供能接口，第二排槽位没有漂移，日志 0 条界面异常。**这次无 verbose，不能单独当作 9/9 的 Mixin 读数。**
- 日志另有 2 条旧 `neoecoprototype:music` 键反序列化失败，因为开发环境未装数据能源；这是已知可选依赖缺席，不是本模组注入失败。
- 2026-11-29 用户验收了 L1/EC9 装配室与 GuideME；固定渲染器机器的视觉面仍欠单独眼验。

---

## 9. 测试设计案例：原始证据（2026-11-29 从 AGENTS §9 分层）

> 当前测试规范、跑法和控制组清单见 AGENTS §9。这里保留“为什么这样写守卫”的完整案例；这些历史读数不是当前套件总数。

### CPU 角标：接口接上了，为什么仍显示 EC0

2026-11-06 分三次才定位：

1. 第一次守卫只扫 `SimplifyTier.values()`，232 条全绿；实际合成确认页问的是 CPU 携带的 `SimplifyCraftingTier`（F1 并行核递出的对象），玩家仍看到 EC0。
2. 覆写加到两只枚举后，守卫仍绿、客户端仍 EC0。eco 的 Mixin 不直接问 tier，而是 `NERegistries.ECO_TIER.getId(cpu.getTier())` 转 int，客户端再 `byId(int)` 转回。我们的普通枚举不在注册表，`getId` 给 **-1**，覆写一次都不会被调。
3. 最终用 `RegisterEvent` + `NERegistries.Keys.ECO_TIER` 注册 5 只 tier，id 3–7；守卫先断 `byId(getId(tier)) == tier`，再断 glyph。

规则来自这次：**加覆写前先找消费方真正问的对象；守卫必须走同一条链。** 控制组两次分别正好 1 条红：“L1 still answers eco's interface default (null)”与 `getId=-1, byId=null`。答案是自己的 13×18 数字“1”面板图，`ECOCpuTierGlyph` 单参构造子默认 `(0, 0, 13, 18)`，零新素材。先前误看 10×10 的 `getCPUOverlayTexture()` 并判“缺素材”是错的。

### 容量家族：扫了三家，为什么漏了另外五只

旧版 `smallRungsFillToTheirSurchargedBytes` 抬 25% 时只扫物品 / 流体 / 化学三家；FE 与 omni 的五只 1K 留在 1024，套件全绿，玩家先看见。问题不是数值，而是**断言扫的是记得的家族，不是注册表里实际存在的家族**。

当前守卫改名 `everyRungFillsToItsOwnBudget`，从注册族收集，`measured.size() < 10` 直接 fail。FE / omni 通过 `ECOStorageCells.getCellInventory(...)` 的引擎自报 `getTotalBytes()` 读取，不回读自家常量；omni 细胞只 implements `IECOStorageCellItem`，不能硬套 `IBasicECOCellItem` 的夹具。辅助方法现名 `reportsTheBudgetTheEngineClaims`。量子 1M 期望 1,572,864，其余 Omni 1M 为 1,048,576。控制组：量子 1K 退回 1024 ⇒ 正好 1 条红：“quantum 1k reports total=1024”。

### 客户端资源的 GameTest 边界

`getLevel().getServer().getResourceManager()` 只装 `SERVER_DATA`。2026-11-07 曾把模型 / 贴图 / 语言守卫判红在 “no pack in this game carries it”，而文件明明在 `build/resources/main`。正确做法是 mod classpath 的 `getResourceAsStream("/assets/<ns>/<path>")`，`.mcmeta` 也走同一个口，null = 没有。

历史守卫曾按名字分别断言：body 128×128；两条灯带 128×256 两帧；工作态屏幕 16×352 共 22 帧；待机屏幕与 particle 16×16 无 `.mcmeta`。灯带 15 刻带插值、屏幕 5 刻不插值；正面与顶面点亮帧必须各翻 **344** 个像素，只翻 68 个早期稿实机像静止图。**11-19 起这批预烤图已删**，外观守卫改为模型槽、palette 色板与 atlas 来源闭包；“按类型分别断言、别一刀切”的教训仍有效。

### GameTest 进程与冻结

Gradle 任务退出不等于游戏 JVM 退出。残留 JVM 攥着 `run-gametest/world` 时，下一轮存盘改名会 `AccessDeniedException`，Server 线程在 `ChunkMap.processUnloads` 空转（jstack 里 RUNNABLE 且 cpu≈elapsed）。历史连续六轮冻结全是同一原因。跑前跑后按命令行数 java；改完文件第一次跑冻结先杀自己起的 JVM、删世界、再跑一次，连续两轮仍挂才查代码。authlib 等 Mojang 会话网络也会冻，看 latest.log 最后一条真实事件。

---

## 15. 2026-11-29 后续条目（装配室、GuideME、EC1）

> 当前压缩表见 AGENTS §15.2。这里保存本批新增条目的实现与验收来源。

### L1 / EC9 装配室

- L1 只接声明配方且每次一份；EC9 接声明 + 压印推导，并按服务端每周期上限批量执行。
- “显示用”格仍由 `assembler_ghost_write` 钉死：`mayPlace` / `mayPickup` false，`set` / `setFilterTo` 两条写路都拒绝，`getItem` 仍镜像真内容。
- 输出槽用 `menu/AssemblerOutputSlot`：真实产物未空时返回真产物；在途动画产物只作为预览，`mayPickup` / `remove` 以 `super.getItem()` 为准，`set` / `initialize` 拒绝写入。守卫 `processorAssemblerOutputPreviewCannotBeTakenButRemaindersCan`。
- 进度只有百分比变化才创建显示组件，并同步客户端；完成条件是 **`progress > 100`**，保证 100% 满进度条先完整显示一刻。相关守卫都在 `GuiHotPathContractTest`。
- EC9 标题跟随宿主方块的 `getDescriptionId()`，不再复制成另一个写死名字；“支持的升级卡”沿用 eco 的标签文案。
- 流体网络守卫现名 `assemblerDeliversFluidJobsIntoTheStorageNetwork`，等 `pendingFluidOutputs().isEmpty()` 且网络储量 `64000L`。
- 2026-11-29 用户已实机验收装配室与 GuideME。

### GuideME 完成度

- `meteorite_dissociator.md`、`communication_core.md` 尚未完成，active 页面与入口删除；双语内容归档在 `_removed_sources/dissociator_guide_2026-11-29/`、`_removed_sources/communication_guide_2026-11-29/`。
- 解离器面板同时移除 GuideME 按钮、`GuidesCommon`、`PageAnchor` 和对应语言键，避免留一个打不开的入口。
- FE 页图标最初指向 AppliedFlux-only 物品，未装 AppliedFlux 时无模型。GuideME 最终把 `navigation.icon` 解析成 `ItemStack`，没有纯 texture/sprite 路径；改为无条件注册的 `neoecoprototype:simplify_item_storage_cell_1m`。
- 守卫：`unfinishedGuidePagesStayHidden`、`fluxGuideUsesAnAlwaysRegisteredNavigationIcon`。
- 2026-12-05 写 CPU 页时照 MEGA 的写法链到 `ae2:items-blocks-machines/crafting_cpu_multiblock.md`，`shippedAssetReferencesResolve` 把任何 `](xxx.md)` 都当本包相对路径，直接报 `no assets/neoecoprototype/ae2guide/.../ae2:items-blocks-machines/...`。GuideME 认 `namespace:path` 形式的跨模组链接，目标在别的模组 jar 里；守卫现在跳过带 `:` 的 target，本包内相对链接照查。别为了过守卫把跨模组链接改成裸文字。

### 启动 bat 的换行符与残留进程

2026-12-05 给 `启动开发环境.bat` 加启动前清理（`gradlew --stop` + 只结束命令行含本工程路径 / 模组 id 的 java 进程，`--clean` 参数可只清理不启动）。用编辑工具改完后文件变成 LF-only，cmd 解析整批脚本时把每行拆碎，报 `'A_HOME' 不是内部或外部命令`、`'Neo' 不是内部或外部命令`，跳过参数判断直接跑起 `runClient`。**Windows bat 必须是 CRLF**；改完用 `od -c` 看行尾是 `\r \n` 才算对。PowerShell 的 `-Command` 一整串里只用单引号字符串，别嵌 `\"name='java.exe'\"`——cmd 不认反斜杠转义引号，会把参数提前闭合。清理模式实测输出 `Stopping Daemon(s) / 1 Daemon stopped / 没有残留进程 / 清理完成`，退出码 0。

同一天连着跑 JUnit / GameTest 时，`F:\gradle-cache\caches\journal-1\journal-1.lock` 反复报「拒绝访问」，Gradle 在启动阶段就挂（`Cannot create service of type FileAccessTimeJournal`），不是代码问题。先跑 `启动开发环境.bat --clean` 停掉残留 daemon 再跑就恢复；别去动 CA 或证书配置，那条路是 git push/fetch 的坑，跟本地构建锁无关。

### EC1 新贴图

用户选定的交接稿是 `side.png` / `back.png` 的权威版本；它们不再是旧蓝灰工作台图的自动派生结果。`EnergizedMEChestResourceContractTest` 同时钉 SHA-256、alpha 与绿色色相。只允许这两张按用户确认的美术回传更新哈希；源蓝像素必须 `greenGreen > greenRed`，中性色 / 造型变化允许有意存在。第一次控制组选错像素 `(4,9)`，条件不成立，意外通过；改在 `(14,9)` 注入紫色后正确失败。控制组后恢复原 PNG 并重新核对 SHA-256。
