# 仓库约定

> 面向 AI agent 与贡献者。**改代码前先读 §0 那十条**，其余各节按指针查——不必从头读完。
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
| Neo ECO AE Extension | **21.3.3** | `[21.3.3,)` | `build.gradle`、`neoforge.mods.toml` |
| LDLib2 | 2.2.40，硬依赖 | `[2.2.40,)` | `build.gradle`、`neoforge.mods.toml` |
| 数据能源 | 3.4.0，`compileOnly`；dev 不装 | 可选 | `build.gradle` |
| ae2lt / thunderbolt | 2.2.0-alpha / 2.1.0-alpha，ae2lt `compileOnly` + `runtimeOnly`、thunderbolt `runtimeOnly`；Java 引用只在 `integration/lightning/LightningKeys` | 可选 | `build.gradle` |
| Extended AE Plus (EAEP) | 1.6.3，`compileOnly` 参考 + dev 运行时加载（`run/mods`、`run-gametest/mods`）；代码不引用其类 | 可选 | `build.gradle` |

- eco 基线文件：`neoecobeta/neoecoae-21.3.3.jar`；SHA-256 `37c6dc944a33a5f16da7cf478702f54d5f5642938c8d3036c6a6cda3748b5209`。上一个基线 21.3.2 的 SHA-256 是 `8229c22729a36016f7b365cd1f76e702cc093d3a819106b1af749df123c167b9`，再上一档 21.3.1 是 `0d27a95d1ee584a15b8c14b3916af144fa1f703a9f90843cc6b30f8e8b170bdf`。上游 jar 目录 `neoecobeta/`、`libs/` 都被 gitignore，新克隆须按 `build.gradle` 的文件名补齐。
- 模组版本号是 `build.gradle` 里的字面量，没有 `gradle.properties`。CI 只跑 `git diff --check` 与 grep，不编译；“CI 绿”不证明能构建或能启动。

**当前地板为什么是 21.3.3**（逐档推演见 [eco-floor-history.md](_internal/history/eco-floor-history.md)）：

- **21.3.3**：小改一档（77 个 class 内容变化、5 增 2 删，删掉的两枚都是匿名内部类），没有新的包路径迁移，AE2 / LDLib2 / ae2lt 的地板也没动（仍是 `[19.2.17,)` / `[2.2.40,)` / `[2.1.5,)`）。三把尺：我们源码点名的 141 个 eco 类型在 21.3.3 全在（未解析的 16 项是包名与字面量碎片，不是缺类）；`tools/audit_eco_abi.py` 的缺失表与 21.3.2 **逐行相同**（210 条，0 新增 0 消失，全是已知的父类成员 / 接口默认方法 / 构造子 javap 假阳性）；`tools/audit_eco_ctors.py` 71 个描述符 0 缺。行为上唯一和我们有关的变化：`LargeWorkstationOverclock.forCoolingTier` 的 `default` 不再返回 null，而是 `interpolate` 出任意 tier 的并行数（并加了 `tier <= 0 -> null` 守卫），所以 21.3.1 时代「冷却档位只有 2/6/9 有效」的限制在这版消失——我们把某档位从 8 挪到 9 的绕法已非必要，留作可调。2026-12-26 落地：`compileJava` + `compileTestJava` 通过、JUnit **299/299**、GameTest **405/405**（服务端日志确认加载 21.3.3）；客户端 GUI 与渲染路径待眼验。
- **21.3.2**：合成执行/调度与存储列出大改（214 个 class 内容变化，`ECOBatchDispatchPlanning` / `ECOCraftingDispatchStrategy` 等被删，`ECOLinearBatchDispatch` 等新增）。我们引用的 166 个 eco 类型在 21.3.2 全在、0 缺；成员级缺失列表与 21.3.1 完全相同（只那几条 javap 假阳性），构造子 71 个描述符两边都 0 缺。没有强制理由，但编译基线 = 运行地板，跟到上游最新并据此重编验证。同时 eco 把 ae2lt 地板抬到 `[2.1.5,)`，dev 的 ae2lt/thunderbolt 一并升到 2.2.0-alpha / 2.1.0-alpha（见 §2 可选依赖要点）。2026-12-23 落地：重编通过、JUnit 全绿、GameTest **387/387**。
- **21.3.1**：新增 `api/multiblock/ECOMultiblockReplacement` 及六只 BE 上的 `isMultiblockReplacementInProgress()` 守卫。升格迁移用它的逐格替换会话替掉三只外观冻结 Mixin；`MigrationManager.SESSIONS` 字段类型点名 `ECOMultiblockReplacement.Session`，21.3.0 用户第一次用升格卡就 NoClassDefFoundError。2026-12-08 落地：编译通过、构造子 71 个描述符 0 缺、GameTest 381/381。
- **21.3.0**：`crafting.*` / `storage.*` 迁到 `grid.crafting.*` / `grid.storage.*`；删除 `ECOInfiniteStorageMember.isMember(ItemStack)`。驱动器灯色改读 MC 公开数据组件 `neoecoae_infinite_member`，保留匿名旧元件的紫色灯语义。
- **21.2.17**：两只 tier 枚举覆写 `getCraftingStatusCpuTierGlyph()`，返回 eco 的 `api/ECOCpuTierGlyph`，方法描述符必须可解析。
- **21.2.16**：存储主机 / 驱动器 implements #156 的 `IECOConfigurableCellHost` / `IECOCellWorkbenchDrive`，旧版缺这两个类型会在类加载时断。
- **21.2.12**：两只流体仓统一走公开访问器 `getFluidTankHandler()`；旧版没有这个方法。

