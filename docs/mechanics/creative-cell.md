# 全物品创造元件

`all_items_creative_cell` 挂在驱动器上，无限供应一份清单里的所有东西，同时拒收一切存入。它不会把网络里的货吸走。

## 清单里有什么

清单按命名空间划，只收 `neoecoprototype` 和 `neoecoae` 两个命名空间下的：

- 物品：两个 mod 注册的全部物品
- 流体：两个 mod 注册的流体，包括 `dissolution_solution` 和 `cryotheum_solution`
- 音乐数据：需要装数据能源（`data_energistics`）才有

明确不列的：源质（`ars_nouveau:source`）、化学品（`mekanism:*`）等第三方命名空间的东西。

## 怎么用

取出跟普通存储元件一样——网络要什么就给什么，无限量。往里推东西一律拒收。流体在同一名字的 source 和 flowing 两个 id 只算一份，不会重复。

这个元件是无限源，不是"无限容量存储"：它不记账、不累积，取多少都有。想让玩家自己往里存货，用普通存储矩阵。
