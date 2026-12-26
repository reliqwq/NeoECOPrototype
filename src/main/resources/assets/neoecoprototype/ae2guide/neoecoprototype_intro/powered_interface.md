---
navigation:
  title: Powered Interfaces
  icon: neoecoprototype:simplify_powered_me_interface
  position: 70
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_powered_me_interface
  - neoecoprototype:cable_powered_me_interface
  - neoecoprototype:superconductive_interface
  - neoecoprototype:cable_superconductive_interface
---

# Powered and Superconductive Interfaces

<ItemLink id="ae2:interface" /> variants with **18 config slots and 18 stock slots** (vanilla has 9 and 9). Partitioning works like a vanilla ME Interface; given power and a channel they feed the network passively. AE2 keeps only the highest-output passive generator per grid, so the strongest one stands down for none.

<Row>
  <BlockImage id="neoecoprototype:simplify_powered_me_interface" scale="3"></BlockImage>
  <BlockImage id="neoecoprototype:superconductive_interface" scale="3"></BlockImage>
</Row>

<ItemGrid>
  <ItemIcon id="neoecoprototype:cable_powered_me_interface" />
  <ItemIcon id="neoecoprototype:cable_superconductive_interface" />
</ItemGrid>

- **L1 Powered ME Interface** (<ItemLink id="neoecoprototype:simplify_powered_me_interface" />): generates **200 AE/t** (`powered_interface_generation_rate`) and pushes **180 FE** per tick into adjacent machines (`powered_interface_fe_generation_rate`). Assembled in the [L1 Processor Assembler](processor_assembler.md).
- **Energized Superconductive Interface** (<ItemLink id="neoecoprototype:superconductive_interface" />): the higher tier - each config slot holds **8,192** items or **512k mB** fluid/chemical, generates **6k AE/t** (`superconductive_generation_rate`) and pushes **4.8k FE** per tick (`superconductive_fe_generation_rate`). Assembled in eco's <ItemLink id="neoecoae:integrated_working_station" /> for 10k FE from 1 Cryotheum Crystal + 4 L1 Powered ME Interfaces + 9 Energized Superconductive Ingots + 4 Superconducting Processors.

FE push is extra free output that needs no channel or power and exists **only on the block form** (cable parts have none). The budget is split evenly across receiving faces, full receivers are skipped, and the interface exposes no FE receive face itself, so two adjacent interfaces never feed each other. All four generation config keys have no upper bound; negative values count as 0 (and 0 turns off FE push).

<RecipeFor id="neoecoprototype:simplify_powered_me_interface" />
<RecipeFor id="neoecoprototype:cable_powered_me_interface" />
<RecipeFor id="neoecoprototype:superconductive_interface" />
<RecipeFor id="neoecoprototype:cable_superconductive_interface" />
