---
navigation:
  title: L1 Computation System
  icon: neoecoprototype:simplify_computation_system
  position: 20
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_crafting_storage_4m
  - neoecoprototype:simplify_storage_component_4m
  - neoecoprototype:simplify_crafting_unit
  - neoecoprototype:simplify_computation_system
  - neoecoprototype:simplify_computation_casing
  - neoecoprototype:simplify_computation_parallel_core
  - neoecoprototype:simplify_computation_threading_core
  - neoecoprototype:simplify_computation_cooling_controller
  - neoecoprototype:simplify_computation_drive
  - neoecoprototype:simplify_computation_interface
  - neoecoprototype:simplify_computation_network_interface
  - neoecoprototype:energized_computation_core
  - neoecoprototype:energized_computation_threading_core
  - neoecoprototype:energized_computation_cell_4m
---

# L1 Computation System

## What it is

The L1 version of eco's <ItemLink id="neoecoae:computation_system_l4" />: supplies **crafting threads** and **parallelism** to the network, while flash crystal arrays in its drives supply **crafting storage**. Length is variable; the scene below is the smallest working shape.

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_compute_min.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

## Parts and capacities

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_computation_system" />
  <ItemIcon id="neoecoprototype:simplify_computation_casing" />
  <ItemIcon id="neoecoprototype:simplify_computation_parallel_core" />
  <ItemIcon id="neoecoprototype:simplify_computation_threading_core" />
  <ItemIcon id="neoecoprototype:simplify_computation_cooling_controller" />
  <ItemIcon id="neoecoprototype:simplify_computation_drive" />
  <ItemIcon id="neoecoprototype:simplify_computation_interface" />
  <ItemIcon id="neoecoprototype:simplify_computation_network_interface" />
</ItemGrid>

- **Host**: 2 crafting threads by default (`cpu_threads`).
- **Parallel core**: **24** parallelism each (`cpu_accelerators`).
- **Threading core**: **2** crafting threads each.
- **Flash crystal arrays**: CE1 gives 1.5M bytes (`cpu_total_bytes`), CE1R gives 12M bytes (`energized_cell_total_bytes`); edit them in the `l1_computation` server config section and restart and re-form the structure.

## ECOP Crafting CPU Blocks

Standalone AE2 [Crafting CPUs](ae2:items-blocks-machines/crafting_cpu_multiblock.md) (not part of the multiblock above); **ECOP Parallel Crafting Units** also serve as an upstream crafting ingredient for the CT1 parallel cores on this page:

<Row>
  <BlockImage id="neoecoprototype:simplify_crafting_unit" scale="4" />
  <BlockImage id="neoecoprototype:simplify_crafting_storage_4m" scale="4" />
</Row>

- **ECOP Parallel Crafting Unit**: supplies **16** co-processors (parallelism) per block with no crafting storage of its own. It is also an ingredient for parallel cores: 4 <ItemLink id="neoecoprototype:simplify_crafting_unit" /> combined with calculation/logic processors and cables yield **4** <ItemLink id="neoecoprototype:simplify_computation_parallel_core" /> in one craft.
- **4M ECOP Crafting Storage** (<ItemLink id="neoecoprototype:simplify_crafting_storage_4m" />): **4M bytes** of crafting storage plus **16** co-processors per block; right-click an already placed unit with a <ItemLink id="neoecoprototype:simplify_storage_component_4m" /> to upgrade it in place.

<RecipeFor id="neoecoprototype:simplify_crafting_unit" />
<RecipeFor id="neoecoprototype:simplify_crafting_storage_4m" />

## Building it

Build it with the host GUI's **auto-build panel** (preview and fill in); the layout rules match eco's computation system. Only the two energized members have special slots:

- **Energized computation core**: **+512** parallelism, only in the slot **directly behind the controller**.
- **Energized threading core**: **+16** threads, only in the slot **nearest the controller** among the first row of threading cores.

## The energized members

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_compute_energized.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
  <BoxAnnotation min="1 1 4" max="2 2 5" color="#FFD700" thickness="0.04">
    Energized computation core
  </BoxAnnotation>
  <BoxAnnotation min="1 1 2" max="2 2 3" color="#FFD700" thickness="0.04">
    Energized threading core
  </BoxAnnotation>
</GameScene>

- **Energized computation core**: crafted in eco's Integrated Working Station for 66.6k FE with 1 × <ItemLink id="neoecoae:computation_system_l4" /> + 1 × <ItemLink id="neoecoprototype:superconductive_interface" /> + 8 Green Crystal Matrices + 4 `ae2:not_so_mysterious_cube`.
- **Energized threading core** and **CE1R flash crystal array**: crafted in the processor assembler, listed on the [L1 Processor Assembler](processor_assembler.md) page.

Crafting recipe for the L1 computation host itself:

<RecipeFor id="neoecoprototype:simplify_computation_system" />
