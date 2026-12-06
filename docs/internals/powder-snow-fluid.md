# 细雪流体：两套注册、一个标签

## 谁注册了什么

Java 1.21.1 原版 `net.minecraft.world.level.material.Fluids` 只注册五个流体：`empty`、`flowing_water`、`water`、`flowing_lava`、`lava`。`minecraft:powder_snow` 是方块 ID，细雪桶是 `SolidBucketItem`，原版没有细雪流体。

我们注册的是 `neoecoprototype:powder_snow` 和 `neoecoprototype:flowing_powder_snow`，来源是 `ModRegistration.powderSnowProps()`。没有 block，靠 `FluidType.canBePlacedInLevel` 拒绝倒进世界；桶用原版的 `Items.POWDER_SNOW_BUCKET`，读取侧由 `PowderSnowBucketFluidHandler` 补上，因为 `SolidBucketItem` 不是 `BucketItem`，NeoForge 的精确类回退碰不到它。

后台整合包（`.minecraft/versions/0.3.2.5`，269 个 mod）里的 `minecraft:powder_snow` 流体是 **AnvilCraft 1.6.0-rc.1** 注册的，不是原版：

- `dev.dubhe.anvilcraft.init.block.ModFluids` 静态块用 `ResourceLocation.withDefaultNamespace("powder_snow")`，把 FluidType 和 Fluid 都挂到 `minecraft:` 命名空间；`RegisterEvent` 里实际 `register` 的是 `dev.dubhe.anvilcraft.fluid.PowderSnowFluid`。
- 那只流体直接继承 `net.minecraft.world.level.material.Fluid`，不是 `BaseFlowingFluid`：`getBucket()` 返回 `Items.POWDER_SNOW_BUCKET`，`createLegacyBlock()` 返回 `Blocks.POWDER_SNOW.defaultBlockState()`，`isSource()` 恒真，`getFlow()` 为 `Vec3.ZERO`。
- FluidType 的 `descriptionId` 直接抄 `Blocks.POWDER_SNOW.getDescriptionId()`，所以 JEI 里显示成「细雪」，容易被当成原版流体。包里 KubeJS 的 `server_scripts/recipe/anvil/frost_metal_ingot_2.js` 也确实写了 `"fluid": "minecraft:powder_snow"`。

判据：看 ID 的命名空间没用，`minecraft:` 也可能是 mod 用 `withDefaultNamespace` 抢注的。要看是谁注册，扫类常量池里的 `powder_snow` 字符串，再对着 `RegisterEvent` 的 `register` 调用查实际类型。

作者口径和字节码口径会打架：2026-12-06 铁砧作者说「没注册细雪」。如果指「没有新增属于 AnvilCraft 的细雪内容」，这话成立——`PowderSnowFluid` 只是给原版细雪方块补的流体表示，ID 是 `minecraft:powder_snow`。如果指「没有调用注册 API」，和包里 `1.6.0-rc.1` 不符。按 class 的 `LineNumberTable` 定位（jar 没带源码，行号来自字节码调试表）：

- `dev/dubhe/anvilcraft/AnvilCraft.java:173`：`eventBus.addListener(ModFluids::registerVanilla)`，挂 mod 事件总线，无条件。字节码偏移 85–91，`InvokeDynamic #7`。
- `dev/dubhe/anvilcraft/init/block/ModFluids.java:368-374`：静态块用 `ResourceLocation.withDefaultNamespace("powder_snow")` 造 `POWDER_SNOW_TYPE` 和 `POWDER_SNOW` 两个 `DeferredHolder`，字节码偏移 678–710。
- `ModFluids.java:413-425`：`registerVanilla(RegisterEvent)` 对 `FLUID_TYPES` 与 `FLUID` 各调一次 `event.register(...)`；`:414-421` 的 lambda 注册 FluidType，`:423-424` 的 lambda 注册 `new dev.dubhe.anvilcraft.fluid.PowderSnowFluid()`。
- `PowderSnowFluid.java`：`getBucket()` 返回 `Items.POWDER_SNOW_BUCKET`，`createLegacyBlock()` 返回 `Blocks.POWDER_SNOW.defaultBlockState()`。

