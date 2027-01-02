# 存储主机面板底图与右下角按钮

eco 的 `StorageHostUI` 把右下角那组按钮（无限域动画、∞ 状态、内置无限存储组件槽）**直接画在 `storage_controller.png` 底图里**，对应 JSON 布局的 `infinite_animation` (177,204)、`infinite_status` (194,205)、`infinite_component` (227,201) 三块。其中前两块只是叠加层：`InfiniteAnimation` 在 `state.infinite()` 为真时画旋转动画，`InfiniteStatus` 在 `state.unbounded()`（`infinite || migrating`）为真时画 ∞；底图本身永远带着这三个灰按钮的框。

我们的 `assets/neoecoprototype/textures/guis/panel/atlas/storage_controller.png` 早先被涂平了 x=172..247、y=103..221 这一块，所以游戏里 L1 主机右下角是一整片纯灰，而同画面的 eco 主机有三个按钮。这不是 `infiniteStorage` 配置能解释的差别——那只控制叠加动画，不控制底图。2026-12-25 把这块按 eco 21.3.2 原图补回，现在两张底图逐字节一致。

六张 L1 atlas 里只有 `storage_controller.png` 是原样副本；另外五张有意涂改了 L1 的列和刻度（像素差异在 `storage_widget` 等文件里，靠 `PanelAtlas` 提供给 `IECOTier.getPanelAtlas`）。因此 `panelAtlasesMatchTheSheetsTheyReplace` 除了核对六张尺寸，还逐字节钉住 `storage_controller.png` 与 eco 的一致，防止以后跟版时把右下角又涂掉或漏掉上游的新按钮。

`storage_widget.png` 左上那一排绿色字形不是「没切完」的残片，而是 eco `StoragePanelTextures.hostMarker(int, boolean)` 读的三档两态图标：x=18/34/50、y=19（常态）与 y=43（悬停），每格 13×8。2027-01-01 核出我们旧稿只把第 1 档两态换成了绿色，且上下各错一行、丢了首行或末行，第 2/3 档（橙、紫）被抹成透明，看上去像切到一半。现在按 eco 原图逐像素恢复三档两态的几何，只把第 1 档的蓝 `(128,225,255)` / `(128,174,255)` 映到 L1 绿 `(172,242,111)` / `(97,211,137)`，第 2/3 档保留 eco 的橙紫分档色。这批 atlas 内的固定 UV 格仍留在 `storage_widget.png`，不走小图标那一层的逻辑别名。

同一张图最顶端 (0,0)-(39,18) 是 eco 的字标，不是我们的图标区。旧稿曾在 (0,0,13,18) 贴了一个 13×18 的绿色「1」，和 `computation_tier.png` / `storage_tier.png` 逐像素相同，来源是 6d6816f28 给 `StoragePanelTextures.tier(int)` 的默认取图路径准备的。16 张小图标并入 `WidgetAtlas` 后这条路径已经用不上：`SimplifyStorageControllerBlock` 对 `STORAGE_TIER` 回答 `PanelSpriteAtlas.STORAGE_TIER.alias()`，eco 读 `(0,0,13,18)` 时命中的是共享图集 (160,176) 那一格；而 `HostPanelTier.drawName` 对我们这种非 `ECOTier` 直接返回 true，`StoragePanelTextures.tier(int)` 的兜底分支根本走不到。所以 2027-01-01 把 (0,0)-(39,18) 逐像素还原成 eco 原图，`panelAtlasesMatchTheSheetsTheyReplace` 也钉住了这块，免得再把重复的档位徽标贴回上游字标上。

L1 主机仍然不实现 eco 的无限存储模式：`createStoragePanelConfig` 的 `infiniteStorage` / `migratingToInfinite` / `canExtractInfiniteComponents` 都是 `false`，`infiniteComponentInventory` 是只读空槽。右下角补齐的是与 eco 一致的禁用态外观，不是把无限存储功能接进来；我们的无限矩阵靠 `SimplifyConcreteStorageCellItem` 插在驱动器里，走的是另一条路。

2027-01-01 顺着字节码把 `storage_widget.png` 的像素利用率量了一遍，免得以后误以为右下大片透明是切漏了。全 jar 只有 `NETextures`（注册 `Storage-ATLAS`）和 `StoragePanelTextures`（切 UV）引用这张图；把它的 12 个静态字段矩形加上 `tier` / `hostMarker` / `interfaceMode` / `cellBackground` / `swatch` / `resourceIcon` 的全部动态分支展开，共 74 个矩形，覆盖 11,998 / 65,536 像素（18.3%）。有内容的像素 10,096 个，全在左上 (0,0)-(96,175)；右上角 `EMPTY_FILTER` 的 (240,0,16,16) 在上游原图里本来就是全透明，右下整片也是透明留白。eco 的 UV 全是写死常量，图必须保持 256×256 与上游同尺寸，裁小或重排都会错位。

真正「有像素但没有任何读取点」的只有 84 个，集中在 (74,114)-(79,127)，是 `SLIDER` (68,113,6,15) 右边紧挨着的深色滑块 6×14。`StoragePanelTextures` 只定义了 `SLIDER` 一个滑块矩形，`StorageHostCharts$TypeScrollbar` 直接拿它画，没有 x=74 的悬停态；这 84 个像素是上游 21.3.3 原图自带的遗留，我们逐像素照搬，没有自己新造。另外 (0,0)-(39,18) 的 702 个 eco 字标像素按上文路径在 L1 上已走不到，同样保留原图对齐。结论是这张图不需要为了「清死像素」再动，它和上游的逐像素一致本身就是守卫的前提。
