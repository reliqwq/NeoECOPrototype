# 标签守卫清单

2026-12-06  auditing 一遍项目里所有「标签成员表」守卫。共同点：它们读的是**我们 jar 里的资源文件**，不是整合包运行时合并后的标签；别的 mod 用自己的数据包追加成员，这些守卫看不见，也不会拦。会红的是我们自己往 jar 的标签文件里加东西却没同步守卫。

| 守卫 | 位置 | 口径 |
|---|---|---|
| `theCommonTagHoldsOurFluidAndAnvilcraftsOptionalOne` | `PowderSnowCoolantLineTest` | `data/c/tags/fluid/powder_snow.json` 恰好三条：我们两条 + `minecraft:powder_snow`，后者必须 `required=false`。 |
| `everyFluidTagWeShipIsNamedInBothLanguages` | `PowderSnowCoolantLineTest` | 我们每加一个流体标签，都要有 `tag.fluid.*` 中英名称。 |
| `everyHeadCurioHasAHeadDisplayAndRendererRegistration` | `CuriosDollRenderContractTest:50` | `data/curios/tags/item/head.json` 恰好 6 只玩偶，且与 `DOLL_IDS` 逐项相等。 |
| `onlyMegabyteMatricesAndTheAssemblyCardAreNamedInTheTierGreen` | GameTest，`l1_name_colour` 批 | `data/neoecoprototype/tags/item/storage_matrices.json` 里 `>= 1 MiB` 的成员恰好 14 个；可选 mod 条目用 `required: false`。 |
| `everyPlacedBlockIsStonePickaxeGated` | GameTest，`mining_levels` 批 | `minecraft:needs_stone_tool` 的成员集合必须等于我们方块注册表减去手挖组和 AE2 自有组；`mineable/pickaxe` 必须是它的超集。 |

另外两条是**包含式**检查，不会因别的成员变多而红：`EnergizedMEChestResourceContractTest` 只断言我们的箱子 ID 在 `mineable/pickaxe` 与 `needs_stone_tool` 里；`RecipeOverviewContractTest` 只断言配方用 `c:ingots/aluminum` / `c:ingots/tungsten`，不管标签里还有谁。

结论：目前最“硬”的仍是细雪那条「恰好三条」，它在构建期拦我们自己，不在运行时拦整合包。要接第四家细雪流体，得改标签 JSON 并同步放宽这个断言，否则 JUnit 先红。

## 外部包追加条目时的运行时规则

`TagLoader.load` / `TagLoader.build`（1.21.1，NeoForge 21.1.251 sources）把同一个 ID 的所有 `data/c/tags/fluid/powder_snow.json` 叠起来，不是各管各的：

- 默认 `replace=false`，资源栈里每份 JSON 的 `values` 依次累加；同一个 ID 出现多次由 `LinkedHashSet` 去重，不影响行为。
- `replace=true` 会把此刻已积累的条目清空。谁在资源栈里靠后谁生效，能把我们的两条和 AnvilCraft 那条一起抹掉。
- `TagEntry.CODEC` 给裸字符串 `"id"` 默认 `required=true`；只有 `{"id":"...","required":false}` 才是可选。缺了 required 条目时 `build()` 返回 `Either.left`，**整个标签不进结果 map**——不只是那条没了，我们自己的两条也一起没，`cooling/powder_snow` 那一档对全包失效。没装 AnvilCraft 时，第三方若用裸字符串写 `minecraft:powder_snow`，就是这种断法。

所以第三方能干净接入的前提：标签 ID 必须是 `c:powder_snow`（写自家命名空间我们再怎么合也看不见）；外部流体写成 `required=false`，不要 `replace:true`。做到这两点，运行时自动合进来，我们 jar 不用改，上面那些守卫也看不见、不会红。反过来的两种写法会断链，而且我们的守卫只读 jar 内资源，发现不了。

铁砧自己那半也查了：它不兼容别家的细雪流体。jar 里 `c:powder_snow` 零命中，霜金属那 9 条 `time_warp` 配方把 `"fluid": "minecraft:powder_snow"` 硬写死；底层 `FluidStackPredicate` 用 `RegistryCodecs.homogeneousList(FLUID)`，裸字符串解析成单元素 HolderSet，只有写 `#c:powder_snow` 才走标签。所以数据包把那几条改成标签写法就能接住别家，不改就只认自己那只。唯一旁路是 `PowderSnowWrapper`：它按 `Items.POWDER_SNOW_BUCKET` 这个物品 ID 直接返回 1000 mB 自家流体，不读桶里实际是什么，所以别家流体只要装在这只原版桶里交给铁砧，铁砧认。
