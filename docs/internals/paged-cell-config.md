# 元件分区标记翻页（n×63）的落点与守卫

2026-12-31 用户要「元件工作台翻页标记：只能标 63 种，我们 n×63」。定案：**只我们机器里翻页**（自建菜单，不动 AE2 原屏），**我们的可编辑元件全上**（实际核算后真正需要的只有 `SimplifyStorageCellItem` 家族）。

## 63 的两个源头

- **元件侧**：eco `ECOStorageCellItem.getConfigInventory` 走 AE2 `CellConfig.create(keyTypes, stack)`，构造器前置 `checkArgument` 硬卡 1..63 槽。AE2 独立元件工作台的编辑栏也是构造器 `bipush 63` 的 `GenericStackInv`。
- **工作台侧**：AE2 `CellWorkbenchScreen` 的 CONFIG 语义按 9 列网格排（`BREAK_AFTER_9COLS`），槽位数由菜单决定，背景图 `ae2:textures/guis/cellworkbench.png` 176×253 没有翻页 UI。

真正卡容量的是元件侧：`ECOStorageCell` 建分区表走 `getConfigInventory().keySet()`，尺寸无关。所以元件侧放大是充分条件，工作台侧只需要一个分页编辑入口。

## 谁真的需要放大

可编辑元件（`isEditable` 默认 = `getConfigInventory(stack).size() > 0`）里：

- `SimplifyStorageCellItem` 家族（L1 五档 256 类型 + 猪咪继承）：**需要**，覆写后 5 页 315 槽。
- 小宗族 3/10 类型、化学 25 类型（`ECOChemicalStorageCellItem` 链）：**不碰 63**，保持各自的自建配置栏，不要为了统一改它们的持久化。
- 混凝土/奇点/beyond：`isEditable=false`（固定无限源/外部网络存储），无分区概念。

覆写就一处：`SimplifyStorageCellItem.getConfigInventory` → `PagedCellConfigs.pagedInventory(stack, getKeyTypes(), totalTypes)`。

## 持久化与迁移为什么是零成本

`CellConfig$Holder` 的读写就是 `AEComponents.STORAGE_CELL_CONFIG_INV`（`List<GenericStack>`）配 `readFromList`/`toList`。我们的翻页栏用同一个组件同一对方法，所以旧元件的 ≤63 条标记在第一次读取时自然落进第 0 页，**不需要迁移代码**；新写入的列表更长，格式不变。省掉一切转换逻辑的前提是别换组件——谁想把存储换到 CustomData 里，先写迁移再加。

## AE2 原版工作台仍可用，但要一个守卫

元件侧放大后，把元件放进 AE2 独立工作台：`CellWorkbenchBlockEntity.copy` 在 `min(a,b)` 之外会把较大一方的剩余槽**清成 null**。方向 `copy(工作台 63 → 元件 315)` 会静默抹掉第 64..315 槽的所有标记——用户在原版工作台里随手一改，两百多个标记没了。

守卫是 `WorkbenchPagedTailGuardMixin`：`@WrapOperation` 挂 `copy` 里 `setStack` 的 **ordinal=1**（尾清循环那个调用点），目标尺寸 >63 时跳过清空。小元件（小宗族 3 槽）换进工作台时的旧清空语义原样保留——那是清理陈旧标记的正道，控制组测试钉住它。撤销条件在类头：`javap -c copy` 里第二个 `setStack` 调用点消失或 AE2 原生支持翻页，就删。

反方向 `copy(元件 315 → 工作台 63)` 永远不进尾清循环（315 > 63），原版工作台继续可编辑第 0 页。

## 我们机器里的翻页菜单

`PagedCellConfigMenu` + `client/PagedCellConfigScreen` + `screens/paged_cell_config.json`：

