# 升格迁移期间的外观：档位跟成型走，formed 靠冻结

升格盘点下去，玩家同时看到两件事：晶阵的档位显示、线缆是否亮着。这两件事的来源不同，一处已经按"成型时才匹配"改掉，另一处必须靠 Mixin 冻结保住。

## 档位：只在真正成型时匹配

eco 的 `ECOComputationDriveBlockEntity.updateState(boolean)` 里，tier 字段只有在一个分支里被写：`cluster != null` 时从 `NEComputationCluster.getController().getTier()` 读进来；cluster 为 null 就把 tier 清成 null。也就是说**档位本来就是机器成型时才匹配的**——这是上游的设计，不是我们要来的口子。

我们曾经在 `MigrationManager.start()` 的 `showComputationConnection` 里提前 `setTier(targetTier())`，`targetTier()` 读目标主机方块的档位（L4→L6 就是 L6）。结果是 L4 主机里插着 CE6 晶阵、用 4-6 盘升格时，点击瞬间晶阵就显示 L6，而波次还在逐格替换、机器根本没成型。这就是"不等传递就匹配"。

现在这行已经撤掉。迁移期间 drive 保持旧档（L4），tick 40 `finish()` → `rebuildAfterBuild()` → cluster 成型 → `updateState` 从新 controller 读到 L6 写进去，档位才匹配。守卫 `upperComputationRungsKeepTheirCablePartsVisible` 钉的就是这条：迁移期间 `drive.getTier()` 不得等于目标档，成型后必须等于目标档。

## formed：全程亮着，靠冻结保住

档位撤掉提前写入，formed 不能跟着撤——那是 #21 的核心诉求：替换期间保持外观 formed=true，否则模型闪烁、混搭。

`showComputationConnection` 仍然主动 `setFormed(true)`，但它只管那一瞬。下一 tick 只要 eco 的 `updateState(false)` 跑一遍，`formedState` 就会被刷成 `cluster != null` 的值——迁移期间 cluster 是 null，所以刷回 false，线缆灭。三只 Mixin（`MigrationHostTick` / `MigrationHostState` / `MigrationPartAppearance`）拦掉那几条重算路径，`setFormed(true)` 才撑得到 tick 40 的最终重建。`migrationKeepsComputationCellsAndCableDisplayUntilRebuild` 每 tick 手动调 `drive.updateState(false)` 再断言 formed 仍 true、cluster 仍 null，钉的就是这个。

## 两件事的分工

| 外观项 | 谁写 | 时机 |
|---|---|---|
| 晶阵档位 tier | eco 的 `updateState`，从 controller 读 | 真正成型（tick 40 重建） |
| 线缆 formed | 我们主动 `setFormed(true)` + Mixin 冻结 | 迁移全程 |

## 对冻结 API 请求的含义

formed 这条仍然离不开 Mixin——撤掉它就退回闪烁，#21 的诉求没有被满足。eco 的 PR #200 只改了 `getGridConnectableSides` / `onChunkUnloaded` / `isServerStopping`，`setFormed` / `updateState` / `updateCluster` 的字节码一字未动，重算路径仍不读 `isBuildInProgress()`。

但"档位提前匹配"这一条不是上游缺陷，是我们自己主动写入造成的，已经撤掉，不该写进 API 请求里。以后给上游提请求要把这两件事分开：请求的是"冻结 formed 外观的原生口子"，不是"让档位延后匹配"。
