# 升格迁移期间的外观：主动写入与冻结是两件事

升格盘点下去，玩家看到的是"立刻成型"，但这份外观有两条不同的来源，少一条都会闪。

## 晶阵的"不等传递"

`MigrationManager.start()` 在任务创建的那一刻，就对 `displayed` 里每个位置调 `showComputationConnection`：如果那格是 `ECOComputationDriveBlockEntity`，直接 `setTier(targetTier())` + `setFormed(true)` + `markDriveAppearanceDirty`。`targetTier()` 读的是**目标主机方块**的档位（L4→L6 就是 L6），跟 drive 里插的晶阵本来是几档无关。

所以 L4 主机里插着 CE6 晶阵、用 4-6 盘升格时，那颗晶阵不等 40 tick 波次传到它所在的格子，点击瞬间就显示成 L6 成型。这是**显示层的主动写入**，不是 eco 的原生行为——eco 里没有"插入高档晶阵就自动把 drive 显示成高档"这回事。

## 主动写入必须靠冻结保住

主动写入只管那一瞬。下一 tick 只要 eco 的 `updateState(false)` 跑一遍，drive 的 `formedState` 就会被刷成 `cluster != null` 的值——迁移期间 cluster 是 null，所以刷回 false，玩家看到的就是线缆又灭了。

`migrationKeepsComputationCellsAndCableDisplayUntilRebuild` 专门钉这件事：每 tick 手动调一次 `drive.updateState(false)`，再断言 `drive.isFormed()` 仍为 true、`getCluster()` 仍为 null。三只 Mixin（`MigrationHostTick` / `MigrationHostState` / `MigrationPartAppearance`）拦掉那几条重算路径，主动写入才撑得到 tick 40 的最终重建。

## 对冻结 API 请求的含义

"晶阵立刻成型"恰恰是**主动写入 + 冻结**共同作用的结果，不是上游给了现成能力。撤掉 Mixin，它下一 tick 就闪回未成型。所以 #21 的诉求没有被 eco 的 PR #200 或早先的判定改动满足：那次只改了 `getGridConnectableSides` / `onChunkUnloaded` / `isServerStopping`，`setFormed` / `updateState` / `updateCluster` 的字节码一字未动，重算路径仍然不读 `isBuildInProgress()`。
