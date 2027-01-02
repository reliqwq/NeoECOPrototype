# 仓库约定

> 面向 AI agent 与贡献者。**改代码前先读 §0 这些**，其余各节按指针查——不必从头读完。
> 本文只写当前约束、现量、控制组红法与撤销条件；历史推演在 `_internal/history/`，不是新增规则。
> 标了“待决 / 未证”的条目才是待办，不要当成已达成。

---

## 0. 承重规则索引

1. **不改 eco 源码**，所有接入只走 Mixin + 公开 API。—— §1
2. **目录依赖单向**：`api ← blockentity / items / block ← integration`；`api/` 禁引上层，唯一例外写在 §3 里，不许扩大。—— §3
3. **可选依赖审三条轴**：内容、must-resolve 类连接、注册顺序。只在开发环境跑过不算审完。—— §4
4. **编译基线 = 运行地板**；不写上限，但每次跟上游都要过类级、成员级、构造子级三把尺，并重编、跑套件、开客户端。—— §2 §5
5. **静态状态不许按世界 / 维度 / `Level` 实例为键跨钩子存活**；非主线程一律不读方块。—— §6
6. **数据结构**：record 优先；Tier 只描述等级；配置每次现读；enum 不写 `switch`；权重是份额不是概率。—— §7
7. **Mixin**：类头写版本锁与撤销条件；必须命中的注入用 `require = 1`；注入方法加 `neoecoae$` / `neoecoprototype$` 前缀。—— §8 §14
8. **测试**：探针隔离、空扫描必须 `fail`、每批配会红的控制组；撤控制组不许用 `git checkout` 回滚正式改动。—— §9
9. **发布面**：被 gitignore 的 `resources` 照样进 jar；CRLF 文件别用 `sed -i`；语言文件写盘前必须解析 JSON。—— §10
10. **对外边界**：`src/main/resources/assets` 的 JSON/MCMeta 不许出现 `neoecoae:`；显示名不许逐字抄上游；贴图交接一律进 `贴图工作区/`。—— §11 §14 §17
11. **写法与文案**：先追调用链、复用优先、不在任务外叠补丁；标识符 / 注释 / 日志用英文，中文只进语言 JSON，两份语言文件手写对齐。—— §18
12. **GUI 交互硬约束**：按钮列复用 sheet 现成的「框 + 面 + 图标」，不手画合成图；指针进入或按下时面层切亮蓝、图标整体下移 1px，框与面不动，同列相邻框共用 1 行分隔边框、不留间隙；升级卡列按 `通用.png` 四帧切法，`SINGLE` 留给单卡列、四槽列用 `FIRST + MIDDLE + MIDDLE + LAST` 共享 1 行分隔边框拼接，悬停按 AE2 原版与 eco 的 `ItemSlot` 默认高亮，不下移也不加额外边框。—— §19

---

## 1. 项目定位

Applied Energistics 2 的非官方附属模组，以 Neo ECO AE Extension（下称 eco）为前置与接入基础：提供 **L1 档**的存储、计算、合成三个子系统，造价低于量子。另含无限存储矩阵、KubeJS 自定义、世界生成和装饰内容。

**不是 eco 的 fork，不改 eco 源码。** 所有接入只走 Mixin + 公开 API；能在 eco / AE2 一侧解决的问题，不在本仓做漂移式 workaround。

---

## 2. 环境锁定

| 组件 | 编译 / 运行基线 | 发布地板 | 出处 |
|---|---|---|---|
| Minecraft | 1.21.1 | `[1.21.1,1.22)` | `neoforge.mods.toml` |
| NeoForge | 21.1.251 | `[21.1.0,)` | `build.gradle`、`neoforge.mods.toml` |
| AE2 | 19.2.17 | `[19.2.17,)` | `build.gradle`、`neoforge.mods.toml` |
| Neo ECO AE Extension | **21.3.3-164f178b0**（21.3.3 构建） | `[21.3.3,)` | `build.gradle`、`neoforge.mods.toml` |
| LDLib2 | 2.2.40，硬依赖 | `[2.2.40,)` | `build.gradle`、`neoforge.mods.toml` |
| 数据能源 | 3.4.0，`compileOnly`；dev 不装 | 可选 | `build.gradle` |
| ae2lt / thunderbolt | 2.2.0-alpha / 2.1.0-alpha，ae2lt `compileOnly` + `runtimeOnly`、thunderbolt `runtimeOnly`；Java 引用只在 `integration/lightning/LightningKeys` | 可选 | `build.gradle` |
| Extended AE Plus (EAEP) | 1.6.3，`compileOnly` 参考 + dev 运行时加载（`run/mods`、`run-gametest/mods`）；代码不引用其类 | 可选 | `build.gradle` |

**编译基线 = 运行地板**，不写版本上限，靠跟版重验接住风险（§5）。每次跟上游都要过三把尺加三件实测，缺一不可：

1. 类级：发布 jar 点名的 eco 类型逐个对目标 jar 条目表。
2. 成员级：`tools/audit_eco_abi.py`；它会打印父类成员、接口默认方法与构造子假阳性，跨版本比对看增量不看绝对值。
3. 构造子级：`tools/audit_eco_ctors.py` 只比构造子描述符；record 加分量正是成员级看不见的 `NoSuchMethodError`。
4. 照目标 jar 重编、跑 JUnit / GameTest、开客户端把 GUI 与渲染路径看一遍。