- **入口**：两个 host BE（存储主机、盈能 ME 箱子）覆写 eco `IECOConfigurableCellHost.openCellConfiguration`，按 eco 自己的判据（`StorageCellWorkbench.lambda$drive$0`：不 removed、pos 相等、installation id 相等）解析驱动后调 `PagedCellConfigMenu.open(player, drive)`。
- **注册**：vanilla `MenuType` 走自家 `MENU_TYPES` DeferredRegister，不用的原因写进注释——AE2 `MenuTypeBuilder` 按单一 host 类键控，这里 host 是两类驱动 BE。**cast 到 `net.neoforged.neoforge.network.IContainerFactory` 必须保留**：`MenuType` 构造器收的是两参 `MenuSupplier`，只有同时实现了这个接口的工厂才能在客户端收到 extraData 缓冲（drivePos + installation UUID）。
- **页结构**：63 槽 `GenericStackInv` 页缓冲 + `CellPartitionSlot`（`isPartitionSlotEnabled` 恒 true，细胞钉在驱动里，AE2 的 copy-mode 概念无意义）；缓冲 changeListener 直接写穿进大栏 `page*63` 偏移处，大栏 changeListener 存组件——**编辑即持久化**，不等关界面。加载页时 `endBatchSuppressed` 防回环。
- **分区引擎刷新**：只在翻页、显式动作、`removed` 时 `reloadCellConfiguration()`，照抄 eco 自己 flushConfiguration 的时机。
- **partition/clear/fuzzy**：partition 照 AE2 语义（元件现有内容 → 全栏顺序填满），clear 清全栏，fuzzy 写元件的 `STORAGE_CELL_FUZZY_MODE` 组件。
- **背景图直接引用 `ae2:` 命名空间**——我们的 screens JSON 引 ae2 贴图是既有惯例（processor_assembler.json 的 toolbox 就这么引的），§11 只禁 `neoecoae:`。标题行动态拼「页 x/y · 已标记 n」，因为背景图 253 高里网格贴着物品栏，没有多余横排放状态文字。
- 元件显示槽（右上是 AE2 原工作台元件槽位）用 `addClientSideSlot` + `DisabledSlot`：纯展示，细胞在驱动里编辑。

## 守卫

- `pagedPartitionMarksBeyondSixtyThreeGateInserts`：315 槽 + 100 标记 + 引擎插入门控（第 101 种拒、第 1 种收）。
- `legacySixtyThreeSlotMarksSurviveThePagedInventory`：旧 63 格组件直读不丢标记。
- `workbenchCopyKeepsThePagedTail`：尾清守卫 + 小元件旧语义控制组。
- `pagedMenuWritesThroughAndSwitchesPages`（盈能箱子测试类）：菜单 5 页、页 0 写穿到活栈、翻页读第 1 窗、引擎按菜单写入的标记门控。

跟版复查三条 javap：`CellWorkbenchBlockEntity.copy`（ordinal=1 调用点仍在）、`CellConfig.create` 的 1..63 前置、`ECOStorageCell.getConfigInventory` 仍委托 `item.getConfigInventory(stack)`。哪条断了就 revisit 对应环节。

## 已知边界

- AE2 独立工作台对翻页元件只显示第 0 页（这是「只我们机器里翻页」决策的固有范围），且靠守卫保证它编辑不毁尾部数据。
- 菜单没做升级卡槽位——fuzzy 卡还能在 AE2 原版工作台装（那里对第 0 页编辑是安全的）；真要在翻页界面里插卡，得给菜单加 `OptionalRestrictedInputSlot` 组，跟版时按需求再开。
- 两个玩家同时开同一个元件的配置菜单没有互斥（eco 的 virtual workbench 有 viewer UUID 校验），写穿语义是后写者覆盖单槽，不会炸，但没有互斥提示。

## 客户端解析只认坐标，不比对 installation（2027-01-01 实机三炸后定案）

第三次实机断线：`Cannot invoke ... isClientSide() because "menu" is null`。链条是 NeoForge
`ClientPayloadHandler.createMenuScreen` 拿 `menuType.create(...)` 的返回值不判空直接喂屏幕构造器，
而我们的 `clientFactory` 在驱动定位失败时返回 null。定位失败的原因：installation id（箱子
`cellInteractionId`、驱动 `panelInteractionId`）都是服务端随机 UUID，**没有 @DescSynced，
客户端每次都是另一个随机值**，`installation.equals(...)` 永远 false。

eco 的口径（`StorageCellWorkbench.isValidFor` 字节码）：客户端 `isClientSide` 直接返回 true，
id 比对只发生在服务端（`lambda$drive$0`，配合他们自家同步过的 id）。我们对齐：
`readClientDrive` 只按 BlockPos 找 BE 判 instanceof，UUID 读出来丢弃；防换驱动/防陈旧的校验
全部留在服务端（`open` 与两个 host 覆写比对真实 id，页写回全部走服务端 action 再摸一次驱动）。