方法名 `registerVanilla` 就是作者把它当“给原版补一条”的证据。结论按事实写：内容是补原版的，注册动作由 AnvilCraft 的 jar 完成。换版本要重新核，不能拿 rc.1 的读数推全部。

### 为什么用 `minecraft:` 而不是 `anvilcraft:`

它要的是原版细雪的**流体形态**，不是一种新物质：`PowderSnowFluid.createLegacyBlock()` 返回 `Blocks.POWDER_SNOW.defaultBlockState()`，`getBucket()` 返回 `Items.POWDER_SNOW_BUCKET`，FluidType 的 `descriptionId` 抄方块的键，音效也是原版细雪桶那两条，名字照搬方法 `registerVanilla`。用默认命名空间是这套“补原版”口径的写法，也让配方能直接写 `minecraft:powder_snow`。

它自己确实在消费这个 ID：`data/anvilcraft/recipe/squeezing/powder_snow_cauldron_from_snow_block.json` 把雪块压成 250 mB `minecraft:powder_snow` 再出冰；`data/anvilcraft/recipe/time_warp/frost_metal_ingot_0.json` 等一族配方拿 1000/9000 mB 它做霜金属；整合包的 KubeJS `frost_metal_ingot_2.js` 也写同一个 ID。所以它注册流体 ID 是为了给自己的机器一条可管道化的细雪账，不是想加入一个新内容族。

要分清两件事：它注册的是**流体 ID** `minecraft:powder_snow`，不是 `c:powder_snow` **标签**。扫过 269 个 jar，没有任何 mod 提供那个标签的 JSON；我们 beta2 里补的那条可选成员做的是另一件事。

命中链断在这里：配方输入是 `c:powder_snow`，运行时判据是「流体 ID 是否在标签成员表里」。AnvilCraft 注册了流体但没加标签，我们创建了标签但只列自己两条，两边没接上。我们注册标签没有挡住它——标签可以被其它数据包追加成员，beta1 时代整合包自己加一条 `minecraft:powder_snow` 也能命中；只是没人加，我们也没加。beta2 把那条以 `required=false` 写进标签才接上。

## 现在的守卫和拦截范围

- `PowderSnowCoolantLineTest.theCommonTagHoldsOurFluidAndAnvilcraftsOptionalOne`（JUnit）：读**我们 jar 里**那份标签文件，要求恰好三条成员——我们两条 + `minecraft:powder_snow`，且后者 `required=false`。删掉那条、加第四条、把 optional 改 mandatory 都会红。它不扫描整合包里别的 mod 的数据包。
- `PowderSnowCoolantLineTest.everyFluidTagWeShipIsNamedInBothLanguages`（JUnit）：我们每加一个流体标签，都要补中英文 `tag.fluid.*` 名称。
- `powderSnowCoolingRungMatchesItsOwnTag`（GameTest）：用游戏实际加载的 `CoolingRecipe` 验我们的流体被浴槽接受、水被拒绝。开发环境没装 AnvilCraft，所以它只覆盖我们自己那一半。
- `liquidPowderSnowHasNoBlockFormAndRefusesTheWorld` / `snowBucketCarriesTheCoolantAndRefusesWater`（GameTest）：钉我们的流体不能倒进世界、细雪桶能读出 1000 mB 且拒绝水。

**运行时不拦。** 上面四条都是开发期守卫，不进发布 jar 的执行路径（`gametest/**` 被排除）。别的 mod 或整合包用自己的数据包往 `c:powder_snow` 加成员，冷却浴直接认，不需要我们改 jar；`required=false` 也让没装 AnvilCraft 的包安静跳过那条。会“拦”的只有我们自己的发版流程：想再接一家，得改我们 jar 里的标签并同步放宽 JUnit 的“恰好三条”，否则构建先红。那是防漂移，不是给玩家设的兼容闸门。

谁的问题：两边 ID 不撞、不会崩，AnvilCraft 用默认命名空间只是习惯不好，不是 bug。真正的缺口在我们——标签注释说“任何包的细雪都该算”，成员却只写自己两条，`PowderSnowCoolantLineTest` 还钉死“恰好两个且都是我们的”。整合包跑 1.4.11 只是版本旧，那版没有这套流体和标签，不是错误。

