---
navigation:
  title: L1 Storage System
  icon: neoecoprototype:simplify_storage_controller
  position: 10
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:energized_me_chest
  - neoecoprototype:ec1_me_chest
  - neoecoprototype:simplify_storage_controller
  - neoecoprototype:simplify_drive
  - neoecoprototype:l1_energy_cell
  - neoecoprototype:simplify_energy_cell
  - neoecoprototype:simplify_item_storage_cell_1k
  - neoecoprototype:simplify_item_storage_cell_16k
  - neoecoprototype:simplify_item_storage_cell_64k
  - neoecoprototype:simplify_item_storage_cell_1m
  - neoecoprototype:simplify_item_storage_cell_4m
  - neoecoprototype:simplify_fluid_storage_cell_1k
  - neoecoprototype:simplify_fluid_storage_cell_16k
  - neoecoprototype:simplify_fluid_storage_cell_64k
  - neoecoprototype:simplify_fluid_storage_cell_1m
  - neoecoprototype:simplify_fluid_storage_cell_4m
  - neoecoprototype:simplify_chemical_storage_cell_1k
  - neoecoprototype:simplify_chemical_storage_cell_16k
  - neoecoprototype:simplify_chemical_storage_cell_1m
  - neoecoprototype:simplify_chemical_storage_cell_4m
  - neoecoprototype:simplify_small_bulk_storage_cell
  - neoecoprototype:simplify_small_bulk_storage_cell_expanded
  - neoecoprototype:simplify_small_bulk_fluid_storage_cell
  - neoecoprototype:simplify_small_bulk_fluid_storage_cell_expanded
  - neoecoprototype:simplify_small_bulk_chemical_storage_cell
  - neoecoprototype:simplify_small_bulk_chemical_storage_cell_expanded
  - neoecoprototype:simplify_small_bulk_expansion_card
  - neoecoprototype:simplify_small_bulk_storage_matrix_housing
  - neoecoprototype:simplify_small_bulk_fluid_storage_matrix_housing
  - neoecoprototype:simplify_small_bulk_chemical_storage_matrix_housing
  - neoecoprototype:simplify_fe_cell_housing
  - neoecoprototype:simplify_fe_storage_cell_1k
  - neoecoprototype:simplify_fe_storage_cell_1m
  - neoecoprototype:simplify_fe_storage_cell_4m
  - neoecoprototype:simplify_singularity_cell
  - neoecoprototype:simplify_sky_stone_dust_cell
  - neoecoprototype:energized_energy_cell_16g
  - neoecoprototype:energized_energy_cell_512g
---

# L1 Storage System

## What it is

A multiblock equivalent of the <ItemLink id="ae2:drive" />: it mounts storage matrices into the ME network, has variable length and carries a 200k AE energy buffer.

## Building it

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_storage_controller" />
  <ItemIcon id="neoecoprototype:simplify_drive" />
  <ItemIcon id="neoecoprototype:l1_energy_cell" />
  <ItemIcon id="neoecoprototype:simplify_energy_cell" />
</ItemGrid>

> When gathering materials, select the structure in JEI and press “+” to write a pattern for every block at once.

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_storage_min.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

The structure also requires a storage interface in the fixed slot behind and to the left of the host; it turns invisible once formed. Use the host GUI's auto-build panel to preview and place the structure, then extend by adding whole drive columns.

## Loading storage matrices

L1 drives mount L1-tier storage matrices; partition them in AE2's cell workbench. Higher-tier eco matrices only mount when `additional_storage_cells` in the server config allows them.

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_1k" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_16k" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_64k" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_1m" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_4m" />
</ItemGrid>

With MEGA Cells, AppliedFlux, AE2 Omni Cells, Mekanism or Ars Énergistique installed, their small bulk, FE, universal, chemical or source matrices can be used too. Self-growing matrices (such as <ItemLink id="neoecoprototype:simplify_singularity_cell" />) produce their item over time instead of accepting input. Check JEI and item tooltips for recipes and capacities.
## ME Chests

Single-cell storage blocks with their own power buffer; the same slot accepts AE2 storage cells or eco storage matrices.

<ItemGrid>
  <ItemIcon id="neoecoprototype:ec1_me_chest" />
  <ItemIcon id="neoecoprototype:energized_me_chest" />
</ItemGrid>

- **Energized ME Chest** (<ItemLink id="neoecoprototype:energized_me_chest" />): **20M AE** buffer; accepts AE2 cells as well as tier-4, tier-6 and infinite resource matrices.
- **EC1 ME Chest** (<ItemLink id="neoecoprototype:ec1_me_chest" />, green): L1 version with a **200k AE** buffer; accepts only AE2 cells and tier-1 matrices.

Use one ME channel and pass up to **8 channels**; all six faces accept AE or FE input, and the chest never supplies power to other network devices. Right-click the **top** for the terminal, **side or bottom** for the cell slot and priority, and click the installed cell or the cog button to open its cell workbench. Idle draw is **1 AE/t plus the installed cell's own idle drain**.

## Energy Cells

**L1 Energy Cell -> LT1 Density Energy Cell** (crafting chain): first craft the upstream intermediate <ItemLink id="neoecoprototype:l1_energy_cell" /> from storage casing, quartz glass and certus quartz, then combine it into the multiblock's <ItemLink id="neoecoprototype:simplify_energy_cell" />:

<RecipeFor id="neoecoprototype:l1_energy_cell" />
<RecipeFor id="neoecoprototype:simplify_energy_cell" />

**Energized Energy Cells**

Standalone battery blocks that can sit directly on a network or touch each other without cables: they draw 0 AE/t idle and keep their charge when broken.

<Row>
  <BlockImage id="neoecoprototype:energized_energy_cell_16g" scale="3"></BlockImage>
  <BlockImage id="neoecoprototype:energized_energy_cell_512g" scale="3"></BlockImage>
</Row>

Crafted in eco's <ItemLink id="neoecoae:integrated_working_station" /> for 100k FE each:

- **16G cell** (<ItemLink id="neoecoprototype:energized_energy_cell_16g" />, 16G AE): 8 ECO - LT9 High Density Energy Cells + 32 Energized Superconductive Blocks + 64 Green Crystal Matrices.
- **256G cell** (`neoecoprototype:energized_energy_cell_512g`, 256G AE): 8 of the 16G cells + 1 Energized Superconductive Block.
