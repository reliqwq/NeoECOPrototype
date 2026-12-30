# eco 版本兼容性矩阵与基线抬级史
> **📌 现量基线**：永远以 `neoforge.mods.toml` 中的 `neoecoae` 地板以及 `build.gradle` 的实际文件名为准（2026-12-21 起为 21.3.2）。本文档为历史推演记录，用于解释“为什么不能降级”。
>
> **🚨 什么时候读它**：试图修改依赖下限、试图回答“为什么不写版本上限”、或有人提议降级退回老版本时。

## 抬级方法论：三把尺
在跟上游版本时，符号面存在不代表运行期安全。必须通过三把尺，缺一不可：
1. **类级**：产物点名的 eco 类型对目标 jar 条目表（`unzip` 比对）。
2. **成员级**：`tools/audit_eco_abi.py`（注意脚本输出的假阳性）。
3. **构造子级**：`tools/audit_eco_ctors.py`（针对 record 增量或构造器签名变动最有效）。

## 逐档抬级纪要（按时间倒序）
### 2026-12-21：抬至 21.3.2
*   **性质**：无强制断裂面的主动跟版（编译基线 = 运行地板）。上游这版动了合成执行/调度与存储列出：214 个 class 内容变化，`ECOBatchDispatchPlanning` / `ECOCraftingDispatchStrategy` / `api/me/output/ECO*OutputRouter` 等被删，`ECOLinearBatchDispatch` / `NetworkInventoryCache$Subnet` 等新增。
*   **三把尺读数**：类级——我们字节码引用的 166 个 eco 类型在 21.3.2 全部解析，0 缺；成员级——`audit_eco_abi.py` 对 21.3.1 与 21.3.2 输出完全相同（都是 `<init>` / record / 桥接 get 那几条 javap 假阳性），diff 只有标题文件名；构造子级——71 个描述符两边都 0 缺。
*   **连带地板**：eco 21.3.2 的 `mods.toml` 把可选依赖 ae2lt 从 `[2.1.4-beta3,)` 抬到 `[2.1.5,)`。dev 里 build.gradle 的 `runtimeOnly` 会把 ae2lt 放进 classpath，FML 加载期直接报 `Mod neoecoae only supports ae2lt 2.1.5 or above`，GameTest 服务端起不来（gradle 仍可能报 BUILD SUCCESSFUL，要看日志里的 ModLoadingException）。两颗一起升：ae2lt 2.2.0-alpha + thunderbolt 2.1.0-alpha（新版 ae2lt 要 thunderbolt ≥ 2.1.0-alpha）；两者都不要求抬 LDLib2，AE2 仍是 `[19.2.17,19.3)`。
*   **落地**：jar SHA-256 `8229c22729a36016f7b365cd1f76e702cc093d3a819106b1af749df123c167b9`；`build.gradle` 依赖与 `mods.toml` 地板同改。2026-12-23 验证：重编通过、三处 `isMirrored()` 补齐后 JUnit 全绿、GameTest 387/387。
*   **第三方连带断裂（2026-12-23 整合包实测）**：21.3.2 把 `ECOCraftingCPULogic.insertForJob(UUID, AEKey, long, Actionable)` 改成了 `insert(AEKey, long, Actionable)`，输出交付拆到 `ECOCpuInventoryReturn` / `ECOCraftingOutputDelivery`。`ae2ts-3.7`（AE2 Time Tech）的 `ae2ts.mixins.json:EcoExactOutputMixin` 仍 `@Inject` 旧方法 `insertForJob`，玩家右键计算主机打开 `ComputationCpuSelector` 时首次加载 `ECOCraftingCPULogic` 即抛 `MixinApplyError` / `InvalidInjectionException`，服务端 tick 崩溃。崩溃栈里没有本模组类，本模组 mixin 全部正常应用，属 ae2ts 与 eco 21.3.2 的 ABI 不兼容；整合包需更新 ae2ts 或在 1.5.8 发布版下退回 eco 21.3.1。

