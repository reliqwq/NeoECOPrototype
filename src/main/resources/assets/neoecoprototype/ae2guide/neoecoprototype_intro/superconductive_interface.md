---
navigation:
  title: Energized Superconductive Interface
  icon: neoecoprototype:superconductive_interface
  position: 90
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:superconductive_interface
  - neoecoprototype:cable_superconductive_interface
---

# Energized Superconductive Interface

<Row>
  <BlockImage id="neoecoprototype:superconductive_interface" scale="3"></BlockImage>
</Row>

<ItemGrid>
  <ItemIcon id="neoecoprototype:cable_superconductive_interface" />
</ItemGrid>

The higher tier of the two interfaces: the same doubled layout as the [L1 Powered ME Interface](powered_interface.md) - 18 config slots, 18 stock slots - but **each config slot** holds **8,192** items, or **512,000 mB** of fluid or chemical, and it generates **6,000 AE/t**. Partitioning and setting it up is the same as any ME Interface.

The rate is server-configurable (`superconductive_generation_rate`) with no upper bound; negative values are treated as 0. It idles at **0 AE/t**, and 6,000 AE/t is usually higher than every other passive generator in the network, so one of these takes over its passive generation.

The block also pushes **4.8k FE** every tick into adjacent energy receivers - about 26x the L1 interface's 180 FE/t, matching the spread of the two AE rates. That FE is a free source on top of the AE generation, server-configurable via `superconductive_fe_generation_rate` with no upper bound; negative values turn it off. It follows the same rules as the [powered interface](powered_interface.md): split evenly across the receiving faces, full receivers skipped, no FE receive face exposed, and only the block form pays out (the cable part does not).

The block is assembled in eco's <ItemLink id="neoecoae:integrated_working_station" /> from 1 Cryotheum Crystal, 4 [L1 Powered ME Interfaces](powered_interface.md), 9 Energized Superconductive Ingots and 4 Superconducting Processors, for 10,000 FE.

<RecipeFor id="neoecoprototype:superconductive_interface" />
<RecipeFor id="neoecoprototype:cable_superconductive_interface" />
