# CPU 线程与并行：三家上游怎么做，我们最终停在哪

量自 2026-12-05 的 jar：`ae2omnicells-1.1.6.jar`、`advancedae-1.6.9-1.21.1.jar`、`megacells-4.11.0.jar`，AE2 基线 19.2.17。这里只记"并行线程怎么进 cluster"和"一个方块怎么同时给字节与线程"。

## AE2 原版口径

`ICraftingUnitType` 同时有 `getStorageBytes()` 和 `getAcceleratorThreads()`，`CraftingBlockEntity` 分别读这两个方法，`CraftingCPUCluster.addBlockEntity()` 把线程累加进 `accelerator`，`getCoProcessors()` 直接返回它。一个 type 的字节和线程各写各的，没有规定不能同时非零——三家都利用了这点。

单块硬闸在 `addBlockEntity()`：线程 `> 16` 抛 `IllegalArgumentException("Co-processor threads may not exceed 16 per single unit block.")`，否则 `accelerator += threads`。成型后不再检查，`accelerator` 是普通 int、无总量上限，`getCoProcessors()` 只有 `getfield; ireturn` 两条字节码。`CraftingCpuLogic.tickCraftingLogic()` 每 tick 用 `getCoProcessors() + 1` 当 ops 预算，所以并行数直接等于每 tick 步数、也线性放大耗电；`CraftingService` 按 `getCoProcessors()` 排序选 CPU。

**这套并行是单任务速度，不是同时跑几个任务。** `CraftingCPUCluster` 只有一个 `craftingLogic`，一次只跑一个 job。

## 三家上游

- **OmniCells**：`OmniCraftingUnitType` 一个 enum 同时存 `storageKb` 和 `processors`。BE 覆写 `getAcceleratorThreads()` 恒返回 0（`iconst_0; ireturn`）骗过 AE2 重复计数，另开 `getOmniCustomAcceleratorThreads()`；`CraftingCPUClusterMixin` 用 `@Shadow accelerator` + `@Inject addBlockEntity(HEAD)` 把自定义线程加回去；`CraftingServiceMixin` 把自建 BE 类的 cluster 塞回 `craftingCPUClusters`，否则服务不登记。
- **Advanced AE**：完全自建 cluster，不 mixin AE2。单块线程 ≤ 16 累加进 `accelerator`，超过抛上面的异常；乘数累加进 `acceleratorMultiplier`，`getCoProcessors()` 返回两者相乘。所谓"虚拟线程"就是这层乘数（8 线程 × 4 = 32），不是"一个物理块伪装多个 CPU"。后者是 `activeCpus` 那套逻辑切分，属于共享字节池多任务，与线程计算是两条独立的路。配置默认：量子线程 8（4–16）、多线程器 1（1–2）、倍率 4（2–8）。
- **MEGA Cells**：8 个 mixin 没有一个碰线程计算。`MEGACraftingUnitType.getAcceleratorThreads()` 只对 `ACCELERATOR` 返回 4，其余 0；两个 crafting mixin 做的是升级/降级时按命名空间分派（`getUpgradedBlock` 用 `WrapOperation`），跟上限无关。"MEGA 突破并行上限"的说法不成立，真正突破 16 硬闸的是 AAE 乘数。

## 自建执行链为什么没做

`CraftingCPUCluster` 的 access flags 是 `0x31`（PUBLIC + SUPER + **FINAL**），不能继承。要"一个集群并行多任务"只能复制整条链：AAE 的 `AdvCraftingCPUCluster` 只实现 `IAECluster`，内部 `HashMap<UUID, AdvCraftingCPU>` 每个各实现 `ICraftingCPU` 且自带 `AdvCraftingCPULogic`，`submitJob` 按 plan 字节现切；`AdvCraftingCPULogic` 与 AE2 的 `CraftingCpuLogic` 几乎逐行对应，差别是 `cluster` 换成 `cpu`，连 `ExecutingCraftingJob` 都复制了一份。成本是 cluster + cpu + logic + job + 一堆 service mixin。

借 AAE 现成执行链也走不通：字节/线程两路我们的 type 能冒充（AAE 字段声明是 AE2 的 `ICraftingUnitType`），但 `getStorageMultiplier()` / `getAccelerationMultiplier()` 是 `checkcast AAECraftingUnitType` 硬转，且 `AdvCraftingCPUCalculator.isValidBlockEntity` 只有一句 `instanceof AdvCraftingBlockEntity`——我们的 BE 是它的兄弟类，Java 单继承没法同时是两者，除非改成继承 AAE 的 BE（强依赖 AAE，没装的环境直接加载失败）。

ECO 库本身已有共享字节池多任务（`NEComputationCluster` 的 `activeCpus: Map` + `availableStorage: J`，`submitJob` → `trySpawnLocalJob` 按任务字节动态扣池，任务结束归还），执行链是 ECO 自己的，不碰 AE2 final 类，并通过 `CraftingServiceMixin` 接进 AE2 调度器。但**ECO 计算系统与 AE2 原生合成单元是两套独立 CPU 体系，不共用字节池**。

曾把 4M 字节并进 ECO 池（`CraftingPoolBridge` + 三个 mixin：向 `getTotalStorage()` 加字节，同时在 `updateCPUClusters()` / `getCpus()` 里隐藏我们的 AE2 cluster 防重复计价）。用户判定这条路没必要且没把 AE2 CPU 变成多任务系统，已全部删除：`CraftingPoolBridge.java`、`CraftingServiceGridAccess.java`、`CraftingServicePoolBridgeMixin.java`、`EcoComputationPoolBridgeMixin.java`、对应契约测试和 `ourStorageStaysAnAe2CpuWithoutAnEcoPool` GameTest，mixins 配置三项同步移除。两套 CPU 本来就在同一个 `CraftingService.getCpus()` 集合里竞争接单，桥接只解决字节池归属，不解决执行链归属。

