---
navigation:
  title: L1 计算系统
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

# C1 计算系统

## 有什么作用

eco 的 [计算系统](neoecoae:neoecoae_intro/computation_system.md)（<ItemLink id="neoecoae:computation_system_l4" />）的 L1 版本：多方块的合成单元，提供高额合成存储与并行。<br/>
拥有 [eco 计算子系统](neoecoae:neoecoae_intro/computation_system.md) 的几乎全部功能，<br/>
长度可变，下图是最小可运行结构。

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_compute_min.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

## 部件与数值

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

- **主机**：默认提供 **2** 条计算线程。
- **CT1 并行核心**：每块 **24** 计算并行。
- **CM1A 线程核心**：每块 **2** 条计算线程。
- **闪存晶阵**：CE1 提供合成存储1.5M 字节，CE1R 12M 字节。

上述部分均可在服务端配置 `l1_computation` 段修改，重启并重新成型后生效。

## 搭建与特殊槽位

在主机 GUI 的**自动搭建面板**里预览和补齐即可，布局规则与 eco 计算系统一致。只有两件盈能成员作为C1计算子系统的扩展部分有固定槽位：

- **盈能强化计算机核心**：单块也只能单块 **+512** 并行，放在**控制器正后方那一格**。
- **盈能强化线程核心**：单块也只能单块 **+16** 条线程，放在**紧邻控制器的线程核心首段处**。

## 如下图所示

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_compute_energized.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
  <BoxAnnotation min="1 1 4" max="2 2 5" color="#FFD700" thickness="0.04">
    盈能强化计算机核心
  </BoxAnnotation>
  <BoxAnnotation min="1 1 2" max="2 2 3" color="#FFD700" thickness="0.04">
    盈能强化线程核心
  </BoxAnnotation>
</GameScene>

## ECOP 合成 CPU 方块

一组普通的 [AE2 合成 CPU](ae2:items-blocks-machines/crafting_cpu_multiblock.md) 方块（独立于上面的计算多方块），同时**ECOP并行合成单元**也是本页 CT1 并行核心所需的合成材料：

<Row>
  <BlockImage id="neoecoprototype:simplify_crafting_unit" scale="4" />
  <BlockImage id="neoecoprototype:simplify_crafting_storage_4m" scale="4" />
</Row>

- **ECOP并行合成单元**：每块提供 **16** 并行线程，自身不带合成存储容量。
- **4M ECOP 合成存储器**（<ItemLink id="neoecoprototype:simplify_crafting_storage_4m" />）：每块提供 **4M 字节** 合成存储与 **16** 并行线程。

ECOP 并行合成单元自身的合成配方：

<RecipeFor id="neoecoprototype:simplify_crafting_unit" />

它还是 <ItemLink id="neoecoprototype:simplify_computation_parallel_core" />（CT1 并行核心）的合成材料，CT1 并行核心的配方如下：

<RecipeFor id="neoecoprototype:simplify_computation_parallel_core" />

4M ECOP 合成存储器的配方：

<RecipeFor id="neoecoprototype:simplify_crafting_storage_4m" />
