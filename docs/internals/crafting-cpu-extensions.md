# 三个附属模组的 CPU 线程扩展手法

量自 2026-12-05 的 jar：`ae2omnicells-1.1.6.jar`、`advancedae-1.6.9-1.21.1.jar`、`megacells-4.11.0.jar`。AE2 基线 `19.2.17`。这里只记「并行线程怎么进 cluster」和「一个方块怎么同时给字节与线程」——贴图/模型那套另见 `贴图工作区/`。

## AE2 原版的口径

`ICraftingUnitType` 有 `getStorageBytes()` 和 `getAcceleratorThreads()` 两个方法，但 `CraftingBlockEntity.getStorageBytes()` / `getAcceleratorThreads()` 是**分别读 type 的这两个方法**。`CraftingCPUCluster` 在 `addBlockEntity` 里把每个 BE 的线程累加到自己的 `accelerator` 字段，`getCoProcessors()` 直接返回它。原版一个 type 的 threads 和 bytes 是各写各的，没有任何规定说不能同时非零——**三个 mod 都利用了这一点**，但只有 Omni 把一个方块做成「存储 + 并行」的混合体。

## OmniCells：一个 type 同时给字节和线程

做法最直接，没有自建 cluster：

- `OmniCraftingUnitType` 是 enum，构造子里同时存 `storageKb` 和 `processors` 两个分量。`getStorageBytes()` 返回 `storageKb * 1024`，`getAcceleratorThreads()` 返回 `processors`。一个 type 同时带两种容量。
- `OmniCraftingBlockEntity extends CraftingBlockEntity implements IAcceleratorThreadsProvider`。注意它**覆写了 `getAcceleratorThreads()` 返回 0**（offset 0-1: `iconst_0; ireturn`），另开 `getOmniCustomAcceleratorThreads()` 去读 `getUnitBlock().type.getAcceleratorThreads()`。这一步是关键：AE2 自己的 cluster 累加走的是 `getAcceleratorThreads()`，返回 0 就不会被 AE2 重复计数。
- `CraftingCPUClusterMixin` 用 `@Shadow private int accelerator` 直接挂到 AE2 cluster 已有字段，再 `@Inject(method = "addBlockEntity", at = @At("HEAD"))` 判断 BE 是不是 `IAcceleratorThreadsProvider`，是就把 `getOmniCustomAcceleratorThreads()` 加进 `accelerator`。
- `CraftingServiceMixin` 补了一个洞：遍历 `grid.getMachines(OmniCraftingBlockEntity.class)`，把它们的 cluster 塞回 `craftingCPUClusters`，并把 lastLink 交给 `addLink`——否则自建 BE 类的 cluster 不会被服务登记。

**为什么这么绕**：AE2 的 `getAcceleratorThreads()` 参与它自己的 cluster 计算，直接返回 processors 会让线程被算两次；把自定义线程走独立接口 + 独立 mixin 注入，就能一边骗过 AE2 的重复计数、一边把线程加进同一个字段。

## Advanced AE：虚拟线程 = 乘数，不是真线程

AAE 完全**自建 cluster**（`AdvCraftingCPUCluster implements IAECluster`），不 mixin AE2 的。核心字段：`accelerator`、`acceleratorMultiplier`、`storage`、`storageMultiplier`，加上一个 `HashMap<UUID, AdvCraftingCPU> activeCpus`——一个物理多方块被切成多个逻辑 CPU。

线程入口 `addBlockEntity(AdvCraftingBlockEntity)`：

- `getAcceleratorThreads()` ≤ 16 才累加进 `accelerator`，超过 16 **抛 `IllegalArgumentException("Co-processor threads may not exceed 16 per single unit block.")`**。这是单块硬闸。
- `getAccelerationMultiplier()` > 0 则累加进 `acceleratorMultiplier`。
- `getCoProcessors()` 返回 `accelerator * acceleratorMultiplier`（乘数 ≤ 0 时跳过乘法）。

所谓「虚拟线程」就是这层乘法：单块最多 16 线程，但乘数把它放大。配置默认值（`AAEConfig$CommonConfig`，参数顺序 default/min/max）：