附带教训：给 `MenuType` 造自定义 `IContainerFactory` 时，工厂**不许返回 null**——NeoForge
的 advanced open screen 路径不判空，null 会变成客户端 NPE 断线而不是一个"打不开"。

## 对齐 eco 工作台的第二批控件（2027-01-01 用户定案）

用户对照 eco 的虚拟工作台截图定了四项，全部落实：

1. **★ 导入 JEI 收藏**：eco 有公开复用类 `cn.dancingsnow.neoecoae.integration.jei.JeiBookmarkAccess`
   （`isAvailable()` / `bookmarkedKeys()`，含 EMI 回退），客户端直接调它收集收藏，不复用它的
   `ECOImportJeiBookmarksC2SPacket`——那个包的服务端处理器 hard-cast `CellWorkbenchMenu`，我们
   菜单不是它。自建 `ImportJeiBookmarksPayload(containerId, List<AEKey>)`（AEKey.writeKey/readKey，
   256 上限），服务端校验 `containerMenu instanceof PagedCellConfigMenu && containerId 相同 &&
   stillValid` 后 `importKeys`：顺序写入 cellConfig、按 typeCapacity 截断、loadPage(0) + reload。
   按钮是 18×18 原生 Button，画 `WidgetAtlas.JEI_STAR`（统一 GUI 组件图集
   `textures/gui/widget/widgets.png` 中的 16×16 上托盘箭头，与 eco JeiBookmarkButton 同款像素），
   JEI 不在场不创建。
2. **升级卡槽**：eco 元件的升级栏就是 `UpgradeInventories.forItem(stack, 4)`。菜单用三参重载
   `forItem(stack, 4, this::onUpgradesChanged)` 拿到组件背书、写穿活栈的升级栏，回调里
   `drive.reloadCellConfiguration()`（装模糊卡必须让细胞引擎重读）。槽位
   `OptionalRestrictedInputSlot(UPGRADES, upgrades, this, i, i, inv)` 挂 `SlotSemantics.UPGRADE`，
   屏幕 `widgets.add("upgrades", new UpgradesPanel(slots))` + JSON widget
   `"upgrades": {right:2, top:0}`——AE2 UpgradeableScreen 同款布局链。
3. **按容量截断槽位**：AE2 的钩子是 `CellPartitionSlot.isSlotEnabled()` → 委托
   `IPartitionSlotHost.isPartitionSlotEnabled(index)`，`AppEngSlot.isActive() = isSlotEnabled() &&
   active` 同时管渲染和交互。菜单按 `currentPage*63 + index < typeCapacity()`（元件
   `getTotalTypes()`）放行，256 类型第 5 页只剩 4 个格子方块，其余留背景——与 eco 小容量元件的
   观感一致。
4. **复制模式**：AE2 原件 `ToggleButton(COPY_MODE_ON/OFF, GuiText.CopyMode/CopyModeDesc)`（文案
   直接吃 AE2 中文翻译），状态 `@GuiSync(5)`，语义落在 `broadcastChanges` 的换元件检测上：
   `drive.getCellStack()` 身份变了就重绑 cellStack/cellConfig/upgrades/pageCount，CLEAR_ON_REMOVE
   清编辑视图，KEEP_ON_REMOVE 保留供下一颗元件续用。

工具条最终顺序：帮助(自动) → 上一页 → 下一页 → 分区(COG) → 清空(CLOSE) → 复制模式 → 模糊(装卡才显示) → ★(装 JEI 才显示)。

## 升级卡条空着的根因（2027-01-01 实机）

升级卡槽画出来了但什么卡都放不进、也不显示可用卡——AE2 的 `Upgrades` 注册表**按 Item 实例**
记兼容卡：eco 在 common setup 用 `OptionalCellUpgrades.register` 给**它自己的元件 Item 实例**
注册 FUZZY/INVERTER/VOID 卡各 1 张（分组 GuiText.StorageCells）。我们的元件是新 Item 实例，
什么都没注册 → `RestrictedInputSlot.UPGRADES` 拒收、`getTooltipLinesForMachine` 返回空。
照抄 eco 的口径在自己的 commonSetup `enqueueWork` 里给 11 个可编辑元件（物品 5 + 流体 5 + 猪咪）
注册同三张卡。屏幕侧 `UpgradesPanel` 换成带 `Supplier<List<Component>>` 的构造器，喂
`GuiText.CompatibleUpgrades + getTooltipLinesForMachine(item)`——UpgradeableScreen 同款
「可用升级」悬停列表。