接口新增抽象方法只能靠重编抓：我们没直接引用的方法 javap 比对看不见，只有编译器检查 `implements` 时才暴露。

jar 身份只认逐条目 `name + CRC + length`（`unzip -v` 三列排序后 diff）；md5 会因 zip 时间戳假报不同。换基线时 `build.gradle` 的文件名一起改。上游 jar 目录 `neoecobeta/`、`libs/` 都被 gitignore，新克隆须按 `build.gradle` 的文件名补齐；模组版本号是 `build.gradle` 里的字面量，没有 `gradle.properties`。CI 只跑 `git diff --check` 与 grep，不编译，“CI 绿”不证明能构建或能启动。

现量读数（SHA、类型数、ABI、构造子、测试 N/N、日期）见 [STATUS.md](STATUS.md)，由 `python tools/gen_status.py` 生成，不要手改；逐档推演见 [eco-floor-history.md](_internal/history/eco-floor-history.md)；命令与可选依赖接回见 [ops.md](docs/ops.md)；守卫红法见 [guards.md](docs/guards.md)。

---

## 3. 目录分层

```text
api/          接口 + 不可变数据；只依赖 MC / NeoForge / eco 公开 API。
blockentity/  运行时状态（BE、cluster、calculator）。
block/        Block 类。
items/        物品元数据。
integration/  可选依赖代码，按 mod 分子包。
mixin/        Mixin，逐个对应上游类。
gametest/     测试；探针类单独成文件。
```

依赖方向单向：`api ← blockentity / items / block ← integration`，`mixin` 仅按需。`api/` 禁引 `blockentity/`、`items/`、`integration/`。

**唯一例外**：`api/StorageMatrixRegistration` 可引 `items/`。它是已公开的注册工厂，必须点名要 `new` 的物品类；`docs/guides/kubejs.md` 与已发布 jar 都承诺过这个入口，不许移动或改名。CI 的 grep 按这个口径写，该文件仍禁 `blockentity/` / `block/` / `integration/`。**不要扩大例外**；新注册代码放 `registration/` 或 `integration/kubejs/`。

`integration/` 的规则不是一律禁止：

1. 子包对应硬依赖（如 `integration/ae2/`）可以直接引。
2. 子包对应可选 mod 时，引用点必须在**同一方法内**被 `ModList.get().isLoaded(...)` 包住；现成形状见 `SimplifyStorageHostBlockEntity.createStorageTypeLines` / `panelRowOf`。

---

## 4. 可选依赖：三条轴，一条都不能漏

只在 dev 跑审不出类连接和注册顺序——开发机通常什么都装着。

### 4.1 内容轴

没装那个 mod，只让对应内容族注册不出来，不许连累别的族。`storage_matrix` 曾整个绑在 OmniCells 闸上，导致没装 OmniCells 时普通物品矩阵也写不了；这类整体绑定禁止重现。

### 4.2 类连接轴

- 方法体里没走到的分支不会解析类，连 `-Xverify:all` 也不报；`if (isLoaded) { IntegrationClass.doThing(); }` 足够。
- 闸生效前就会炸的是 JVM **must-resolve**：`Foo.class` 实参、字段类型、父类、方法签名，以及真的走到的 `instanceof` / `checkcast`。
- 污染可能隔一跳：我们引 eco 的类，eco 那个类再引可选 mod。判据是顺着父类 / 调用链看，不是只看本行有没有第三方名字。

**做法**：注册无条件执行，把第三方名字关进独立小类，如 `integration/kubejs/ChemicalMatrixSupport`、`OmniMatrixSupport`。不要为此引入 `Class.forName` / `ServiceLoader`；现有两处 `Class.forName` 各有专门用途，不是可选依赖闸。

### 4.3 顺序轴

`ordering` 也是依赖。若干物品继承 eco 的细胞物品类，绑定注册项会加载 eco 类并跑静态块；`ae2` / `neoecoae` 必须 `AFTER`，否则可能在 AE2 / eco 注册表就绪前注册。曾在 `NONE` 下出现“没装 MegaCells 也开局崩”，不要改回 `NONE`。

---

## 5. 版本地板不许只写下限

上限**故意不写**，否则会挡掉所有新 eco 玩家。区间不是安全网：上游改名、删类、改构造子都拦不住。

真正接住风险的是“编译基线 = 运行地板”，以及每次跟版重跑 §2 的三把尺和实测。历史上类名全在、成员全对、编译干净，仍因 `Config` 构造子参数变化在运行时断过；完整推演见 [eco-floor-history.md](_internal/history/eco-floor-history.md)。

---

## 6. 静态状态的生命周期

- **禁止以世界、维度或 `Level` 实例为键的静态表跨钩子存活。** 键的形式不是重点；维度键会跨存档存活，单机换存档会串味。
- **非主线程一律不读方块**：不调用 `Level.getBlockEntity`、`getBlockState` 或触发区块加载的方法。`hasChunk` 不是出口，`getChunkNow` 在非主线程也返回 null。
- 工作线程只做纯内存判断；涉及世界查询就返回“离线 / 看不出”，把标记推入主线程 burst 或队列，由主线程 `serverTick` 重建。**“看不出”不能答成“没了”**，否则会掉记录。
- 允许的静态状态只有全局常量与注册表，key 是 `ResourceLocation` / `String`。跨 tick 待办挂 BE 实例字段，并在 `onChunkUnloaded` / `setRemoved` / `onRemove` 清理。
- MC 会跳过“方块已经换了”的 block tick；交接表必须在 `onRemove` 清，不能只等下一次 tick。

