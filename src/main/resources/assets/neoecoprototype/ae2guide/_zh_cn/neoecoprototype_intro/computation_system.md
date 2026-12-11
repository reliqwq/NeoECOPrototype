---
navigation:
  title: L1 计算系统
  icon: neoecoprototype:simplify_computation_system
  position: 50
  parent: neoecoprototype_intro/index.md
item_ids:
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

# L1 计算系统

**L1 计算系统**是 eco 的 <ItemLink id="neoecoae:computation_system_l4" /> 的 L1 版本：相当于me网络的合成存储器，提供**计算线程与并行数**，线程决定同时受理的任务数量，并行决定发配效率，并行越大，能力越强。下图即最小可运行结构。

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_compute_min.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

## 结构成员能力

| 成员 | 提供 |
|------|------|
|ECO - C1 可扩展计算子系统主机| `cpu_threads` 条计算线程（默认 **2**） |
|ECO - CT1 并行核心 | 每块 **24** 计算并行 |
|ECO - CM1A 线程核心 | 每块 **2** 条计算线程 |
|盈能强化计算机核心 | 每块 **+512**计算并行，**放置位置特殊**（后面有具体描述）|
|盈能强化线程核心 | 每块 **+16** 条计算线程，**只能放置一个在线程核心首段处** |

## 部件

其余成员 **2 AE/t** 空闲耗电。

## 搭建步骤

用主机界面里的**自动搭建面板**预览与补齐。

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

## 两件盈能强化成员

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_compute_energized.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

| 物品 | 在哪合成 | 原料 |
|------|----------|------|
| 盈能强化计算机核心 | eco 的集成工作站 | 1 × ECO - C4 可拓展计算子系统主机、8 × 绿晶晶格、4 × 没那么神秘的方块，耗能 66,600 FE |

另外两件（**盈能强化线程核心**、**ECO - CE1R 闪存晶阵**）的配方写在 [L1 处理器装配室](processor_assembler.md) 的配方里（这里不再重复）。

## 服务端配置

`neoecoprototype-server.toml` 的 `l1_computation` 段只作用于 L1 一档。

| 配置项 | 默认 | 含义 |
|--------|------|------|
| `cpu_threads` | 2 | 一台普通 C1 计算子系统的计算线程数 |
| `cpu_accelerators` | 24 | 每块普通并行核心提供的并行数 |
| `cpu_total_bytes` | 1,572,864 | ECO - CE1 闪存晶阵的计算合成存储容量 |
| `energized_cell_total_bytes` | 12,582,912 |  ECO - CE1R 闪存晶阵的容量 |

- `cpu_threads`：一台主机带不动那么多装配机器时
- `cpu_accelerators`：想让同样的核心数开更多路合成时
- `cpu_total_bytes`：合成中途报合成存储不够时
- `energized_cell_total_bytes`：同上，且你用的是盈能强化那一档

服务端配置改完重启生效，已经成型的结构的数值在重新成型后生效。
