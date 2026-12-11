# 资产与数据完整性审计（2026-12-11 第三轮）

前两轮分别审了线程/同步/IO（`thread-sync-io-audit.md`）和架构/发布面（`architecture-release-audit.md`）。这一轮换到 `src/main/resources`：贴图、模型、blockstate、语言键、配方、tag、loot table、advancement、GuideME 页之间的引用闭合。开发机上资源常驻 classpath，缺文件或错 id 通常要到玩家装包后才暴露，值得单独量一遍。

规模：贴图 409、模型 407、配方 118（顶层）+ 若干子目录、blockstate 75、loot table 73、GuideME 页 43、语言键 454（en_us / zh_cn 各一份）、tag 18、advancement 16、worldgen 6、structure 3。`legacy_art/` 下另有 386 个文件，是不进主包的旧版美术，不算进交付面。

## 结论

没有确认新的缺陷。资源层的闭合是完整的，且现有守卫已经盯住了最关键的一段。

**现有守卫 `shippedAssetReferencesResolve`**（`NeoECOPrototypeGameTests.java:12850`）已经做了这些：枚举 `assets/neoecoprototype` 和 `legacy_art/assets/neoecoprototype` 两个 pack 的全部文件；逐份 JSON 解析并抽出 texture/model 引用，验目标文件在本 pack 内存在（贴图走 `textures/`、模型走 `models/`，并放行 workstation 图集的例外）；GuideME 页的站内链接和 `parent` 也逐条验。空扫描会 `fail`，不是静默通过。这轮没有重复造它的轮子。

**语言键闭合**：`en_us.json` 与 `zh_cn.json` 键集完全相同（454 个，无 en-only / zh-only，无空值）。118 个配方里的 108 个自有产物、114 个自有 item 输入/输出引用，按 `item.<ns>.<id>` / `block.<ns>.<id>` 规则逐个查，**全部有翻译键**，0 缺失。

**配方引用闭合**：从 Java 注册代码提取 248 个已注册 id（含 `ITEMS.register` / `BLOCKS.register`、`id(...)`，以及 `integration/` 里局部 `items.register` 的可选内容），配方里的 114 个 `neoecoprototype:` 引用逐个对，0 悬空。5 个一度没对上的 `simplify_source_storage_cell_*` 是 arseng 里经 `sourceCell(items, "id", ...)` helper 注册的，静态正则没跟进去，实际注册齐。

**可选内容闸配平**：118 个配方里有 50 个带 `neoforge:mod_loaded` 条件（ae2lt 1、appmek 9、mekanism 4、ae2omnicells 12、appflux 4、megacells 7、arseng 7、ars_nouveau 7）。反查所有引用可选 mod 物品（appflux / arseng / ars_nouveau / mekanism / ae2omnicells / megacells / ae2lt 等）的配方，**0 个漏装 mod_loaded 闸**。这是 AGENTS §4.1 内容轴在资源层的落地，没装 mod 时不会出现"配方在、物品不在"的断链。

**advancement / 权重**：16 份 advancement 里的 recipe 引用 0 悬空。全资源目录里只有两处 `weight`：一处是 `worldgen/placed_feature/nether_cryotheum_ore.json` 的高度分层分布（3:1，表示 96-112 层相对 80-95 层的出现比例），另一处是 structure_set；都不是 AGENTS §7 说的"解离表 Σ→1 份额"，不套那条尺。解离表本身在 Java 侧加载时归一，已有守卫覆盖。

## 扫描口径的坑（已固化成 helper）

这次前三次扫描都报出"108/114 个翻译缺失"或"99 个 id 未注册"，全是脚本假设错，不是真问题。id → lang 键 / 资源路径 / 补命名空间现在统一走 `tools/resource_ids.py`（`split_id` / `full_id` / `lang_key` / `asset_path`，带自测 `python tools/resource_ids.py`）；用该 helper 重扫同样得到 114 个自有引用、0 缺失。下面四条是当时踩出来的具体形状，留作判据：

1. **lang 键是 `item.neoecoprototype.<id>`，不是 `item.<id>`，也不是 `item.neoecoprototype:<id>`**。从 `neoecoprototype:foo` 拼键要 `id.replace(":", ".")` 再加前缀。
2. **注册点不只在 `ModRegistration.java`**。可选内容走 `integration/<mod>/` 下的局部 `DeferredRegister<Item>`（如 `ArsEnergistiqueIntegration.sourceCell`、`FeStorageIntegration`），包名小写 `items`/`blocks`。只扫大写 `ITEMS.register` 会漏一整族。
3. **helper 包装会断静态链**。`sourceCell(items, "id", bytes)` 这种把注册交给私有 helper 的写法，正则扫 `register(` 看不到字面量，得跟着 helper 定义走或直接看运行期注册表。
4. **`weight` 有多义**。worldgen 的 `weighted_list` 权重随便加，只有解离表的份额才归一到 1。别用一条规则扫全仓库。

## 验证

- `JAVA_HOME=F:/java ./gradlew test --offline`：66 份 XML、249 个测试，0 失败 0 错误，BUILD SUCCESSFUL（本轮资源扫描是只读的 Python 脚本，没有新增或改动测试）。
- 本轮没有改任何源码、资源、构建脚本；`shippedAssetReferencesResolve` 等 GameTest 守卫在既有套件里已跑绿。
- 没有控制组：所有结论是"闭合成立"，不是"修了什么"，按 AGENTS §9 不构造假红。

## 观察项（不是缺陷）

- `docs`/`_internal` 的文档没有逐篇索引，README 第 24 行是总述；新增审计文档不必加索引行，除非明确要单独入口。
- `legacy_art/` 那 386 个文件是旧版美术备份，`shippedAssetReferencesResolve` 会连它一起扫（两个 pack 各自闭合），但它们不进主包。整理资源时别把它当交付内容。
