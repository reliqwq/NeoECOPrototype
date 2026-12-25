# 自产矩阵的状态灯刷新

自产矩阵（奇点、陨石粉、魔源）和闪电矩阵用的是同一套灯色口径：`CellState.NOT_EMPTY` 蓝色（有货可取）、`EMPTY` 绿色（空了）。`SimplifyDriveRenderer` 和 eco 的 `ECODriveRenderer` 画 LED 的代码本身一致，位置、尺寸和 `CellState.getStateColor()` 取色都相同，问题在谁去通知驱动器重算 `cellState`。

闪电矩阵继承 eco 的 `ECOInfiniteResourceCell`，补货和扣额度都会调 `markContentChanged()`，eco 的 `ECODriveBlockEntity` 收到后走 `notifyPersistence()` → `updateCellState()` → 状态变了就 `markForUpdate()`，所以蓝绿切换是即时的。自产矩阵走 `SingularityCellHandler.Cell`，原先提取时只改栈上的 `SINGULARITY_CELL_BANK`，既不调 `ISaveProvider.saveChanges()`，世界时间攒够下一批时也没有任何检查：刚插进去是绿就一直绿，取空了是蓝就一直蓝，连存档标脏都漏了。

现在 `Cell` 记住上次对外报过的 `CellState`，首次读建立基线，之后每次跨 EMPTY/NOT_EMPTY 边界就调 `saveProvider.saveChanges()`。我们的 `SimplifyDriveBlockEntity` 和 eco 的 `ECODriveBlockEntity` 的 `saveChanges()` 都会重新算 `cellState` 并推给客户端，所以 L1 和 L4/L9 的驱动器用的是同一条通知路径。`extract()` 在 MODULATE 之后也主动调一次，不等下一次检查。

两台驱动器都没有 tick，AE2 也不会轮询闲置 cell，所以 `SingularityCellHandler` 用弱集合记住已发出的 `Cell`（和 `LightningSelfSupplyCells` 同样的形状，不按世界或维度建键），由 `NeoECOPrototype` 的服务端 tick 每秒扫一次 `getStatus()`；`checkStatesForTest()` 让 GameTest 不必等二十刻。`ecoDriveShowsSelfGrowStockAfterUpgrade` 顺带钉住 eco LD 驱动器上的蓝→绿→蓝全过程。
