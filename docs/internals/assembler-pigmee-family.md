# 装配室第三个家族：猪咪处理器装配室

2026-12-31 加入。同日用户三改口径后定案：机器 1 并行、固定 30 秒/份、**无升级列**（17:10 用户第五改口径：GUI 升级面板悬空穿帮——AE2 给带升级槽的机器加宽窗口，我们底图只有 176 宽没有右侧条，索性整个去掉组件；BE 用 `UpgradeInventories.empty()`，菜单零 UPGRADE 槽，`UpgradesPanel` 在 0 槽位时 drawBackgroundLayer 直接 return、面板和「可用升级」标题都不渲染，style JSON 的 upgrades 条目必须保留，`WidgetContainer.add` 对注册名无条件查坐标，缺了开 GUI 就 NPE）；配方 = 周围 8 个猪咪工艺的 `pigmeecraft:pigmee_molecular_assembler` + 中心 1 个绿晶晶格，挂 `mod_loaded pigmeecraft` + `item_exists` 条件；整个猪咪联动家族（便携矩阵、本机）只在 pigmeecraft 加载时注册（`ModRegistration.pigmeeCompatLoaded()`，`ModList.get()` 在 JUnit 里为 null 时安全返回 false——静态初始化期调用它是安全的，类加载发生在 mod 构造期），猪咪矩阵与外壳早于联动、永久注册。**方块标签（needs_stone_tool / mineable）不支持条件，条目常驻**：mod 不在时方块没注册、标签悬空，所以 `everyPlacedBlockIsStonePickaxeGated` 先把 tag 列表 `retainAll(registry)` 再比对。GameTest 环境要跑猪咪系列需把 pigmeecraft jar 与 guideme ≥21.1.22（pigmeecraft 的地板）放进 `run-gametest/mods/`；跳过守卫则直接 `succeed()`。`SimplifyStonecuttingAssemblerBlockEntity` 的 `Family` 枚举从两档变三档：`L1`、`EC9`、`PIGMEE`。方块 id `pigmee_processor_assembler`，与 EC9 共用同一个方块类、BE 类、菜单和 JEI/EMI 类目，差异全在 Family 分支里。JEI/EMI 接线：猪咪机器与 L1 配方集完全相同，所以 JEI `addRecipeCatalyst` 与 EMI `addWorkstation` 都挂 **L1 类目**（`ProcessorAssemblerCategory.TYPE` / EMI `PROCESSOR_ASSEMBLER`），不走 EC9 类目——2026-12-31 用户报「JEI 没注册加工配方」就是这两处催化剂漏了，且两处都包 `pigmeeCompatLoaded()` 闸。

## 三家的数字

| | L1 | EC9 | PIGMEE |
|---|---|---|---|
| 每次 push 份数上限 | 4（`L1_MAX_RUNS_PER_CYCLE`） | 服务器配置 `processorAssemblerMaxRunsPerCycle()` | 1（`PIGMEE_MAX_RUNS_PER_CYCLE`，2026-12-31 用户定案从 2 收到 1） |
| 产出 | 按实际份数 | 按实际份数 | 按实际份数（上限 1 后无「两份吃一份」的余量，payout 压缩逻辑已删） |
| 加速卡槽位 | 5 | 6 | **0**（升级库存 `UpgradeInventories.empty()`，插不了任何卡） |
| 周期速度 | AE2 曲线 × 1/3 | AE2 原速 | **自有时钟：固定 30 秒/份（600 刻）**，`pigmeeProgressPerTick()` = 100/600，每 tick 固定抽 10 AE（`PIGMEE_POWER_PER_TICK`） |
| 配方集 | 非 `ec9_processor_assembler/` 目录 | 加 EC9 目录 | 与 L1 相同（`resolve(level, pattern, false)`） |

坑（2026-12-31 用户实机抓出）：AE2 `userPower(ticks, rate, tax)` 返回的是**实际抽到的 AE 量**（满功率 = ticks×rate÷tax，反编译即 `extractAEPower(ticks*rate*tax)/tax`），不是刻数。第一版猪咪分支把它当刻数直接乘 `pigmeeProgressPerTick`（100/(秒×20)），实际进度 = ticks×10×0.25，一个周期只有 40 刻 = 2 秒，十倍速。正确写法是先把抽电量除回 rate 得到 poweredTicks 再乘进度：`userPower(...) / PIGMEE_POWER_PER_TICK`，这样断电时 poweredTicks 按比例缩水、进度同步停摆，与其他两家同一语义；守卫在 `PigmeeProcessorAssemblerTest` 钉住源码里必须先除后乘（常量被 javac 内联，字节码查不到字段名，只能查源码文本）。

