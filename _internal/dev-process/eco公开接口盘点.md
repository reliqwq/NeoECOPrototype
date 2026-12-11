# eco 公开接口盘点

现量来源：`neoecoae-21.2.15.jar`（与 reliqwq 从发布渠道下载的逐条目 CRC 全等，4982 行 name+CRC+length 排序后 diff 0 行，md5 只差 zip 时间戳）+ 我们自己的 `build/classes/java/main`。重跑日期 2026-11-06。

**版本追记**：编译基线已抬到 21.3.1-beta2，本页正文仍是 21.2.15 快照，旧行号不要当今天的接口表。按本页规则（`api/` 下无 `$` 的类）重数 21.2.16 是 121→123，多出的是 `api/storage/IECOConfigurableCellHost` 与 `IECOCellWorkbenchDrive`（issue #156 交付，两只 BE 已 implements）。21.3.0 那轮只核对与 addon 有关的新公共入口：`ECOExternalCrafting` / `Adapter`、`ECOParallelCraftingProviders` 的快速规划注册与查询、`ECOFastPathFacade.prepareStatefulCalculator`、`CraftingPatternMenuHost`、无限元件候选/安装钩子、`ICellHost.getBuiltInCellForDisplay()`——没有为了"用新 API"新增 adapter 或覆写。

## 两把尺

- **常量池尺**（`javap -v` 逐 class 扫 `cn/dancingsnow/neoecoae/api/...`）：我们点名 **27 个**，第四节的表用它。
- **原始字节尺**（直接对 class 文件字节找内部名）：**28 个**，多出 `api/me/planning/ECOPlannerRequest`——它在我们的字节里只以签名/属性字符串出现，不是常量池里的引用。
- "eco 内部引用数" = 该类的内部名出现在 eco 自己多少个 class 文件里（不含自身，原始字节尺，eco 共 1903 个 class），只说明它是不是 eco 主干管道，不说明我们用不用得上。

两把尺口径不同，写数要带口径。"我们引用 27 个"这一格没随 21.2.16 / 21.3.0 重算——口径要先定（常量池 vs 原始字节、嵌套类算不算），且那两个数是按 310 个 class 量的、现树 356 个，引用表格行之前先重跑。

结论：**没有一片"我们自建、eco 已有公开口"的重复实现可以删**；反而多接上了三片（`IECOConfigurableCellDrive`、`IECOStoragePriorityHost`、`ECOCpuTierGlyph`），都是上游开口子、我们这边原本一行没接的那类。

## 纯减法：两条，一条已翻案

- `multiblock/trinity/fastpath/TrinityFastPathCompatibility.java` 曾引用 `ECOFastPathFacade` 与 `ECOFastPathDispatchProvider`，但全仓库无调用方——`isFacadeAvailable()` / `resolveReadOnly()` 只被自己命中。**2026-12-03 已删**，少两个上游符号引用面。
- `api/storage/IECOStoragePriorityHost`：21.2.4 那轮判"别去 implements"，理由是照签名补一遍零现象。**11-06 翻案**：eco #154 交付的 `ECOStorageCellPriorities` 与面板窗口就是消费者，主机基线经这个接口读写，我们的 `setStoragePriority` 不再是同签名方法而是契约的一部分（persistence + sync + mount refresh）。**已 implements**（`SimplifyStorageHostBlockEntity`），守卫走接口写基线再读回挂载值。

## 可评估：有真实现象但要先验前提