**当前实现 / 例外**：

- `WirelessLinks.Data.urgentUntil` + `WAKE_BURST_TICKS` + 主线程 `LevelTickEvent.Post → sweep` 是标准落法；`mayReadBlocks` 同时管 `presence` 与 `node`，`rebuildAround` 本身还要求服务端线程。`ChunkEvent.Load` 走 `WirelessLinks.wakeChunk → ServerTaskUtil.executeIfServerRunning`，工作线程不碰 level attachment。守卫 `wirelessLinkWakeFromAnotherThreadNeverReadsBlocks`、`wirelessChunkWakeFromWorkerIsAppliedOnServerThread`。
- LDLib2 的 RPC 回调跑在服务端主线程，7 只 BE 的 RPC 路径可以主线程读自己那一格；原始 `PayloadRegistrar` / `PacketRPCBlockEntity` 字节码证据见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。
- 两处有界例外：`SimplifyComputationSystemBlock.PENDING_SHAPE` 逐位置条目在 `onRemove` 清，不能迁去 BE 实例字段（addon 子类会掉出 AE2 机器表）；`MigrationManager.SESSIONS` 外层按 `ServerLevel`、内层按 anchor 存 ECO 替换会话，独立于 SavedData 才能跨 reload 续跑，`LevelEvent.Unload` 与 `ServerStoppingEvent` 都清，API 自己也 release。动它们前先量这条。
- `ChunkEvent.Load` 跑在区块工作线程。任何挂在加载期事件、`BE.onReady`、维度进入上的世界查询，GameTest 看不见线程问题，必须起客户端验收；历史互锁证据见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。

---

## 7. 数据结构约定

- **record 优先**：equals / hashCode 免费，可做 map key，可模式匹配。
- record 可以带 `ItemStack` / `FluidStack`，前提是只读、要改就 copy；`DissociationRecipe` 就是这种。不要为了“不可变”拆成 id + count。
- **Tier（`SimplifyTier`）只描述等级多强**，不描述实现。
- **配置每次现读**，不许静态缓存。正确：`Config.L1_CPU_THREADS.get()`；错误：`private static final int X = Config.X.get()`。守卫 `l1ComputationNumbersComeFromConfig`。
- enum 不写 `switch`：让成员各自覆写方法或携带数据。
- 注册表 `Map<ResourceLocation, T> BY_ID` 返回不可变视图或快照，不返回活 map。
- **权重是份额，不是概率**：解离表加载时 Σ→1 归一，三份等权就是各占三分之一。文案不许暗示“按权重随机抽取必出”。

---

## 8. Mixin 规范

- 类头写实际编译版本锁和 `javap -c` 可判的撤销条件；历史类头的旧版本号只在动该注入时更新。
- 必须命中的注入用 `require = 1`：上游删方法时在类变换期崩，**崩 > 静默**。`require = 0` 只用于可接受功能失效的情况，并配 GameTest 断言。
- 当前 `injectors.defaultRequire = 1` 是承重配置，别删。
- 不要用 `@At("RETURN")` 改局部变量；返回值已压栈。用 `cir.setReturnValue(...)` 或 MixinExtras `@ModifyReturnValue`。
- `mixinListMatchesShippedMixinClasses` 是双向守卫：增删 Mixin 类或 json 条目必须同步。
- `client` 数组里的 Mixin 没有服务端面，`runGameTestServer` 不会变换它们。客户端必须确认 `FixedBlockEntityRenderersMixin`、`RenderChunkRegionAccess`、`SlotYAccessor` 各应用一次，并实际打开超尺寸接口和固定渲染器机器。
- `@Redirect` 的 `require` 数不出异常类型漂移。`FixedBlockEntityRenderersMixin` 的标准 `RenderChunkRegion` 路径已在调用前按真实 3×3 缓存原点预检，catch 只留给非标准 `BlockAndTintGetter`；上游若改缓存索引布局，仍须实机读数。
- 每条注入的撤销条件写在类头。例如 `EnergyService.injectProviderPower` 是否仍在 `iterator.remove()` 前只判余量，`FixedBlockEntityRenderers.render` 的 `getBlockEntity` 外是否已有 eco 边界检查；按字节码判据去留，不靠再讨论一轮。

客户端复现命令、Mixin 命中读数与误报口径见 [ops.md](docs/ops.md)。普通 `simplify_crafting_interface` 是死端点，别拿它当 UI 读数。历史撤 Mixin 的控制组与无 verbose 复跑记录见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。

---

## 9. 测试规范

**模板**：`empty`（无世界，纯逻辑，优先）、`l1_room`（17³，多方块成型）、`trinity_room`（Trinity 专用）。

**必须遵守**：

