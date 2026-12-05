---
navigation:
  title: ECOP 合成存储器
  icon: neoecoprototype:simplify_crafting_unit
  position: 55
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_crafting_unit
  - neoecoprototype:simplify_crafting_storage_4m
  - neoecoprototype:simplify_computation_system
---

# ECOP 元件：合成 CPU 方块

<Row>
  <BlockImage id="neoecoprototype:simplify_crafting_unit" scale="4" />
  <BlockImage id="neoecoprototype:simplify_crafting_storage_4m" scale="4" />
  <BlockImage id="neoecoprototype:simplify_computation_system" scale="4" />
</Row>

与存储矩阵类似，ECOP还添加了高效的合成存储器方案。因此，为协调其强大的能力，需要专用版本的合成单元。

## ECOP[合成 CPU](ae2:items-blocks-machines/crafting_cpu_multiblock.md)

<Row>
  <BlockImage id="neoecoprototype:simplify_crafting_unit" scale="4" />
  <BlockImage id="neoecoprototype:simplify_crafting_storage_4m" scale="4" />
</Row>

**ECOP并行合成单元**没有合成存储容量，但是可以带来足足16 的并行线程。现在你不需要堆量合成存储器与并行处理器单元了，只需要一块 <ItemLink id="neoecoprototype:simplify_crafting_storage_4m" /> 则可提供 4 MiB合成存储，自带 16 并行线程。

<RecipeFor id="neoecoprototype:simplify_crafting_unit" />
<RecipeFor id="neoecoprototype:simplify_crafting_storage_4m" />
