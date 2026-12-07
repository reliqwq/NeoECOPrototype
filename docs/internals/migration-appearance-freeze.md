# 升格迁移期间的外观：档位跟波次走，formed 靠冻结

升格盘点下去，玩家同时看到两件事：晶阵的档位显示、线缆是否亮着。这两件事的来源不同，混在一起谈就会得出"等成型"这种错结论。

## 档位：跟着延伸逐格匹配

eco 的 `ECOComputationDriveBlockEntity.updateState(boolean)` 原本只在 `cluster != null` 时从 `NEComputationCluster.getController().getTier()` 读 tier 写进 drive；cluster 为 null 就把 tier 清成 null。按这个原生时机，档位是在机器成型那一刻才匹配的。

但迁移期间 `MigrationPartAppearanceMixin` 在 `ECOComputationDriveBlockEntity.updateState` 的 HEAD 取消了方法（casing 那只目标一起取消），eco 那条清 tier 的分支根本不跑。这是我们能自己写 tier 的前提——否则波次设进去的值下一 tick 就被清掉。

`MigrationManager` 里 `showComputationConnection` 的调用分两类：

- `start()` 创建任务和 `tick()` 里 `age == 0` 的全量扫，传 `null`：只把 formed 点亮（#21 的防闪烁），档位保持原样
- 波次每替换一格时调 `matchTierUpTo(level, step.pos.distSqr(anchor))`：按距 anchor 的距离扫 `displayed`，波前刚够到那只 drive 才 `setTier`

这里有个坑：drive 根本不在 `steps` 里。`classify` 看到 4→6 的 target shape 仍要 `COMPUTATION_DRIVE`（eco 只注册这一只，档位写在 BE 的 tier 字段而不是方块 id），`standing.getBlock() == want.getBlock()` 就把它归进 `reusedAsIs` 而不是 `moved`。所以挂在 step 上的 tier 写入永远等不到 drive，第一次跑守卫就红在"waited until the final rebuild"。改成按波前距离扫 `displayed` 才真正跟着延伸走。

`tierMatched` 集合去重，免得每个 step 都重写一遍同步包；它不进存档，重载后再扫一遍只是把同一个 tier 写回去，幂等。`targetTier()` 读的是 `anchorState`——由 `anchorTarget(host, level, pos, target)` 给出的目标主机方块，不是点击时站在那里的旧主机。`COMPUTATION_SYSTEM_L4/L6/L9` 分别映射到 `ECOTier.L4/L6/L9`。

`dueTick(index) = 1 + index * (DURATION_TICKS - 1) / (steps.size() - 1)`，`DURATION_TICKS` 是 40；只有一格时固定在 tick 40。`age >= 40 && next == steps.size()` 才 `finish()` → `rebuildAfterBuild()` → `setBuildInProgress(false)`。

## formed：全程亮着，靠冻结保住

档位改成跟波次走之后，formed 还是要全程亮着——那是 #21 的核心诉求：替换期间保持外观 formed=true，否则模型闪烁、混搭。

`showComputationConnection` 的每次调用都主动 `setFormed(true)`，但它只管那一瞬。下一 tick 只要 eco 的 `updateState(false)` 跑一遍，`formedState` 就会被刷成 `cluster != null` 的值——迁移期间 cluster 是 null，所以刷回 false，线缆灭。三只 Mixin（`MigrationHostTick` / `MigrationHostState` / `MigrationPartAppearance`）拦掉那几条重算路径，`setFormed(true)` 才撑得到 tick 40 的最终重建。`migrationKeepsComputationCellsAndCableDisplayUntilRebuild` 每 tick 手动调一次 `drive.updateState(false)`，再断言 formed 仍 true、cluster 仍 null，钉的就是这个。

## 三处写入的分工

| 外观项 | 谁写 | 时机 |
|---|---|---|
| 晶阵档位 tier | 我们，`matchTierUpTo` 在波前扫到该 drive 时 | 延伸刚到该格的距离 |
| 线缆 formed | 我们主动 `setFormed(true)` + Mixin 冻结 | 迁移全程 |
| 最终一致性 | eco 的 `updateState`，从 controller 读 | tick 40 重建后 |

`upperComputationRungsKeepTheirCablePartsVisible` 钉三条判据：tick 0 任何 drive 都不得等于目标档（抓点击抢跑）；迁移期内至少有一只 drive 已经等于目标档（抓憋到最终重建）；完成后必须全部等于目标档。

## 对冻结 API 请求的含义

formed 这条仍然离不开 Mixin——撤掉它就退回闪烁，#21 的诉求没有被满足。eco 的 PR #200 只改了 `getGridConnectableSides` / `onChunkUnloaded` / `isServerStopping`，`setFormed` / `updateState` / `updateCluster` 的字节码一字未动，重算路径仍不读 `isBuildInProgress()`。

档位跟随延伸不是上游缺陷，是我们自己的编排，不需要 eco 为此改 API。以后给上游提请求要把这两件事分开：请求的是"冻结 formed 外观的原生口子"，别把档位时机写进去。