| 类 | eco 内部引用 | 我们这边对应什么 | 要验的前提 |
|---|---|---|---|
| `storage/ECOBigIntegerStorage` | 3 | **已验完：对不上。** 它讲"往 MEStorage 插超过 long 的量"（无限仓与合成线程用），我们的 `OversizeInterfaceLogic` 讲"接口一格允许多少"（`getMaxAmount` 返回 8192） | eco 整个 jar 里 `InterfaceLogic` 与 `getMaxAmount` 各出现 0 次 ⇒ 它根本不碰接口槽，没有替这条的口子 |
| `AuxiliaryPatternHolder` | 9 | L1 样板总线**直接注册 eco 的 BE** | 若复用成立，联动本来就有，旧记忆"白拿零读数"要改成"已具备缺读数"，需要一次断言或眼验 |
| `fastpath/EcoFastpathHost` | 8 | Trinity 合成模块自己实现 AE2 的 `ICraftingProvider` | eco 派发器会不会因我们的 provider 没实现它的宿主口而跳过/重复计，只能读调用点或实测 |
| `me/cooling/ECOVirtualCraftingCoolantRegistry` | 2 | 我们有第二套冷却：分解机独立流体箱 + "冷却→功耗"模型 | 它管的是"哪些流体允许当冷却剂"，我们的 `cryotheum_solution` 若不在里面，eco 虚拟合成可能不认——那是 eco 的功能，不是我们的分解机 |
| `integration/Integration` / `IntegrationManager` | 15 / 1 | 无等价机制：靠构造函数里手写 `ModList.isLoaded` + 自建注册表 | 两个前提未验（我们的注解会不会被扫到、`apply()` 能否赶在我们构造器之前）。它治的是"漏注册"，我们那个 mixin 崩溃正是这类 |
| `storage/IECOBulkDisplayCell` | 2 | 小宗仓 + `SmallBulkTypeCap`（绕开 eco final 后端硬编码 25） | `cycleCompressionCutoff` 是"循环切压缩阈值"，与类型上限补丁不是一回事；的现象只出现在 eco 自己的巨型控制器 |
| `NEFakePlayer` | 1 | 生产代码无假玩家，只有 gametest 用 `FakePlayerFactory` | 备用。哪天解离器要"代客取料"再用，别自己造 |
| `IOverlayTextureHolder` | 4 | 无对应 | 与主机面板无关，但是 eco 第二处**"递路径不递下标"**的先例，写上游稿子时引它 |
| `PatternEncodingTermMenuExtension` / `components/AutoExportSides` | 1 / 0 | 接口/供应器有导出侧逻辑 | 需逐条比对，还没读 |

## 无关：合成侧 `me.**` 那 40 个

判定依据是"我们没有对应自建"：`ECOCraftingCPU` / `ECOCraftingCPULogic` 绑死 eco 的 `NEComputationCluster`，要重写 CPU 生命周期与派发得改几千行，我们没重写。

- 自建的是**单任务状态机**不是 CPU：`multiblock/trinity/TrinityCraftingExecutor`（Phase、提交给 AE2、单槽 `isBusy()`），CPU 只被数个数。
- 并行/线程数是**喂给 eco 的数据**：`api/SimplifyTier.java` + `config/NeoECOPrototypeServerConfig.java`。
- 订单：`TrinityTaskRequest` 只有单 target + `int quantity` ⇒ `me/bigorder.**` 整族无关。
- 生命周期/进度/诊断/附件：我们用手写 NBT + 自建快照 + LDLib2 `@DescSynced`。eco 那套挂在它自己的 crafting job 上，我们的 executor 不是它的 job ⇒ 接不上也不需要接。
- 输出路由 `me/output.**`（7 个类）：产物走 AE2 原生路径 ⇒ 无关。
- 菜单侧 `me/menu.**`：只有想让 Trinity 出现在 eco 的合成确认界面里才需要，目前没有这条需求。

## 我们已经引用的 27 个（21.2.15 现量，按 eco 内部引用数排）

