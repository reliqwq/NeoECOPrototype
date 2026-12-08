# 装配室拒收日志：为什么删掉，以及 eco 21.3.1 的批处理推料

2026-12-08 把 `SimplifyStonecuttingAssemblerBlockEntity` 里那句 `[stonecutting assembler] refused a pattern at {}` 连同去重字段一起删了。合成逻辑一行没动。这篇记的是"为什么它只是日志噪音"和"下次看到类似刷屏怎么判"。

## 现场读数

`run/logs/latest.log` 23:14–23:19 五分钟内 181 条 WARN，全是同一句：

```
样板一次要 128 份，超过本机每周期上限 64 份（服务端配置 processor_assembler_max_runs_per_cycle）
output=[GenericStack[what=ae2:engineering_processor, amount=128]]
patternClass=ECOProcessingExecutionPattern  slots=[1x1x128][1x1x128][1x1x128]
```

坐标固定，间隔 1.25 秒一条。玩家报的是"L1 装配室做一份没生效"，但这句文案只在 EC9 分支出现（L1 写死 1 份，报的是另一句"本机一次只能做一份"）——玩家把两台搞混了，两台其实都在被推批量。

`slots=[1x1x128]` 的读法是"每槽 1 个候选 × 每候选 1 个 × 批量倍数 128"。编码样板本身是 JEI 手动编的 1x，128 是推料时乘上去的。

## 128 从哪来

eco 21.3.1 新增了合成 fastpath 的分发器 `ECOProcessingPatternDispatcher`。它把同一个样板的多个待执行请求合并成一个批次，构造 `ECOProcessingExecutionPattern(original, copies)` 推给 `ICraftingMachine`：

- `getOutputs()` 用 `ECOBatchCraftingHelper.multiply` 乘 copies；
- 内层 `Input.getMultiplier()` 也乘 copies，`getPossibleInputs()` 不变。

本机 `pushPattern` 收到后，`requestedRuns` 从输出量算出 128，`refusalReason` 一看超过上限就整批拒收。料按 AE2 契约原样退回网络，请求没满足，provider 下一 tick 又推一次——拒收、退回、重试的循环就是这么来的。

eco 21.3.0 没有这个类，所以是升级到 21.3.1 之后才出现的。注意这不等于功能坏了：拒收之后同一请求会走逐次推料的路径照常完成，玩家看到机器在正常合成、材料没卡住，只是日志一直刷。

顺带一个坑：评测 eco 21.3.1 时记过"新快速规划入口要先注册 adapter，我们没注册，语义不变"，当时没注意到 fastpath 的**执行侧**已经按批量推料了。评估入口和实际推料路径是两回事。

## 为什么删而不是降级或去重

`logRefusal` 原本有 `refusedOutput` 去重，同一输出只打一条。这里挡不住，是因为中间有 1x 样板成功推入，`beginJob` 把去重标记清空，下一轮 128 份又来，于是又打一条。降 DEBUG 也要改同一处，去重再加计时窗口等于给一个正常的拒收行为维护状态机——不值。

拒收本身是设计：L1 单份、EC9 按 `processor_assembler_max_runs_per_cycle` 限份，这个边界没变。变的是"拒收要不要写在日志里"。既然玩家的功能正常、日志只读出噪音，就静默拒收：

- 删 `logRefusal`、`describeCallers`、`refusedOutput` 字段，`pushPattern` 五处调用直接 `return false`；
- `refusalReason` 返回 String 只是为了拼日志，改成布尔 `canRun`，逻辑不变（runs 正数、不超上限、产物没被配置禁用）。

`refusalReason` 的字符串文案（"本机一次只能做一份""超过每周期上限"等）也随之消失。游戏内 tooltip 和指南里说明机器边界的文字不依赖它们。

## 顺带把 EC9 默认上限提到 128

删日志只消除了噪音，eco 推来的 128 份仍会被 EC9 整批拒收、退回，只能走逐次推料的慢路。用户选了"抬高自己上限"这条路，所以把 `PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT` 从 64 改成 128：

- 128 对齐 eco 21.3.1 一次 dispatch 推来的批量，EC9 默认就能整批接住；上限硬顶 192 不动，配方形状决定的那个边界没变。
- 一次周期做 128 份不需要新的产出路径：一组（64 个）弹出，剩下的走 `deliverSurplus` 进 ME 网络。这条 surplus 路径本来就在，注释里也一直写着"调大后超出组数的部分进网络"。
- L1 写死 1 份、周期 3 倍，没动。它和 EC9 的分工还是"单份慢速 / 批量快速"。
- eco 的批量不总是 128——它按任务数、库存、provider 容量、能量算，接住 128 只是覆盖观测到的那一档；更大的批量仍会被上限挡回。要完全不看批量得让机器收下整批自己拆周期做，那是另一档改动，没做。

**发布要注意**：改的是代码里的出厂默认值，只对**新生成**的配置生效。NeoForge 不覆盖已存在的 `neoecoprototype-server.toml`，老整合包里那个条目还是 64，得手动改成 128 或删掉让新默认生效。指南 §5 写了这条提醒。本地 dev 实例那份（gitignore）也已改，方便当场验证。

为什么不让 eco 按机器能力推：查了 21.3.1 的分发器，`ECOProcessingPatternDispatcher` 的批量来自 `ECOBatchLimits`（remainingTasks / inventory / providerCapacity / energyCapacity 等），没有问 `ICraftingMachine` 收几份的口子；它那个 `Contract.forProvider` 只认 Mekanism 的 provider；21.3.1 新增的 `ECOExecutionOptimizationRegistry` 只管 fastpath 那一层，不碰推料批量。公开 API 走不通，Mixin 分发器又会踩"不改 eco 源码"的边界，所以走抬高自己上限这条路。

## 同类日志怎么判

排查时把主源码所有 `LOGGER.warn/info/error` 过了一遍，判据是**同一次正常执行里会不会再次触发**：

- **会反复**：只有装配室这一处。推料是按 tick 的事，任何直接写在 `pushPattern` 拒收分支的日志都会跟着重试刷。
- **有去重或一次性**：`drive not mounted`（`lastMountDiagnostic` 按坐标状态去重）、无线链路计费（`billIsWorthAWord` 只在数值变化时打）、重建失败（`MAX_REBUILD_ATTEMPTS` 后 givenUp）、wake 超时 / drop / undo / 拆链、cluster DESTROYED、封袋、配方归一化、加载时掉 cell。这些保留。
- **不是本仓**：`Failed to deserialize AE key: extendedae_plus:*`（AE2 读第三方物品）、`Found animation file with improper file name format`（Ars Nouveau），改不了。

以后在按 tick、按事件重试的路径上加日志，先问一句"这个条件在正常执行里会不会重复成立"。会，就别打 WARN，要么静默，要么先做有边界的去重。

## 验证

主源码编译通过；JUnit 通过；GameTest 382/382。测试编译另外修了一处既有问题：`AssemblerStyleReloadContractTest` 用 `InsnList.stream()`，而 ASM 的 `InsnList` 只实现 `Iterable`，改用 `StreamSupport.stream(instructions.spliterator(), false)`，断言语义不变。