| 配置 | 默认 | 范围 |
|---|---|---|
| `quantumComputerAcceleratorThreads` | 8 | 4–16 |
| `quantumComputerMaxMultiThreaders` | 1 | 1–2 |
| `quantumComputerMultiThreaderMultiplication` | 4 | 2–8 |
| `quantumComputerDataEntanglerMultiplication` | 4 | — |

`AAECraftingUnitType` 的 `getAcceleratorThreads()` 只对 `ordinal == 1 || ordinal == 5` 的配置档返回 `quantumComputerAcceleratorThreads`，其余返回 0；`getAccelerationMultiplier()` 只对 `MULTI_THREADER` 返回配置的倍率。存储侧另有 `getStorageMultiplier()`（只有 `STORAGE_MULTIPLIER` 档返回配置倍率），`recalculateRemainingStorage()` 里算 `storage * storageMultiplier`。

**这里要分清两件事**：AAE 的「虚拟线程」是**乘数倍率**（把 8 线程乘成 32），不是「一个物理块伪装成多个 CPU」；后者是 `activeCpus` 那套逻辑切分，属于把大 CPU 拆成多个可并行提交的作业，跟线程数计算是两条独立的路。

### `activeCpus` 多任务切分（2026-12-05 补，逐条对过字节码）

AE2 的 `CraftingCPUCluster` 同时实现 `IAECluster` 和 `ICraftingCPU`，字段里只有**一个** `craftingLogic: CraftingCpuLogic`，`submitJob` 往这一个 logic 提交——原版一个 cluster 一次只能跑一个任务。要并行多任务，AAE 是这么绕的：

- `AdvCraftingCPUCluster` **只实现 `IAECluster`**，不再实现 `ICraftingCPU`。真正的 `ICraftingCPU` 是内部 `HashMap<UUID, AdvCraftingCPU> activeCpus` 里的每个 `AdvCraftingCPU`，各自实现一个 `ICraftingCPU` 且自带一份 `AdvCraftingCPULogic`（字段：uniqueId / bytes / cluster / craftingLogic / finalOutput）。
- `submitJob(grid, plan, src, requester)`：先查 `isActive()` 和 `getAvailableStorage() >= plan.getByteLength()`，然后 `UUID.randomUUID()` + `new AdvCraftingCPU(cluster, uuid, byteLength)`，调它的 `craftingLogic.trySubmitJob(...)`；成功就 `activeCpus.put(uuid, cpu)` 并 `recalculateRemainingStorage()`。**每个任务生成一个独立逻辑 CPU，字节按任务规划长度现切。**
- `recalculateRemainingStorage()`：`remaining = storage * (storageMultiplier>0 ? storageMultiplier : 1) - Σ(activeCpus.bytes)`。`getRemainingCapacityCPU()` 在 remaining 变了时重建一个临时 CPU，用作「还能塞下多大任务」的探针。
- `getActiveCPUs()` 遍历 activeCpus，把还活着（logic 有 job 或还在等待）的留下，已完成/删除的 UUID 收进列表交给 `killCpu(uuid)` 清算。
- `MixinCraftingService.onGetCpus(...)` 是关键桥：把每个 AAE cluster 的 `getActiveCPUs()` 全部 `builder.add(...)`，外加 `getRemainingCapacityCPU()`。这样 AE2 的 `CraftingService.getCpus()` 看到的不是「一个 cluster」，而是一堆独立 `ICraftingCPU`，调度器自然会并行派单。
- `MixinCraftingService.onSubmitJob(...)` 判断传进来的 `ICraftingCPU` 是不是 `AdvCraftingCPU`：是就直接走它的 submit；不是就 `findSuitableAdvCraftingCPU(plan, src)` 找最合适的 AAE cluster 再提交。
- 还有 `onInsertIntoCpus / onGetRequestedAmount / onHasCpu / onRemoveNode / onAddNode / tickAdvClusters1/2 / addLink` 一堆配套的注入点，维护这些逻辑 CPU 的增删和网格登记。

