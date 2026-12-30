# ECO 无限凛冰溶液矩阵

陨石核心那条线最终落到一张供给矩阵上：`neoecoprototype:eco_infinite_cryotheum_solution_cell`，中文「ECO无限凛冰溶液矩阵」，锁定 `neoecoae:cryotheum_solution`，网络要凛冰溶液就直接刷出来，推进来的凛冰溶液直接销毁。它和 KubeJS 的 `neoecoprototype:eco_supply_cell` 走同一条路——`ModRegistration.ECO_INFINITE_CRYOTHEUM_SOLUTION_CELL` 直接造 `EcoSupplyCellItem`，继承 eco 的 `ECOInfiniteResourceCellItem` 和 `ECOInfiniteResourceCell` 引擎；不是本模组自己的 `CustomInfiniteCellItem`（那个是「存进去融合、取出来无限」的无限盘，语义不同）。

流体绑定写在 `List<Supplier<AEKey>>` 里，第一次读 `suppliedKeys()` 才从 `BuiltInRegistries.FLUID` 查 `neoecoae:cryotheum_solution` 再包成 `AEFluidKey`。注册期不解析，就不会因为 `ITEMS` 先于流体注册完成而拿到 null；查不到时抛带 id 的 `IllegalStateException`，由 `EcoSupplyCellItem.appendHoverText` 兜住，悬停只会显示红色提示而不是崩客户端。

## 大集成配方的数字从哪来

`data/neoecoprototype/recipe/large_integrated_working_station/eco_infinite_cryotheum_solution_cell.json` 用 `neoecoae:large_integrated_working_station`：3 个 `neoecoprototype:meteorite_core`、256 个 `neoecoae:cryotheum_crystal`（天外寒冰）、1 个 `neoecoae:eco_infinite_item_cell`、16 个 `neoecoae:eco_infinite_cell_component`、1024 个 `neoecoprototype:grette_crystal_block`，加满一舱凛冰溶液，出 1 张矩阵，能耗 16384000。陨石核心仍是最难拿的 3 个，天外寒冰和格力特水晶块按 256 / 1024 的档位把矿线收进这条终局配方；`LargeIntegratedWorkingStationRecipe.MAX_ITEM_INPUTS` 是 12，五项输入远没触顶。

流体量 **1024000 mB** 不是拍的：`ECOLargeIntegratedWorkingStationInputHatchBlockEntity.CAPACITY` 就是 1024000（1024 桶），智能冷却模块另算 `SMART_COOLING_CAPACITY = 16384000`。eco 自带 `large_integrated_working_station_smart_cooling_module.json` 写的 512000 只用了半舱，别把它当成大集成上限照抄。能量 16384000 对齐 eco 的 `integrated_working_station_module_empty.json`，同属大集成高档配方。

## 图标、芯片与那块紫黑方块

图标 `textures/item/eco_cells/cryotheum_infinite_cell.png` 和驱动芯片外壳 `textures/block/storage_recolor/drive/cryotheum_infinite_cell_housing.png` 是从 eco 的 `infinite_resource_cell.png`、`infinite_resource_housing.png` 换色来的，灰阶金属不动，蓝 `#335ED7/#436EE6/#5980F0` 映到 `#1C8CB3/#2DA5CB/#56C6DA`，橙黄 `#FB8918/#F9A836/#FFBE3C/#FFE566` 映到 `#39ACCD/#68CEDE/#96E2E9/#CAF0F5`，和刚换过的无线三卡共用一套灰阶。状态灯 `item/eco_cells/cell_status_light.png` 是 eco 原图的白光拷贝。来源归在 `THIRD_PARTY_NOTICES.md` 的 Neo ECO AE Extension 段落：版权人 Neo-TiX 本人放行，不是走 CC BY-NC-SA；`tools/artwork_census.py` 的 `PROVENANCE_ECO` 登记这三条，普查读数 380 张主树贴图里 eco 37、AE2 37。

