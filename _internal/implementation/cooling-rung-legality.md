# 冷却液超频档：2/6/9 是锚点，中间档靠插值

我们的两张 `neoecoae:cooling` 配方原先把 `max_overclock` 写成 8（冰淇淋）和 4（细雪），想让冰淇淋卡在钠（6）和凛冰溶液（9）之间、细雪卡在水（2）和钠（6）之间。1.5.3 及以前玩家把冰淇淋灌进 eco 大集成工作站、在智能冷却模块里标记成功，机器却一口都不吃——不是配方没找到，是档位非法。2026-12-09 改成 9 / 6 绕开，2026-12-30 升到 eco 21.3.3 正式构建后又把 8 / 4 改了回来，因为上游把中间档补上了。

## 为什么标记成功却不消耗

大集成工作站的冷却链是四步，找配方只是第一步：

1. `ECOLargeIntegratedWorkingStationInputHatchBlockEntity.isCoolant(stack)` 调 `LargeWorkstationCoolantLookup.find(level, stack)`，从 `RecipeManager.getAllRecipesFor(COOLING)` 里按 `FluidIngredient.test` 找配方。冰淇淋配方的 `input` 是硬流体 id（reliqwq 2026-11-18 拍的"我们这个是特殊的冰淇淋"），能被找到——所以 UI 里标记成功，`isCoolant` 答 true。
2. `LargeWorkstationCoolantLookup.find` 把每条配方交给 `LargeWorkstationOverclock.forCoolingTier(recipe.maxOverclock())`，返回 null 就整条跳过。
3. 21.3.1 的 `forCoolingTier` 是一张只认 2/6/9 的 `lookupswitch`，`default -> null`：

```
2 -> 16384   6 -> 65536   9 -> 262144   default -> null
```

`8` 和 `4` 都落进 null，`find` 直接把配方丢掉，机器报 `COOLANT_TIER_LOW`，`LargeWorkstationCoolingOutput.plan` 根本不会被调用，一滴都不消耗。上游自带的冷却配方正好是 2（水）、6（钠）、9（凛冰溶液），所以上游自己从没踩到过中间数字。

4. 21.3.3 把 `default` 改成插值：`interpolate(tier, 256.0, TIER_2.maxParallelism, TIER_6.maxParallelism, TIER_9.maxParallelism)`，只有 `tier <= 0` 才返回 null；`LargeWorkstationThermal.coolingPerSecond(int)` 和 `minimumTemperature()` 也走同一张插值表。于是 2/6/9 变成锚点，中间整数档是连续刻度：`4` 得到 40960 并行、最低 35°C，`8` 得到 196608 并行、最低 70°C，正好落在原来想要的阶梯位置上。配方里的 `workstation_cooling_rate` 和 `workstation_parallelism` 还能单独覆写这两个数，我们没写，沿用插值。

## 两套冷却机制别混

- `neoecoae:cooling` 配方表：`LargeWorkstationCoolantLookup.find` 查，大集成工作站用。我们两张配方在这里。
- `ECOVirtualCraftingCoolantRegistry` 白名单：`ECOCraftingCoolingController` / 合成系统用，`isAllowed(FluidStack)` 按 `BuiltInRegistries.FLUID` 的键比对。我们的冰淇淋**没注册进这里**，但那是另一台机器，不归这条 bug。KubeJS `Coolants.register` 是给这张白名单加项的口子（见 `docs/guides/kubejs.md` §冷却液注册）。

## 现状与守卫

`cryotheum_ice_cream.json` 回到 8、`powder_snow.json` 回到 4，coolant 10000 / 6000 不变。阶梯关系还是成立的：水 2 / 细雪 6000→4 / 钠 6 / 冰淇淋 10000→8 / 凛冰溶液 9。

`PowderSnowCoolantLineTest.everyCoolingRungIsOneUpstreamActuallyAccepts` 不再拿上游配方里出现的数字当合法集合——那样会把 8/4 误判成非法。它改成反射调用真实的 `LargeWorkstationOverclock.forCoolingTier(int)`，断言每张我方配方都能解析出同档位且并行数大于 0，再钉住 8 的并行数严格介于 6 与 9 之间。上游哪天把中间档改回 clamp 或 null，这条就会红。

两处 GameTest（`iceCreamPoursASnowBlockAndCoolsAtRungEight`、`powderSnowCoolingRungMatchesItsOwnTag`）读的是运行时配方管理器里的实际值和 `forCoolingTier` 的解析结果，档位数字跟着改回 8 / 4，正好是这次根因的直接证据。

## 判据用法

以后加冷却液档位，别照着上游自带配方的数字猜合法集合，也别以为整数越大越快：看 `forCoolingTier` 的 `lookupswitch` 与 `default` 分支，确认目标档位能解析出非零并行，再用 `workstation_cooling_rate` / `workstation_parallelism` 决定要不要覆写插值。JUnit 守卫现在会替我们盯这件事。
