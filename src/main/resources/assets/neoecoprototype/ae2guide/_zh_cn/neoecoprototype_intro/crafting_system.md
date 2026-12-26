---
navigation:
  title: L1 合成系统
  icon: neoecoprototype:simplify_crafting_system
  position: 30
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_crafting_system
  - neoecoprototype:simplify_crafting_casing
  - neoecoprototype:simplify_crafting_parallel_core
  - neoecoprototype:simplify_crafting_pattern_bus
  - neoecoprototype:simplify_crafting_worker
  - neoecoprototype:simplify_crafting_vent
  - neoecoprototype:simplify_crafting_interface
  - neoecoprototype:simplify_crafting_network_interface
  - neoecoprototype:simplify_fluid_input_hatch
  - neoecoprototype:simplify_fluid_output_hatch
---

# F1 合成系统

## 是什么

eco <ItemLink id="neoecoae:crafting_system_l4" /> 的 L1 版本：多方块版的 <ItemLink id="ae2:pattern_provider" /> 与分子装配室，在智能样板总线里存放样板，由内部的工作核心执行合成。长度可变，下图是最小成型结构。

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_crafting_min.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

## 部件

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_crafting_system" />
  <ItemIcon id="neoecoprototype:simplify_crafting_casing" />
  <ItemIcon id="neoecoprototype:simplify_crafting_parallel_core" />
  <ItemIcon id="neoecoprototype:simplify_crafting_pattern_bus" />
  <ItemIcon id="neoecoprototype:simplify_crafting_worker" />
  <ItemIcon id="neoecoprototype:simplify_crafting_vent" />
  <ItemIcon id="neoecoprototype:simplify_crafting_interface" />
  <ItemIcon id="neoecoprototype:simplify_crafting_network_interface" />
  <ItemIcon id="neoecoprototype:simplify_fluid_input_hatch" />
  <ItemIcon id="neoecoprototype:simplify_fluid_output_hatch" />
</ItemGrid>

- **并行核心**：每块基础 **16** 并行，开启网络超频开关后为 **48** 并行（16 + 32）。
- **满配**：**11 个工作核心 + 22 颗并行核心**，并行池默认 **352**、超频 **1,056**。

> 具体怎么算，参考 [eco 合成系统](neoecoae:neoecoae_intro/crafting_system.md)。

## 搭建步骤

在主机 GUI 的**自动搭建面板**里预览与补齐即可，布局规则与 eco 合成系统一致。通过**合成接口**接入 ME 网络，流体输入/输出仓负责冷却液进出。

## 合成接口与通讯接口

- **<ItemLink id="neoecoprototype:simplify_crafting_interface" />（F1 合成子系统接口）**：接入集群的默认接口，本身不打开操作面板。
- **<ItemLink id="neoecoprototype:simplify_crafting_network_interface" />（F1 合成子系统通讯接口）**：带 eco 操作面板，提供样板迁移等功能。

默认的合成接口需要升级替换为通讯接口才可启用样板迁移等功能（用 F1 合成子系统接口 + AE2 终端 + L1 供能接口无序合成）：

<RecipeFor id="neoecoprototype:simplify_crafting_network_interface" />