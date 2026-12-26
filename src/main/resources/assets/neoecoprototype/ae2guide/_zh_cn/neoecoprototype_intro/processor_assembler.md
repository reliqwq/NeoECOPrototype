---
navigation:
  title: L1 处理器装配室
  icon: neoecoprototype:simplify_stonecutting_assembler
  position: 40
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_stonecutting_assembler
  - neoecoprototype:simplify_pattern_provider
  - neoecoprototype:ec9_processor_assembler
  - neoecoprototype:processor_assembly_workstation_card
  - neoecoprototype:charged_green_crystal_matrix
  - neoecoprototype:simplify_green_crystal_matrix
  - neoecoae:energized_crystal
---

# L1 处理器装配室

**L1 处理器装配室**处理本模组处理器装配配方，基础拥有4并行。它可以额外处理来自压印器推导配方。

> 推导配方可在jei中查看，你可能需要手动翻倍样板来获得4并行的处理速度。

<ItemGrid>
  <ItemIcon id="neoecoprototype:simplify_stonecutting_assembler" />
  <ItemIcon id="neoecoprototype:ec9_processor_assembler" />
  <ItemIcon id="neoecoprototype:simplify_pattern_provider" />
</ItemGrid>

<Row>
  <RecipeFor id="neoecoprototype:simplify_stonecutting_assembler" />
</Row>

## 默认加载的配方

- <ItemLink id="neoecoae:superconducting_processor" />（在 eco [集成工作站](neoecoae:neoecoae_intro/integrated_working_station.md) 中合成）、**逻辑处理器**、**运算处理器**、**工程处理器**。

- **过载处理器（AE2 闪电科技联动）**：硅 + 红石 + 过载水晶

特色配方：

- **[L1 供能接口](powered_interface.md)**
- **盈能强化线程核心**
- **ECO - CE1R 闪存晶阵**
- **雪球，细雪桶**
- **开发者玩偶**
- **细雪流体**

> 硅、金锭、钻石等接受标签。<br/>
> `derive_processor_recipes_from_inscriber`：关掉从压印器推导。<br/>
> `disabled_processor_recipes`：按输出排除某一种处理器。

## 速度与批量

注意到<ItemLink id="ae2:speed_card" />可以缩短加工时间。<br/>
注意到翻4倍处理样板可以获得4并行的处理批量。
> 注意到也可以手动填入材料。

## L1-EC9 处理器装配室

**L1-EC9** 比L1 处理器装配室更强大，拥有64并行，可额外放入一张加速卡来获得更短的加工时间。

<RecipeFor id="neoecoprototype:ec9_processor_assembler" />

## L1装配室集成工作站升级卡

如果已经有 eco 的大型集成工作站，兼容本模组的L1 处理器装配室配方族。

<GameScene interactive={true} zoom="3">
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="0" y="0" z="0" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="0" y="0" z="1" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="0" y="1" z="0" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="0" y="1" z="1" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="1" y="0" z="0" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="1" y="0" z="1" />
  <Block id="neoecoprototype:workstation_preview" p:body="true" x="1" y="1" z="0" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="1" y="1" z="1" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="2" y="0" z="0" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="2" y="0" z="1" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="2" y="1" z="0" />
  <Block id="neoecoprototype:workstation_preview" p:body="false" x="2" y="1" z="1" />
  <IsometricCamera yaw="225" pitch="30" />
</GameScene>

和其它升级模块一样，这张卡在 eco 的 [大型集成工作站](neoecoae:neoecoae_intro/large_integrated_working_station.md)（<ItemLink id="neoecoae:integrated_working_station" />）中合成：

<RecipeFor id="neoecoprototype:processor_assembly_workstation_card" />

## L1 样板供应器

**L1 样板供应器**是<ItemLink id="ae2:pattern_provider" />的升级版：样板槽位从 9 个变成 **27 个**，其他内容与原版一致。

<Row>
 <RecipeFor id="neoecoprototype:simplify_pattern_provider" />
</Row>

## 充能绿晶晶格

压印器配方
<RecipeFor id="neoecoprototype:charged_green_crystal_matrix" />

- **用途**：用于合成 <ItemLink id="neoecoae:energized_crystal" />（盈能水晶）：

<RecipeFor id="neoecoae:energized_crystal" />

> 盈能能源元件、盈能强化计算机核心以及本页 L1 供能接口、集成工作站升级卡等配方的原料。

- **潜行右键放电**：手持充能绿晶晶格**潜行右键**会消耗它并将其击碎引雷（引雷概率较低），也可以召唤闪电科技的自然闪电。