**跟上游版本必须三把尺 + 三件实测，缺一不可**：

1. 类级：发布 jar 点名的 eco 类型逐个对目标 jar 条目表。
2. 成员级：`tools/audit_eco_abi.py`；注意它会打印父类、接口默认方法与构造子假阳性。
3. 构造子级：`tools/audit_eco_ctors.py` 只比构造子描述符；record 加分量正是成员级看不见的 `NoSuchMethodError`。
4. 照目标 jar 重编、跑 JUnit / GameTest、开客户端把 GUI 与渲染路径看一遍。第 4 步不是形式：21.3.2 给 `MultiBlockBuildController.Host` 加了抽象方法 `isMirrored()`，我们三个直接 implements Host 的类（Storage / Trinity / CommunicationCore）都缺实现，三把尺全绿却编译失败——我们没引用这个方法，javap 比对看不见，只有编译器检查 implements 时才暴露。**接口新增抽象方法只能靠重编抓。**（同一版新增的 `hasNormalNetworkSwitch` / `hasHighEnergyNetworkSwitch` 是带默认实现的 L9 专用方法，我们非 L9 主机不需要覆盖。）

2026-11-27 对 21.3.0 的静态读数：**416 class / 522 条 eco 引用 / 类级 0 缺；69 条构造子 / 0 缺**。2026-11-30 验收快照：JUnit **213/213**，GameTest **350/350**；客户端 **11/11 Mixin 类**命中、0 apply failed，迁移画面与目标档位完成提示已实机验收。2026-12-02 单类型长盘全撤、发电量配置化后重跑：GameTest **356/356**（比 11-30 多出的六条来自期间的其它守卫）。L1/EC9 装配室、GuideME 已实机验收，固定渲染器机器画面仍须单独眼验。

**jar 身份只认逐条目 `name + CRC + length`**（`unzip -v` 三列排序后 diff）；md5 会因 zip 时间戳假报不同。换基线时 `build.gradle` 的文件名一起改。旧 beta2 / cbd282778 对比与 1.4.11 崩溃来源见 [eco-floor-history.md](_internal/history/eco-floor-history.md)。

**21.3.0 公开 API 结论**：新快速规划入口要求先注册 adapter，我们没有注册，现有 `ECOExternalCpuSupport` 语义不变；`ECOFastPathFacade.prepareStatefulCalculator(...)` 仍返回内部类型，不接。无限元件新钩子不会触发（`isInfiniteStorageEligible()` 仍 false，tier 不开 infinite）；盈能箱子已有真实 `cellStack`，无需覆写 `getBuiltInCellForDisplay()`。

