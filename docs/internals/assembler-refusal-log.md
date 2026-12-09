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

## 上限提到 128 的尝试与回退

一度把 `PROCESSOR_ASSEMBLER_MAX_RUNS_PER_CYCLE_DEFAULT` 从 64 提到 128，想让 EC9 整批接住 eco 推来的 128 份，免得拒收。改完实测吞吐反而从 1543/s 掉到 512/s，已回退到 64。这一节的结论留住，省得下次再走一遍。

**吞吐账（订正版，旧口径"理论 2560/s"是错的）**：满卡 `SPEED_RATE=100`、一 tick 抽 1000 AE、进度一次加满，机器一 tick 做完一批。20 批/秒 × 128 份 = 2560/s 只在"每 tick 都有一批料在等"时成立，那是机器空转能力，不是这条路线的真实吞吐——料是 eco 一批一批推来的。拿它当理论值从一开始就对错了参照。

eco 推给我们的是 `ECOProcessingPatternDispatcher`（`processing` 通道）。它有一个自适应批量探测器 `ProbeState`：

- `beginRun(tick, 5)` 每 5 tick 探测一次，上次成功就把批量 `doubled(remembered)` 翻倍试探；
- 推不动 / 没插满就 `pause`，`remembered = max(remembered, inserted)`，下轮按 `max(1, next/2)` 回退；
- 有 `dispatchOrFallback` 兜底走逐次推料。

所以 5 tick 是**探测周期**不是硬节流，真实批量是它按机器和网络承受能力"摸"出来的。机器上限在 `pushPattern` 里拒收，探测器据此回退。批量越大、单次周期越久，中间空等的比例越高，这就是"批量大反而慢"的来源。

**监测器口径同样关键**：高级 AE 的 `ThroughputMonitorPart` 数的不是机器产出，是 ME 网络里该物品的库存净变化率。`ThroughputCache.averagePerTick(20)` 取相邻采样点斜率再做算术平均，采样间隔 20~100 tick 浮动、缓存 80 条、SECOND 窗口 20 秒，显示时把每 tick 斜率 ×20。脉冲式产出（一批 128 在 1 tick 进网络、随后空等）下，这个读数对采样相位敏感，软件读数和真实速率之间隔着一层算术平均，不该直接拿来判机器上限。1543 ÷ 20 = 77/tick，机器上没有任何档位的单批产出是 77，这个数带平滑成分是确凿的；512 = 4 批/秒 × 128 则和"探测周期 5 tick、每批做完歇约 4 tick"精确吻合。但两个读数都没有现场采样数据交叉验证，别把任一个当成已证的稳定吞吐。

**要测真实吞吐**：把监测器切到 TICK 模式看瞬时跳变（脉冲型会在 0 和批量值之间跳，峰值是单批真实产出），或者直接数固定时间内的网络增量。日志在 2026-12-09 00:33 随游戏关闭，没有现场数据能复核这两个数，以上是对代码和算法的推演，不是实测归因。

**eco 侧没有可用口子**（21.3.1 逐个反编译确认，全 jar 搜过引用者）：

- `ECOExecutionOptimizationRegistry` / `verifiedAssemblerFastPath` 只管 `fastPath` 通道（`ECOCraftingFastPathDispatcher`、`ECOCraftingPatternBusDispatcher.prepareFastPath`），那是给 eco 自建 pattern bus 用的。推给我们装配室的是独立的 `processing` 通道，`ECOProcessingPatternDispatcher` 全类不引用 registry，128 份的 `ECOProcessingExecutionPattern` 在 1121 行无条件构造。注册 adapter 判 NONE 无效，还可能把样板赶进 processing 通道。
- `ECOBatchCapacityProvider` 是空接口，全 jar 无人实现、无人查询。
- `ECOExternalProviderBlocking` 按 provider 类型硬编码（AE2 `PatternProviderLogic` / advanced_ae / eco 大工作站），没有注册口。
- 批量来自 `ECOBatchLimits`（remainingTasks / inventory / providerCapacity / energyCapacity 等）运行时计算，没有单一配置旋钮；`NEConfig` 里也没有批量上限项。

再往下只剩 Mixin `ECOProcessingPatternDispatcher`，踩"不改 eco 源码、只走公开 API"的边界，不做。

**结论**：上限保持 64。超过上限的批量整批拒收、退回网络是设计行为，随后请求走逐次推料照常完成，吞吐反而最高。L1 写死 1 份、周期 3 倍，没动。

**配置生效**：NeoForge 不覆盖已存在的 `neoecoprototype-server.toml`，整合包若沿用旧文件且里面是 128，得手动改回 64 或删掉该条目。指南 §5 写了提醒。本地 dev 实例那份（gitignore）已改回 64。

## 同类日志怎么判

排查时把主源码所有 `LOGGER.warn/info/error` 过了一遍，判据是**同一次正常执行里会不会再次触发**：

- **会反复**：只有装配室这一处。推料是按 tick 的事，任何直接写在 `pushPattern` 拒收分支的日志都会跟着重试刷。
- **有去重或一次性**：`drive not mounted`（`lastMountDiagnostic` 按坐标状态去重）、无线链路计费（`billIsWorthAWord` 只在数值变化时打）、重建失败（`MAX_REBUILD_ATTEMPTS` 后 givenUp）、wake 超时 / drop / undo / 拆链、cluster DESTROYED、封袋、配方归一化、加载时掉 cell。这些保留。
- **不是本仓**：`Failed to deserialize AE key: extendedae_plus:*`（AE2 读第三方物品）、`Found animation file with improper file name format`（Ars Nouveau），改不了。

以后在按 tick、按事件重试的路径上加日志，先问一句"这个条件在正常执行里会不会重复成立"。会，就别打 WARN，要么静默，要么先做有边界的去重。

## 验证

主源码编译通过；JUnit 通过；GameTest 382/382。测试编译另外修了一处既有问题：`AssemblerStyleReloadContractTest` 用 `InsnList.stream()`，而 ASM 的 `InsnList` 只实现 `Iterable`，改用 `StreamSupport.stream(instructions.spliterator(), false)`，断言语义不变。
