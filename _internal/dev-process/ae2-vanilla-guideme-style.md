# AE2 原版 GuideME：从 125 页里拆出来的写法

来源就是项目里锁着的 `libs/ae2-19.2.17.jar`（SHA-256 `460d779a0609b81409907d9956de8f6f70a1b0912257e3e5c3c7e75ac9630e95`），把 `assets/ae2/ae2guide/` 整棵解到 `参考模组指南/07_ae2_vanilla_19.2.17/`：125 个 md、163 个资源（110 个 `.snbt` 结构、15 个方块结构、37 张图、1 张 logo）。这个 jar 里只有英文页，没有中文页；GuideME 的本地化是 `_<lang>/` 同名目录加缺页回退，和我们 `_zh_cn/` 的做法同源。语法部分我按本机锁的 GuideME **21.1.1** 字节码核过，官网 authoring 文档是 main 分支，比这个版本新，后面单列了不能照抄的部分。

## 目录本身就是教程顺序

根目录只有三页：`index.md` 位置 0、`getting-started.md` 位置 10、`tips-and-tricks.md` 位置 20。往下是 `ae2-mechanics/`（索引 30）、`example-setups/`（索引 40）、`items-blocks-machines/`（索引 50）。全部 125 页的 `parent` 只指向三个索引页，侧栏就两层：根 → mechanics / setups / items → 具体页。GuideME 文档也直说侧栏只显示两层，深层树在窄栏里难用。AE2 的选择是宁可把 86 个物品页平铺在第三层，也不做四层目录。

物品索引不手写目录，靠 frontmatter 生成：

```markdown
---
navigation:
  title: Items, Blocks, and Machines
  position: 50
---

# Items, Blocks, and Machines

A list of stuff in the mod for other pages to link to, and a description of their function.

## Misc. Ingredients and Blocks

<CategoryIndex category="misc ingredients blocks" />
```

五类分别是 `misc ingredients blocks`（26 页）、`network infrastructure`（13）、`devices`（18）、`machines`（8）、`tools`（21），共 85 页认领。位置号按百位分组：`010` 原料、`110` 网络设施、`210`/`220` 设备、`310` 机器、`410` 工具；同类里按十位排。两个机制/实例索引页只有标题加 `<SubPages />`，子页自动进列表，按 position 排。

这套结构真正省事的地方是加页不用改索引，分类和导航是两条正交的轴：导航决定侧栏挂哪，category 决定物品索引里落哪组。`item_ids`（84 页有）是第三条轴，把物品 id 指到"讲它的那一页"，`<ItemLink id="..."/>` 的点击目标和配方槽里的可点物品名都靠它解析。我们现在的首页是手写的 15 行表格，换内容要手改表格；规模到 40 页以上就会跟 AE2 一样需要生成式索引，19 页还撑得住。

## 四种页型，篇幅差得很大

| 页型 | 页数 | 每页词数中位 | 主要手段 |
|---|---:|---:|---|
| 根页（首页 / 入门 / 技巧） | 3 | 324 | 目录、入门步骤、短清单 |
| 机制页 | 15 | 538 | 比喻、规则、反例场景、配置表 |
| 实例页 | 21 | 508 | 编号步骤 + 带标注的 3D 场景 |
| 物品 / 方块页 | 86 | 128 | 首屏图、两三句作用、状态演示、配方 |

全站 42,345 词，但真正长的只有机制页和实例页。物品页中位 128 词，很多只有图加一段话。全站只有 **10 张表**（95 行），而且几乎全是数字对比——`storage_cells.md` 的 1 种 / 63 种类型容量表、`channels.md` 的频道模式表。`tips-and-tricks.md` 一整页就是 13 条无序列表，没有表格。

这个对比对我们有意义：本项目 19 页 8,410 词里有 **24 张表**，比 AE2 125 页加起来还多。不是表多就错——我们的页要交代 tier 数字、FE/AE 速率、配方成分，表格合适——但 AE2 把"空间关系"和"操作步骤"交给场景与编号列表，把表格留给纯数字。我们的多方块页（computation_system、crafting_system、ae2_cpu_blocks）现在主要靠文字加方块图，这一层还没有补上。

## 物品页的固定骨架

AE2 的 `energy_cells.md` 是标准形状，顺序基本不动：