**可选依赖恢复 / 添加要点**：

- 数据能源 3.4.0 自己要求 AE2 `[19.2.18,)`、LDLib2 `[2.2.44,)` 和 `ae2wtlib`。接回 dev 必须同时：恢复 `runtimeOnly`、把这两条运行时版本抬到 19.2.18 / 2.2.44、去掉 `run/mods/` 中 jar 的 `.disabled` 后缀（改名，不删除）。发布地板仍保持 19.2.17 / 2.2.40。
- EAEP 取 **1.6.3 而不是 1.6.4.2**：后者把 `jei` 的 optional 版本闸抬到 `[19.64.0.455,)`，而我们 dev 的 JEI 是 19.57.0.445（那颗是同时满足 LDLib2 与 ae2_pattern_disk 的唯一 build）——optional 依赖「装了但版本不够」同样会被 FML 在依赖校验期拒绝。1.6.3 的闸是 `[19.56.0,)`，硬依赖只有 `extendedae` + neoforge `[21.1.1,)` + minecraft `[1.21.1]`，所以 GameTest 侧要同时放 ExtendedAE 那颗。2026-12-27 两个方向都实测过：**装**——GameTest 模组列表出现 `ExtendedAE 1.21-2.2.38` 与 `ExtendedAE-Plus 1.6.3`，EAEP 自己打 `Bound AE2 CraftingBlockEntity to ExtendedAE Plus accelerators.`，eco 原先点名 `com/extendedae_plus/...` 的 `Error loading class` 警告归零，JUnit 299/299、GameTest 405/405；**摘**（改名 `.disabled`，不删）——模组列表无 `extendedae*`、服务端照常启动、同样 299/299 与 405/405。进服后的画面仍需客户端眼验。
- 闪电科技只有 `runtimeOnly`，用于过载处理器配方；现量 ae2lt 2.2.0-alpha 要求 AE2 `[19.2.17,19.3)`、`ae2wtlib_api`、thunderbolt `[2.1.0-alpha,3.0.0)`，不要求抬 LDLib2。2026-12-22 从 2.1.4-beta3 / 2.0.3 升上来：eco 21.3.2 把 ae2lt 地板抬到 `[2.1.5,)`，旧版让 FML 加载期直接拒绝（GameTest 服务端起不来）。两颗必须一起升——新版 ae2lt 要 thunderbolt ≥ 2.1.0-alpha。
- 未装时模组必须能启动、能进服的可选族：MEGA Cells、AE2 OmniCells、AppliedFlux、Mekanism + Applied Mekanistics、Ars Nouveau + arseng、Curios、KubeJS、JEI/EMI/Jade、Beyond Dimensions、数据能源、闪电科技、ExtendedAE + EAEP。
- 新增 Mixin 的类头版本锁写实际编译基线，例如 `/* Version lock: NeoForge 21.1.251, eco 21.3.0. */`；历史 Mixin 的旧号只在动那条注入时改。
- 面板换图只走 eco 公开口子：五个方块 implements `IHostPanelTextureProvider`，两个档位 implements `IECOTier.getPanelAtlas(String)`；上游两张换图查表类是包私有 final，addon 注册不了。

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

**落地做法**：注册无条件执行，把第三方名字关进独立小类，如 `integration/kubejs/ChemicalMatrixSupport`、`OmniMatrixSupport`。不要为此引入 `Class.forName` / `ServiceLoader`；现有两处 `Class.forName` 各有专门用途，不是可选依赖闸。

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

