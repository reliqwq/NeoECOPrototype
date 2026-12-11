# 玩偶 CPU 的快速规划：路由怎么证，旗子为什么用不上

2026-12-03 把 `_internal/history/known-pitfalls-history.md` 里挂的两件"仍未证"结掉。读数全部来自 eco 21.3.0（`neoecobeta/neoecoae-21.3.0.jar`）的字节码。

## 三把旗子的真实落点

`cn.dancingsnow.neoecoae.api.me.network.ECOCraftingNetworkSettings` 是 mixin 进 AE2 `CraftingService` 的接口，实现在 `cn.dancingsnow.neoecoae.mixins.ae2.crafting.CraftingServiceMixin`：

| 方法 | 实现 | 落点 |
|---|---|---|
| `neoecoae$isFastPlannerEnabled()` | 读 `neoecoae$fastPlannerEnabled` 字段 | 网格级，初值来自网格里第一台计算主机的本地开关 |
| `neoecoae$setFastPlannerEnabled(boolean)` | 写字段 + 置 initialized，并广播给网格里所有 `ECOComputationSystemBlockEntity.applyNetworkFastCraftingPlannerEnabled` | 连带改每台主机的 NBT |
| `neoecoae$isPlanningLogEnabled()` / `neoecoae$isSubmissionLogEnabled()` | **接口 default，`iconst_0` 恒 false**，setter 是空方法 | 死代码 |
| `neoecoae$shouldUseFastPlanner()` | `isFastPlannerEnabled() && hasComputationHost()` | 两把开关都开才走 |

日志旗是死代码：mixin 没覆写那两个 default，想在客户端手动开日志看规划器输出这条路走不通。`ECOPlannerOptions` 虽有 `(boolean, boolean, Set, boolean)` 构造子（第四分量 `planningLogEnabled`），但 `from(settings)` 走的是三参构造子（`invokespecial <init>:(ZZLjava/util/Set;)V`），第四分量为 false，eco 自己的入口也不开日志。

默认值与存档落点：`CraftingServiceMixin.neoecoae$initializeOrSyncFastPlanner(boolean, Consumer<Boolean>)` 第一次调用把传进来的值写进 `neoecoae$fastPlannerEnabled` 并置 initialized，之后再调只回喂当前值。传进来的值来自 `ECOComputationSystemBlockEntity.isLocallyFastCraftingPlannerEnabled()`——计算主机的本地开关，字段 `fastCraftingPlannerEnabled` 构造子 `iconst_1` ⇒ **默认 true**；`applyNetworkFastCraftingPlannerEnabled(boolean)` 写入后 `setChanged()` + `markForUpdate()`，落盘 NBT 键 `fastCraftingPlannerEnabled`。结论：真实存档默认开、存在计算主机 BE NBT 里，网格级 `CraftingService` 只在初始化时取值，之后以网络开关为准。

## 真作业走没走 eco 规划器：用 fallback 计数证

日志旗用不上，改看路由分支。`cn.dancingsnow.neoecoae.grid.crafting.planner.ECOAutoCraftingPlanning.begin(...)` 的字节码：offset 34-102 校验 actionSource、gridNode.active、grid、craftingService 同一性、`instanceof ECOCraftingNetworkSettings`、`isFastPlannerEnabled()`、`hasComputationHost(actionSource)`；**offset 105 调 AE2 原版 fallback 并直接 return**；**offset 116-134 构造 `ECOPlannerOptions.from(settings)` 调 `ECOPlanningService.begin(...)`**。只有 `RejectedExecutionException` 变成 failedFuture。

fallback 是同步调用的，所以传一个会自增的 Supplier，就能把"走哪条路"变成一个整数，不用等规划算完、不用看日志。

守卫 `aRealCalculationRoutesThroughEcosFastPlanner`（batch `fast_planner_route`）：搭 L1 计算主机 + 接线等 `hasComputationHost() == true`；`setFastPlannerEnabled(false)` → 调 `begin` → **fallback 必须被调 1 次**（控制组，证明守卫能分辨两条路）；`setFastPlannerEnabled(true)` → 调 `begin` → **fallback 计数不变**（证明到了 `ECOPlanningService.begin`）；最后恢复原开关值、拆线。控制组按规矩验过：把第 2 步断言反转后守卫准时红在 `fallback was called 1 times`，恢复后 359/359 绿，连跑三次稳定。

这里的"真"到哪一步：证的是一次真实发起的规划请求确实被 eco 的入口接走，不是只在门外比对 plan 的 bytes。`ECOPlanningService.begin` 之后的求解过程没再往下探——那属于 eco 内部，不是 addon 的契约。

## 其它已结的读数

- 玩偶 CPU 的 `neoecoae$fastPath` 字段注入在 `appeng.crafting.execution.CraftingCpuLogic`（不是 `CraftingCPUCluster`），从 `cluster.craftingLogic` 可达；`plushieCpuCarriesEcosExternalCpuFastPath` 带负对照。
- F1 母线用 eco 的 `ECOCraftingPatternBusBlockEntity`，天然 `instanceof ECOFastPathDispatchProvider`，提供方闸天然过。
- `ECOExternalCpuSupport.supportsPlan/accepts` **不是闸门**：连一张做不出来的样板（missing diamond_block×1）都答 true，报的是能力不是质量，不能拿 true 当"这单走快速规划"的证据。
- 直接规划与套 `ECOPlannerRequester` 规划出同一张 plan（同类同 bytes）——`ecoPlanEligibilityReadsTheSameJobPlannedBothWays`。
- `TrinityFastPathCompatibility` 零调用方，**2026-12-03 已删**：类与空目录一起移除，收窄两个上游符号引用面（`ECOFastPathFacade`、`ECOFastPathDispatchProvider`），见 `eco公开接口盘点.md`。