- **探针隔离**：`@GameTest` 方法体不许内联可选 mod 的类；第三方引用放单独探针，主测试只在 `ModList` 检查通过后调用。
- **空扫描必须 `fail`**：扫不到目标就 `helper.fail(...)`，不许静默 `succeed()`。
- `required = false` 只给可选依赖测试，内部仍要做 `ModList` 检查。
- **负向优先**：边界、拒绝、过量消耗、错误状态；正向只证“能跑”。
- **每批配一个会红的控制组**，并说清断言验的是哪一层。套件 0 次引用某功能，只证编译面，不证功能被验过。
- **撤控制组不许用 `git checkout -- <file>`**：它会把未提交的正式改动一起回滚。反向替换临时改的字面量；要验证提交后的样子，用 `git checkout-index --prefix=/tmp/x/ -a`，不动工作树。
- 失败信息只留“哪里、什么值、期望什么”，诊断细节走日志。
- 新测试优先用机器包围盒（`machineSnapshot` / `blockCounts` / `ledger` / `clearMachineBox`），不要扫整间房。
- **GameTest 的 `ResourceManager` 只装 `SERVER_DATA`**：模型、贴图、语言走 mod classpath 的 `NeoECOPrototype.class.getResourceAsStream("/assets/<ns>/<path>")`；`.mcmeta` 也用同一口，null 就是没有。loot table / worldgen 才用资源管理器。
- 客户端资源守卫按资源类型分别断言，不能用一条通用规则覆盖所有图片 / 动画；旧预烤灯带和屏幕尺寸断言的历史见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。
- **“上游开口子”不等于“我们接上”，接上也不等于“可达”**：覆写前顺消费方找到真正被问的对象，守卫走同一条调用链。CPU 角标必须同时验证两个 tier 枚举和 `NERegistries.ECO_TIER` 的 `byId(getId(tier)) == tier`。
- **家族级断言从注册表 / 枚举列族，或断扫描条数**，不能只扫记得的几家。容量读引擎自报的 `ECOStorageCells.getCellInventory(...).getTotalBytes()`，不回读自己的常量。

现成控制组红法见 [guards.md](docs/guards.md)，守卫 `ourTiersAnswerTheCraftConfirmTierBadge`、`everyRungFillsToItsOwnBudget`、`GuiHotPathContractTest.aFullProgressBarRemainsVisibleForOneTickBeforeCompletion`、`unfinishedGuidePagesStayHidden`、`fluxGuideUsesAnAlwaysRegisteredNavigationIcon`。跑法、JVM 清理与客户端验收边界见 [ops.md](docs/ops.md)。

---

## 10. 出包与验证

- 出包：`./gradlew build -x test`。`test` 是纯 JUnit，不是游戏 JVM，两者分开报。
- 被 gitignore 的 `resources` 照样会进 jar。
- 发布前检查工作树里“不是自己改的”未提交资源；它们会跟着进 jar，导致 tag 复现不出来。先判断视觉影响，再决定保留或还原。
- 改 `neoforge.mods.toml` / lang 等 CRLF 文件别用 `sed -i`。
- 同一 lang 目录两份文件可以一行尾不同。改之前逐文件探测行尾，按原行尾拼回，写完必须 `json.loads` 解析一次；不要假设整个目录统一 LF / CRLF。

---

## 11. 资源与对外边界（CI 有闸）

- **`src/main/resources/assets` 的 JSON / MCMeta 不许出现 `neoecoae:` 引用**，CI 用 grep 拦。工作站 atlas 的例外不是放宽资源规则，而是 `WorkstationPaletteSource` 委托 eco 公开 `WorkstationSpriteSource`：palette key 写 `namespace:path`，sprite 落到该 namespace；六张共享工作站贴图由同一 source 做本地别名。资源文件仍不许点名上游路径。
- 同一份 CI 还跑 `git diff --check`。
- 第三方素材先量授权；代码 LICENSE 不一定覆盖图片。
- 判“死贴图”必须同时数四个引用根：① Java 字面量与拼名；② `assets/**/screens/*.json` 的 `"texture"`；③ `data/neoecoprototype/curios/slots/*.json` 的 `"icon"`；④ `src/main/resources/legacy_art/` 内置回退包的 blockstate / model。不要用标识符长度下限代替闭包扫描，`gui/tier/l1.png` 就会被漏掉。

---

## 12. 本机工具坑

- `javap` / jar 工具在 `F:/java/bin`，PATH 里没有。
- MC 反编译源在 `build/moddev/artifacts/neoforge-<ver>-sources.jar`，只含 NeoForge 打过补丁的类；完整字节码看 `build/moddev/artifacts/neoforge-<ver>.jar`。
- Python 处理中文路径用 `-X utf8`，临时文件放 `C:/tmp`；Git-Bash 里不要用 `os.sep` 拼 Windows 路径。
- `core.autocrlf=true` ⇒ 行尾差异不等于文件写坏。
- 像素 / 贴图结论一律用 Pillow，别凭眼睛。
- PowerShell 脚本块会被 bash 吃掉 `$_`：写成 `.ps1` 用 `-File`，或用不含 `$_` 的形式。
- **源码编码跟 Gradle daemon 的 JVM，不是 `java.toolchain`**：JDK 选择见 [ops.md](docs/ops.md)。先确认 daemon 是哪颗 JDK，再动源码。
- 编译输出里先摘 `无法将记录 Config 中的构造器...` / `错误: 无法将` 这类**真错误**，剩下的不可映射字符才是环境账；一次只解一件事。
- daemon 按 JVM 参数复用，别用 `--stop` 清环境；不同 `-Dorg.gradle.jvmargs` 会另起 daemon。跑测试前后仍要按命令行数 Java 进程，确认游戏 JVM 自己退出。

---

## 13. 有些问题属于上游，不要在本仓库 workaround

提 issue / PR，别在本仓绕。发稿格式见 [upstream-api-request-format.md](_internal/dev-process/upstream-api-request-format.md)：正文按现象 / 现状口子不够 / 绕开的代价 / 几个方案选一 / 接了能删什么五段写，长证据留本地稿。发新稿前重跑 §2 三把尺。上游关单当天报告“交付形状 + 我们接了几行”，不能只报“已关”。