- `WirelessLinks.Data.urgentUntil` + `WAKE_BURST_TICKS` + 主线程 `LevelTickEvent.Post → sweep` 是标准落法；`mayReadBlocks` 同时管 `presence` 与 `node`，`rebuildAround` 本身还要求服务端线程。`ChunkEvent.Load` 走 `WirelessLinks.wakeChunk → ServerTaskUtil.executeIfServerRunning`，工作线程不碰 level attachment。控制组 `wirelessLinkWakeFromAnotherThreadNeverReadsBlocks`：摘掉闸，6 条里正好 1 条红在“5 秒答不上来”；装上闸 6/6 绿。`wirelessChunkWakeFromWorkerIsAppliedOnServerThread` 钉住调度回主线程后的边重建。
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
- **权重是份额，不是概率**：解离表加载时 Σ→1 归一，`1/1/1` 是各三分之一。文案不许暗示“按权重随机抽取必出”。

---

## 8. Mixin 规范

- 类头写实际编译版本锁和 `javap -c` 可判的撤销条件；历史类头的旧版本号只在动该注入时更新。
- 必须命中的注入用 `require = 1`：上游删方法时在类变换期崩，**崩 > 静默**。`require = 0` 只用于可接受功能失效的情况，并配 GameTest 断言。
- 当前 `injectors.defaultRequire = 1` 是承重配置，别删。现量：**17 个注入点（10 `@Inject` + 7 `@Redirect`）在 8 个类，另有 3 个 accessor 类（5 `@Accessor` + 3 `@Invoker`）**。
- 不要用 `@At("RETURN")` 改局部变量；返回值已压栈。用 `cir.setReturnValue(...)` 或 MixinExtras `@ModifyReturnValue`。
- `mixinListMatchesShippedMixinClasses` 是双向守卫：增删 Mixin 类或 json 条目必须同步。
- `client` 数组里的 Mixin 没有服务端面，`runGameTestServer` 不会变换它们。客户端必须确认 `FixedBlockEntityRenderersMixin`、`RenderChunkRegionAccess`、`SlotYAccessor` 各应用一次，并实际打开超尺寸接口和固定渲染器机器。
- `@Redirect` 的 `require` 数不出异常类型漂移。`FixedBlockEntityRenderersMixin` 的标准 `RenderChunkRegion` 路径已在调用前按真实 3×3 缓存原点预检，catch 只留给非标准 `BlockAndTintGetter`；上游若改缓存索引布局，仍须实机读数。
- 每条注入的撤销条件写在类头。例如 `EnergyService.injectProviderPower` 是否仍在 `iterator.remove()` 前只判余量，`FixedBlockEntityRenderers.render` 的 `getBlockEntity` 外是否已有 eco 边界检查；按字节码判据去留，不靠再讨论一轮。

**客户端复现**：

```bash
JAVA_HOME=F:/java JAVA_TOOL_OPTIONS=-Dmixin.debug.verbose=true ./gradlew runClient --offline
```

verbose 通过环境变量注入游戏 JVM，不改仓库文件；日志出现 `Picked up JAVA_TOOL_OPTIONS` 才证明生效。当前 11 个 Mixin 类预期全部命中、0 apply failed；`MigrationHostTickMixin` 对 4 类宿主各应用一次，因此目标全部加载后是 **14 行 `Mixing`**：

`SlotYAccessor`、`EnergyServiceRequesterReAddMixin`、`InterfaceLogicAccess`、`CraftingBlockEntityDollSidesMixin`、`AdvancedAEPatternUpgradeMixin`、`ExtendedAEPatternUpgradeMixin`、`MigrationHostStateMixin`、`MigrationHostTickMixin`、`FixedBlockEntityRenderersMixin`、`RenderChunkRegionAccess`、`CraftingCPUCalculatorFamilyMixin`。

普通 `simplify_crafting_interface` 是死端点，别拿它当 UI 读数。其他 mod 的可选依赖 `Error loading class` 不记在本模组账上。历史撤 Mixin 的控制组与无 verbose 复跑记录见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。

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

**现成控制组红法**：

