# 存储主机面板底图与右下角按钮

eco 的 `StorageHostUI` 把右下角那组按钮（无限域动画、∞ 状态、内置无限存储组件槽）**直接画在 `storage_controller.png` 底图里**，对应 JSON 布局的 `infinite_animation` (177,204)、`infinite_status` (194,205)、`infinite_component` (227,201) 三块。其中前两块只是叠加层：`InfiniteAnimation` 在 `state.infinite()` 为真时画旋转动画，`InfiniteStatus` 在 `state.unbounded()`（`infinite || migrating`）为真时画 ∞；底图本身永远带着这三个灰按钮的框。

我们的 `assets/neoecoprototype/textures/gui/panel/atlas/storage_controller.png` 早先被涂平了 x=172..247、y=103..221 这一块，所以游戏里 L1 主机右下角是一整片纯灰，而同画面的 eco 主机有三个按钮。这不是 `infiniteStorage` 配置能解释的差别——那只控制叠加动画，不控制底图。2026-12-25 把这块按 eco 21.3.2 原图补回，现在两张底图逐字节一致。

六张 L1 atlas 里只有 `storage_controller.png` 是原样副本；另外五张有意涂改了 L1 的列和刻度（像素差异在 `storage_widget` 等文件里，靠 `PanelAtlas` 提供给 `IECOTier.getPanelAtlas`）。因此 `panelAtlasesMatchTheSheetsTheyReplace` 除了核对六张尺寸，还逐字节钉住 `storage_controller.png` 与 eco 的一致，防止以后跟版时把右下角又涂掉或漏掉上游的新按钮。

L1 主机仍然不实现 eco 的无限存储模式：`createStoragePanelConfig` 的 `infiniteStorage` / `migratingToInfinite` / `canExtractInfiniteComponents` 都是 `false`，`infiniteComponentInventory` 是只读空槽。右下角补齐的是与 eco 一致的禁用态外观，不是把无限存储功能接进来；我们的无限矩阵靠 `SimplifyConcreteStorageCellItem` 插在驱动器里，走的是另一条路。