完整请求、关闭时间、交付形状与接入行数见 [upstream-asks-history.md](_internal/history/upstream-asks-history.md)。**仍活着的约束只有三条**：

1. **驱动器满光 / `cullface` 不要再提**：`block_light` / `sky_light` 不会让面自发光，两条渲染路径都会重算顶点 lightmap。机制已被证伪。
2. **输出仓标题仍在我们这边覆写**：eco 21.3.0 的 `ECOFluidOutputHatchBlockEntity.createUI` 仍写死 `block.neoecoae.output_hatch`；`SimplifyFluidOutputHatchBlock` 用公开工厂补自己的标题。`FluidHatchPanelTitleContractTest` 同时钉上游字面量、我们的工厂调用、方向旗和 #143 访问器。上游一补同一条改动，第三条守卫会红 ⇒ **删覆写、撤稿、删发版说明里的 caveat**，不许两边都留。
3. **已撤回 / 作废稿不要再发**：`NEO_ECO_AE_TYPE_CAP.md`（我们自己已砍大宗标记）、`NEO_ECO_AE_CPU_LIST_REPORT.md`（eco 已实现）、`NEO_ECO_AE_DRIVE_LIGHT_REPORT.md`（机制证伪）。

`上游请求稿/` 是本机 gitignore 目录，只有本机看得到；本文不把它的份数当固定事实。

---

## 14. 命名

- Mixin 注入方法前缀 `neoecoae$` 或 `neoecoprototype$`，`@Unique` 字段同前缀。
- 桥类 `*Types` / `*Facade` / `*Bridge` / `*Support`；探针类 `*TestProbe`。
- 方块 id 只有与 eco 同名会撞时才加 `simplify_`；没有 eco 对应物的内容用裸名，如 `meteorite_core`、`meteorite_dissociator`。
- **物品 / 方块显示名不许逐字抄上游已有的名字**，判据是玩家在 JEI / 创造栏读到的那句话，不是 id。`NoBorrowedItemNameTest` 拿我们的 `item.*` / `block.*` 值对 AE2 与 eco jar 同名值；当前 0 撞名。可选 mod（MEGA / OmniCells / AppliedFlux / Mekanistics）不在这把尺范围内。

---

## 15. 已知陷阱清单（现状）

每行只写当前行为与守卫 ID；控制组红法与撤销条件见 [guards.md](docs/guards.md)，原始字节码推演和历史控制组见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。

### 15.1 待决 / 未证

| 位置 | 现状 / 取向 | 重开或收口条件 |
|---|---|---|
| `integration/beyond/` | 物品、创造栏、cell handler 都已注册，但 **0 配方**，生存拿不到 | 待决：照 grette 先例注册但不进栏，或补全配方；成就标签 `tags/item/storage_matrices.json` 暂不收它 |
| `BeyondStorageCellItem.EXTERNAL_TYPES` | `Integer.MAX_VALUE` 可能在 eco 内部溢出 | 未复核；动之前先量 eco 的算术路径 |
| 机器不跑时无提示 | 缺电 / 缺流体 / 输出满在界面不可见 | 待决是否加红字。公开口子 `ECOProcessingStatusRegistry.register(...)` 已量，但 `ECOProcessingProgress$Machine` 在内部包，附属能否造样本未证 |
| 解离表 JEI / EMI | 玩家看不见核心能出什么 | 待做 |
| 玩偶 CPU 快速规划 | `CraftingCpuLogic` 状态、`ECOFastPathDispatchProvider`、`shouldUseFastPlanner() = isFastPlannerEnabled() && hasComputationHost()` 三道闸已钉；`ECOExternalCpuSupport` 答的是能力不是质量 | `formedComputationHostIsTheGateForEcosFastPlanner`、`ecoPlanEligibilityReadsTheSameJobPlannedBothWays` 已绿；仍缺一次真作业由快速规划器算出的客户端日志 |
| 样板迁移源（#128 / #136） | **不开**：上游三条已落，但行为面我们没跑；附属母线答 true 会让同一 `PatternStorageHost` 同时进可写目标缓存与源池，可能自匹配吞样板 | `addonPatternBusStaysOutOfTheMigrationSourcePool` 保持 false。重开需装回子类、答 true、补守恒测试、翻守卫，四件缺一不可 |

### 15.2 已接 / 已修，别照旧说法再改