- 删掉 CPU 角标覆写 → `ourTiersAnswerTheCraftConfirmTierBadge` 正好 1 条红：“L1 still answers eco's interface default (null)”。
- 短路 tier 注册 → 同一条红在 `getId=-1, byId=null`。
- 量子 1K 退回 1024 → `everyRungFillsToItsOwnBudget` 正好 1 条红：“quantum 1k reports total=1024”。
- 装配室完成条件从 `> 100` 改回 `>= 100` → `GuiHotPathContractTest.aFullProgressBarRemainsVisibleForOneTickBeforeCompletion` 红。
- 恢复隐藏指南入口 / 把 FE 图标改回可选物品 → `unfinishedGuidePagesStayHidden` / `fluxGuideUsesAnAlwaysRegisteredNavigationIcon` 红。

**跑法**：

```bash
./gradlew runGameTestServer
```

- 跑前删 `run-gametest/world`；跑前跑后按命令行数 GAMETEST JVM。Gradle 退出不等于游戏 JVM 退出，残留进程会锁住世界并导致 `AccessDeniedException`。
- 改完文件第一次跑冻结：先确认是否自己的 JVM 残留、杀干净、删世界、重跑；连续两轮仍冻结再查代码。authlib / Mojang 会话网络也会冻，看 `run-gametest/logs/latest.log` 最后一条真实事件。
- `grep -c "@GameTest"` 会多 1，因为 `@GameTestHolder` 也算。
- 往 `run-gametest/mods` 放第三方 jar 前先读它自己的 required 依赖；缺一条 `ae2wtlib` 能打死整台服务器。
- 加载期钩子（`ChunkEvent.Load`、`BE.onReady`、维度进入）的线程行为只能起客户端验，GameTest 全绿不算。
- EMI 是 `compileOnly`，页面没有套件面，只能客户端逐条点开。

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
- **源码编码跟 Gradle daemon 的 JVM，不是 `java.toolchain`**：本仓 toolchain 21，但未设 `compileJava.options.encoding`。用 `JAVA_HOME=F:/jdk17` 起 daemon 会在中文 Windows 上报一批 GBK 不可映射字符；换 `JAVA_HOME=F:/java`（JDK 21，默认 UTF-8）再跑。先确认 daemon 是哪颗 JDK，再动源码。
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

每行只写当前行为、守卫、撤销 / 重开动作。原始字节码推演和历史控制组见 [known-pitfalls-history.md](_internal/history/known-pitfalls-history.md)。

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

