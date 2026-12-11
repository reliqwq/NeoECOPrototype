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

即 `offered=64` 被拒时，候选回退值落在 `offered/2 = 32`；`offered=16` 对应 8。回退值再和 `inserted` / `previous` 取 max/min，落点会停在 8、16、32、64 这些 2 的幂上。下一轮 `doubled` 又往上翻，被拒再压回。**现场看到批量在 16 / 64 / 8 / 32 之间循环，正是这套翻倍 + 减半交替作用的结果**——不是随机抖动，每个值都是 2 的整数次幂。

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

eco 提供了解决这个反馈缺口的公开接口，但我专门查了它的注册链，**对我们的独立装配室走不通**，别再往这条路上花时间：

- `ECOParallelCraftingProvider` 的两个方法（`eco$getAvailableParallelSlots()` 抽象、`eco$pushPatternBatch(pattern, inputs, copies, uuid)` 默认 false）是 **provider 侧**接口。注册入口 `ECOParallelCraftingProviders.register(Class<? extends ICraftingProvider>, Adapter)` 第一个参数点名 `ICraftingProvider`——是样板供应器，不是我们实现 `ICraftingMachine` 的装配室。
- 全 jar 没有任何一处调 `register`——eco 自己也不用这个注册口，它是留给 addon 的空 API。eco 自家走并行是靠 provider 类直接 `implements`：`LargeWorkstationPatternProvider extends PatternProviderLogic implements ECOParallelCraftingProvider`。`find(provider)` 第一行 `instanceof ECOParallelCraftingProvider` 就认出来了，注册表只是给"不 implements 的第三方 provider"补适配。
- eco 的并行是 **provider + machine 一体**：`eco$getAvailableParallelSlots()` 问 controller `ECOLargeIntegratedWorkingStationBlockEntity.getMaxBatchParallelism()`，`eco$pushPatternBatch()` 直接调 controller 的 `acceptPatternBatch(pattern, inputs, copies, uuid)`。容量声明和收料是同一个 BE 的两个面。
- 我们是分离的：样板供应器是 AE2 原生 `PatternProviderLogic`（或 advanced_ae），装配室是另一块方块上的独立 `ICraftingMachine`。要让并行路径生效，得把 AE2 原生 provider 适配成并行 provider，再让 adapter 从 provider 反向找到后面的装配室、报告它的剩余容量、并在 `eco$pushPatternBatch` 里绕开标准 `pushPattern` 自己收料和扣账。`find()` 认的是 provider，我们那块 machine BE 根本进不了这条链。
- 就算硬做，还有三重风险：改动落在第三方 provider 上（不是我们的类）；绕过 `pushPattern` 后 AE2 的 `ListCraftingInventory` 扣料与 eco 的 energy reservation 要对平；同一装配室两个收料入口并存，绕开与标准路径会抢 `activeJob`。这条不是"改自己类"能收口的。
- `ECOBatchCapacityProvider` 真实身份是 `ECOFastPathDispatchProvider` 的默认桥（`eco$prepareFastPath` 转发 `eco$prepareBatch`），`eco$prepareBatch` 默认返回 null，全 jar 无实现、无查询，预留空接口。
- `ECOExternalProviderBlocking.isEnabled` 按 provider 类型硬编码（`PatternProviderLogic` / advanced_ae / eco 大工作站），没有注册口，改不了。

所以精确说法是：公开 API 里**有**容量反馈接口，但它长在 provider 侧、为 eco 自家 provider+machine 一体机设计。我们是 machine-only 的分离架构，接不进去；上一轮"实现它就行"的说法对独立装配室不成立。

## 吞吐数字怎么读

**先纠正一个错误口径**：早先把 `beginRun(tick, 5)` 当成"每 5 tick 才推一批"的节流，算出"4 批/秒 × 128 = 512/s"。这是错的。5 tick 是 `ProbeState` 重新决定批量大小的**探测周期**，不是推料周期——`tickCraftingLogic` 每 tick 都调 `executeCrafting`，推料每 tick 都在发生。

