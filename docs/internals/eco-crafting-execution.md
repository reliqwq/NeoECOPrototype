# eco 21.3.1 合成执行链：批量、推料与吞吐

这份文档从字节码把 eco 21.3.1 的合成执行链读透，回答一个具体问题：为什么我们的 L1-EC9 装配室接 eco 的自动合成时吞吐上不去，而且批量在 64↔32 之间来回震荡。所有结论来自 `neoecoae-21.3.1.jar` 的反编译，标注了类名和关键指令，方便复核。

## 执行链分层

`grid/crafting/execution` 下 155 个类，按职责分这几层：

- **cpu**：`ECOCraftingCPULogic` 是大脑，`tickCraftingLogic` 每 tick 驱动一次；`ECOCraftingCPU` 是外壳，`ExecutingCraftingJob` 是任务状态。
- **dispatch**：`ECOCraftingProviderDispatcher` 总调度，`ECOCraftingTaskScheduler` 挑候选任务，`ECOProcessingPatternDispatcher` 处理普通处理样板，`ECOCraftingFastPathDispatcher` 处理验证过的快速路径，`ECOBatchDispatchPlanning` 算批量。
- **batch**：`ECOBatchPlan` / `ECOBatchLimits` / `ECOBatchExecutor` 执行批量，`ECOBatchAdmission` 回报"收了几份"。
- **fastpath**：`ECOExtractedPatternExecution` 判定一个样板能不能走快速执行，`ECOExecutionOptimizationRegistry` 是它的公开注册口。
- **worker / input / output**：真正搬料、记账、交付产物。

**关键分流**：推料有两条独立通道，`ECOCraftingProviderDispatcher` 持有两个字段。

- `fastPath`（`ECOCraftingFastPathDispatcher`）：给 eco 自建的 pattern bus / 大型装配组用，受 `ECOExecutionOptimizationRegistry` 控制。
- `processing`（`ECOProcessingPatternDispatcher`）：普通 `ICraftingProvider` 推料走这条。**我们的装配室是 `ICraftingMachine`，走的是这条。**

这两条通道互不隶属。`ECOProcessingPatternDispatcher` 全类不引用 `ECOExecutionOptimizationRegistry`，也不引用 `ECOExtractedPatternExecution.canUseFastPath`。所以注册 adapter 把样板判成 `NONE` 只影响 fastPath，管不到我们这条。

## 每 tick 的预算不是瓶颈

`ECOCraftingCPULogic.tickCraftingLogic` 在 264 行取 `NEConfig.ecoCpuPushTickLimit`（当前配置 393216），交给 `ECOCraftingDispatchStrategy.beginTick`：

```
beginTick(x) = min(64, max(0, x)) = 64
```

每 tick 最多 64 次分发操作。`calculateOperationLimit` 同样是 `min(64, ...)`。所以 CPU 每 tick 愿意推 64 次，这个数远大于我们后面看到的批量，不是瓶颈。

## 批量是"探测"出来的，不是固定值

`ECOProcessingPatternDispatcher.ProbeState` 是一个自适应探测器，字段有 `remembered`（当前记住的批量）、`nextProbeTick`、`nextDispatchTick`、`nextFallbackTick`、`probed`。核心逻辑：

**`beginRun(tick, 5)`**（每 5 tick 一次探测窗口）：

- 到达 `nextProbeTick` 时算 `growing=true`；批量取 `probed ? doubled(remembered) : remembered`（`doubled` 是 `min(remembered×2, Integer.MAX_VALUE)`）。
- 没到探测点就用 `remembered`，不试探。

**`Run.record(offered, admission, tick)`**（推料后记账）：

- `accepted`（`admission.acceptedCrafts`）、`inserted`（`fullyInsertedCrafts`）、`previous`（原 `remembered`）。
- 只要 `inserted > 0` 就设 `probed=true`、`remembered = max(remembered, inserted)`。
- **容量失败分支**（393-421 行，这是震荡的根源）：

```java
remembered = max(
    inserted,
    min(
        previous,
        max(1, min(accepted, offered / 2))
    )
);
```

即 `offered=64` 被拒时，候选回退值落在 `offered/2 = 32`；`remembered` 被压到 32，下一轮 `doubled` 又探回 64，再被压回 32。**这就是现场看到"合成从 64 到 32 反复循环"的确切机理。**

- 成功且还能继续时，`next = doubled(offered)`、`nextProbeTick = tick + 5`；失败就 `pause(tick)`，把 `nextDispatchTick` / `nextFallbackTick` 推到 `tick+1`。
- 有 `dispatchOrFallback` 兜底：探测失败后转逐次推料，不会真的卡死。