**成本重点**：`AdvCraftingCPULogic` 的字段和方法签名与 AE2 `CraftingCpuLogic` 几乎逐行对应，唯一差别是 `cluster: CraftingCPUCluster` 换成 `cpu: AdvCraftingCPU`、多一个 `markedForDeletion`；它连 `ExecutingCraftingJob` 都复制成了 `net.pedroksl...ExecutingCraftingJob`。原因是 AE2 的 `CraftingCpuLogic` 构造函数强绑 `CraftingCPUCluster`，没法挂到自定义逻辑 CPU 上。所以「一个物理 CPU 并行多任务」= **复制整条执行链**（cluster + cpu + logic + job + 一堆 service mixin），不是加个字段能解决的。

对我们的取舍：AE2 原生就允许多个独立 cluster 各跑各的，「多任务」本来就做得到；`activeCpus` 真正解决的是「一个大方块的字节池动态共享给多个任务」，而不是突破「同时只能跑一个」。我们要做先分清目标——只是想要多个任务并行，多建几个 CPU 就行；想要一个共享存储池切成多任务，才需要上面这一整套。

### 另类方案：直接借用 AAE 的执行链（2026-12-05 验证）

不复制执行链，而是想办法让我们的方块被 AAE 认成量子计算机部件，白嫖它现成的 `activeCpus` + 乘数。逐条对过字节码后的可行性：

- AAE 的 `AAEAbstractCraftingUnitBlock.type` 字段声明就是 `appeng.block.crafting.ICraftingUnitType`（不是自己的 enum），`AdvCraftingBlockEntity.getStorageBytes()` / `getAcceleratorThreads()` 走 `invokeinterface`。所以**字节和线程两路，我们的 type 天然能冒充**。
- 但 `getStorageMultiplier()` / `getAccelerationMultiplier()` 是 `checkcast AAECraftingUnitType` + `invokevirtual`——硬转成 AAE 的 enum。我们的 type 不是这个 enum，cluster 一算乘数就 `ClassCastException`。要绕就得再 mixin 这两个方法。
- 致命的一关在 cluster 形成：`AdvCraftingCPUCalculator.isValidBlockEntity(BlockEntity)` 只有一句 `instanceof AdvCraftingBlockEntity`；`updateBlockEntities` 里所有邻居都 `checkcast AdvCraftingBlockEntity` 再调 `updateStatus`。我们的 BE 是 AE2 的 `CraftingBlockEntity`，与 AAE 的 BE 是兄弟类（`AENetworkedBlockEntity` 的两个子类），Java 单继承没法同时是两者——除非把我们的 BE 整个改成继承 `AdvCraftingBlockEntity`（那就强依赖 AAE，没装的环境直接加载失败）。
- `AdvCraftingCPUCalculator` 的 cluster 创建也只从 AAE 的 BE 起点。就算用 mixin 放行邻居判定，起点这块还得再拦一次。

**结论**：借用 AAE 执行链不是「改几行」——字节/线程能冒充，但乘数硬转 + BE 类型硬判定这两关要求要么改我们的 BE 继承树（强依赖 AAE），要么堆好几个 mixin 且随时被 AAE 升级打断。它跟「自己复制一份执行链」是两种成本，没有免费的午餐。如果只是想要乘数效果，正路还是给 AE2 cluster 加 multiplier（一个 mixin）；如果想要共享字节池多任务，正路是自己建逻辑 CPU。

### 「继承 CraftingCPUCluster」走不通（2026-12-05 纠正）

一度以为找到了捷径：`CraftingCpuLogic` 对 cluster 的访问全是 `invokevirtual`（`isActive / updateOutput / getAvailableStorage / getGrid / getCoProcessors / getLevel / getSrc / markDirty`），且都是 public 非 final，似乎继承 `CraftingCPUCluster` 重写这几个方法就能复用原版 logic。**错在漏查了类本身**：`CraftingCPUCluster` 的 access flags 是 `0x31`（PUBLIC + SUPER + **FINAL**），不能继承。所以逻辑 CPU 只能是独立类，AAE 复制 `CraftingCPUCluster` + `CraftingCpuLogic` + `ExecutingCraftingJob` 三件套是必需的，不是偷懒。

不过这个反汇编有个有用的副产品：logic 对 cluster 全是虚方法调用，没有直接读字段。照抄 `CraftingCpuLogic` 时，把 `cluster: CraftingCPUCluster` 换成自己的 CPU 类型（或接口），其余调用原样保留即可，不用逐方法重写逻辑——AAE 的 `AdvCraftingCPULogic` 与它逐行对应正是这么来的。