```markdown
---
navigation:
  parent: items-blocks-machines/items-blocks-machines-index.md
  title: Energy Cells
  icon: energy_cell
  position: 110
categories:
- network infrastructure
item_ids:
- ae2:energy_cell
- ae2:dense_energy_cell
- ae2:creative_energy_cell
---

# Energy Cells

<Row gap="20">
  <BlockImage id="energy_cell" scale="8" p:fullness="4" />
  ...
</Row>

Energy cells give a network more [energy](../ae2-mechanics/energy.md) storage. ...

## Fill Bars
...
## Recipes

<Row>
  <RecipeFor id="energy_cell" />
  <RecipeFor id="dense_energy_cell" />
</Row>
```

首屏一排方块图（scale 4 或 8），接着一两句话说明"它是什么、放哪、解决什么"，然后才是状态演示和小节，配方压在最后。状态不是截图，是同一个方块渲染多次改 `p:` 属性：`p:fullness="0..4"` 画出五格电量条，`p:powered`、`p:state` 同理。多方块页先上 `<GameScene zoom="4" background="transparent">` 加 `<ImportStructure src="...snbt" />`，再排组件图：`crafting_cpu_multiblock.md` 就是场景 → 四种组件 Row → "CPU 管理合成请求"两句话 → 一条硬规则（"Each crafting CPU handles 1 request or job"）→ Construction → 每个组件一节（图 + 一句话 + `<RecipeFor />`）。

两种配方标签的分工要分清：全站 217 个 `<RecipeFor id="物品id" />`（按结果找第一条配方），只有 30 个 `<Recipe id="配方id" />`（点名具体配方路径，如 `network/cells/item_storage_cell_1k_storage`，用来展示升级配方而不是普通合成）。我们 16 个 `RecipeFor` 全是结果配方，没有用到 `Recipe`；哪天要展示"升级前后"就得用后者。

## 机制页靠比喻起手，不靠定义起手

`channels.md` 开头不说频道是什么，先说"把它想成 USB 线：电脑端口有限，一束 8 根线，用掉一根后面就没了"，再给 8 / 32 的容量、1⁄128 AE/t 每节点的代价，然后才进 Channel Routing、Ad-Hoc Networks、Design。中间插一句全大写加粗：**CHANNELS HAVE NOTHING TO DO WITH CABLE COLOR**。后面给坏例子（编号 1–7 数频道怎么被吃掉）、好例子（树形结构 + 标注），最后才是配置表。

这套顺序是"心智模型 → 数值 → 规则 → 反例 → 配置"，不是"定义 → 属性列表"。`getting-started.md` 的语气更松：列完第一台 ME 系统的材料后直接编号 "Place the drive down … Profit … Bask in your ultimate power"，把自动化 processor 的活写成 `"left as an exercise for the reader"` 并链到实例页。英文原版没有我们文档里常见的"注意：""规则一条一句"那套套话，划重点靠加粗整句和玩笑，不靠提示框标签。

## 实例页是编号步骤配标注场景

21 个实例页写了 82 行编号步骤、用了 29 个 GameScene。`processor-automation.md` 的路数：先说"有很多办法，这只是其中一种"和适用范围，贴一张流程 PNG，再声明前提（用了 pattern provider，所以要并进自动合成；想单机跑就把 provider 换成桶）。然后一个 `<GameScene>` 里塞 20 个 `<BoxAnnotation>`，每个写 `(1) Pattern Provider: ...` 配 `min`/`max` 坐标，注释里还能嵌 `<Row>` 放配方截图和 `<ItemImage>` 放零件——场景本身就是配置清单。最后 "Configurations" 列表按编号复述物品和卡片数量。

场景里的颜色有固定读法：`#33ff33` 绿表示通、`#ff3333` 红表示断、`#dddddd` 灰框放说明文字，`alwaysOnTop={true}` 防止被方块挡住。坐标是方块世界坐标（`"1 .4 .7"` 这种可以省略前导 0），`thickness` 按 0.05 / 0.1 / 0.2 / 0.4 分粗细表达通道容量。`interactive={true}` 的 43 个场景能拖动旋转，首页还专门用 plus/minus 两张小图教玩家怎么操作。这些数字不是模板要求，是原版实际量到的用法。

## 标签词汇表按 21.1.1 锁

`guideme.internal.extensions.DefaultExtensions` 是这个版本注册的全部默认标签，AE2 另加一个 `ae2:ConfigValue`（`name` 属性，值表里有 `crystalResonanceGeneratorRate`）和 `RecipeTypeContributions` 里的 charger / inscriber / transform 三种配方渲染；`PartAnnotationStrategy` 是场景里点线缆部件时的隐式标注，不是页面标签。