工具条按钮核对：⇲ 卡片箭头图标 = AE2 COPY_MODE_OFF（复制模式，可见），`WidgetAtlas.JEI_STAR` 是
上托盘箭头 ↑（★ 按钮贴图，与复制模式长得像但不同）。悬停提示框会盖住按钮图标。

## ★ 按钮不可见的根因：blit 的 z 层级（2027-01-01 二次实机）

 NeoForge 给 GuiGraphics 加了一个 blit 重载 `(RL, int x, int y, int z, float u, float v, int w, int h, int texW, int texH)`
（IIIFFIIII——三个 int 是 x/y/**z**，两个 float 是 uv），原版 9 int 重载里第 3 个 int 是 u。
我第一次写 `blit(ICON, x+1, y+1, 0, 0, 16, 16, 16, 16)` 走的是 float 版（z=0），图标被压在
toolbar strip 背景精灵之下；eco 的 JeiBookmarkButton 用 `z=200` 画图标、`ECOIcon` 工具条背景
`z=100`，压在条带之上。照抄：16×16 按钮（eco 同款）、`ECOIcon.TOOLBAR_BUTTON_BACKGROUND/_HOVER/
_FOCUS` 复用（eco 公开主题类）、图标收进统一 GUI 组件图集 `textures/gui/widget/widgets.png` 的
`WidgetAtlas.JEI_STAR` 格位（后续自绘按钮共用这一张）。

排查教训：screenshots 是 2560×1440 原生分辨率，量像素先确认缩放（displayed≈raw/2.37），
把世界背景像素算进 GUI 剖面会得出假偏移。

## 盈能元件工作台（2027-01-01 新方块）

用户在翻页屏验收通过后要求加一个独立方块。与 eco 的对照：eco 的 `StorageCellWorkbench`
不是方块——它是内存里 new 出来的影子 BE（构造器接 host/pos/UUID/player，代表主机驱动里
某颗元件的临时工作台视角），没有方块实体、模型或配方可抄，所以工作台从零建。

### 结构

- **BE** `SimplifyCellWorkbenchBlockEntity` extends AE2 `AEBaseInvBlockEntity`（AE2 专给带库存
  BE 的基类：`getInternalInventory()` 交给它就能自动持久化，`loadAdditional` 是 final 不能覆写，
  走它的 `loadTag`）。实现 `IECOCellWorkbenchDrive` 用桩几何：工作台没有网络节点/细胞引擎/电力，
  `reloadCellConfiguration()` 是 no-op，`getCellInventory()` 用 `ECOStorageCells.getCellInventory`
  现造视图（第二个参数是 AE2 `ISaveProvider`——BE 额外 implements 它，`saveChanges()` 继承
  AEBaseBlockEntity）。1 格 `AppEngInternalInventory`，filter 收 `ICellWorkbenchItem`。
- **接口**：新 `api/WorkbenchCellStorage`（`getCellStorage()`）。菜单对 drive 做 instanceof 判定，
  有该接口就在 `SlotSemantics.STORAGE_CELL` 挂**真槽位**（`AppEngSlot` + mayPlace 走库存
  isItemValid），没有就维持客户端 DisabledSlot 预览——一套菜单同时服务驱动/箱子（元件不可取）
  和工作台（元件可取放）。
- **打开**：`PagedCellConfigMenu.open(player, drive, allowEmpty)` 三参重载，工作台右键传 true，
  空槽也能开（元件从槽位插进去）；驱动/箱子沿用两参（元件必须已装且可编辑）。
- **空元件路径**：菜单构造器不再对 `cellConfig == null` 抛异常。`isPartitionSlotEnabled` 的
  `capacity > 0` 已天然关掉全部 63 格；升级槽 `isSlotEnabled` 判 `upgrades != null` 也天然隐藏；
  `loadPage`/`writePageThrough`/`partitionFromCellContents`/`clearAllPages`/`switchPage` 各补
  null 早退。
- **升级槽换绑**：升级槽在构造器一次性绑定库存引用，而工作台的元件可以中途换——解法是
  `DelegateUpgradeInventory implements InternalInventory` 转发到当前 `upgrades` 字段（null 时
  size 0 / EMPTY / no-op），槽位永远只认 delegate。`rebindIfCellSwapped` 换绑后 delegate 自动
  指向新元件的 component-backed 升级栏。
- **copy mode 落点**：复用第二批加的换元件重绑——CLEAR_ON_REMOVE 取出元件清编辑视图，
  KEEP_ON_REMOVE 保留视图，插回/换元件后 setEditingSlot 直接写进新元件。

### 资源

- 贴图复制 AE2 `cell_workbench_side/top` 与 `generics/bottom`，HSV 换色：饱和度 >0.08 且
  hue 180-300° 的蓝灰像素推到盈能水晶块主色 hue（198.7°），饱和度按盈能主色比例放大，明度
  保留；灰白金属不动。脚本见当日日志。
- 配方（2027-01-01 定案「AE2 元件工作台基础上加盈能水晶块与聚能玻璃」，2027-01-03 用户改料）：
  aba/cdc/ccc，a=羊毛、b=计算处理器、c=水晶锭×5（原盈能水晶块）、d=元件工作台（原聚能石英玻璃）。
  盈能元件工作台因此仍建在 AE2 原件工作台之上，ECO-L1 ME箱子的 C 槽换成它（`ec1_me_chest.json`），
  守卫 `EnergizedMEChestResourceContractTest.energizedCellWorkbenchBuildsOnThePlainOne`。

### 守卫

GameTest 两条（batch energized_me_chest）：空工作台开菜单 + 插元件重绑到 5 页；
CLEAR_ON_REMOVE 清视图 / KEEP_ON_REMOVE 保视图并写穿新元件。

### 2027-01-01 审计：copy mode 与容量口径的三处真伤

这轮审计抓到三个藏在交互层的问题，都和 AE2 自己的字节码口径有关，记下判据。

**KEEP_ON_REMOVE 形同虚设，根因是 `CellPartitionSlot.getItem()` 的禁用自动清空。**
反编译 `appeng.menu.slot.CellPartitionSlot`（AE2 19.2.17）：`getItem()` 开头一句 `if (!isSlotEnabled()) clearStack();`——槽被禁用时 vanilla `broadcastChanges` 一遍历就把它清成 null。再看 `CellWorkbenchMenu.isPartitionSlotEnabled` 的字节码，AE2 原版的 copy mode 语义全在这：KEEP_ON_REMOVE **恒返回 true**（哪怕元件已取出，槽保持启用，视图就活着）；CLEAR_ON_REMOVE 只在有元件且 `slot < configInventory.size()` 时启用，取出元件后全禁用，靠上面的自动清空实现「取出即清」。我们的旧实现只按容量截断，无元件时全禁用，于是两种模式取出元件都全清——KEEP 从未生效过，之前 `markedCount()` 读 `cellConfig` 返回 0 把这事掩盖了。修复照抄 AE2 语义：`cellConfig == null` 时按 copy mode 决定启用（KEEP 全亮、CLEAR 全禁）；`rebindIfCellSwapped` 里手动清零分支删掉（职责已由槽位机制接管，`loadPage` 本来就全覆盖写 63 格）。`markedCount()` 改成无元件时回退数编辑缓冲，读的就是界面真显示的东西。

**调试这段的路数**：GameTest 里给 `menu.broadcastChanges()` 前后各打一条槽 0 读数，再在 `rebindIfCellSwapped` 入口打 `getCopyMode()`，一轮就能锁定清空发生在 vanilla 同步期间——比对着代码猜快得多。

**小宗族元件进翻页菜单会被清光标记，`typeCapacity()` 返回 0 是数据破坏。**
`SimplifySmallBulkStorageCellItem`（3/10 类）直接 extends eco 的 `ECOStorageCellItem`，不是 `SimplifyStorageCellItem` 子类。旧 `typeCapacity()` 只认后者，小宗族进菜单后 capacity=0 → 全槽禁用 → 自动清空把 3/10 个标记全抹了，还写回元件组件。修复：capacity 改成「L1 家族按 `min(totalTypes, cellConfig.size())`（保留第 5 页溢出格显示背景的视觉需求），其余可编辑元件一律按 `cellConfig.size()`」——这就是 AE2 原版工作台的口径。`GenericStackInv.setStack` 有 `Objects.equals` 同值去重，日常 broadcast 对禁用槽反复 clearStack 是 no-op，不会高频写组件。

**组件写回全量 315 项，尾巴全是 null。**
`GenericStackInv.toList()` 字节码是照 `size()` 全量拷贝，315 格里 313 个 null 也照写。一个只标两种的元件，NBT 里 `STORAGE_CELL_CONFIG_INV` 带 315 项。`readFromList` 填前 N 格、短列表无副作用，所以 changeListener 写回前把尾部 null 截掉（`subList(0, lastNonNull)`）对每个读者都不可见，AE2 原版 63 格全量写的包袱也顺手瘦了五倍。GameTest 直接抓过这个：断言组件 size 时拿到的是 315 而不是 1，等于免费的红法控制组。

顺带修掉的：KEEP 取出元件后 `pageCount` 不再重置为 1、`currentPage` 保留，标题「第 4/5 页」和屏幕上存活的视图对得上；CLEAR 取出则页码归零（视图正被清空，显示无意义）。

### 扩大到盈能箱子支持的全部元件：`EcoCellConfigPagingMixin`

箱子 `acceptsCell` 的口径是「AE2 全家族 + eco tier≤2 + eco 无限元件」，比「我们的可编辑元件」大得多。逐类核对 `ICellWorkbenchItem` 判据（AE2 `IBasicCellItem`、eco `IBasicECOCellItem` 都继承它）后发现：AE2 原版元件、我们的全家族都能直接进翻页菜单，真正的缺口是 **eco 原版 16M/64M/256M 元件**——它们广告的类型容量远超 63，但 `ECOStorageCellItem.getConfigInventory` 钉死返回 63 格栏，标不满。

解法是 `@Inject` 打在 eco `ECOStorageCellItem.getConfigInventory` 的 **HEAD**（cancellable）：totalTypes > 63 时短路返回 `PagedCellConfigs.pagedInventory`（同组件同格式，旧标记落第 0 页），63 内放行原方法。**注入点从 ModifyReturnValue 改成 HEAD 是血换来的**：ModifyReturnValue 只换返回值，eco 原方法体照样执行——`CellConfig.create` 的 `Holder.load()` 走的是**无 batch 的 readFromList**，每项 setStack 都经 `GenericStackInv.onChange` 触发一次 `Holder.save()`，把 63 格栏当时的全部内容整体写回组件。于是任何引擎重建（翻页就会触发 `reloadCellConfiguration`）都会把组件截断回 63 项，第 2 页刚写的标记当场蒸发——这正是实机「第二页打开后消失」。HEAD 短路后 63 格栏根本不创建、不 load、不 save。三个此前已经就位的东西让这个 mixin 的连带风险很小：

1. 元件引擎的分区读取走 `getConfigInventory().keySet()`，放大后自动生效，不用碰引擎；
2. `WorkbenchPagedTailGuardMixin` 已经保护任何 >63 格的栏不被 AE2 原版工作台尾清；
3. 我们的 L1 家族和小宗族都覆写了 `getConfigInventory`，子类覆写不经过这个注入点，mixin 只命中 eco 原版实现。

写穿实测：GameTest 用 eco 原版 16M 元件翻到第 2 页写 slot 0，断言组件第 63 项拿到标记——这是 63 格栏物理上放不下的位置，等于免费的红法；控制组用 AE2 原版 256K 元件断言单页（AE2 自己 63 类型配 63 格栏是原版设计，不放大）。

### OmniCells 元件第二页：注入点在 OmniCells 的类树之外

实机反馈「omni 也不生效第二页」。排查结论：不是菜单屏蔽——菜单拿配置栏走 `ICellWorkbenchItem.getConfigInventory(cellStack)`（`PagedCellConfigMenu` 构造器第 111 行），omni 元件是合法的 `ICellWorkbenchItem`，第 1 页本来就通。真缺口在类树：我们的 omni 家族继承 OmniCells 的 `AEUniversalCellItem`（eco 的 `ECOUniversalStorageCellItem extends com.wintercogs.ae2omnicells.common.items.AEUniversalCellItem`），**不在 eco `ECOStorageCellItem` 继承链上**，`EcoCellConfigPagingMixin` 对它根本不触发。

OmniCells 侧的墙和 eco 是同一堵：`AEUniversalCellItem`、`AEBigIntegerCellItem`、`AEPortableUniversalCellItem` 三个类的 `getConfigInventory` 全部直调 AE2 单参 `CellConfig.create(ItemStack)`，字节码 `bipush 63`——512 类型（我们的 `simplify_universal_storage_cell_1k`）只拿得到 63 格。 Builder 缺省 `supportedTypes = AEKeyTypes.getAll()`（`GenericStackInv` 构造器对 null 会 NPE，所以这个缺省不是 null），即 omni 原栏的键空间是「全部注册键类型」。

**2027-01-01 定案（三轮收敛后的最终范围）。** 逐盘核查后，箱子能装的东西里超过 63 类型的只有：eco 原版大元件、我们的 omni 矩阵、eco 原版 omni 矩阵、AE2 创造元件、EAEP 与闪电的无限存储盘。定案口径是「不为别的模组的类树做注入」——OmniCells 的 `AEUniversalCellItem` 不动，EAEP 与闪电无限盘不碰，但 **eco 后端的全都要**：我们的 omni 矩阵存储后端骑 eco 的 `neoecoae:omni`（pure Java 覆写，`SimplifyUniversalStorageCellItem` / `SimplifyComplexUniversalStorageCellItem` / `SimplifyQuantumStorageCellItem` 三类各自覆写 `getConfigInventory`，量子矩阵类型无限直接喂 `MAX_PAGES * 63`，乏核废料 1 类型不覆写）；eco 原版 omni 矩阵后端同样是 eco 的 `ECOStorageCell`，但 `ECOUniversalStorageCellItem` 自己没声明 `getConfigInventory`（继承 OmniCells 的一行 `CellConfig.create`）——`EcoUniversalCellConfigPagingMixin` 用 `@Unique @Override` 把覆写加到该类上（`PigmeePortableCellEcoInterfaceMixin` 的先例模式，mixin 类 `implements ICellWorkbenchItem` 只实现这一个方法，≤63 走内联的 `CellConfig.create` 原路径）。创造元件同上一版：`CreativeCellConfigPagingMixin` 打 `CellConfig.create` HEAD（引擎 `CreativeCellInventory` 直调静态绕过 item 方法，见下）。

最终注入/覆写清单：`EcoCellConfigPagingMixin`（eco `ECOStorageCellItem`）+ `EcoUniversalCellConfigPagingMixin`（eco `ECOUniversalStorageCellItem`，@Unique 覆写）+ `CreativeCellConfigPagingMixin`（AE2 `CellConfig.create` HEAD）+ 我们 L1 家族与 omni 三类的 Java 覆写。其余一律 63 格原样。

GameTest `omniStockPagedMarksSurvivePaging`：512 类型触 5 页硬上限、菜单恰好 5 页、第 2 页标记落到组件第 63 项（63 格栏物理放不下的位置）、bare reload / 翻页往返 / 重开菜单三段存活。

### 分页 mixin 组的守卫与注入点冲突排查（全仓唯一一组同链多注入）

每个新 mixin 都要过一遍冲突排查：同类注入、同方法注入、闸门互斥、判据是否依赖别的注入结果、守卫测试有没有把链钉住。分页组是全仓唯一一条链上挂了四个注入的地方，矩阵记录如下。

**注入点分布**：物品级 `EcoCellConfigPagingMixin`（eco `ECOStorageCellItem.getConfigInventory` HEAD）→ 物品级 `OmniCellConfigPagingMixin`（AE2 `CellConfig.create(ItemStack)` HEAD）→ 引擎级 `PigmeeStorageCellEcoBridgeMixin`（eco `ECOStorageCell.getConfigInventory()` HEAD，注释里的 `configViaInterface`）→ 守卫 `WorkbenchPagedTailGuardMixin`（AE2 `CellWorkbenchBlockEntity.copy` 的尾清 WrapOperation）。同一方法上没有任何两个注入共存；`PigmeeDisassemblySoundMixin` 与 `EcoCellConfigPagingMixin` 同在 `ECOStorageCellItem` 类上但方法不同（`disassembleDrive` RETURN），无交集。

**闸门矩阵**（元件 → 谁短路、谁放行）：

| 元件 | 物品级 eco | 物品级 omni | 引擎级 bridge | 尾清守卫判据 |
|---|---|---|---|---|
| 我们 L1/猪咪（覆写 getConfigInventory） | 不命中（子类覆写不走原体） | create 不被调 | 猪咪引擎走自家 handler | size>63 生效 |
| eco 大元件（>63） | HEAD 短路→放大栏 | 不触发（原体没跑到 create） | bridge 闸门命中→返回物品级放大栏 | 生效 |
| eco 小元件（≤63） | 闸门放行→原体 | create 被调，非 IAEUniversalCell 挡下→63 格 | bridge 命中→物品级 63 栏，与原体等价 | 63 栏→原语义 |
| omni 全家族（>63） | 不命中（类树不同） | HEAD 短路→放大栏（null 键集=全键类型） | 非 IBasicECOCellItem→原体=构造时缓存的放大栏 | 生效 |
| AE2 原版元件/便携 | 不命中 | 闸门挡→63 格 | 引擎不是 ECOStorageCell | 63 栏→原语义 |

**两条易踩的耦合**：

1. **`PigmeePortableCellEcoInterfaceMixin` 把 `IBasicECOCellItem` 挂到了整个 AE2 `PortableCellItem` 类上**（含 AE2 原版便携元件），而物品级 eco 注入和引擎级 bridge 的闸门都判这个接口。当前无害靠两个外部事实：物品级注入的目标类是 `ECOStorageCellItem`（便携元件不在其中，注入按目标类方法体生效，与物品实例的接口无关）；引擎级 bridge 需要先有 `ECOStorageCell` 实例，而没有任何 handler 会把 AE2 原版便携交付给它。就算将来有人交付，bridge 返回的是物品自己的 `getConfigInventory`（63 格），与原体语义等价——闸门面扩大不产生行为差分，但这两条事实变了要重新量。

2. **尾清守卫的判据 `target.size() > 63` 依赖 paging 注入的结果**。这是设计上的依赖不是冲突：撤掉任一 paging mixin，size 回 63，守卫自动回到 AE2 原语义，不会误保护也不会漏保护。反过来，守卫撤掉而 paging 还在，AE2 原版工作台会把放大栏的尾巴清掉——`NeoECOPrototypeGameTests` 的尾清守卫与控制组测试钉的就是这个方向。

**引擎级守卫断言**：eco 元件引擎 `ECOStorageCell` cast 后断言 `getConfigInventory().size() > 63`（钉 bridge→物品级 paging 链）；omni 元件走 AE2 registry 交付 OmniCells 自家引擎（`AEUniversalCellInventory` 重建分区调的就是物品级 `getConfigInventory`，`IECOStorageCell` 接口没有 `getConfigInventory`，箱子 `getCellInventory()` 的 eco 分支对 omni 返回 null），守卫断言用「AE2 registry 引擎非 null + 引擎重建所读的同一调用点返回放大栏」。注意箱子引擎获取是双 registry 顺序：先 AE2 `StorageCells`，null 才走 eco `ECOStorageCells`——omni 元件被 AE2 registry 截住，eco 引擎路径根本不参与。

### 五页硬上限（2027-01-01 用户定案）

`PagedCellConfigs.MAX_PAGES = 5`：不管元件广告多少类型容量，放大一律封顶 315 槽（5 × 63）。63 < 容量 ≤ 126 是 2 页，依此类推，512 类型的 omni 元件和 315 类型的 eco 16M 一样只有 5 页。超上限的类型不可标记——换来的是「一处有界、处处可预测」的格子形状，页数不随市面上最大的元件广告膨胀。菜单 `typeCapacity()`、`pageCount` 与屏幕页码都从 `cellConfig.size()` 推导，封顶自动生效；引擎分区读 `keySet()` 同样全量生效。omni 测试的页数断言从「9 页」改为「恰好 `MAX_PAGES`」，这条断言同时就是封顶行为的守卫。

### 创造元件的引擎路径：为什么注入点必须在 `CellConfig.create`

首版 `CreativeCellConfigPagingMixin` 打在 `CreativeCellItem.getConfigInventory` HEAD，GameTest 的 bare reload 一轮就抓回：**AE2 的 `CreativeCellInventory` 构造器直接调 `CellConfig.create(ItemStack)`**（字节码 21 行 `invokestatic CellConfig.create`），完全不经过 item 方法——菜单/tooltip 走 item，引擎走静态，两条路只共享 `CellConfig.create`。注入点移到 `CellConfig.create` HEAD（闸门 `CreativeCellItem`）后两条路同时覆盖，HEAD 短路防 `Holder.load()` 截断的因果不变。这是 omni 方案当时选择 `CellConfig.create` 的原因的再现：**引擎绕过 item 方法是常态而非例外**，给一个元件做分页注入时先 `javap -c` 它的引擎类，确认分区栏从哪条链进来，再选注入点。

创造元件的类型数恒给 `MAX_PAGES * 63`（315）：创造元件类型无限，没有 `getTotalTypes` 可问，直接喂上限值让 `pagesFor` 收敛到 5 页。