现场数据直接证伪了旧模型：1 倍样板实测 531/s。若真每 5 tick 推一批，1 份/批 × 4 批/秒 = 4/s，和 531 差两个数量级。所以推料是满 tick 跑的，批量大小在探测点动态变化。

**现场读数汇总**（样板倍率 → 吞吐）：

| 样板倍率 | 吞吐 | 读数 ÷ 20 |
|---|---|---|
| 1 | 531/s | ≈27/tick |
| 16 | 725/s | ≈36/tick |
| 64 | 1543/s | ≈77/tick |
| 128 | 512/s | ≈26/tick |

批量实际在 **16 / 64 / 8 / 32** 之间来回跳——全是 2 的幂，正是 `doubled(remembered)` 翻倍与 `offered/2` 回退交替作用的结果。这也说明单个"样板倍率"不决定吞吐：真实批量是探测器独立摸出来的，和样板里编码几份不是一回事。

**读数本身不可直接当吞吐**：高级 AE 的 `ThroughputMonitorPart` 数的不是机器产出，是 ME 网络库存净变化率。`ThroughputCache.averagePerTick(20)` 取相邻采样点斜率再做**算术平均**，采样间隔 20~100 tick 浮动、缓存 80 条、SECOND 窗口 20 秒、显示再 ×20。批量在 8~64 之间震荡、产出是脉冲式的，这个读数对采样相位非常敏感。上表÷20 得到的 26/36/77/tick 没有任何一个是稳定的单批产出，说明读数是震荡 + 平滑的混合结果，不是某个档位的真实速率。

**复核方法**：监测器切 TICK 模式看瞬时跳变（峰值 = 单批真实产出，能看到 8/16/32/64 的跳变），或数固定时间内的网络增量。要拿确定结论必须有这两个之一的现场数据，当前的 SECOND 读数只够定性。

## 真要提吞吐：多机轮转，不是调单台

单台机器的 8/16/32/64 震荡消除不了，但 eco 的调度层本来就是按"多 provider 轮转"设计的，`ECOProviderCursor` 给每个 pattern 维护一份 provider 列表 + `next` 游标：

- `availableProviders` 从 `next` 开始环形遍历（`index = (start + checked) % size`），用 `isBusy()` 跳过忙的 provider，找到可用的就 dispatch；
- `advanceAfter(pattern, provider)` 成功后把游标推到 `next = (index + 1) % size`；
- 游标按 pattern 分键，revision/tick 变了才重建列表。

所以同一配方多放几台**样板供应器 + 各自的装配室**，eco 会轮着推，每台机器各自跑自己的 64 份档，吞吐近似按台数叠加。这是不改任何代码、不碰 eco 源码、不破坏独立装配室架构的扩容方式。前提是每台供应器带自己的机器，别让多台供应器指向同一台机器（那会抢 `activeJob`）。

其它两个公开口查过，都不解决批量问题：`ECOExternalCrafting.register(Adapter)` 是给外部 CPU 接管的（ ownsDispatch/accepts/submit/bigOrder，和我们没注册的 `ECOExternalCpuSupport` 一族），`ECOCraftingDispatchPolicyRegistry.register` 只有 `mayTick` / `isProviderAvailable` 两个开关，都控制不了批量大小。

## 结论与边界

- 装配室上限保持 64，不动。超过上限整批拒收、退回网络是设计行为，随后走逐次推料照常完成。
- 批量在 8/16/32/64 之间震荡是 eco 探测器与标准 `ICraftingMachine` 布尔反馈之间的固有磨合，不是 bug，也不值得为它 Mixin `ECOProcessingPatternDispatcher`（踩"不改 eco 源码、只走公开 API"的边界）。
- 提高吞吐的正解是**多机轮转**（见上节），不是让单台吃更大批量。单台 64 份档已经是最快的稳定档。
- 能量侧排除：`usageMultiplier=2.0` 与 `PowerMultiplier.CONFIG` 不是一回事，创造能源元件下抽电不构成瓶颈。