**最终账目（已被 ECO 证伪，见下一节）**：要实现「一个大方块共享字节池切给多任务」，原本以为是 AAE 那条路——自建 cluster / cpu / logic / job 四类 + service 注入，没有更短的捷径。但 ECO 库已经把这件事做完了，见下节。

### ECO 库原生就有共享字节池多任务（2026-12-05 决定）

前面几节全在论证「要自己造一套」。漏掉的前提是：**项目依赖的 `neoecoae`（当前编译目标 21.3.1-beta2）本身就是一个自带多任务虚拟线程的 CPU 系统**，不需要复制任何执行链。

- `NEComputationCluster`（`cn.dancingsnow.neoecoae.multiblock.cluster`）字段里就有 `activeCpus: Map`、`availableStorage: J`、`threadingCores`、`parallelCores`、`fakeCpu`。
- `submitJob(grid, plan, src, requester)` → `trySpawnLocalJob`：遍历 `threadingCores`，每个 `ECOComputationThreadingCoreBlockEntity.spawn(...)` 出一个 `ECOCraftingCPU`，调它的 `ECOCraftingCPULogic.trySubmitJob(...)`，成功后 `registerActiveJob` 塞进 `activeCpus`。
- `recalculateRemainingStorage()`：`availableStorage = min(totalStorage, getActiveJobBytes(...))`，即**按任务规划字节动态扣共享池**；任务结束 killCpu 后归还，和网络模式的 `reservationsFit` 联动。
- `ECOCraftingCPU.getCoProcessors()` 读 `cluster.getPooledParallelism()`，`getAvailableStorage()` 读池、`isActive()` 读 cluster —— 这就是 AAE `activeCpus` 那套的 ECO 原生版，且执行链（`ECOCraftingCPULogic` + `ExecutingCraftingJob` + `ECOCraftingCpuPersistence`）是 ECO 自己的，不碰 AE2 的 final 类。
- ECO 通过 `mixins/ae2/crafting/CraftingServiceMixin` 和 `mixins/advanced_ae/crafting/AdvancedAeCraftingServiceMixin` 把这套 CPU 同时接进 AE2 和 AAE 的调度器；`getCpus()` 直接改过。

**关键区分**：ECO 这套虚拟线程 CPU 属于**计算系统**（`simplify_computation_system` / `simplify_computation_drive` / `simplify_computation_threading_core` / `simplify_computation_parallel_core` 组成的 `NEComputationCluster`），和 AE2 原生合成单元（我们的 4M 存储/基础单元，`CraftingCPUCluster`）是**两套独立 CPU 体系**，不共用字节池。我们项目已经把 L1 全套计算方块注册进 `ModRegistration`，还有 `SimplifyTier.L1_PARALLEL_SWITCH`(`getCPUAccelerators()=512`) 和 GameTest 覆盖。

**结论**：想要「一个大方块共享字节池切给多任务 / 虚拟线程」，正路是走 ECO 计算系统那条已经做好的线，而不是给 AE2 合成单元自建四类。若目标是让 AE2 合成单元也有这能力，那才需要把两者的桥接做出来（一个全新课题，且要先把 ECO 的 `NEComputationCluster` 计算器与 AE2 `CraftingCPUCalculator` 的关系理清）。任务 #18 原描述「自建四类」基于错误前提，作废。

**验证落地**：项目里已有的 GameTest 覆盖了这条线的关键参数——`energizedThreadingCoreInFirstSlotAddsThreads` 钉住 `maxThreads`（16 线程核心 = 16 个 `ECOCraftingCPU`），`formedComputationHostAppearsInTheCpuList` 钉住 CPU 列表（eco 的 `onGetCpus` 把 `getActiveCPUs()` + `fakeCpu` 露给 AE2 调度器）。2026-12-05 补了 `formedComputationClusterExposesMultiTaskCapacity`，钉住空闲三不变量：`maxThreads > 1`、`availableStorage == getTotalStorage()`（共享池满）、`getActiveCPUCount() == 0`。到此无需再为「ECO 能不能多任务」写端到端提交测试：`recalculateRemainingStorage` 的按任务扣减是 ECO 自己的实现，逐条对过字节码即可，而真实提交要拉配方原料和 worker 机器，测的是别的子系统、且脆弱。