| 位置 | 当前行为 | 守卫 |
|---|---|---|
| LDLib2 `UIEvent.button` | `button == 1` 是右键，不是中键；存储盘动作菜单右键打开。按上游实际处理值对实机，别按 GLFW 编号猜 | — |
| 装配室压印推导 | 只有 `count == 1` 的压印进材料表；同一产物有两条 1:1 来源整条丢弃 | `processorRecipesDeriveFromInscriberMaterials` |
| L1 / EC9 装配室 | L1 只接声明配方且每次一份；EC9 接声明 + 推导并按服务端上限批量。显示格拒绝手写；在途产物只预览不可提取，真实余量优先且可正常取出；进度 `> 100` 完成，标题取宿主方块 | `derivedRecipesRunOnTheEc9Only`、`processorAssemblerRefusesPatternsAboveTheConfiguredBatchCap`、`processorAssemblerBatchCannotOverspend`、`assemblerDeliversFluidJobsIntoTheStorageNetwork`、`assembler_ghost_write`、`processorAssemblerOutputPreviewCannotBeTakenButRemaindersCan`、`GuiHotPathContractTest` |
| L1 流体仓标题 | 输入仓由 eco 从方块取标题；输出仓仍由我们覆写 `createUI`，通过公开工厂传自己的键 | `FluidHatchPanelTitleContractTest` |
| 升格驱动延迟迁移 | 40 tick 内主机到远边逐格替换；迁移期逻辑保持 `formed=false` / `cluster=null` 并暂停宿主处理，但 anchor 与完整目标 plan 的方块状态保持 `formed=true`，避免大主机模型与未成型部件混搭。完成后才正常重建一次；背面替换同时在宿主正面投影粒子，完成文案按目标档位着色 | `migrationDriveReplacesFromHostToFarEdgeOverTwoSeconds`、`rungNineCraftingDriveFillsTheTargetShapeBeforeForming`、`MigrationDriveContractTest` |
| `FixedBlockEntityRenderersMixin` | 保留；标准 `RenderChunkRegion` 路径调用前预检真实 3×3 缓存原点，catch 只兜非标准 getter。`ECOClientUIBridgeMixin` 已删除，不是现役 | `FixedBlockEntityRenderersMixin` |
| L1 一键大宗标记 | 整块功能与配置已删，取向已定：**不做大宗**，不要恢复 `autoMarkBulkCells` | — |
| L1 存储盘交互 | `HostDiskMenu` 管取出、放入、Shift 转移与占位拒绝；单颗 stack 必须保留传入引用，清空用 `setCellStack(null)` | `panelTakeFollowsTheShiftSplit`、`panelDropSpendsTheHeldCell` |
| 存储盘 / 矩阵升级卡 | 只由 AE2 `Upgrades` 关联表决定上限。带分区表全族收模糊 / 反转；销毁卡除六只小宗与无限源外全收。扫描谓词用 `ICellWorkbenchItem` + `getConfigInventory != null` | `everyPartitionedCellTakesTheFilterCardsAndVoidSkipsSmallBulk` |
| 存储主机「配置」 | #156 已接：两条宿主接口 + 面板第五动作，能打开元件工作台 | `ecosWorkbenchLocatorAcceptsOurInstalledCell` |
| ECOP 频道核心升级槽 | UI 必须用 `module.boosterSlot(index)`，让 `mayPlace` 委托 `boosters.isItemValid`；普通 `Slot` 包 `toContainer()` 会绕过过滤器 | `onlyFourWirelessBoostersFillTheBoosterColumn`、`WirelessModuleBoosterDeckTest` |
| 盈能 ME 箱子矩阵渲染 | 更新包同步矩阵物品 ID；动态 BER 每帧读 synced cell 绘制，不靠邻块更新 / 资源重载。离线供电按节点或缓存判定，`serverTick` 每 tick 刷新，节点销毁后不再改初始化数据 | `clientUpdateCarriesInstalledCellItem`、`networkChannelPriorityAndUnreadyMountWork`、`clientCellRenderingReadsTheSyncedCellEveryFrame`、`chestRegistersItsDynamicCellRendererAndGuidePage` |
| EC1 新贴图 | `side.png` / `back.png` 以用户选定的交接稿为权威，不再自动重染成旧蓝灰版本；其余贴图仍严格派生 | `EnergizedMEChestResourceContractTest` |
| 通讯核心塔 | 基座、塔身、范围增幅、高效通讯模块暂时隐藏；物品、方块、模型、战利品仍注册以兼容旧存档；GuideME 页也已隐藏 | `communicationTowerModulesStayWithheld`、`unfinishedGuidePagesStayHidden` |
| 工作站模块卡外观 | `WorkstationPaletteSource` 委托 eco 公共 source；模型用 `neoecoprototype:l1` sprite，共享 sheet 运行期别名到本地 namespace | `ourWorkstationModuleUnlocksOurOwnRecipes`、`shippedAssetReferencesResolve` |
| GuideME 完成度 | 未完成的解离器 / 通讯核心双语页面与入口均移除；FE 页导航图标用无条件注册的 `simplify_item_storage_cell_1m`，不再用 AppliedFlux-only 物品 | `unfinishedGuidePagesStayHidden`、`fluxGuideUsesAnAlwaysRegisteredNavigationIcon` |

**已修禁回退项**：

- `KJSPlugin.registerBuilderTypes` 保持无条件注册 + `ChemicalMatrixSupport` / `OmniMatrixSupport`；`storage_matrix` 不绑死 OmniCells。`SimplifyStorageHostBlockEntity.panelRowOf` / `createStorageTypeLines` 的可选引用保持同方法 `isLoaded` 闸。
- L1 高密度能量单元已实现 `ISyncPersistRPCBlockEntity` 并落盘，重进世界不掉电。
- `SimplifyCraftingClusterCalculator` 的私有静态谓词保持 `matchingOwnParallelCore`；与 eco 基底同签名的 `matchingParallelCore` 会触发静态方法遮蔽实例方法。
- 机器 idle power 保持 `ECOPowerProfiles` provider + 两只 tier 覆写，守卫 `addonMachineIdlePowerInventory`。
- 计算系统成型定义走 `ECOMultiblockDefinitions` provider，别改回 tier 覆写；否则 `SimplifyComputationDefinition` 会把注册层拖进 `api/`。
- 驱动器缆线渲染走 `ECOComputationModels.registerCableModel(...)`，对应 Mixin 已撤；这条只有客户端能验。