| 位置 | 当前行为 | 守卫与撤销条件 |
|---|---|---|
| LDLib2 `UIEvent.button` | `button == 1` 是右键，不是中键；存储盘动作菜单右键打开 | 读上游实际处理哪些值，再对实机；别按 GLFW 编号猜 |
| 装配室压印推导 | 只有 `count == 1` 的压印进材料表；同一产物有两条 1:1 来源整条丢弃 | `processorRecipesDeriveFromInscriberMaterials`。再红先查是否有人把压印改成批量 |
| L1 / EC9 装配室 | L1 只接声明配方且每次一份；EC9 接声明 + 推导并按服务端上限批量。显示格拒绝手写；在途产物只预览不可提取，真实余量优先且可正常取出；进度 `> 100` 完成，标题取宿主方块 | `derivedRecipesRunOnTheEc9Only`、`processorAssemblerRefusesPatternsAboveTheConfiguredBatchCap`、`processorAssemblerBatchCannotOverspend`、`assemblerDeliversFluidJobsIntoTheStorageNetwork`、`assembler_ghost_write`、`processorAssemblerOutputPreviewCannotBeTakenButRemaindersCan`、`GuiHotPathContractTest`。把 `> 100` 改回 `>= 100` 会让满进度条少显示一刻 |
| L1 流体仓标题 | 输入仓由 eco 从方块取标题；输出仓仍由我们覆写 `createUI`，通过公开工厂传自己的键 | `FluidHatchPanelTitleContractTest`。上游补输出仓标题时它红 ⇒ 删覆写，不加第二份兼容代码 |
| 升格驱动延迟迁移 | 40 tick 内主机到远边逐格替换；迁移期逻辑保持 `formed=false` / `cluster=null` 并暂停宿主处理，但 anchor 与完整目标 plan 的方块状态保持 `formed=true`，避免大主机模型与未成型部件混搭。完成后才正常重建一次；背面替换同时在宿主正面投影粒子，完成文案按目标档位着色 | `migrationDriveReplacesFromHostToFarEdgeOverTwoSeconds` 等迁移套件；撤掉 `updateCluster` 守卫正好 6 条最终未成型红。只冻结 moved 清单会让 `rungNineCraftingDriveFillsTheTargetShapeBeforeForming` 在第 1 tick 报目标模型未成型；`MigrationDriveContractTest` 钉正面投影、文案与 L4/L6/L9 颜色 |
| `FixedBlockEntityRenderersMixin` | 保留；标准 `RenderChunkRegion` 路径调用前预检真实 3×3 缓存原点，catch 只兜非标准 getter | 撤销条件在类头，`javap` 可判；跟版必须起客户端。`ECOClientUIBridgeMixin` 已删除，不是现役 |
| L1 一键大宗标记 | 整块功能与配置已删，取向已定：**不做大宗** | 再看到“缺入口”就是抄旧账；不要恢复 `autoMarkBulkCells` |
| L1 存储盘交互 | `HostDiskMenu` 管取出、放入、Shift 转移与占位拒绝；单颗 stack 必须保留传入引用，清空用 `setCellStack(null)` | `panelTakeFollowsTheShiftSplit`、`panelDropSpendsTheHeldCell`。改回无条件 `copyWithCount(1)` 会插入但不扣光标，两条都红 |
| 存储盘 / 矩阵升级卡 | 只由 AE2 `Upgrades` 关联表决定上限。带分区表全族收模糊 / 反转；销毁卡除六只小宗与无限源外全收。扫描谓词用 `ICellWorkbenchItem` + `getConfigInventory != null` | `everyPartitionedCellTakesTheFilterCardsAndVoidSkipsSmallBulk`。控制组：谓词改回 `IBasicECOCellItem` ⇒ 正好 omni 八只红；去掉小宗前缀 ⇒ 正好小宗六只红 |
| 存储主机「配置」 | #156 已接：两条宿主接口 + 面板第五动作，能打开元件工作台 | `ecosWorkbenchLocatorAcceptsOurInstalledCell` 只到 locator；真实窗口仍需客户端读数 |
| ECOP 频道核心升级槽 | UI 必须用 `module.boosterSlot(index)`，让 `mayPlace` 委托 `boosters.isItemValid`；普通 `Slot` 包 `toContainer()` 会绕过过滤器 | `onlyFourWirelessBoostersFillTheBoosterColumn`、`WirelessModuleBoosterDeckTest`。把 `mayPlace` 改成 `return true` ⇒ GameTest 红在“accepted an arbitrary stone” |
| 盈能 ME 箱子矩阵渲染 | 更新包同步矩阵物品 ID；动态 BER 每帧读 synced cell 绘制，不靠邻块更新 / 资源重载。离线供电按节点或缓存判定，`serverTick` 每 tick 刷新，节点销毁后不再改初始化数据 | `clientUpdateCarriesInstalledCellItem`、`networkChannelPriorityAndUnreadyMountWork`、`clientCellRenderingReadsTheSyncedCellEveryFrame`、`chestRegistersItsDynamicCellRendererAndGuidePage`。四个控制组分别红对应断言 |
| EC1 新贴图 | `side.png` / `back.png` 以用户选定的交接稿为权威，不再自动重染成旧蓝灰版本；其余贴图仍严格派生 | `EnergizedMEChestResourceContractTest` 钉 SHA-256、alpha 与绿色色相。只有用户确认的新稿才能改这两张哈希；控制组改坏源蓝像素会红 |
| 通讯核心塔 | 基座、塔身、范围增幅、高效通讯模块暂时隐藏；物品、方块、模型、战利品仍注册以兼容旧存档；GuideME 页也已隐藏 | `communicationTowerModulesStayWithheld`、`unfinishedGuidePagesStayHidden`。恢复时移回 `_removed_sources/` 四份配方、恢复两条 `output.accept`、补回双语指南与 `docs/guides/配方总览.md` |
| 工作站模块卡外观 | `WorkstationPaletteSource` 委托 eco 公共 source；模型用 `neoecoprototype:l1` sprite，共享 sheet 运行期别名到本地 namespace | `ourWorkstationModuleUnlocksOurOwnRecipes`、`shippedAssetReferencesResolve` 检查模型槽、palette、atlas 闭包。不要恢复本地重烤动画副本 |
| GuideME 完成度 | 未完成的解离器 / 通讯核心双语页面与入口均移除；FE 页导航图标用无条件注册的 `simplify_item_storage_cell_1m`，不再用 AppliedFlux-only 物品 | `unfinishedGuidePagesStayHidden`、`fluxGuideUsesAnAlwaysRegisteredNavigationIcon`。页面做好后从 `_removed_sources/` 恢复并删对应隐藏断言；FE 图标可换，但必须保证无 AppliedFlux 时也有模型 |