## 标签为什么没出现

`c:powder_snow` 是数据包标签，不是挂在流体上的可见属性；只有在消费它的配方里才看得见。我们那条 `data/neoecoprototype/recipe/cooling/powder_snow.json` 写的是 `"tag": "c:powder_snow"`。

整合包里跑的是 `neoecoprototype-1.4.11.jar`，那版还没有这套流体和标签；AnvilCraft 自己也不提供 `c:powder_snow`。所以 JEI 里选 `minecraft:powder_snow` 看不到任何标签，是包的状态，不是标签写丢了。

beta2 起 `data/c/tags/fluid/powder_snow.json` 加一条：

```json
{ "id": "minecraft:powder_snow", "required": false }
```

`required` 来自 1.21.1 的 `TagEntry.FULL_CODEC`，默认 `true`；设成 `false` 后，没装 AnvilCraft 的包不会因一条悬空条目报错。装了 AnvilCraft 的包里，它的细雪流体就能进我们的冷却浴，跟我们自己的流体走同一档 6000 冷却 / ×4 超频。`PowderSnowCoolantLineTest.theCommonTagHoldsOurFluidAndAnvilcraftsOptionalOne` 钉住三条成员和 `required=false`；运行时那条 GameTest 用游戏加载出来的 `CoolingRecipe` 验「我们的流体能进、水不能进」，开发环境没装 AnvilCraft，所以它只覆盖我们自己那一半。

「配方写成标签、任意包的细雪都算」说的是扩展点：输入是 `c:powder_snow` 而不是硬流体 ID，别的包可以往这个标签里加自己的流体。标签是显式成员表，不按 ID 名自动收成员，也不跨名字模糊匹配。AnvilCraft 没做这一步，我们的守卫又把成员写死成两条，两边都没接上。现在这条是显式白名单，不是自动认领所有叫 powder_snow 的流体；要扩到更多 mod，还是得由那些 mod 或整合包的数据包自己加。

## 别的 mod 也能接吗

按情况分：

1. 对方在自己的数据包里把流体加进 `c:powder_snow` —— 直接接住，我们的配方不用动。这是标准接法。
2. 对方只注册了流体、没加标签 —— 我们不认。ID 里带 `powder_snow` 也不会自动匹配，标签没有按名字收成员的机制。AnvilCraft 属于这类，beta2 起我们替它写了显式条目。
3. 对方也用 `minecraft:powder_snow` —— 和 AnvilCraft 撞 ID，启动期就炸；这是对方之间的问题，跟我们的标签无关。
4. 对方共用 `minecraft:powder_snow_bucket` —— 不算问题。那只桶是原版公共物品，多家流体映射到同一只桶很常见。`PowderSnowBucketFluidHandler` 只改 ItemStack 的能力读取：放桶依旧落原版细雪，AnvilCraft 的配方写的是流体 ID（`minecraft:powder_snow`），不走桶能力；冷却浴靠标签收，两种流体都认。严格说对方若靠这只桶的能力读回自己的流体会看到我们的，但 2026-12-06 reliqwq 判为「共用原版的桶也没啥」，不为此加兼容层。

所以扩展能力是「留了口，不是自动兜底」。要再接一家，优先让对方加标签；只有对方不改时，才在我们 jar 里补 `required=false` 条目，同步改 `PowderSnowCoolantLineTest` 的成员数并发版。当前整合包扫过 269 个 jar，只有 AnvilCraft 一家注册细雪流体，已经覆盖。

## 共用桶

两只流体都用 `Items.POWDER_SNOW_BUCKET`，`PowderSnowBucketFluidHandler` 把这个桶统一读成 `neoecoprototype:powder_snow`。2026-11-18 定下这个「一个物品两种读法」时是为了让储罐能把细雪装进桶；2026-12-06 reliqwq 确认「共用的原版的桶也没啥」，因为桶是原版公共物品，放桶仍落原版细雪，AnvilCraft 的配方按流体 ID 走不走桶能力，冷却浴也靠标签收两家。不再为区分流体来源加兼容层。