---

## 16. 更新日志与提交信息

按 [docs/changelog-and-commit-style.md](docs/changelog-and-commit-style.md) 执行：分节编号、一条一行、发版前先给用户确认，确认后一字不改；提交信息同样简洁，不堆实现细节。`README.md` 纯英文，`README_ZH_CN.md` 纯中文。

---

## 17. 贴图交接一律进 `贴图工作区/`

- 我生成、导出或交给美术重画的**所有图片**都放进 `贴图工作区/<主题>_<日期>/`，包括面板底图、按钮图集、参考图、比稿、换色预览；不再放桌面。该目录 gitignore，不进仓库也不进 jar。
- 交图同时给尺寸、坐标 / 面映射和色板规格；资源守卫会断言尺寸。美术按同尺寸回稿后，先对照工作区权威文件，再替换 `src/main/resources/assets/neoecoprototype/`，跑守卫并开客户端验收。
- 桌面只作美术自己回稿的临时落点；我主动产出的图不落桌面。

---

## 18. 代码写法与文案

改代码先顺着入口和调用链把现有实现摸清，能用已有注册、服务和数据结构就别另起一套。确实要理复杂逻辑，就在任务范围内重构，把重复条件和东一块西一块的补丁收掉；跟任务无关的代码和行为别动。上层只管协调，发现上层里掺了子模块的具体实现就归回所属模块，跨集成共用的逻辑别塞进某个 `integration/<modid>/`，另放 `integration/common/`；移动或删文件顺手清掉留下的空目录。

少写硬编码字符串。本模组 ID 一律取 `NeoECOPrototype.MOD_ID`，第三方 ID 优先复用对应集成里已有的常量，免得把可选依赖的加载闸绕开（§4）。持久化优先复用已有序列化逻辑和官方 `Codec`，尽量不手写 NBT；动已有格式前先确认旧存档还读得进来。

Java 写法上，局部变量里的 `String` 和基本类型显式声明，其余类型在不改变语义时用 `var`。条件和循环体加大括号并分行，常量字符串判等写成 `"hard".equals(mode)`。本仓没有 `@ParametersAreNonnullByDefault` / `@MethodsReturnNonnullByDefault` 注解，也没有 Ponder 场景；新增类按所在包现状走，不用为统一而补注解。

标识符、代码注释、日志和异常消息一律英文，游戏内中文只落在语言 JSON 里。按钮、状态和提示用最少的字说清动作或结果，同一信息别在两处重复显示；条件和操作说明放 Tooltip。游戏内文本统一走翻译键，按 `tools/resource_ids.py` 的 `lang_key` 口径拼（`item.neoecoprototype.<id>` 这种形式），`src/main/resources/assets/neoecoprototype/lang/` 下 `en_us.json` 与 `zh_cn.json` 键集要对齐、占位符逐个核；本仓没有自动生成流程，改键时两份手写同步，写盘前按 §10 过一遍 JSON 解析。README 与 `README_ZH_CN.md` 除用户明确点名或任务确实需要外不动。

改完向用户交代具体动了什么、怎么实现的、验到哪一步、哪些没验。IDE 静态检查可用就顺手修掉不必要的警告，Mixin 引起的误报说清位置和原因，别为消警告改注入。

---

## 19. GUI 按钮与图标槽的悬停硬约束

这条按 eco 的 `HostSideButtonBar` + `AE2IconButton` 定死，ae2lt 顶部工具栏和 `贴图工作区` 的 `通用.png` 也是同一套：指针进入或按下时**面层切换、图标整体下移 1px，框和面不动**。之前反复返工都出在「只换面不下移」「单独画一个问号格」「给按钮列留空隙」，新增或修改任何交互控件时先按这一条对齐，别等截图再补。

`WirelessChannelModuleUI.HOVER_ICON_SHIFT = 1` 是面板内唯一的悬停偏移常量，只给左侧 `?` + 五枚动作按钮用（`FramedButton.setButtonState` 里 `glyph.transform(...)`），不许再出现第二份偏移或只换面不移动图案的按钮。面层跟 eco 的 `AE2IconButton.drawBackgroundAdditional` 对齐成三格：`DEFAULT` 用 resting 面、`DEFAULT && isFocused()` 用 vendored `states.png` (212,128,18,20) 的 focus 面（focus 变化不走 `setButtonState`，所以在 `drawBackgroundAdditional` 里比对 `paintedState` / `paintedFocus` 补画）、`HOVERED` 与 `PRESSED` 用 lit 蓝面。同列框用 `BUTTON_FRAME_FIRST` + `MIDDLE` + `LAST` 连续叠放，相邻框共用 1 行逐像素相同的分隔边框；别用 `BUTTON_FRAME_SINGLE` 拼进列——它的末行与 `FIRST` 首行不同，会裂开。

