---
navigation:
  title: L1 供能接口
  icon: neoecoprototype:simplify_powered_me_interface
  position: 80
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_powered_me_interface
  - neoecoprototype:cable_powered_me_interface
---

# L1 供能接口

<Row>
  <BlockImage id="neoecoprototype:simplify_powered_me_interface" scale="3"></BlockImage>
</Row>

<ItemGrid>
  <ItemIcon id="neoecoprototype:cable_powered_me_interface" />
</ItemGrid>

**L1 供能接口**相当于槽位翻倍的<ItemLink id="ae2:interface" />，还会给网络供电：分区槽与库存槽都是 18 个（原版各 9 个），其余行为与原版接口完全一致，凡是接受 ME接口的地方都能用它。

通电且有频道时它输出 **200 AE/t**（可在服务端配置 `powered_interface_generation_rate`，无上限；负数按 0 处理）。AE2 每个网格只保留输出功率最高的那台被动发电源，所以最多生效一个。

方块版还会在每个 tick 把 **180 FE** 推给相邻的可接收机器（如解离器、Mekanism 机器）。这是 AE 发电之外的免费输出，不需要频道或通电，服务端配置 `powered_interface_fe_generation_rate` 可调、无上限，负数按 0 关闭。预算在相邻各面之间均分，满电的机器会被跳过；接口自身不暴露 FE 接收面，所以两台相邻不会互相刷 FE。线缆版（part）没有这个 FE 输出，只有方块版有。更高档的[盈能超导接口](superconductive_interface.md)给 4.8k FE/t。

方块版在 [L1 处理器装配室](processor_assembler.md) 组装。四台它合成一台[盈能超导接口](superconductive_interface.md)。

<RecipeFor id="neoecoprototype:simplify_powered_me_interface" />
<RecipeFor id="neoecoprototype:cable_powered_me_interface" />