| api 类 | eco 内部引用 | 我们用它做什么 |
|---|---|---|
| `api/IECOTier` | 129 | `SimplifyTier` / `SimplifyCraftingTier` 实现它；面板贴图、空闲功率基数、CPU 角标从这里问 |
| `api/ECOTier` | 44 | 对照与比较：eco 三档内部档位号 1/2/3，我们是 0 |
| `api/storage/ECOCellType` | 35 | 自己的 cell type 注册与面板行判定（`isSelfGrowType`） |
| `api/storage/IECOStorageCell` | 33 | 每只盘的库存实现（含自产引擎那只） |
| `api/me/provider/ECOFastPathDispatchProvider` | 22 | F1 母线用 eco 的 BE，天然 implements；也是 CONFIGURE 那条的第二道闸 |
| `api/ECOCellModels` | 19 | 驱动器内格子模型注册 |
| `api/me/ECOFastPathFacade` | 15 | 曾只被 `TrinityFastPathCompatibility` 引用；该类 2026-12-03 已删，现在零引用 |
| `api/storage/ECOStorageCells` | 13 | 注册我们的 cell handler |
| `api/me/planning/ECOPlannerOptions` | 11 | 规划请求选项（守卫用） |
| `api/power/ECOPowerRole` | 11 | 空闲功率 provider 只认 `COMPONENT` 那一档 |
| `api/me/network/CraftingCapabilitySnapshot` | 10 | 能力快照对照 |
| `api/me/network/ECOCraftingNetworkSettings` | 8 | 快速规划两把开关的读数来源（`shouldUseFastPlanner`） |
| `api/multiblock/ECOMachineKind` | 6 | 成型定义 provider 的键 |
| `api/PatternStorageHost` | 6 | 样板迁移源池那道闸（issue #128/#136 线） |
| `api/IHostPanelTextureProvider` | 6 | 五台方块答面板换图 |
| `api/storage/IECOCellHandler` | 6 | 自产元件的 cell engine |
| `api/ECOCpuTierGlyph` | 5 | 11-06 新接：合成确认页档位角标（issue #153） |
| `api/multiblock/ECOMultiblockDefinitions` | 5 | 成型定义注册（替掉一条 mixin） |
| `api/ECOComputationModels` | 5 | 缆按宿主档位选模型（替掉另一条 mixin） |
| `api/storage/IECOStorageCellItem` | 4 | 细胞物品的父口 |
| `api/me/ECOCraftingCPU` | 4 | 只被读（并行/线程数对照），不实现 |
| `api/storage/IECOConfigurableCellDrive` | 3 | 11-06 新接：每盘优先级（issue #154），偏移存在盘上 |
| `api/power/ECOPowerProfiles` | 3 | 我们命名空间的 idle 功率 provider |
| `api/storage/ECOStorageCellPriorities` | 3 | 11-06 新接：面板优先级窗口的后端 |
| `api/storage/IBasicECOCellItem` | 3 | 自产盘与 Beyond 那只的父口；**不再是卡片关联表入口**（11-06 改认 AE2 的 `ICellWorkbenchItem`，否则 omni 八只整族被跳过） |
| `api/storage/IECOStoragePriorityHost` | 1 | 11-06 新接：主机基线经这个接口读写（见翻案那条） |
| `api/me/planning/ECOPlannerRequester` | **0** | 套它规划一次作业再对照两套装不进同一个 plan |

`api/storage/ICellHost` 记在"未引用"里是**假未用**：`util.ICellHost extends api.storage.ICellHost`，我们的驱动器与计算模块仓实现的是 util 那个 ⇒ 已间接实现。副作用：`canExtractCell` / `getCellExtractionBlockReasonText` 走 default 没覆写，新面板上"这只仓为什么取不出来"的提示会是空的。

## 三个 eco 自己也不用的口子，与附属侧探测能力

原始字节尺扫全部 1903 个 class，三个 api 类 eco 自己没有任何引用：

- `api/extension/ECOAddonApi`：`VERSION`、`FEATURES: Set<String>`、`supports(String)`，是"上游开了哪些口子"的自报清单，但清单不全。现量 11 个旗标：`power_profiles`、`multiblock_definitions`、`multiblock_parts`、`multiblock_requirements`、`computation_cells`、`host_cable_models`、`tier_features`、`storage_channel_displays`、`native_me_storage_restrictions`、`workstation_adapters`、`workstation_modules`。
- `api/me/planning/ECOPlannerRequester`：我们引用、eco 自己不引用，纯给附属的入口，坏了没人陪葬 ⇒ 守卫 `ecoPlanEligibilityReadsTheSameJobPlannedBothWays` 是唯一读数。
- `api/me/provider/ECOBatchCapacityProvider`：还没读形状，别当已评估。

**要记住**：我们真正接上的三片（#154 每盘优先级、#153 档位角标、#155 方块名标题）一个都不在 `FEATURES` 清单里。所以"这颗 eco 有没有那个口子"只能靠**版本地板 + 对着发布件的字节码尺**判，`ECOAddonApi.supports(...)` 帮不上忙——它记的是 eco 自己的扩展注册表形状，不是"给附属的接口"。反过来说 `ECOExtensionRegistry<T>`（`register(ResourceLocation, int, T)` / `unregister` / `entries()` / `revision()`）确实是 eco 那 10 个注册表共同的底座，用旗标描述准确。