升级卡槽另按 AE2 原版与 eco 的 `IntegratedWorkstationUI` + `HostSideButtonBar.rightSlots` 口径，不套按钮的悬停规则：AE2 19.2.17 `AEBaseScreen.renderAppEngSlot` 用 `AppEngSlot.getIcon().getBlitter().dest(slot.x, slot.y)` 画占位图标、`drawItem` 与 `AbstractContainerScreen.renderSlot` 在固定槽坐标画物品，`renderSlotHighlight` 只画高亮线，`UpgradesPanel.drawSlot` 只画 18×18 背景——都按固定坐标，不下移；eco 的升级槽 `slotStyle` 设 `AETextures.icon(ECOIcon.BACKGROUND_UPGRADE)` + `showSlotOverlayOnlyEmpty(true)`，hoverOverlay 用 LDLib2 默认（0x80000000 的半透明黑），没有冰蓝边框、蓝色洗色和图标下移 1px；下移 1px 是 eco 侧栏按钮（`AE2IconButton.drawContents`）的规则。我们把占位图换成 `BOOSTER_CARD_TEXTURE`，其余照搬：`slotStyle(style -> style.slotOverlay(BOOSTER_CARD_TEXTURE).showSlotOverlayOnlyEmpty(true))`，`style.backgroundTexture(IGuiTexture.EMPTY)` 保留底板的槽底，tooltip 仍由 `IntegratedWorkstationUI.lambda$createRoot$7` 同款 `hoverTooltips` 监听接管。槽框本身按 `通用.png` (96,0,24,128) 的四帧原样拷贝进 `widgets.png`：`SINGLE / FIRST / MIDDLE / LAST` 各占 24×32 源格，其中 `SINGLE` 是只有一张卡时用的整框，剩下三帧专给多卡列——四槽列拼 `FIRST + two MIDDLE + LAST`，实际绘制高度 23 / 18 / 18 / 25，相邻帧共享 1 行分隔边框，帧顶 `{0,22,39,56}`、窗口顶 `BOOSTER_ICON_TOP={6,23,40,57}`，既不留 32px 步进的空隙，也不在贴图上手补接缝像素；`BOOSTER_X=174` 让帧的第 1 列盖在底板填充上、第 2 列白边正好落在底板 x=175 的高光线上，不把高光线吃掉。图标来自 `widgets.png` 现成格或 vendor 进来的 `states.png` HELP 格，不给它手画新贴图；`widgets.png` 的 `BOOSTER_CARD_ICON(128,104,16,16)` 是 `通用.png` (128,16,16,16) 下格灰卡的逐像素副本，专作空槽占位；物品 `textures/item/l1_signal_booster_card.png` 才是 `贴图工作区/最新内容/无线升级卡.png` 的逐像素副本，空槽与装卡必须视觉区分，不许把真实道具图标贴进空槽占位格。

搜索框、树折叠箭头和端口读数是同一套「听贴图的」约束：搜索框命中区盖住底板 (51,21,107,12) 白框，靠 `paddingTop=3 / paddingBottom=1 / paddingHorizontal=1` 把 8px 文字落进 (52,24,105,8) 灰蓝内区，`fontSize(8)` 且关阴影——LDLib2 `TextField` 默认 `paddingAll(2)`，给 8px 高只会剩 4px 内容区把字裁成黑团；`setSearch` 不 trim 客户端文本，只在匹配时 trim。分组折叠用 `加号与减号.png` 的右箭头 `(3,5,8,8)` 与下箭头 `(19,5,8,8)`，不再画 `+` / `−` 字符。端口卡读数不用跟随鼠标的 `style.tooltips`，改由 `PortTooltipOverlay` 固定在对应卡右侧 `PORT_X + PORT_WIDTH + 1`、`PORT_Y + slot * PORT_PITCH`，`RowTooltip` 的 sink 把文本同步到客户端的 `clientPortTips`；`filled()` 默认 `setAllowHitTest(false)`，凡是自己挂 tooltip 的元素（网络状态芯片、两条占用条）都必须显式 `setAllowHitTest(true)`，否则悬停根本没有提示。设备行点击只选中；左侧「高亮选中链路的两端」按钮（`sideButton(3)` → `highlightSelected`）才发 10 秒 `HighlightBlockPayload`、在聊天栏打印可复制坐标并调 `openDeviceMenu(GlobalPos)`，后者走 `BlockState.useItemOn(ItemStack.EMPTY, ...)` 复用目标方块自己的右键开界面逻辑，跨维度或未加载区块给消息拒绝，不手搓各家的 MenuType。网络状态芯片按绿 `(192,0)` 基础、蓝 `(200,0)` 扩大范围、橙 `(208,0)` 无限距离、红 `(192,8)` 故障分色，紫 `(216,0)` 暂不用；两条占用读数只给百分比并右对齐到 `BAR_X + BAR_WIDTH`，通道总数在 `tip_bar_channels` tooltip 里。滚动条用 `WidgetAtlas.SCROLL_THUMB(148,104,5,15)` 的带框拇指叠在底板烘焙轨道上，别拿轨道同色块当拇指，否则滑块看不见；升级卡槽窗口在 176px 底板之外且透明，必须在 `ItemSlot` 下垫 `0xFFADB0_C4` 背板，否则放卡后占位消失露出深色世界。通讯核心 `subsystem_channel_module` 用黑曜石同款硬度/爆炸抗性与钻石镐档（`OBSIDIAN_MACHINE_PROPS` + `needs_diamond_tool.json`），动它的挖掘参数时记得同步 `everyPlacedBlockIsStonePickaxeGated` 的 `DIAMOND_GATED_BLOCKS`。

守卫在 `WirelessModuleBoosterDeckTest`、`WirelessModuleGuideChipTest` 和 `WidgetAtlasContractTest`：既钉常量与接线，也从 sheet 实量框、面、图标的开口与逐像素分隔行。新增按钮或图标槽时同步补守卫，别只靠肉眼看截图；判据和 eco 原实现见 [eco-side-button-bar.md](docs/internals/eco-side-button-bar.md)。
