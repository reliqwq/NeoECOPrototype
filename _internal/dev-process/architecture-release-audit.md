# 架构与发布面审计（2026-12-11 第二轮）

上一轮 `thread-sync-io-audit.md` 审了线程、同步、IO，并落地了三处修复。这一轮按 AGENTS §0 剩下没系统审过的承重规则走：§3 目录分层、§4 可选依赖三轴、§7 数据结构口径、§8 Mixin 规范、§10/§11 发布面、§14 命名边界，再补一轮 BE 持久化与网络包。范围仍是 `src/main/java` 302 个文件（其中 integration 56、block 55、blockentity 35、items 34、multiblock 25、client 20、gametest 20、api 13、mixin 13）。**不改代码**，只跑静态扫描与现有测试。

## 结论先说

这一轮没有确认新的缺陷。三处值得记下来的都不是问题，而是差点被静态扫描误判成问题的形状：

- **38 处 `switch` 没有违反 §7**。§7 的原话是"enum 不写 switch：让成员各自覆写方法或携带数据"，指的是我们自己的 enum。脚本粗扫抓到的 38 处里，按自有 enum 声明表（35 个，含 gametest 里的注释误命中）逐个对 switch 表达式的变量做匹配，**0 处**命中。实际对象全是 `Direction`、`FrontAndTop`、KubeJS 传进来的字符串等外部类型。
- **BE 的"只写不读"是 grep 词面误报**。MC 的 `loadAdditional` 在 eco/AE2 的 BE 基类里是 final，基类把它路由到 `loadTag`，所以我们的 BE 全部覆写 `loadTag`（`SimplifyCraftingSystemBlockEntity.java:294` 的注释写明这件事）。按 `saveAdditional` / `loadTag` 重新配平：12 个有自定义持久化的 BE，12 个 save 对 12 个 load，对称。
- **Mixin 全部靠 `injectors.defaultRequire = 1` 兜底**。`neoecoprototype.mixins.json:24` 承重配置在；源码里 26 个 `@Inject`/`@Redirect` 没有一个写显式 `require`，也没有一个 `require = 0`（唯一的 `require = 0` 字样是 GameTest 注释在讲上游历史）。这跟 §8 的"必须命中用 require = 1"是一致的，不是漏写。

## §3 目录分层

CI 的 layer gate 只查 `api/*.java` 顶层、只查 `import`。放宽到全路径引用（`neoecoprototype.<层>.`）后，`api/` 下只有一处命中：`api/StorageMatrixRegistration.java:5` 引 `items/SimplifyStorageCellItem`。这正是 §3 登记的唯二例外（注册工厂必须点名要 new 的物品类），没有扩大。`blockentity/`、`block/`、`integration/` 在 `api/` 里 0 命中。

## §4 可选依赖三轴

**内容轴**：`ModRegistration.java` 的可选物品绑定用 `ModList.isLoaded(...)` 做 supplier 闸（如 `:1150` 的 `LIGHTNING_SELF_SUPPLY_MATRIX`），`NeoECOPrototype.java:37-69` 的整族注册同理；`@Pseudo` Mixin 在目标 mod 缺席时本身不应用。没有"一个可选 mod 缺席连累整族"的新形状。

**类连接轴**：把可选 mod 的包名片段和 import 对起来扫，闸外命中分三类，都合规：

1. `gametest/*TestProbe.java`（Curio / DataEnergistics / Lightning / KubeJS / ProcessorAssemblerReload）——§9 要求的探针隔离，主测试只在 `ModList` 通过后才调。
2. `integration/kubejs/ChemicalMatrixSupport`、`OmniMatrixSupport`、`integration/mekanism/*`——§4.2 点名的"把第三方名字关进独立小类"，这些类自己的 import 就是它的全部第三方面，调用点留在闸内。
3. `mixin/*` 的三个 `@Pseudo` 类（AdvancedAEPatternUpgrade / ExtendedAEPatternUpgrade / LightningPatternProviderUpgrade）——目标类不存在时不变换，`AdvancedAEPatternUpgradeMixin:20` 自己还在方法体里判 `isLoaded("extendedae")`。

`HighlightBlockPayload.handle` 是另一个容易误判的点：它在 `FMLEnvironment.dist == CLIENT` 分支里点名 `NeoECOPrototypeClient`。方法体里的类引用在走进分支前不会做 must-resolve，且专用服 GameTest 一直在跑这条路径没崩。

**顺序轴**：`neoforge.mods.toml` 的硬依赖（ae2 / neoecoae / ldlib2）都有 `mandatory = true` 和版本下限；mod loader 按依赖图给加载顺序，`ae2`/`neoecoae` 的 AFTER 由依赖声明保证。AGENTS §4.3 提的是早先 run config 出过 `NONE` 的坑，当前 `build.gradle` 里没有再手写 ordering，保持现状。