### 2026-11-27：抬至 21.3.0
*   **断裂面**：包名重构（`crafting.*` -> `grid.crafting.*`，`storage.*` -> `grid.storage.*`）。
*   **API 变动**：`ECOInfiniteStorageMember.isMember(ItemStack)` 被删，改用 MC 数据组件读取 `neoecoae_infinite_member`。
*   **读数**：类级 416 / 522 引用 / 0 缺；构造子 69 条 / 0 缺。

### 抬至 21.2.16（#156 交付版）
*   **断裂面**：`IECOConfigurableCellHost` 与 `IECOCellWorkbenchDrive` 在 21.2.15 里不存在，属于类加载致命断点。

### 抬至 21.2.15 正式版
*   **断裂面**：`ECOCpuTierGlyph` 在 beta 里不存在。
*   **踩坑**：`StorageHostActionUI$Config` 从 13 参变成 14 参（record 构造子签名变更导致 `NoSuchMethodError`）。
*   *注：maven 排序中 `21.2.15-beta < 21.2.15`，所以地板必须摘掉 `-beta`。*

### 抬至 21.2.12
*   **断裂面**：`impl/storage/**` 整族搬去 `storage/**`（3 处断点）。
*   **替换方案**：流体仓改用 `getFluidTankHandler()` 访问器，不再直接读 `tank` 字段。

### 抬至 21.2.11
*   **断裂面**：`tank` 的类型从 `FluidTank` 换成了 `LongFluidTank`（字段描述符精确匹配失败）。

### 抬至 21.2.10
*   **断裂面**：不是被需求逼的，是“编译基线=运行地板”的规矩。唯一撞车点：`matchingParallelCore` 由 `private` 改 `protected`（导致静态方法遮蔽）。

### 抬至 21.2.9
*   **断裂面**：面板换图的三条通道（`IHostPanelTextureProvider$Part` 枚举常量 5 -> 12）。

### 历史遗留：为什么下限曾停在 21.2.1-beta2？
*   21.2.1-beta1 把自己声明成 `21.2.1`，而 beta2 声明了真实版本。FML 的 maven 排序里预发布版本低于正式版，所以 `[21.2.1,)` 会拒绝 beta2 启动。为了兼容拿着 beta2 的玩家，下限故意留在了 beta2。

## 上游进度快照（2026-12-06）

仓库 `https://github.com/DancingSnow0517/NeoECOAEExtension`，拉到 HEAD `9804f0eb`（2026-12-06 20:52 CST，PR #205「主要机制变更事项及相关配套调整情况」）。`gradle.properties` 仍写 `mod_version=21.3.1-beta4`，没有比 beta4 更高的版本号；neo 已到 21.1.252、ae2 19.2.18、ldlib2 2.2.44，但那是上游自己的编译/运行值，我们的发布地板不动。

从 `6d07f83a`（版本号更新到 beta4，12-03）到 HEAD 只有两个提交：

- `b546d447` PR #200：多方块归属与重载校验修复。相邻或端墙紧贴的 ECO 多方块不再误抢部件，**相邻的不同 ECO 多方块也不再靠外壳/部件贴面导通 ME 网络**；老存档这种布局要改走线缆、接口或网络交换机。
- `9804f0eb` PR #205：大型集成工作站温度体系重做——开尔文刻度 273.15–373.15 K、难度配置 `largeWorkstationThermalDifficulty` 默认 MEDIUM、`largeWorkstationTemperatureEnabled` 被移除（要关闭就写 NONE）、UI 单位切换、ClothConfig 可选客户端配置、两只 Jade provider、新增 `getTemperatureKelvin()` 并弃用 `getTemperature()`、`ECOParallelCraftingProviders.registerPostAccounting` 等 API。

我们 `neoecobeta/neoecoae-21.3.1-beta4.jar`（md5 `639fa160…`，重传版）的类表里已经包含 `LargeWorkstationThermalDifficulty`、`DevWorkstationProbe`、`ClothConfigIntegration`、`ECOLargeWorkstationCoreProvider`、`NEFootprintCalculator` 等上述两个提交才加入的类，所以它已经贴着上游 HEAD；本次拉取没有出现需要换基线的更新。要真拿 HEAD 源码重编一颗 jar 再切换，仍按 §2 的三把尺和实测重跑，不能用“版本号没变”代替验证。

