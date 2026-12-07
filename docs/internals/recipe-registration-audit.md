# 配方注册自查（2026-12-06）

按 AGENTS.md §3/§4/§7/§10 和 NeoForge 惯例核了一遍，结论：我们的配方注册没有犯铁砧那种“抢命名空间”的毛病，条件和数据结构也都对得上。

## 代码注册

- `ModRegistration.RECIPE_TYPES` / `RECIPE_SERIALIZERS` 都是 `DeferredRegister.create(..., MOD_ID)`，在 `NeoECOPrototype` 构造函数里挂 mod 事件总线。没有 `withDefaultNamespace`、没有手工 `DeferredHolder.create`、没有直接 `RegisterEvent.register`。
- 只注册两个自有类型：`neoecoprototype:processor_assembler`、`neoecoprototype:dissociation`，各自配一个 Serializer。别的配方类型都是上游/其它 mod 的，我们只在 JSON 里引用。
- 两只 recipe 都是 record：`ProcessorAssemblerRecipe` 用 `List.copyOf` + `ItemStack/FluidStack.copy()` 收口；`DissociationRecipe` 把权重归一化成份额（`weights` 和为 1，末项吃浮点余量），返回 `Collections.unmodifiableMap`。符合“record 优先、权重是份额不是概率、cache 每次现读”的约定。
- KubeJS 那一侧由 KubeJS 自己通过 `kubejs.plugins.txt` 加载 `KJSPlugin`；`registerRecipeSchemas` 只注册 `processor_assembler` schema，builder types 无条件注册、可选后端关在 `ChemicalMatrixSupport` / `OmniMatrixSupport` 小类里。

## data JSON

- 191 个 recipe JSON 全部能解析、全都有 `type`，没有重复文件名。类型分布：`minecraft:crafting_shapeless` 59、shaped 55、`ae2:storage_cell_disassembly` 36、`neoecoprototype:processor_assembler` 15、`neoecoae:integrated_working_station` 13、`mekanism:metallurgic_infusing` 1、`ars_nouveau:enchanting_apparatus` 1、`data_energistics:data_reassembler` 1、`ae2lt:firmament_conversion` 1、`ae2lt` 等各 1。
- 66 个文件带 `neoforge:conditions`（注意字段名是 `neoforge:conditions`，不是 `conditions`）。逐条扫外部命名空间：**0 个漏 `neoforge:mod_loaded` 条件**。Mekanism / appmek / ae2omnicells / megacells / appflux / arseng / ae2lt / data_energistics / useless_stretcher 的内容都只在对应 mod 在场时加载。
- `src/main/resources/assets` 下 JSON/MCMeta 里 `neoecoae:` 命中 **0**，符合发布面禁令（data 目录引用上游配方类型是允许的）。
- 细雪那条仍然用 `c:powder_snow` 标签而不是硬流体 ID；`c:powder_snow` 标签的三条成员由 `PowderSnowCoolantLineTest` 钉住。

## 加载顺序

- `ae2` / `neoecoae` 在 mods.toml 里都是 `AFTER`，AGENTS.md §4.3 的那条约束没破。
- `megacells` / `ae2omnicells` / `appflux` / `arseng` 等可选族也都是 `AFTER`。
- `mekanism` / `appmek` / `ae2lt` / `thunderbolt` 没有写进 mods.toml：它们只在 JSON 条件里出现，代码侧的可选引用都包在 `ModList.isLoaded` 的小类或独立集成类里，不属于 must-resolve 泄漏。

## 测试

beta2 构建时 JUnit 全绿、GameTest 374/374，其中包含 `RecipeOverviewContractTest`（配方用 `c:ingots/aluminum` 等公共标签）、`ProcessorAssemblerDocContractTest`（文档清单与配方表一致）、`PowderSnowCoolantLineTest`（标签成员 + 双语名）以及装配室/解离器的运行时守卫。本次自查是静态审计，没有改代码，也没有重跑测试。
