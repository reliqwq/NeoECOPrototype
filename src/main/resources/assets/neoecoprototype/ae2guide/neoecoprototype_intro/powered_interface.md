---
navigation:
  title: L1 Powered ME Interface
  icon: neoecoprototype:simplify_powered_me_interface
  position: 80
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_powered_me_interface
  - neoecoprototype:cable_powered_me_interface
---

# L1 Powered ME Interface

<Row>
  <BlockImage id="neoecoprototype:simplify_powered_me_interface" scale="3"></BlockImage>
</Row>

<ItemGrid>
  <ItemIcon id="neoecoprototype:cable_powered_me_interface" />
</ItemGrid>

The **L1 Powered ME Interface** is a slot-doubled <ItemLink id="ae2:interface" /> that also feeds the network: 18 config slots and 18 stock slots where vanilla has 9 and 9. Everything else is vanilla behaviour, so anywhere an ME Interface works, this one works.

It idles at **0 AE/t**. Given power and a channel it outputs **200 AE/t** (server-configurable via `powered_interface_generation_rate`, no upper bound; negative values are treated as 0). AE2 keeps only the highest-output passive generator per grid, so it stands down while a stronger source is present.

The block also pushes **180 FE** every tick into adjacent energy receivers (the dissociator, Mekanism machines, and so on). That FE is a free source on top of the AE generation and needs neither a channel nor power. It is server-configurable via `powered_interface_fe_generation_rate`, with no upper bound; negative values turn it off. The budget is split evenly across the receiving faces, full receivers are skipped, and the interface exposes no FE receive face itself, so two of them placed side by side cannot feed each other. Only the block form has this FE output; the cable part does not. The higher-tier [Energized Superconductive Interface](superconductive_interface.md) pays out 4.8k FE/t.

The block is assembled in the [L1 Processor Assembler](processor_assembler.md), whose recipe table on that page carries the ingredients. Four L1 Powered ME Interfaces craft one [Energized Superconductive Interface](superconductive_interface.md).

<RecipeFor id="neoecoprototype:simplify_powered_me_interface" />
<RecipeFor id="neoecoprototype:cable_powered_me_interface" />
