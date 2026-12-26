---
navigation:
  title: L1 存储系统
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

# L1 存储系统

## L1存储子系统是什么

相当于多方块版的 <ItemLink id="ae2:drive" />：把存储矩阵挂进 ME 网络，长度可变，自带能量元件。

## 建造结构

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_storage_controller" />
  <ItemIcon id="neoecoprototype:simplify_drive" />
  <ItemIcon id="neoecoprototype:l1_energy_cell" />
  <ItemIcon id="neoecoprototype:simplify_energy_cell" />
</ItemGrid>

> 收集材料时，可以配合 JEI 选择结构，按“+”编写样板，一键下单所需的所有方块。

<GameScene zoom="4" interactive={true}>
  <ImportStructure src="../scenes/l1_storage_min.nbt" />
  <IsometricCamera yaw="45" pitch="30" />
</GameScene>

## 接口与通讯接口

  升级替换为通讯接口可打开eco的io端口功能界面。

## 装入存储矩阵

L1 驱动器挂载 L1 级存储矩阵，在元件工作台里分区。更高档的 eco 矩阵需服务端配置 `additional_storage_cells` 放行才会挂载。

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_1k" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_16k" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_64k" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_1m" />
  <ItemIcon id="neoecoprototype:simplify_item_storage_cell_4m" />
</ItemGrid>

安装 MEGA Cells、AppliedFlux、AE2 Omni Cells、Mekanism 或 Ars Énergistique 后，还可使用对应的小宗、FE、全能、化学品或魔源矩阵。自产矩阵（如 <ItemLink id="neoecoprototype:simplify_singularity_cell" />）随时间自动产出物品而不接受投入。具体容量和配方见 JEI 与物品提示。

## ME 箱子

自带电量缓存的单元件存储方块，同一个槽位可放 AE2 存储磁盘或 eco 存储矩阵。

<ItemGrid>
  <ItemIcon id="neoecoprototype:ec1_me_chest" />
  <ItemIcon id="neoecoprototype:energized_me_chest" />
</ItemGrid>

- **EC1 ME箱子**：<br/>
   L1 版本，内置 **200k AE** 缓存；<br/>
   只接受 AE2 磁盘与 1 等级矩阵。
- **盈能 ME箱子**：<br/>
   内置 **20M AE** 缓存；<br/>
   接受 AE2 磁盘、**4、6** 等级矩阵和 ECO 无限基础资源存储矩阵。

右键**侧面或底部**可经过齿轮按钮进入元件工作台分区。

> 占 **1 个 ME 频道**、可传递最多 **8 个频道**；六面均可接收 AE 或 FE 电能，但不向其他设备输出电力。<br/>
> 待机耗电为 **1 AE/t 加元件自身耗电**。

## 能源元件

**L1 能源元件 → LT1 密度能量元件**
<RecipeFor id="neoecoprototype:l1_energy_cell" />
<RecipeFor id="neoecoprototype:simplify_energy_cell" />

**盈能能源元件**

> 超级无敌大电池

<Row>
  <BlockImage id="neoecoprototype:energized_energy_cell_16g" scale="3"></BlockImage>
  <BlockImage id="neoecoprototype:energized_energy_cell_512g" scale="3"></BlockImage>
</Row>

都在 eco 的 <ItemLink id="neoecoae:integrated_working_station" /> 里合成，各耗能 100k FE：

- **16G 元件**<ItemLink id="neoecoprototype:energized_energy_cell_16g" />
- **256G 元件**<ItemLink id="neoecoprototype:energized_energy_cell_512g" />