## 桥接 AE2 合成单元与 ECO 池：已删除（2026-12-05）

用户一度要求把 4M 字节并进 ECO 共享池。反汇编确认技术上能桥：两套 cluster 各管各的成型，汇合点在 `CraftingService`；ECO 的字节来自 `NEComputationCluster.getTotalStorage()`，而 AE2 的 4M 字节存在 `CraftingCPUCluster.storage`。当时的实现由 `CraftingPoolBridge` 加三个 mixin 组成：向 ECO 的 `getTotalStorage()` 加字节，同时在 `updateCPUClusters()` / `getCpus()` 里隐藏我们的 AE2 cluster，防止同一份字节被静态 AE2 CPU 和动态 ECO 池各算一次。

后来用户判断这条路没必要，且它没有把 AE2 CPU 变成多任务系统：ECO 的 active CPUs 仍然属于 ECO，桥进去的只是字节账本。实现已全部删除：`integration/ae2/CraftingPoolBridge.java`、`mixin/CraftingServiceGridAccess.java`、`mixin/CraftingServicePoolBridgeMixin.java`、`mixin/EcoComputationPoolBridgeMixin.java`、对应契约测试和 `ourStorageStaysAnAe2CpuWithoutAnEcoPool` GameTest，mixins 配置里的三项也已移除。现在我们的方块永远是普通 AE2 CPU，不进 ECO 池，也不从 AE2 CPU 列表里消失。

这里保留一段结论备查：**两套 CPU 本来就在同一个 `CraftingService.getCpus()` 集合里竞争接单**；我们做的桥接只解决字节池归属，不解决 CPU 执行链归属。真要让自有 CPU 本体多任务，要么接进 ECO 的 cluster/成员体系，要么复制 AAE 那种 active cluster/cpu/logic/job 四件套。用户已判定没必要。

## MEGA Cells：没有突破上限，只是单块 4 线程

翻遍 jar 的 8 个 mixin，没有任何碰 `CraftingCPUCluster` / `CraftingService` / 线程计算的代码。`MEGACraftingUnitType.getAcceleratorThreads()` 只对 `ACCELERATOR` 这个 enum 常量返回 **4**，其余 0；`MEGAConfig` 里也没有线程倍率项（只有 `spentNuclearWasteAllowed` 和 AppMek 开关）。

MEGA 的两个 crafting mixin 做的完全是另一件事——**升级/降级时认自己的命名空间**：`AbstractCraftingUnitBlockMixin` 用 `WrapOperation` 包住 `getUpgradedBlock`，如果当前方块在 `megacells` 命名空间就返回 `MEGA_CRAFTING_UNIT`、否则 AE2 的；`CraftingBlockItemMixin` 同样处理拆下升级后放回哪种基础单元。跟线程上限无关。

所以「MEGA 突破并行上限」这个说法不成立——它只是把加速单元做成 4 线程一块，跟 AE2 原版加速器一样靠多放几块堆。真正突破 16 线程硬闸的是 AAE 的乘数。

## 对我们的启示

- 我们的 `CraftingUnitType` / `CraftingStorage4MType` 走的是标准 `getStorageBytes()` / `getAcceleratorThreads()`，天然能同时给字节和线程——要加并行单元不需要 Omni 那套绕路。
- 若要做「线程倍率」类方块，抄 AAE 的 `acceleratorMultiplier` 思路（自建 cluster 或 shadow 字段 + getCoProcessors 改写），但单块线程别超 16——AAE 硬抛异常。
- `getUpgradedBlock` 按命名空间分派是 MEGA 解决「自有外壳升级链」的手法，比我们当前用 Mixin 拦 `useItemOn` 更接近上游范式；以后要扩展一族方块时可以参考。

## 线程、并行和字节分别由谁决定（2026-12-05）

这里有三个数经常混在一起：任务槽位数、每任务协处理器数、总字节池。AE2 面板显示的 `co-processors` 是速度，不是「同时跑几个任务」；ECO 的线程核心才是任务槽位，计算存储才是能接多大计划。