## 附录：测试与检查点
*   **Data Energistics (DE) 的编译/运行分离**：发布地板是 AE2 `19.2.17`，但 DE 3.4.0 要求 `19.2.18`。所以我们编译用 `19.2.17`，运行用 `19.2.18`。
*   **同版本号 ≠ 同一颗 jar**：21.2.19 有两个版本（beta2 和 cbd282778）。`cbd282778` 修复了 `StorageHostUI$CellExtractor` 缺失导致的 1.4.11 崩溃。永远只认 `name + CRC + length` 或 SHA-256。

## 21.3.2 -> 21.3.3（2026-12-26）

jar：`neoecobeta/neoecoae-21.3.3.jar`，SHA-256 `37c6dc944a33a5f16da7cf478702f54d5f5642938c8d3036c6a6cda3748b5209`，2003 个 class（21.3.2 是 2000）。逐条目 `name + CRC + length` 对照：**77 个内容变化、5 增、2 删**，删掉的两枚是 `SmartCoolingModuleUI$1` 与 `ECOOverloadCpuAccountingBridge$2`（匿名内部类，编号重排），没有类型被移除，也没有包路径迁移。它自己的 `neoforge.mods.toml` 里 AE2 / LDLib2 / ae2lt 地板与 21.3.2 完全一致，所以 §2 的可选依赖要点不用动。

三把尺：类级——源码点名的 141 个 eco 类型全在；成员级——`audit_eco_abi.py` 的 210 条缺失与 21.3.2 逐行相同（父类成员、接口默认方法、构造子三类 javap 假阳性）；构造子级——`audit_eco_ctors.py` 71 个描述符 0 缺。重编（main + test）通过，JUnit 299/299、GameTest 405/405，服务端 mod 列表确认 `Neo ECO AE Extension 21.3.3`。

唯一影响我们设计判断的行为变化在冷却：`LargeWorkstationOverclock.forCoolingTier` 的 `default` 分支从 `aconst_null` 改成 `new LargeWorkstationOverclock(tier, (int) interpolate(tier, 256.0, TIER_2.maxParallelism, TIER_6.max, TIER_9.max), 1)`，并在入口加了 `tier <= 0 -> null`。也就是说 2/6/9 仍是硬编码锚点，其余 tier 现在会插值出一个并行数而不是退回 NORMAL。2026-12-09 我们把某个档位从 8 挪到 9 来绕开「只认 2/6/9」的限制（见 `NeoECOPrototypeGameTests` 里那条注释），这层绕法在 21.3.3 之后不再必要——是否回退属于设计选择，不是兼容性要求。用户已在 2026-12-30 拍板回退：冰淇淋 9→8、细雪 6→4，守卫改为反射调用 `forCoolingTier` 验证插值，见 `_internal/implementation/cooling-rung-legality.md`。

## 21.3.3 -> 21.3.3-164f178b0（2026-12-28）

同版本号的后续 CI 构建，不能靠版本号分辨（见附录「同版本号 ≠ 同一颗 jar」）：`neoecobeta/neoecoae-21.3.3-beta.jar`，8,360,452 B，SHA-256 `e3e52f8bcfcbf5692e69d12401b9045cfaa39181cf59072a843bfa97f3c6dd97`；旧基线 `37c6dc94…8b5209` 保留作对照。条目数 5171 不变：**新增 5 个 class**（`ECOProviderStateSnapshot$PrioritySource`、`JointRouteOptimizer$Tier`、`ECOItemSlotSimulation`、`ItemHandlerFacadeMixin`、`ECOWorkstationSettingsS2CPacket`），**删掉 5 条 `.cache/` 条目**，**61 条内容变化**（50 个 class、10 个语言/指南文件、`neoeco.mixin.json`）；eco 自身的 AE2 / LDLib2 / ae2lt 地板未变，我们的 `[21.3.3,)` 地板也不动，GameTest 服务端日志确认实际加载 `21.3.3-164f178b0`。

