# eco 版本兼容性矩阵与基线抬级史
> **📌 现量基线**：永远以 `neoforge.mods.toml` 中的 `[21.3.0,)` 以及 `build.gradle` 的实际文件名为准。本文档为历史推演记录，用于解释“为什么不能降级”。
>
> **🚨 什么时候读它**：试图修改依赖下限、试图回答“为什么不写版本上限”、或有人提议降级退回老版本时。

## 抬级方法论：三把尺
在跟上游版本时，符号面存在不代表运行期安全。必须通过三把尺，缺一不可：
1. **类级**：产物点名的 eco 类型对目标 jar 条目表（`unzip` 比对）。
2. **成员级**：`tools/audit_eco_abi.py`（注意脚本输出的假阳性）。
3. **构造子级**：`tools/audit_eco_ctors.py`（针对 record 增量或构造器签名变动最有效）。

## 逐档抬级纪要（按时间倒序）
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