AE2 原生侧由 `CraftingCPUCluster.addBlockEntity()` 把每个 `CraftingBlockEntity` 的两路值各自累加：`getStorageBytes()` 进 `storage`，`getAcceleratorThreads()` 进 `accelerator`。现在我们的 `CraftingStorage4MType` 是 `BYTES_4M = 1L << 22`、线程 16；`CraftingUnitType` 是字节 0、线程 16。两者都卡在 AE2 单块 16 线程硬闸上，所以一个基础单元 + 一个 4M 存储形成的 CPU 正好 `4 MiB / 32 co-processors`。这是 AE2 原生 CPU，不走自定义线程接口，也不进 ECO 共享池；它仍然一个 cluster 一次只跑一个任务，32 只表示这个任务跑得快。

ECO 侧拆成三笔账：

- 任务槽位数由线程核心决定。`NEComputationCluster` 按核心的 `getCPUThreads()` 生成 `ECOCraftingCPU`，每个 active CPU 接一个 job。`SimplifyTier.L1.getCPUThreads()` 读 `L1_CPU_THREADS`，配置默认 2；`L1_ENERGIZED_THREADING` 固定 16。所以想提高「同时接几个任务」，加线程核心，不是加存储。
- 每任务速度由并行核心决定。`getCPUAccelerators()` 在 cluster 内累加，`getPooledParallelism()` 是网络池化后的值，`ECOCraftingCPU.getCoProcessors()` 直接读它。普通 L1 并行核心读 `L1_CPU_ACCELERATORS`，默认 24；`L1_PARALLEL_SWITCH` 固定 512，累加没有设计上限。所以想让单个任务更快，加并行核心。
- 字节池由计算单元决定。`NEComputationCluster.getTotalStorage()` 收 drives 的 `getCPUTotalBytes()`；普通 L1 读 `L1_CPU_TOTAL_BYTES`，默认 `1_572_864`，盈能计算单元读 `ENERGIZED_CELL_TOTAL_BYTES`，默认 `12L << 20`。有网络集群时再走 `getPooledTotalStorage()` 做跨机池化。每个 job 按 `plan.getByteLength()` 从共享池预留，结束时归还。我们的 4M 方块不进这个池，它是独立的 AE2 CPU 字节。

因此 4M 合成存储是普通 AE2 CPU 的一半：4 MiB 字节 + 16 co-processors；和基础单元拼起来就是 4 MiB + 32 co-processors。它不会增加并发槽位，也不会变成 ECO active CPU。加槽位找 `L1_ENERGIZED_THREADING`，ECO 加速度找 `L1_PARALLEL_SWITCH`，AE2 CPU 加速度靠我们的单元线程数。GameTest 里 `energizedThreadingCoreInFirstSlotAddsThreads`、`formedComputationClusterExposesMultiTaskCapacity` 和 `ourTwoBlockCpuHasThirtyTwoCoProcessors` 分别钉住这几条不变量。

### 给 4M 方块加线程/并行的判据（2026-12-05）

用户问能否给 `CraftingStorage4MType` 加线程和并行。最后定成 AE2 原路：

- AE2 的 `getAcceleratorThreads()` 直接进 `CraftingCPUCluster.addBlockEntity()`。反汇编 AE2 19.2.17：`getStorageBytes() > 0` 累加 `storage`，`getAcceleratorThreads() > 0` 累加 `accelerator`，且**单块硬闸 16**——超过就抛 `IllegalArgumentException("Co-processor threads may not exceed 16 per single unit block.")`。`getCoProcessors()` 直接返回 `accelerator`。这提升的是单任务速度，不是同时任务数。当前 `CraftingStorage4MType` 和 `CraftingUnitType` 都返回 16；一个基础单元 + 一个 4M 存储正好凑到 32，不能把 32 硬写在单块上。
- ECO 的并行是另一套：`NEComputationCluster.getCPUAccelerators()` 只 stream `parallelCores`，`getPooledParallelism()` 有 `networkCluster` 时读 `NEComputationNetworkCluster.getTotalParallelism()`，否则读 `getCPUAccelerators()`。我们的 AE2 方块不贡献 ECO 并行；此前讨论过的并行桥没有实现，字节桥也已经删除。
- 「同时跑几个任务」是任务槽位，来自 ECO 的 `threadingCores` / `getMaxThreads()`，不是 AE2 `accelerator`，也不是 ECO `parallelCores`。给 4M 方块加线程不会增加槽位；要增加槽位只能加线程核心，或做一整套自建 active CPU 系统。用户已判定没必要。

