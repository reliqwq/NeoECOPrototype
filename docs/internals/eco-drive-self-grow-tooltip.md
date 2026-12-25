# 自产矩阵在 eco LD 驱动器上的库存行

L1 存储主机升到 L4/L9 之后，升格会话把 `SimplifyDriveBlockEntity` 换成 eco 的 `ECODriveBlockEntity`，装着的自产矩阵通过 `ICellHost.getCellStack()` 原样搬过去，格子里的 `SINGULARITY_CELL_BANK` 也还在。但 Jade 悬停这台 eco 的 LD 驱动器时只剩 `0 / ∞ 字节已使用` 和 `1 / 1 类型`，原来 `自产库存：陨石粉 × …` 那一行不见了，看上去像矩阵空了。

原因不在等级门槛，也不在 cell 本身。eco 的 `ECODriveProvider.appendServerData` 用 `controller.getTier().supportsComponentTier(cell.getTier())` 判 `tierMismatch`；我们的 `SimplifyTier.L1` 内部等级是 0，eco 的 L4/L6/L9 是 1/2/3，所以 L4 以上宿主接纳 L1 矩阵没有问题，tooltip 也确实走到了字节行和类型行。自产矩阵 `SingularityCellHandler.Cell` 的 `getUsedBytes()` 恒为 0、`getTotalBytes()` 是 `Long.MAX_VALUE`，eco 的字节行只能报 `0 / ∞`；类型行报 `1 / 1` 说明它读到了库存。缺的那一行一直是 `SimplifyDriveProvider` 单独写在 `SimplifyDriveBlockEntity` 上的，升格换了驱动器类，这条注册就落空了。

现在 `SimplifyDriveProvider` 把库存行的两半抽成 `writeSelfGrowStock` 和 `appendSelfGrowStock`，新的 `EcoDriveSelfGrowProvider` 注册到 `ECODriveBlockEntity` 的数据提供者和 `ECODriveBlock` 的组件提供者上（uid `neoecoprototype:eco_drive_self_grow`），直接读 `ECODriveBlockEntity.getCellStack()` 走同一套算法。这样库存数字跟着矩阵走，不跟着驱动器类走，也不用去 Mixin eco 的 `ECODriveProvider`；eco 的 `tierMismatch` 提前返回也不会影响这一行。

`ecoDriveShowsSelfGrowStockAfterUpgrade` 走一遍真实的 L1 → L9 升格，把带三批银行刻度的陨石粉矩阵留在 eco 的 LD 驱动器里，再由 `EcoDriveSelfGrowProbe` 用合成 `BlockAccessor` / `ITooltip` 驱动新 provider 的服务端写入和客户端读出，钉住数量和 `陨石粉` 这个主语。