**批量上限的来源**：`ECOBatchDispatchPlanning.Prepared.plan()` 把 `allowedCrafts`、`ECOBatchCraftingHelper.maxBatchSizeForAmount`、等待产物容量、`ECOCraftingEnergyTransaction.maxSafeCrafts(能量)` 取 min。**没有任何一项询问 `ICraftingMachine` 能收几份**。机器只在被推料时通过 `pushPattern` 返回 false 拒绝，探测器据此回退。

## 为什么推 64 只插进 32：普通机器的 Admission 是二值的

`ECOProcessingPatternDispatcher.lambda$dispatchOrFallback$1` 是普通 `ICraftingMachine` 的推料封装：

```java
boolean ok = normalPush.push(request, provider);        // 调 ICraftingMachine.pushPattern
if (!ok) {
    return Admission.rejected(isBusy ? TARGET_UNAVAILABLE : CAPACITY);
}
boolean fully = fullyInserted(supplier);
return Admission.accepted(fully ? craftCount : 0, fully, ...);
```

这里的关键：`acceptedCrafts` 只有"全插进（craftCount）"或"0"两种值，没有中间态。因为 `ICraftingMachine.pushPattern` 本身是布尔返回，eco 无法知道机器实际收了几份。

我们的 `SimplifyStonecuttingAssemblerBlockEntity` 只实现了 `ICraftingMachine`（AE2 原生接口），`pushPattern` 里 `canRun` 判定 `runs > cap` 直接 `return false`。于是：

- eco 探到 64 份 → 一次 `pushPattern` 推 64 → 我们上限截断到 32（或整批拒）→ 返回 false → `Admission.rejected(CAPACITY)`。
- 探测器按 `offered/2` 回退到 32 → 推 32 → 接受 → 但 `remembered` 记住的是 `inserted`，下次 `doubled` 又探 64。

**震荡的本质**：eco 的探测器需要一个"我能接收多少"的连续反馈，而标准 `ICraftingMachine` 只给布尔反馈；eco 只能靠翻倍试探 + 容量回退去逼近，逼近过程天然在"上次成功的量"和"翻倍失败的量"之间摆动。

eco 提供了解决这个反馈缺口的公开接口，但我们没实现：

- `ECOParallelCraftingProvider.eco$getAvailableParallelSlots()`（抽象）和 `eco$pushPatternBatch(pattern, inputs, copies, uuid)`（默认返回 false）。实现它，机器就能一次报告可收的并行份数。
- `ECOBatchCapacityProvider` 是另一个口，但全 jar 无人实现、无人查询，是预留空接口。

`ECOExternalProviderBlocking.isEnabled` 按 provider 类型硬编码（`PatternProviderLogic` / advanced_ae / eco 大工作站），没有注册口，改不了。

## 吞吐数字怎么读

- **机器能力**：满 6 卡 `SPEED_RATE=100`、一 tick 抽 1000 AE、进度一次加满，机器一 tick 做完一批。20 批/秒 × N 份只是"每 tick 都有料在等"时的上限，不是这条路线的实际吞吐。早先"理论 2560/s"就是把空转上限当成了路线吞吐，参照物错了。
- **512/s**：128 份档实测，和"探测周期 5 tick、每批做完歇约 4 tick、4 批/秒 × 128"精确吻合。
- **1543/s / 725/s**：64 份 / 16 份档实测。高级 AE 的 `ThroughputMonitorPart` 数的不是机器产出，是 ME 网络库存净变化率：`ThroughputCache.averagePerTick(20)` 取相邻采样点斜率再做算术平均，采样 20~100 tick 浮动、缓存 80 条、SECOND 窗口 20 秒、显示再 ×20。脉冲产出下读数对采样相位敏感，1543÷20=77/tick、725÷20≈36/tick，机器上没有任何档位的单批产出是这两个数，说明读数含平滑成分。
- **复核方法**：监测器切 TICK 模式看瞬时跳变（峰值 = 单批真实产出），或数固定时间内的网络增量。

## 结论与边界

- 装配室上限保持 64，不动。超过上限整批拒收、退回网络是设计行为，随后走逐次推料照常完成。
- 64↔32 震荡是 eco 探测器与标准 `ICraftingMachine` 布尔反馈之间的固有磨合，不是 bug，也不值得为它 Mixin `ECOProcessingPatternDispatcher`（踩"不改 eco 源码、只走公开 API"的边界）。
- 真要消除震荡、提高批量吞吐，唯一在公开 API 内的路是实现 `ECOParallelCraftingProvider`，让机器报告并行份数。这是另一档改动，需要评估 AE2 `ICraftingMachine` 与 eco 并行接口在同一 BE 上的共存，本次未做。
- 能量侧排除：`usageMultiplier=2.0` 与 `PowerMultiplier.CONFIG` 不是一回事，创造能源元件下抽电不构成瓶颈。
