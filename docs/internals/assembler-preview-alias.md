# 装配室预览格：借走配方原料的引用

2026-12-14 复现的一例"处理器装配室用着用着就推不进去了"。现象是所有供应器对装配室拒推，玩家的描述是"运行中拆掉装配室（等同取消下单），再放回原位，供应器就不推了"。排查过程排除了好几个更显眼的嫌疑，根因落在预览格的 ItemStack 别名上。

先说排除的。拆机后新 BE 的 `activeJob` 是 null、物品配方不占 `pendingFluidOutputs`，所以装配室自己的两个闸门都不成立。AE2 供应器侧：`getCraftingLockedReason()` 是 NONE（默认不锁），`sendList` 空、`returnInv` 空、`patterns` 还在、目标 capability 正常。eco 的 fastpath：`CPU.cancel()` 会经 lifecycle → TaskScheduler → ProviderDispatcher 一路 reset 到 `ProcessingPatternDispatcher`，状态表不会残留。AE2 的供应器 push 面不连网格，但 `ICraftingMachine.of` 每次实时查 capability、不缓存 BE。这些都查完仍对不上，才转去实测。

复现靠一条 GameTest：`providerStillPushesAfterAssemblerIsBrokenAndReplaced`，搭真实的 AE2 PatternProviderLogic，用 `encodeProcessingPattern` 编一张四雪球块→十六雪球的处理样板，供应器 `pushPattern` 一次，拆掉装配室再放回，第二次 `pushPattern` 必须成功。回退产品修复时，第二次稳定红在 `resolved=false`。

真正的根因是 `SimplifyAssemblerJob.previewStacks()`。它按配方的 ingredients 填九格预览，原来直接 `stacks.set(slot++, choices[0])`——`Ingredient.getItems()` 返回的是它**自己持有的 ItemStack 数组**，所以这一格借走的是配方原料本体的引用，不是副本。`beginJob` 把这几格 set 进 BE 的 `previewInventory`。装配室被拆时，AE2 清理 BE inventory 把这几格设成 EMPTY，等于把共享的那个 ItemStack 就地改成了空气。配方对象是全局单例，于是整台服务器上这条配方的原料从 `1 minecraft:snow_block` 变成 `0 minecraft:air`，之后任何样板都用空气去匹配，谁都匹配不上，供应器看起来就像"锁死不推"。

诊断时打印过决定性的一对：拆机前 `ing0=[1 minecraft:snow_block] test0=true`，拆机后 `ing0=[0 minecraft:air] test0=false`。同一个 `recipe` 对象、同一张配方表（25 条，前后一致）、同一个 pattern、禁用配置为 false，只有 ingredient 的 stack 被改了。对照组不拆机、只等待相同 tick，两次 `resolve` 都 true、ingredient 两次都是 snow_block，排除"匹配本身有副作用"。

修法是一行：`previewStacks()` 里改成 `choices[0].copy()`，预览格只拿副本，配方原料再也不会被 inventory 的清理路径碰到。注释写清了为什么不能省这个 copy。

`Ingredient.getItems()` 返回内部数组这件事在这条链路上是唯一一次直接借用；装配室的其它路径（`consumeJobInputs`、`matchesUnits`、JEI/EMI 展示）都是只读或自带副本，不用跟着改。判断口径是：凡是要把 `getItems()` 的 stack 存进任何会被清空/改写的容器，都必须先 copy。

验证：GameTest `providerStillPushesAfterAssemblerIsBrokenAndReplaced` 装上修复绿、回退 `copy()` 红在 `resolved=false`，控制组成立。完整 JUnit 250/250，GameTest 386/386（eco 21.3.1，含新测试）。未提交，留在工作区。