## 21.3.1 新增 API 的取舍（2026-12-08）

21.3.1 相对 21.3.0 在 `api/` 下新增的面，逐类判过一遍，结论分三种：

| 新增类 | 我们怎么用 | 判据 |
|---|---|---|
| `api/multiblock/ECOMultiblockReplacement` | **已接**，替掉三只迁移冻结 Mixin | `begin` 要 idle host、内部 destroy cluster；`close` 做 rebuild + buildStateChanged + updateCluster(null)。签名和守卫在 21.3.1 正式版与验证用的补丁 jar 一致。详见 `migration-appearance-freeze.md` |
| `api/client/ECOCraftingGraphClient` + `api/me/planning/ECOCraftingGraphPlan` | **不接**，维持只探规划路由 | `open(Screen, CraftingGraphSnapshot, Component)` 和 `openThunderboltGraph(Screen, CraftConfirmMenu)` 是合成树可视化的入口；全 jar 只有三处引用 `ECOCraftingGraphPlan`：`CraftingGraphSnapshotFactory`（产出）和 `integration/thunderbolt/ThunderboltCraftingGraph`（消费）。也就是说这条链的现消费者是时轮 CPU 执行链，我们不用它（闪电自产矩阵只是苍穹转换配方），没有调用点。`ECOPlanningService.begin` 返回的仍是 AE2 标准 `ICraftingPlan`，不直接给 graph plan。日志里合成树那三条修复都在 eco 求解器内部，我们直接受益无需改码 |
| `api/client` 之外的 `ECONetworkIdHost`（返回 long network id）、`ECOTierValues` / `ECOTierValueProfiles` | **不接** | 前者是 `neoecoae$getNetworkId()` 给确认菜单用的宿主口，我们没有要显示 network id 的菜单；后者服务 21.3.1 新的温度档位参数覆盖，我们代码零 `getTemperature` / `ThermalDifficulty` 引用 |

**Cloth Config 那条更新日志对我们无效**，别再被勾起来重复查：eco 的 `integration/clothconfig/ClothConfigIntegration.applyClient()` 只给 **`neoecoae` 自己的 ModContainer** 注册 `IConfigScreenFactory`，`ClothConfigScreen.create` 里写死 `neoecoae.configuration.cloth.title` 和 `ModConfigs.getModConfigs("neoecoae")`，扫不到注册在 `neoecoprototype` 容器下的我们的配置。它也没写进 eco 的 `mods.toml` 依赖表，纯可选客户端增强。我们从头到尾没引用 cloth，`run/mods` 里也没那颗 jar。参考整合包放不放都一样。

## 下一步（按性价比）

1. ~~删 `TrinityFastPathCompatibility`~~ **2026-12-03 已删**。
2. ~~验 `ECOBigIntegerStorage` 能不能替掉那个 mixin~~ **已验完，替不掉**；真要减 mixin，对象是 AE2 不是 eco。
3. 验样板总线那条：`AuxiliaryPatternHolder` 的 9 处联动到底在不在，需要一次断言或眼验把它钉成"有"或"没有"。
4. 上游稿两件事：面板贴图四张覆盖不到 + 档位名 `tierName` 写死三档 → 已写成 `NEO_ECO_AE_PR_GUI_TIER_ART.md`，未发送。可顺手请求把 #153/#154/#155 这类"给附属的接口"登记进 `ECOAddonApi.FEATURES`，这样附属能用 `supports(...)` 判，而不是靠版本号猜。
5. `ECOBatchCapacityProvider` 还没读形状。**#152 这条线已断**（2026-11-16 现量）：上游 11-12 由第三方账号关单、无 commit 关联，`calculateOverclock` 在 21.2.16 与 21.2.17 逐字节相同（5,087 B / 102 行）⇒ 零交付。F1 并行阶梯照自己的数字定稿；读它只是为了以后要不要接 eco 自己的批量容量口，不再是"催 #152 的替代品"。