`assets/` 下的模型 JSON 一律不写 `neoecoae:`，所以状态灯也在本模组里留了一份，物品模型 `models/item/eco_infinite_cryotheum_solution_cell.json` 两层都指向 `neoecoprototype:`。驱动芯片模型 `models/block/cell/storage_cell_l1_cryotheum_infinite.json` 最初沿用 `storage_cell_l1_singularity.json` 的几何，只换 `base` / `particle`，结果实机驱动槽里下半截绿色横条一个劲闪（2026-12-29 截图）。根因是共面 Z-fighting：singularity 的 `level` 面在 `z=0`、绑绿色的 `cell_level.png`，而换色自 eco `infinite_resource_housing.png` 的外壳在第 8..10 行本来就画着青蓝色横条，`body` 的 north 面也在 `z=0`，两层同时写深度就成摩尔纹。ECO 自己的 `storage_cell_l9_infinite_resource.json` 没有 `#level` 键，它的 `level` 面从 `[-0.01, 2, -0.01]` 起前移 0.01，north uv `[0, 8, 6, 10]` 直接读外壳自带青蓝带；竖色带同理前移到 `z=-0.01`。现在照这套几何重做，竖色带那一层命名 `stripe` 而不是 `type`，这样它仍属于 `CELL_MODELS_WITHOUT_TYPE`（靠外壳辨认、不叠共享 `cell_type` 灯带），守卫口径不用松。`NeoECOPrototypeClient` 里光调 `ECOCellModels.register(...)` 还不够，名字必须同时进 `DRIVE_CELL_MODELS` 才会被 `registerAdditionalModels` 烘焙；这次就是 `DriveCellModelContractTest` 当场抓出漏加 `l1_cryotheum_infinite`，否则物品栏图标正常、驱动槽里却是紫黑缺模型方块——2026-11-15 奇点矩阵踩过一模一样的坑。

## 守卫

物品虽然走生存配方，但也加进了 `ModRegistration.SIMPLIFY_TAB`（放在「Storage: creative helpers and growing cells」段、奇点矩阵和天石粉矩阵旁边）：配方要 1024 个格力特水晶块加一整舱凛冰溶液，整合包作者调驱赶溶液或测试驱动时不该为了拿一张矩阵先跑一遍终局配方。守卫 `cryotheumMatrixIsListedInCreativeTab` 和那两条创造栏测试同口径，先确认 tab 生成正常、扣留物品没混进来，再断言这张矩阵在栏里。

`CryotheumSupplyMatrixContractTest` 逐项核四项输入（含 1024 个格力特水晶块）、1024000 流体量、两张图的色板与两个模型的本地贴图引用，并检查 jar 里配方、模型和两份语言条目都在。`driveModelReadsTheHousingBandsWithoutCoplanarLevelFace` 卡住这次闪烁的判据：模型 `textures` 里不许出现 `level`、`level` 面的 `from[2]` 必须是 `-0.01`、north uv 必须是 `[0,8,6,10]` 且绑 `#base`，防止有人再套 singularity 的几何把绿色 `cell_level.png` 盖回青蓝带上。GameTest `cryotheumSupplyMatrixLoadsWithFullHatchRecipe` 在真实注册表里确认物品只供给凛冰溶液，`LargeIntegratedWorkingStationRecipe.display().inputFluid().amount()` 读出来是 1024000、产物是这张矩阵、`inputItems()` 里有 1024 个格力特水晶块——只查 JSON 文本抓不到字段名写错导致配方加载失败的情况。

写这条 GameTest 时踩了两个口径：一是配方 id 带目录前缀，正确写法是 `neoecoprototype:large_integrated_working_station/eco_infinite_cryotheum_solution_cell`，不是只取文件名；`byKey` 返回的是 `RecipeHolder<?>`，要 `.value()` 才能转 `LargeIntegratedWorkingStationRecipe`，而 `inputFluid()` 在 `display()` 里而不是外层 record 上。二是新增的 `storage_cell_l1_cryotheum_infinite.json` 必须进 `driveCellModelsReadTheirOwnTypeStripe` 的 `CELL_MODELS_WITHOUT_TYPE`：和 `l1_singularity`、`l1_all_items` 一样靠外壳自带的青蓝色带辨认，不另叠 `type` 灯带，否则守卫把「普查没覆盖到」当成「没有灯带」报错。
