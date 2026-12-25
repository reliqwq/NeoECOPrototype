# 魔源矩阵的类型上限

1M 魔源存储矩阵悬停显示 `0 / 256 类型`，而 eco 自己的魔源矩阵只有一种魔源可装。原因在 `ArsEnergistiqueIntegration`：五档魔源矩阵（1K/16K/64K/1M/4M）构造时把 `TOTAL_TYPES` 写成 256，直接照抄了物品、流体那套 L1 矩阵的类型预算。

eco 的 `NEArsEnergistiqueCellTypes.SOURCE` 注册 `neoecoae:source` 时给的是 `typeCount(1)`——arseng 的 `SourceKey.KEY` 是单例，魔源介质只有一个 AEKey，没有第二种类型可开。`ECOStorageCellItem.getTotalTypes()` 直接读 `cellType.typeCount()`，所以 eco 的魔源矩阵显示 `0 / 1 类型`。我们的 `SimplifyStorageCellItem` 覆写了 `getTotalTypes()` 返回构造传入的 `totalTypes`，于是 eco 的注册口径没传下来，变成了 256。

现在五档的 `TOTAL_TYPES` 改成 1，与 eco 注册的类型预算一致。每类型字节费用仍按 `SimplifyStorageCellItem.typeFee(bytes, MATRIX_TYPES)` 算，也就是沿用普通 L1 矩阵「1/5 容量摊在 256 个类型上」的单价（1M 矩阵是 819 字节/类型，占 0.78%）。如果这里跟着传 `TOTAL_TYPES`，`typeFee` 会按 `bytes / (5 * 1)` 算出 1M ÷ 5 = 209715 字节/类型，让魔源这一种内容为它付掉整块矩阵五分之一的容量，比其它 L1 矩阵贵 256 倍。类型上限收紧和每类型单价是两件事，不能一起改。

`sourceStorageMatricesHaveOneTypeLikeEco` 钉住三件事：eco 的 `neoecoae:source` `typeCount() == 1`；五档魔源矩阵 `getTotalTypes() == 1` 且 `getCellType()` 指向 eco 注册的同一个类型；`getBytesPerType()` 保持 L1 统一口径。没有 arseng 时这条测试直接跳过，不会拿空注册表做假断言。