## 三笔账要分清

面板上的 `co-processors` 是速度，不是"同时跑几个任务"。

- **任务槽位数**由 ECO 线程核心决定：`NEComputationCluster` 按核心 `getCPUThreads()` 生成 `ECOCraftingCPU`，每个 active CPU 接一个 job。`SimplifyTier.L1.getCPUThreads()` 默认 2，`L1_ENERGIZED_THREADING` 固定 16。
- **每任务速度**由 ECO 并行核心决定：`getCPUAccelerators()` 在 cluster 内累加，`getPooledParallelism()` 是网络池化值，`ECOCraftingCPU.getCoProcessors()` 直接读它。普通 L1 默认 24，`L1_PARALLEL_SWITCH` 固定 512，累加无设计上限。
- **字节池**由 ECO 计算单元决定：`getTotalStorage()` 收 drives 的 `getCPUTotalBytes()`，普通 L1 默认 `1_572_864`，盈能单元默认 `12L << 20`。每个 job 按 `plan.getByteLength()` 预留、结束归还。
- **我们的 4M 方块**是独立 AE2 CPU：字节 `1L << 22`、线程 16，走 `CraftingCPUCluster`，不进 ECO 池。基础单元字节 0、线程 16，两者拼起来正好 `4 MiB / 32 co-processors`。

想加并发槽位找 `L1_ENERGIZED_THREADING`，ECO 加速度找 `L1_PARALLEL_SWITCH`，AE2 CPU 加速度靠我们的单元线程数。GameTest 里 `energizedThreadingCoreInFirstSlotAddsThreads`、`formedComputationClusterExposesMultiTaskCapacity`、`ourTwoBlockCpuHasThirtyTwoCoProcessors` 分别钉住这几条不变量。

## 最终定案：纯 AE2 32 并行，放大只在玩偶

用户定案：不要 ECO 字节桥，也不要自建 active CPU；自有 CPU 保持 AE2 原版调度，只把并行做到 32。实现是两个成员各声明 16 线程，AE2 cluster 自己累加成 32——没有私有字段 accessor、没有 `CraftingService` 注入、没有 ECO 依赖，升级 AE2 时只受公开的 `ICraftingUnitType` 契约和 16 线程硬闸影响。

**"虚拟 100 个 16"有两种含义**：把线程数字放大到 1600 是可行的（每成员仍返回 16 过闸，再用 mixin 放大 `accelerator` 或 `getCoProcessors()`），但那只是单个 job 每 tick 跑 1601 步、耗电线性放大，小配方一 tick 完看不出差别；虚拟 100 个逻辑 CPU 各跑一个任务则是 active CPU 体系，AE2 原生没有。数字放大最后只在玩偶上留下，普通方块回到每块 16。

曾把普通方块从单块 16 提到 32（两块 64），用户后来要求削弱回 16 并明确"现在应该只在玩偶上有并行"：`VIRTUAL_THREADS_PER_OUR_BLOCK = 16` 和 mixin 里两个 `instanceof` 分支一起删掉。

放大器本体保留但只剩玩偶一条分支。`mixin/CraftingCPUCoProcessorAmplifierMixin` 在 `getCoProcessors()` 的 RETURN 遍历 `getBlockEntities()`，只对 `DollCraftingUnitBlock` 补 `VIRTUAL_THREADS_PER_YANG_DOLL = 108`。注入点选在读取时而不是 shadow `accelerator`，因为不写 NBT、formation 重访不会重复累加；声明值保持 12 过闸，12 + 108 = 120。常量放普通类 `block/crafting/CraftingCPUAmplifier`，不放 mixin——Mixin 校验会拒绝 mixin 类里的非 private static 字段。

`CraftingCoProcessorAmplifierTest` 用 ASM 读编译后的 mixin 字节码，钉住目标类、`getCoProcessors` 的 RETURN 注入、玩偶 `INSTANCEOF`、`IADD`、`setReturnValue`，并显式断言**没有** `CraftingStorage4MBlock` / `CraftingUnitBlock` 的 `INSTANCEOF`。GameTest `ourTwoBlockCpuHasThirtyTwoCoProcessors` 钉住两块 CPU = 32，`vanillaAe2CpuIsNotAmplified` 钉住纯 AE2 CPU 仍是 1。玩偶按 AE2 规则不与其他方块共集群，所以一个玩偶 cluster 里只会命中一次放大分支。注意 120 仍是单任务速度，耗电按每 tick 121 步放大，供电不足会拖慢而不是并行跑多任务。

## 4M 存储的两条获取路径

工作台无序配方 `simplify_crafting_storage_4m.json`：ECOP并行合成单元 + ECO - L4 存储组件 → 4M ECOP合成存储器；右键就地升级路径保留，还能 shift 空手取回组件，两者不冲突。GameTest `craftingStorage4MCanBeCraftedFromUnitAndComponent` 用真实 `RecipeManager.getRecipeFor` 喂两格输入，断言命中 `ShapelessRecipe` 且产物正确；`craftingStorage4MTakesAndReturnsItsComponent` 继续钉右键双向路径。配方总数 189→190、无序 58→59，`docs/guides/配方总览.md` 三处计数与表格行同步（`RecipeOverviewContractTest` 校验文件数、表格行数、jar 内 JSON 数三者一致）。
