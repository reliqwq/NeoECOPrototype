---
navigation:
  title: 盈能超导接口
  icon: neoecoprototype:superconductive_interface
  position: 90
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:superconductive_interface
  - neoecoprototype:cable_superconductive_interface
---

# 盈能超导接口

<Row>
  <BlockImage id="neoecoprototype:superconductive_interface" scale="3"></BlockImage>
</Row>

<ItemGrid>
  <ItemIcon id="neoecoprototype:cable_superconductive_interface" />
</ItemGrid>

**盈能超导接口**是 [L1 供能接口](powered_interface.md) 的高配版：布局一样，分区槽与库存槽同样各 18 个，但单个分区能存 **8,192** 个物品，或 **512,000 mB** 流体、化学品，被动发电 **6,000 AE/t**。分区与设置方式和原版接口一样。

发电量可在服务端配置 `superconductive_generation_rate` 调整，无上限；负数按 0 处理。6,000 AE/t 作为被动发电机依然只生效一台。

方块版还会在每个 tick 把 **4.8k FE** 推给相邻的可接收机器 。这是 AE 发电之外的免费输出，服务端配置 `superconductive_fe_generation_rate` 可调、无上限，负数按 0 关闭。规则和[供能接口](powered_interface.md)一样：预算在相邻各面均分、满电机跳过、不暴露接收面、线缆版没有这个 FE 输出。

方块版在 <ItemLink id="neoecoae:integrated_working_station" /> 组装：1 个天外寒冰 + 4 台 [L1 供能接口](powered_interface.md) + 9 个盈能超导锭 + 4 枚 ECO - SA 超导处理器，耗能 10,000 FE。

<RecipeFor id="neoecoprototype:superconductive_interface" />
<RecipeFor id="neoecoprototype:cable_superconductive_interface" />