**已修禁回退项**：

- `KJSPlugin.registerBuilderTypes` 保持无条件注册 + `ChemicalMatrixSupport` / `OmniMatrixSupport`；`storage_matrix` 不绑死 OmniCells。`SimplifyStorageHostBlockEntity.panelRowOf` / `createStorageTypeLines` 的可选引用保持同方法 `isLoaded` 闸。
- L1 高密度能量单元已实现 `ISyncPersistRPCBlockEntity` 并落盘，重进世界不掉电。
- `SimplifyCraftingClusterCalculator` 的私有静态谓词保持 `matchingOwnParallelCore`；与 eco 基底同签名的 `matchingParallelCore` 会触发静态方法遮蔽实例方法。
- 机器 idle power 保持 `ECOPowerProfiles` provider + 两只 tier 覆写。只改 tier 会让 `tier == null` 的机器退回 eco 的 16.0；`addonMachineIdlePowerInventory` 必须逐行等价。
- 计算系统成型定义走 `ECOMultiblockDefinitions` provider，别改回 tier 覆写；否则 `SimplifyComputationDefinition` 会把注册层拖进 `api/`。
- 驱动器缆线渲染走 `ECOComputationModels.registerCableModel(...)`，对应 Mixin 已撤；这条只有客户端能验。

---

## 16. 发布说明与 CHANGELOG 的写法

`CHANGELOG.md` 每节和 GitHub Release 正文都按这个顺序，**一条只说一件事**：

1. **本版重点**：一句话说这一版干了什么正事，可带人话，不带内部计数。
2. **⚠️ 升级前必读**：编号短句，只写玩家会撞上的事实——依赖不升起不来、改名要备份、默认关闭 / 不进世界、机器或配方上限。
3. **新增 / 变更 / 修复 / 移除**：编号一条一事实，可带玩家用得上的“为什么”。
4. **依赖**：硬依赖写版本地板，可选依赖写它卡哪一族内容。

不要写：配方数 / 方块数 / 测试条数等内部统计；版本推演、Mixin 偏移、javap 读数；自我叙事；中英并排；多级嵌套和长段落。`CHANGELOG.md` 单语中文，`README.md` 纯英文，`README_ZH_CN.md` 纯中文。

破坏性内容永远排在“⚠️ 升级前必读”，不要藏进“变更”。

---

## 17. 贴图交接一律进 `贴图工作区/`

- 我生成、导出或交给美术重画的**所有图片**都放进 `贴图工作区/<主题>_<日期>/`，包括面板底图、按钮图集、参考图、比稿、换色预览；不再放桌面。该目录 gitignore，不进仓库也不进 jar。
- 交图同时给尺寸、坐标 / 面映射和色板规格；资源守卫会断言尺寸。美术按同尺寸回稿后，先对照工作区权威文件，再替换 `src/main/resources/assets/neoecoprototype/`，跑守卫并开客户端验收。
- 桌面只作美术自己回稿的临时落点；我主动产出的图不落桌面。
