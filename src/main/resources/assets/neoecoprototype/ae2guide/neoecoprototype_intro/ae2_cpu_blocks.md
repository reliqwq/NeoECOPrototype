---
navigation:
  title: ECOP Crafting CPU Blocks
  icon: neoecoprototype:simplify_crafting_unit
  position: 55
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_crafting_unit
  - neoecoprototype:simplify_crafting_storage_4m
  - neoecoprototype:simplify_computation_system
---

# ECOP: Crafting CPU Blocks

<Row>
  <BlockImage id="neoecoprototype:simplify_crafting_unit" scale="4" />
  <BlockImage id="neoecoprototype:simplify_crafting_storage_4m" scale="4" />
  <BlockImage id="neoecoprototype:simplify_computation_system" scale="4" />
</Row>

Want a crafting CPU that matches the rest of your ME network? These are our takes on parts AE2 already knows. Underneath they are ordinary [Crafting CPUs](ae2:items-blocks-machines/crafting_cpu_multiblock.md): they join AE2's own cluster, run on AE2's own crafting service, and ask nothing of eco's computation system. No byte sharing, no custom scheduler - just AE2 wearing our colours.

## ECOP [Crafting CPUs](ae2:items-blocks-machines/crafting_cpu_multiblock.md)

<Row>
  <BlockImage id="neoecoprototype:simplify_crafting_unit" scale="4" />
  <BlockImage id="neoecoprototype:simplify_crafting_storage_4m" scale="4" />
</Row>

The **ECOP Parallel Crafting Unit** is where a CPU starts: no crafting storage of its own, sixteen threads, and a socket for a storage component. The **4M ECOP Crafting Storage** brings four mebibytes and another sixteen threads. Set the two side by side and you have a **4 MiB CPU with 32 co-processors** - both blocks still report AE2's own sixteen per block, with no virtual threads added here. Every further block of ours in the same cluster brings another sixteen.

<RecipeFor id="neoecoprototype:simplify_crafting_unit" />

The unit asks for four C1 parallel cores, two <ItemLink id="ae2:calculation_processor" />s, two <ItemLink id="ae2:fluix_glass_cable" />s and one logic processor.

<RecipeFor id="neoecoprototype:simplify_crafting_storage_4m" />

The 4M storage is a shapeless craft of one unit and one <ItemLink id="neoecoprototype:simplify_storage_component_4m" />. If you would rather not build a whole new block, right-click the component onto an already placed unit to upgrade it in place; shift-right-click with an empty hand takes the component back. The recipe gives you a loose block, the right-click changes one you have already set down.

## A [computation host](computation_system.md) built from units

<RecipeFor id="neoecoprototype:simplify_computation_system" />

The C1 computation host used to ask for two CT1 parallel cores. It now asks for two ECOP Parallel Crafting Units instead, next to four C1 computation casings, two threading cores and a calculation processor. Only the ingredients changed: the [L1 computation system](computation_system.md) still supplies threads and parallelism exactly as before.