## §8 Mixin

13 个 Mixin 类、26 个注入点（16 `@Inject` + 10 `@Redirect`，另有 5 `@Accessor` + 3 `@Invoker`），`neoecoprototype.mixins.json` 的 `mixins` 9 项 + `client` 4 项双向对应，守卫 `mixinListMatchesShippedMixinClasses` 在。

三只没有 `Version lock` 类头的是 `AdvancedAEPatternUpgradeMixin`、`ExtendedAEPatternUpgradeMixin`、`LightningPatternProviderUpgradeMixin`。前两只目标类来自可选 mod 且用 `@Pseudo`，第三只在 Javadoc 里写了完整理由（ae2lt 硬编码白名单、`@Pseudo` 是故意的）。§8 说"历史类头的旧版本号只在动该注入时更新"，这三只从写下起就没动过上游版本，属于没上锁而不是锁过期；优先级低，动到它们的注入时补齐即可。

## §10 / §11 / §14 发布面

- `grep -RIn 'neoecoae:' src/main/resources/assets`（json / mcmeta / json5）0 命中，CI 那条 gate 干净。`src/main/resources` 下没有带命名空间的 NBT 键。
- 两个 GUI 样式读取都关流：`ProcessorAssemblerScreen.loadStyle()` 用 try-with-resources 包 `Reader`，`EnergizedMEChestScreen` 用 try-with-resources 包 `InputStream`。
- 上次审计记的 `EnergizedMEChestScreen` 健壮性缺口仍在：`getResourceAsStream` 返回 null 时直接进 `InputStreamReader` 会抛 NPE，`catch (IOException)` 接不到。发布包里该资源存在，优先级低，不动。
- 语言文件写盘前后都没有出现（写盘只在工具脚本里，且先 `JsonParser.parseString`）；`GuiGrooveAlignment` 的 JSON 解析先 parse 再取字段。
- 555 个 CRLF 文件是仓库常态（mostly resources / tests），没有对它们做过 `sed -i`，符合 §10。

## §7 数据结构与配置

- 没有 `static` 字段缓存 `NeoECOPrototypeServerConfig.*.get()` 的结果；8 处直接 `.get()` 调用都在用点现读。守卫 `l1ComputationNumbersComeFromConfig` 覆盖 L1 数值。
- `MachineMood`、`SimplifyTier` 等自有 enum 都用成员数据 / 覆写方法，没有对它们做 switch。
- 注册表 `StorageMatrixRegistry` 全部 `synchronized` 并对外给快照（上一轮已复核），`BY_ID` 类注册表没有返回活 map 的新形状。

## 生命周期补充

- BE 持久化配平：12 个 `saveAdditional` 对 12 个 `loadTag`。`TrinityCraftingExecutor.save/load` 有意把"保存时还在跑"的任务记为 `Phase.FAILED`，避免静默续跑一个已经不存在的 `ICraftingLink`；`parsePhase` 对未知字符串也有兜底。
- `MigrationManager.MigrationData` 是唯一的 `SavedData`，三个 `load` 重载（`:258` / `:380` / `:680`）与各自 save 对称。上一轮已把会话表改成按 `ServerLevel` 分层，不再跨维度串味。
- `HighlightBlockPayload` 的 codec 只传维度 id + 坐标，deadline 由客户端自己起；`handle` 经 `context.enqueueWork` 回客户端主线程，没有把客户端状态带进服务端。

## 验证

- `JAVA_HOME=F:/java ./gradlew test --offline`：66 份 XML、249 个 JUnit 测试，0 失败 0 错误，BUILD SUCCESSFUL。
- 全量静态扫描脚本是临时跑的（`python -X utf8 - <<'PY'`），没有落进 `tools/`，也没有改任何源码 / 资源 / 构建脚本。
- 这一轮没有控制组：所有结论是"没有新缺陷"，不是"修了什么"，不构造会红的用例。下次若有人提出新怀疑点，按 §9 配控制组再开一轮。

## 待决 / 观察（不是这轮的缺陷）

- `docs` 的 `ae2-vanilla-guideme-style.md` 里那句"这轮只做了语料提取和写法核对"已被上一轮提交改成"当晚只修了四处图文指代"，是对的；不要照旧说法再改回去。
- `_internal/dev-process/` 下的审计文档没有在 `docs/README.md` 里逐篇列索引，README 第 24 行是总述。新增审计文档不必再加一行，除非用户明确要单独入口。