| 用途 | 标签 | AE2 实际次数 | 需要注意的属性 |
|---|---|---:|---|
| 物品名 + 悬停 + 跳页 | `ItemLink` | 728 | `id` 可省命名空间；跳页靠 `item_ids` |
| 结果配方 / 指定配方 | `RecipeFor` / `Recipe` | 217 / 30 | `Recipe` 的 id 是配方路径 |
| 渲染物品 / 方块 | `ItemImage` / `BlockImage` | 189 / 71 | `scale`、`p:<方块状态>`（fullness / powered / state） |
| 布局 | `Row` / `Column` | 118 / 15 | `gap`、`alignItems`、`fullWidth` |
| 物品陈列 | `ItemGrid` + `ItemIcon` | 1 + 4 | 只用在入门页的四张压模 |
| 自动生成目录 | `CategoryIndex` / `SubPages` | 5 / 2 | `category` / `id`、`icons`、`alphabetical` |
| 3D 场景 | `GameScene` + `ImportStructure` + `IsometricCamera` | 139 / 139 / 117 | `zoom`、`background`、`interactive`；`src` 走相对 `.snbt`；`yaw` / `pitch` |
| 场景标注 | `BoxAnnotation` / `LineAnnotation` / `DiamondAnnotation` | 196 / 64 / 46 | `min` / `max`、`from` / `to`、`pos`、`color`、`alwaysOnTop`、`thickness` |
| 杂项 | `FloatingImage` / `Color` / `CommandLink` / `div` / `a` / `br` | 少量 | 命令必须以 `/` 开头 |

官方 main 分支文档里还有 `IfMod`、`KeyBind`、`PlayerName`、`BlockAnnotationTemplate`、`RemoveBlocks`、导航的 `max_depth`、`ItemLink` 的 `optional` / `fallbackText`。这些在 21.1.1 的 jar 里一个都找不到——写我们这个版本的页不要抄。反过来，AE2 自己用了 `META-INF/services/guideme.compiler.tags.RecipeTypeMappingSupplier` 接特殊配方类型，我们没有自定义配方类型，也就没有这条需求。

顺手记几个原版的错，别当规范抄：`index.md` 有两个一模一样的 `# What is Applied Energistics 2?`；`getting-started.md` 有 "Getting The Initial Materials)" 这种多出来的括号和 "Its pronounced"；`tips-and-tricks.md` 把"场景能缩放旋转"重复写了三遍；`spatial_io_port.md` 的 `categories` 写成 `- devices `（尾部空格），`CategoryIndex category="devices"` 按精确字符串查，这一页其实掉出了索引。

## 对我们 19 页的具体用法

- 概念页（storage_system / computation_system / crafting_system）按"先用什么比喻 → 数字从哪来 → 玩家下一步做什么"重排。现有页数字很全，但数字在段落之前，读者先看见 4 MiB / 32 线程再看见"这是 AE2 CPU 的 L1 版"。
- 每个物品页的 `id` 用全限定名（`neoecoprototype:` / `ae2:` / `neoecoae:`）这点我们和 AE2 不同但是对的——我们默认命名空间是 neoecoprototype，跨模组引用必须写全。继续保留。
- 加 `<ItemLink>` 前先查 `item_ids` 认领集合。AE2 84 页认领物品换来 728 个可点名字；我们 16 页认领、只用了 24 个 ItemLink，大量物品名还是裸文本。补的时候不要抢别的页已认领的 id，现有 GuideContract 测试在钉这个集合。
- 多方块和接口位置关系值得补 `.snbt`：我们已有 5 个 GameScene，够验证工具链，但 computation_system 和 crafting_system 这些真正需要看摆法的页还没有。做之前先确认 `_zh_cn` 同名页的资产路径也能解析——图片和结构资源同样走语言目录回退。
- 首页现在的手写表格把 15 个页平铺，没有分类；如果后面拆成三组（存储 / 计算 / 合成），可以照 AE2 用 `categories` + `CategoryIndex`，不必手改首页。改 frontmatter 前先看守卫断言了哪些 `parent` / `position`，别把导航树改红。

语料提取那轮没动页面。当晚只修了四处图文指代和英文页一个空标题，提交 `d59c4f142`。

## 玩家反馈把标准钉死了：先搭、再用、后查参数

12-10 群里那场讨论比任何写作指南都直接（下面略去昵称）。原话是"用 AI 写指南是一场灾难，分不清主次信息，天天写大作文""啥都一股脑倒给玩家，技术性信息也塞，公式也塞""看到满屏幕字我没关掉手册都算三好学生"。有人从 AQS 进 ECOP 手册，看到大作文找不到重点，退回去看 ECO 本体，还是大作文，最后出门看视频教程——这是玩家用脚投的票，不是审美偏好。