### 结论：只做 AE2 原生 32 并行（2026-12-05）

用户最后定案：不要 ECO 字节桥，也不要自建 active CPU；这个 CPU 保持 AE2 原版调度，只把并行做到 32。实现就是两个成员各 16 线程：基础单元 16，4M 存储 16，AE2 cluster 自己累加成 32。这样没有私有字段 accessor、没有 `CraftingService` 注入、没有 ECO 依赖，升级 AE2 时只受公开的 `ICraftingUnitType` 契约和那条 16 线程硬闸影响。

AE2 原生 `CraftingCPUCluster` 仍然只有一个 `craftingLogic`，一次只跑一个 job；`getCoProcessors()` 的 32 只决定单个任务跑得快。ECO 的多任务由 `NEComputationCluster` 的线程核心生成多个 `ECOCraftingCPU`，那是另一套系统，和我们的 4M CPU 不混。用户已判定继续打通两套执行链没必要。

### 虚拟 100×16 并行的可行性（2026-12-05）

用户问能否用「虚拟 100 个 16 并行」突破单方块 16 上限。反汇编 AE2 19.2.17 后的判据：

- 16 硬闸**只在 `CraftingCPUCluster.addBlockEntity()`** 一处：读 `CraftingBlockEntity.getAcceleratorThreads()`，`> 16` 就抛 `IllegalArgumentException("Co-processor threads may not exceed 16 per single unit block.")`，否则 `accelerator += threads`。成型之后不再检查。
- `accelerator` 是普通 `int` 字段，**没有总量上限**。`getCoProcessors()` 只有两条字节码：`getfield accelerator; ireturn`。
- `CraftingCpuLogic.tickCraftingLogic()` 每 tick 用 `cluster.getCoProcessors() + 1` 作为本 tick 的 ops 预算，循环调 `executeCrafting(ops, ...)`；`executeCrafting` 里每成功一步都 `calculatePatternPower` → `extractAEPower(MODULATE, CONFIG)`。所以并行数直接等于每 tick 步数，也直接放大耗电。
- `CraftingService` 的 FAST_FIRST/LAST 比较器按 `getCoProcessors()` 排序选 CPU。

因此「虚拟 100 个 16」有两种完全不同的意思：

1. **虚拟协处理器数字（AAE 乘数 / Omni 注入）**：可行，且不需要 100 个方块。让每个成员仍返回 16 过闸，再用 mixin 把 `accelerator` 或 `getCoProcessors()` 放大到 1600。AAE 是把 `getCoProcessors()` 改成 `accelerator * acceleratorMultiplier`；Omni 是 `@Shadow accelerator` + `@Inject addBlockEntity(HEAD)` 加自定义线程。这是对现有 cluster 改一个 int，成本很小。
2. **虚拟 100 个逻辑 CPU 各跑一个任务**：那是 active CPU 体系，AE2 原生没有，必须自建执行链或接 ECO，不属于「改数字」。

数字路线的代价必须说清：`getCoProcessors()` 是**单任务速度**，1600 意味着单个 job 每 tick 跑 1601 步，不是 100 个任务同时跑；耗电按步数线性放大，需要足够 AE 供电；小配方一 tick 就完，看不出差别，只有超大配方才有意义；改动落在 AE2 私有字段/方法上，升级要重新对字节码，适合用契约测试钉住。"虚拟 100 个 16"只是用户举例，不是目标；数字放大最后只在玩偶上留下，普通方块回到 AE2 原生的每块 16。

### 曾经的单块 16→32 放大器，现已撤回（2026-12-05）

曾经把我们的合成单元和 4M 存储各从单块 16 提到单块 32，两块 CPU 就是 64。用户后来定案削弱回每块 16，并明确「现在应该只在玩偶上有并行」——`VIRTUAL_THREADS_PER_OUR_BLOCK = 16` 和 mixin 里那两个 `instanceof` 分支一起删掉，普通方块就是普通 AE2 成员，不再有虚拟线程。