三把尺：类级——源码点名的 141 个 eco 类型全在；成员级——`audit_eco_abi.py` 的 210 条缺失与 21.3.3 逐行相同（仅文件名一行不同，全是假阳性）；构造子级——`audit_eco_ctors.py` 71 个描述符 0 缺。我们引用的 eco 类中只有 `NeoECOAE`（字节码未变）、`NEConfig`（两个字段加 `volatile`、新增三个 setter）与 `ECOLargeIntegratedWorkingStationBlockEntity`（新增两个缓存字段和一个 lambda、公开 API 未减）落入变更集；13 个 Mixin 目标无一命中。上游内容集中在大集成工作站运行时设置与合成规划修复，新增两条工作站设置指令反馈文案；与我们无 ABI 或玩法交集。重编（main + test）通过，JUnit 301/301、GameTest 411/411 全绿。
## 21.3.3-164f178b0 -> 21.3.3-0920014d（2026-12-30）

同版本号的第三颗构建：用户提供的 `E:/software E/neoecoae-21.3.3.jar`，8,369,419 B，SHA-256 `0920014df159b40c137ba970394591853dcc7fad57bdb9b995671187109124a4`，存为 `neoecobeta/neoecoae-21.3.3-0920014d.jar`。仓库里原有的 `neoecobeta/neoecoae-21.3.3.jar`（8,361,700 B，SHA-256 `37c6dc94…8b5209`）同样声明 `21.3.3`，却和这颗有 1275 条不同；三颗 21.3.3 里只有 beta 构建在 `mods.toml` 写了 `21.3.3-164f178b0`，文件名带哈希仍是唯一可靠的辨认方式（见附录「同版本号 ≠ 同一颗 jar」）。

逐条目 `name + CRC + length`：5171 条总数不变，**新增 7 个 class**（`ECOLinearBatchDispatch$Offer` / `$Request`、`ECOProcessingPatternDispatcher$ExternalRequest`、`ECOAdvancedAeCpuStatus`、`ECOPackagedPatternBatch` / `$Session`、`ECONativeCpuStatus`），0 删除，49 个 class 内容变化；资源侧 675 个 assets JSON、169 个 data、79 个其他 assets、263 个其他条目变化。eco 自身的 AE2 / LDLib2 / ae2lt 地板未变，我们的 `[21.3.3,)` 地板也不动。

三把尺：类级——编译字节码点名的 167 个 eco 类型 0 缺失；成员级——`audit_eco_abi.py` 的输出与 `21.3.3-beta.jar` 逐行相同（只差 jar 名一行，全是父类成员、接口默认方法与 `<init>` 的 javap 假阳性）；构造子级——`audit_eco_ctors.py` 71 个描述符 0 缺。源码点名且落入变更集的 5 个类（`ECOLargeIntegratedWorkingStationBlockEntity`、`ECOExternalCpuFastPath`、`ECOExternalCpuSupport`、`ComputationCpuEntry`、`Ae2CraftingCpuFastPathMixin`）没有删掉我们引用的成员；唯一 eco Mixin 目标 `ECOComputationDriveRenderer` 字节码逐字节一致（CRC 1612385902），`ECOComputationCellFlipMixin` 的版本锁不动。

实测：按新 jar 重编、JUnit 329/329、GameTest 423/423 全绿，服务端日志确认加载 `Neo ECO AE Extension 21.3.3`；客户端带 `-Dmixin.debug.verbose=true` 启动，11 个 Mixin 类各命中 1 次、0 apply failed，进入渲染阶段。上游这次新增的大型集成工作站冷却液等级 / 降温速率 / 单批并行上限设置、`/neoecoae workstation` 在线调参、原版 AE2 CPU 与 AdvancedAE 量子 CPU 智能翻倍及量子任务暂停恢复、批量发料与深度规划调整，都落在新类和改动的内部调度类上；我们没有直接引用这些新类，4M 合成 CPU 与玩偶 120 并行的口径照旧。
