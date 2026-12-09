# 冷却液超频档不是自由数字：eco 只映射 2/6/9

我们的两张 `neoecoae:cooling` 配方在 1.5.3 及以前把 `max_overclock` 写成 8（冰淇淋）和 4（细雪）。玩家把冰淇淋流体灌进 eco 大集成工作站、在智能冷却模块里标记成功，机器却一口都不吃——不是配方没找到，是档位非法。2026-12-09 改成 9 / 6 后解决。

## 为什么标记成功却不消耗

大集成工作站的冷却链是四步，找配方只是第一步：

1. `ECOLargeIntegratedWorkingStationInputHatchBlockEntity.isCoolant(stack)` 调 `LargeWorkstationCoolantLookup.find(level, stack)`，从 `RecipeManager.getAllRecipesFor(COOLING)` 里按 `FluidIngredient.test` 找配方。冰淇淋配方的 `input` 是硬流体 id（reliqwq 2026-11-18 拍的"我们这个是特殊的冰淇淋"），能被找到——所以 UI 里标记成功，`isCoolant` 答 true。
2. `ECOLargeIntegratedWorkingStationBlockEntity.getCoolingRecipeForInput()` 从 input tank 的流体再查一次配方。这一步也过。
3. `prepareCoolingTick(recipe, coolantPerTick)` 里调 `LargeWorkstationOverclock.forCoolingTier(recipe.maxOverclock())`，**返回 null 就把 `coolingProblemId` 设成 `COOLANT_TIER_LOW` 并 return null**，机器 pause，`LargeWorkstationCoolingOutput.plan` 根本不会被调用——一滴都不消耗。
4. 只有档位合法才走到 `plan()` 扣液、吐产物（细雪化水）。

`forCoolingTier`（eco 21.3.1 字节码）是一张 `lookupswitch`：

```
2 -> 8x   6 -> 32x   9 -> 64x   default -> -1（非法）
```

8 和 4 都落到 default。上游自带的三条冷却配方正好是 2（水）、9（凛冰溶液）、2（水蒸气的 Mek 分支），所以上游自己从没踩到过中间数字。这是**清单里的档位，不是连续刻度**——写法上像整数，语义上是枚举。

## 两套冷却机制别混

- `neoecoae:cooling` 配方表：`LargeWorkstationCoolantLookup.find` 查，大集成工作站用。我们两张配方在这里。
- `ECOVirtualCraftingCoolantRegistry` 白名单：`ECOCraftingCoolingController` / 合成系统用，`isAllowed(FluidStack)` 按 `BuiltInRegistries.FLUID` 的键比对。我们的冰淇淋**没注册进这里**，但那是另一台机器，不归这条 bug。KubeJS `Coolants.register` 是给这张白名单加项的口子（见 `docs/guides/kubejs.md` §冷却液注册）。

## 这次改了什么

- `cryotheum_ice_cream.json`：8 → 9。coolant 10000 不变，和凛冰溶液（12000 / 9）并列顶档。原意是卡在钠（6）和凛冰溶液之间，但 eco 21.3.1 没有中间档，只能取一端；取 9 才保住"比钠强"的语义。
- `powder_snow.json`：4 → 6。coolant 6000 不变，细雪是 6000/6 的低 coolant  endurance 档。阶梯关系（coolant 低者档位不得高于 coolant 高者）仍然成立：水 2 / 细雪 6000→6 / 冰淇淋 10000→9 / 凛冰溶液 12000→9。
- `PowderSnowCoolantLineTest.everyCoolingRungIsOneUpstreamActuallyAccepts`：新守卫，从 eco jar 的 `data/neoecoae/recipe/cooling/*.json` 读出合法档位集合，断言我们所有冷却配方的档位都在里面。上游改档位规则时会红，逼我们同步，而不是再发一版静默失效的配方。
- 两处 GameTest（`iceCreamPoursASnowBlockAndCoolsAtRungNine`、`powderSnowCoolingRungMatchesItsOwnTag`）读的是**运行时配方管理器**里的实际值，跟着改断言，正好是这次根因的直接证据——旧断言读到了新档位而红。

## 判据用法

以后加冷却液档位，不要照着"整数越大越快"猜。看 `forCoolingTier` 的 `lookupswitch` 或上游自带的三条配方，档位必须是那几个值之一。JUnit 守卫现在会替我们盯这件事。