## 注册清单（新机型容易漏的簿记）

一个装配室机型要挂八处，漏任何一处都在实机上炸或隐形：

1. `ModRegistration`：BLOCK、ITEM（`coloredName` 猪咪粉 `NAME_THEME_PIGMEE = 0xFFFF55FF`）、BE 类型（照 `registerEc9AssemblerBe` 的写法，supplier lambda 里才解引用 `PIGMEE_ASSEMBLER_BE.get()`）——三家 BOOKKEEPING 的调用点（setBlockEntity / registerBlockEntityItem / 创造栏 / 能力注册 / 客户端 TESR）全包 `pigmeeCompatLoaded()` 闸。
2. **`asEntityBlock(PIGMEE_ASSEMBLER_BLOCK).setBlockEntity(...)`**——AE2 的 `AEBaseEntityBlock` 靠这个把方块和 BE 类型绑起来，漏了它方块放下去 `newBlockEntity` 直接 NPE（`blockEntityType is null`），GameTest 里表现为放方块就崩。EC9 的绑定在 `ModRegistration` 第 2786 行附近，新机型照抄。
3. `NeoECOPrototype`：`AECapabilities.CRAFTING_MACHINE` 注册 + `registerNodeHost`，漏了后者机器对电缆隐形。
4. `AEBaseBlockEntity.registerBlockEntityItem(PIGMEE_ASSEMBLER_BE, item)`——拾取/BE↔物品映射。
5. 创造栏 `output.accept(...)`。
6. 客户端 `registerBlockEntityRenderer(..., SimplifyAssemblerTESR::new)`，动画直接复用。
7. `data/minecraft/tags/block/needs_stone_tool.json` + `mineable/pickaxe.json`——`everyPlacedBlockIsStonePickaxeGated` 会扫描注册表逐块比对，新方块不进标签直接红。
8. blockstate / 模型 / 物品模型 / 战利品表 / 语言文件 / 合成配方。

## 贴图与模型

猪咪工艺的 `pigmee_molecular_assembler` 模型就是继承 AE2 `block/molecular_assembler` 换底图，我们的做法相同：`models/block/pigmee_processor_assembler.json` 只写 `parent: neoecoprototype:block/stonecutting_assembler` + 换 `base`/`particle` 两张贴图（继承会带来 L1 的全部 elements），贴图 `block/machines/assembler/pigmee_processor_assembler.png` 是 pigmeecraft 贴图的原样拷贝（作者授权放行，THIRD_PARTY_NOTICES 已记）。TESR 动画的灯层仍用 AE2 自己的 `MolecularAssemblerRenderer.LIGHTS_MODEL`，三家装配室共用，灯不带猪咪配色。

## 测试坑：常量字段在字节码里没有名字

`PIGMEE_UPGRADE_SLOTS` 是 `public static final int` 且初始化为编译期常量 2，javac 会把它**内联**进调用点——ASM 扫构造函数找不到 `PIGMEE_UPGRADE_SLOTS` 的字段引用，只能查到数字。所以「构造函数用了两格槽位」这条断言查源码文本（`family == Family.PIGMEE ? PIGMEE_UPGRADE_SLOTS`），`PIGMEE_ASSEMBLER_ITEM`（Supplier，非常量）才查字节码。

## 守卫

- `PigmeeProcessorAssemblerTest`（单测）：份数上限 1/拒 2、固定 30 秒周期与固定 10 AE/tick、升级库存为空（PIGMEE_UPGRADE_SLOTS 常量已删）、构造函数接线、配方（8×猪咪装配室 + 绿晶晶格 + `mod_loaded pigmeecraft` + `item_exists`）、blockstate/模型/贴图/战利品表/双语言条目。
- GameTest `pigmeeAssemblerTakesTwoRunsAndRefusesThree`：实机 push 2 份配方（shipped 的 snowball 配方，4 雪块→16 雪球每份）整批接受，3 份整批拒绝且不消耗任何材料。
