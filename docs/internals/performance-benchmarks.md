# 性能基准：GameTest 里量到的三个热路径

📌 文档说明
数据取自 2026-12-06 的 GameTest 服务器，代码在 `src/main/java/cn/dancingsnow/neoecoprototype/gametest/`，日志前缀分别是 `[cpu-bench]`、`[jade-bench]`、`[wireless-bench]`。三个入口都是 `required=false` 的独立 batch，不会混进常规验证；要出数就得临时把 `required = false` 去掉再跑 `runGameTestServer`。

为什么不直接用 Spark：GameTest 进程有残留 JVM 攥着 world 目录的历史，而且它测的是"过没过"。Spark 需要有人开客户端手动操作，Windows 上走内置 Java 引擎，采样精度也低一档。GameTest 这边能把节点数、配方步数、链路条数精确钉住，代价是数据是干净环境里的量级，不等于玩家整合包的绝对值。

## 玩偶 CPU 的执行循环

`CpuExecutionBenchmark` 绕开样板供应器，直接驱动 `CraftingCpuLogic.executeCrafting`。配方用自循环 pattern（输入圆石 = 输出圆石），一个假 `ICraftingPlan` 声明 66429 步，靠 `RecyclingCraftingProvider` 把消耗塞回 CPU inventory。

| 配置 | 调用数 | 耗时 | 单步 |
| --- | --- | --- | --- |
| yang咪口算单元（120 并行） | 132,858 | 191.72 ms | 1443 ns |
| 原版 256K 存储 | 132,858 | 276.55 ms | 2082 ns |

这里有两个坑。`trySubmitJob` 会先从网格抽初始料，空网格和空 ME Chest 都插不进去；解法是让 `plan.usedItems()` 返回空 counter，直接 `logic.getInventory().insert(...)`。另外 1K 存储块会报 `CPU_TOO_SMALL`，对照组必须换 256K。

120 并行是**单任务速度**，不是同时跑 120 个任务。每 tick 的 ops 预算是 `getCoProcessors() + 1`，玩偶就是 121 步/tick，耗电也跟着线性放大。小配方一 tick 就完，看不出差别。

## Jade 悬停遍历

`InterfaceControllerNetworkProvider` 每次 hover 都走 `grid.getNodes()` 数 `ControllerBlockEntity`。`JadeProviderBenchmark` 反射调这个真实的私有方法，配一个动态代理网格，节点数精确可控。

| 节点数 | 迭代 | 耗时 | 单次悬停 |
| --- | --- | --- | --- |
| 8 | 20,000 | 3.63 ms | 0.182 μs |
| 64 | 20,000 | 4.10 ms | 0.205 μs |
| 256 | 10,000 | 1.65 ms | 0.165 μs |
| 1024 | 5,000 | 3.32 ms | 0.664 μs |

第一版想用真实世界搭接口块阵列，失败了：AE2 相邻自动并网格、`empty` 模板残留节点串台，请求 8/16/64 台时实际读到 23/40/56 个节点，曲线不单调。改成合成网格才有上面这条干净曲线。结论是 8–256 节点几乎不变，千节点网络也只有 0.66 μs，比一帧 16.7 ms 小四个数量级，不是瓶颈。

## 无线链路的唤醒 burst

`WirelessLinks` 的 `ChunkEvent.Load` 不能在区块工作线程读方块实体——那会和主线程的 `waitForTasks` 互锁，世界加载卡在 0%。所以唤醒只标 urgent，真正的重建交给主线程 `serverTick` 的一个 20 tick burst。`WirelessBurstBenchmark` 量这个 burst 的两半：

| 规模 | 探测 tick（adopt） | 恢复 tick（create + merge + repath） |
| --- | --- | --- |
| 11 台设备 | 370.85 μs/tick，33.7 μs/边 | 1.28 ms，116.7 μs/边 |
| 36 台设备 | 965.76 μs/tick，26.8 μs/边 | 2.22 ms，61.5 μs/边 |

探测半段让 AE2 的边留在图里、只抹掉我们自己的引用，所以每 tick 每条边都会落到 `rebuildLink` 再认领一次。真实节点没建好时 `ensureEdge` 会更早返回，这是上界。恢复半段先 `IGridConnection.destroy()` 再 rebuild，量的是建边、合并网格和 repath 的完整成本。

两个时间闸必须错开，否则数据假的。`bind()` 走 `ensureEdge`，会给每条边盖上 100 tick 的 `REBUILD_COOLDOWN_TICKS`；`sweep()` 又在 `gameTime % 100 == 0` 走全表分支，不走 urgent 分支。第一次跑时两个都没避开，结果 `edges_restored=0`、耗时 0.09 ms——量到的只是冷却检查。等过 bind 后 101 tick、再落在非整百 tick 上，才是真实的重建。

36 台那组每边成本反而比 11 台低，是 GameTest 共享世界的噪声和 JIT 缓存造成的，别拿它当线性缩放的证据。能站得住的结论是：最坏情况下 36 台同时恢复也就 2.2 ms 出头，加探测 tick 不到 3.2 ms，离 50 ms 的 MSPT 红线很远。

## 还没闭环的部分

这些都是干净 GameTest 环境的数字，实机 Spark 闭环还没做。要验证的是 GameTest 的 1443 ns/op 在真实样板供应器推料链路下还成不成立，以及反复断连重连后有没有泄漏。开发客户端的 `run/mods/` 里已经放了 Spark，进创造世界按 `/spark profiler --thread server` 采样，报告发回来再对着 Mods 聚合视图看 `neoecoprototype` 的占比——Mixin 进上游类的调用栈默认挂在对方名下，raw 数据容易看错。