几条具体口径被反复强调："手册一定要多，但是要少"；"先写重要的，比如我第一次玩首先需要知道机器怎么搭，其次是它的功能，再是参数，最后再写各种梗（如果梗很短可以暗字写开头）"；"公式表格尽量少"；"加图可以是配方，可以是结构，也可以是物品贴图"；"一页文字不超过一半，密度过高就加图"；"我主管感受是看到大量表格就难受"。还有一条直接否掉了我们原先的参照物："以 ECO 为标准那完蛋了，建议以 AE 本体为标准"。这跟上面拆出来的语料对上了：AE2 125 页只有 10 张表，实例页先给编号步骤和带标注的场景，参数表压在后面；eco 爱用大表，照它写就是把玩家往外推。

按这套尺子量我们自己的 19 页，难看的地方很集中：

| 页 | 词数 | 表 | 视觉元素 | 搭建步骤在第几行 | 技术/参数词计数 |
|---|---:|---:|---:|---:|---:|
| crafting_system | 967 | 2 | 2 | 49 | 42 |
| processor_assembler | 929 | 3 | 4 | 没有 | 17 |
| singularity_cell | 791 | 3 | 2 | 没有 | 22 |
| storage_system | 738 | 2 | 1 | 28 | 17 |
| matrix_types | 727 | 2 | 0 | 没有 | 15 |
| computation_system | 573 | 3 | 3 | 26 | 27 |
| small_bulk_matrices | 514 | 2 | 0 | 没有 | 0 |
| subsystem_channel_module | 441 | 1 | 1 | 16 | 7 |

全站 24 张表 / 19 页 = 1.26 张每页，AE2 是 0.08 张每页，差 16 倍。六页一个视觉元素都没有：`matrix_types`、`small_bulk_matrices`、`index`、`flux_storage`、`energized_me_chest`、`kubejs`（后两页一个是纯文本柜子说明，一个是给脚本作者看的，可以商量）。`crafting_system` 967 词只有 2 个视觉元素，搭建步骤在第 49 行；玩家前 48 行读到的是定义、1/8、32 线程、352/1056 这种数字，正好是反馈里说的"重点在哪"。

最该拿掉的是开发性信息。`crafting_system.md` 现在有一句："How long a batch takes is eco's arithmetic too, not a number we set: it reads the slack between the machine's thread pool and its batch depth, in 5% steps, and active cooling caps that result by the coolant's own tier"。玩家要的是"开超频要配水冷，水冷下每批 4 tick 而不是 2 tick"，不是 eco 内部按 5% 步进算 slack。表格里那句"eco adds the tier's overclock bonus to the base rather than swapping it (16 + 32), so never read the second number as 32 instead of 16"也是开发口吻——它防的是文档作者读错，不是玩家。这类东西该进 `_internal/implementation/crafting-cpu-extensions.md`，页面里留一条链接就够。`storage_system.md` 的英文 Parts 表有五列（部件/容纳/作用/空闲耗电/缺席代价），中文页被用户自己削成两列只留耗电——用户对中文页的改动方向正好和群里的口径一致，英文页该照这个收。

真要按反馈改，顺序应该是这样：

先把 `crafting_system` 和 `computation_system` 的两屏大作文拆开。首屏放场景和六步搭建，紧接着一句"它是干什么的"，然后只留三个数字（L1 档、16/48、耗电 1/8），公式和 5% 步进挪到 internals 链接。梗如果加，就一句话压在开头，不要单开一节。

然后处理 `storage_system`：英文 Parts 表按中文版削到两列，搭建步骤提到 Parts 之前。

`matrix_types` 和 `small_bulk_matrices` 别一上来甩容量表，先给"我要存什么 → 选哪一族"的决策清单，再给配方或物品贴图，容量表留到最后当查表用。

首页那张 15 行表格换成按子系统分组的链接列表，或者干脆上 `<SubPages />` + `categories`，让导航树替我们排。

最后才是补梗和润色。群里说得很清楚：AI 适合检查错别字、语法、翻译，不适合从头写手册。这轮研究也只是把尺子和问题量出来，页面正文没跟着改；真动手改页时按上面的顺序来，别反过来先润色。

改的时候有两条硬边界：`item_ids` 的认领集合和 `parent` / `position` 都钉着守卫，动之前先看 `WirelessModuleGuideChipTest`、`GuiHotPathContractTest` 和 `shippedAssetReferencesResolve`；中英两页必须一起改，改完跑同一套 JUnit 和 GameTest。