放大器本体保留，但只剩玩偶一条分支：`mixin/CraftingCPUCoProcessorAmplifierMixin` 在 `getCoProcessors()` 的 RETURN 遍历 `getBlockEntities()`，只对 `DollCraftingUnitBlock` 补 `VIRTUAL_THREADS_PER_YANG_DOLL = 108`。注入点选在读取时而不是 shadow `accelerator` 字段，是因为不写 NBT、formation 重访不会重复累加；AE2 的 `addBlockEntity()` 单块 16 硬闸照过——玩偶声明 12，普通方块声明 16，都不超闸。

放大常量放在普通类 `block/crafting/CraftingCPUAmplifier`，不放 mixin 里——Mixin 校验会拒绝 mixin 类里的非 private static 字段（`contains non-private static field`）。它是编译期常量，mixin 和测试都内联引用，无运行时耦合。

**只认玩偶**：`CraftingCoProcessorAmplifierTest` 用 ASM 读编译后的 mixin 字节码，钉住目标类、`getCoProcessors` 的 RETURN 注入、玩偶 `INSTANCEOF`、`IADD`、`setReturnValue`，并显式断言**没有** `CraftingStorage4MBlock` / `CraftingUnitBlock` 的 `INSTANCEOF`（防止有人把普通方块的免费线程加回来）。GameTest `ourTwoBlockCpuHasThirtyTwoCoProcessors` 钉住两块 CPU = 32，`vanillaAe2CpuIsNotAmplified` 钉住纯 AE2 CPU 仍是 1。

### 玩偶 CPU 接入同一放大器：120 MiB + 120 并行（2026-12-05）

用户说 yang咪口算单元应当是 120M 存储 + 120 并行，并要求把刚做的「突破单块 16」办法也套上去。玩偶不能直接把 `DollCraftingUnitType.acceleratorThreads` 写成 120——`CraftingCPUCluster.addBlockEntity()` 的单块 16 硬闸会在成型时抛异常，方块直接变不了 CPU。所以沿用放大器那条路：**声明值保持 12 过闸，读取端补足到 120**。

- `ModRegistration.newYang120CpuDoll` 的字节从 `12L << 20` 改成 `120L << 20`；线程声明值仍是 12。
- `CraftingCPUAmplifier` 增加常量 `VIRTUAL_THREADS_PER_YANG_DOLL = 108`，即 12 + 108 = 120。
- 放大器 hook 的方块判断加 `instanceof DollCraftingUnitBlock` 分支，命中就加 108；原有我方两块仍是 16，纯 AE2 不受影响。玩偶按 AE2 规则不与其他方块共集群，所以一个玩偶 cluster 里只会命中一次这个分支。

GameTest 里两处玩偶断言同步：主测试现在要求块本身报 120 MiB / 12 线程、cluster 报 120 MiB / 120 co-processors；「玩偶与 AE2 存储不共用集群」那条也把玩偶的 12 MiB 改成 120 MiB。契约测试新增玩偶类的 `INSTANCEOF` 断言。注意 120 仍是**单任务速度**，耗电按每 tick 121 步线性放大，供电不足会拖慢而不是并行跑多个任务。

### 4M ECOP合成存储器的两条获取路径（2026-12-05）

用户要求 4M ECOP合成存储器除右键升级外还能在工作台直接合成。落地是无序配方 `simplify_crafting_storage_4m.json`：ECOP并行合成单元 + ECO - L4 存储组件 → 4M ECOP合成存储器。右键那条保留，两条路不冲突——工作台产出的是散装方块，右键是在世界里把已放下的单元就地升级，后者还能 shift 空手取回组件。

GameTest `craftingStorage4MCanBeCraftedFromUnitAndComponent` 用真实 `RecipeManager.getRecipeFor` 喂两格输入，断言命中的是 `ShapelessRecipe` 且产物是 4M 存储方块；原来的 `craftingStorage4MTakesAndReturnsItsComponent` 继续钉右键双向路径。配方总数 189→190，无序 58→59，`docs/guides/配方总览.md` 三处计数与表格行同步（`RecipeOverviewContractTest` 校验文件数、表格行数、jar 内 JSON 数三者一致）。
