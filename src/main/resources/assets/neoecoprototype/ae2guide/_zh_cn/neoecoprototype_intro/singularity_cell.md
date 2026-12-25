---
navigation:
  title: L1 奇点矩阵
  icon: neoecoprototype:simplify_singularity_cell
  position: 22
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:simplify_singularity_cell
  - neoecoprototype:simplify_sky_stone_dust_cell
---

# L1 奇点矩阵

插进驱动器之后，**每 15 秒产出 15 个奇点**：它不需要任何输入，也不消耗任何东西，取用方式与普通存储元件相同。

## 多快

一**批** = 一次到账的一份产出，默认 15 个：默认间隔 300 tick（15 秒），平均约每秒 1 个。

| 简单估计 | 可产出 |
|----------------|--------|
| 15 秒 | 15 |
| 30 秒 | 30 |
| 1 分钟 | 60 |
| 5 分钟 | 300 |
| 30 分钟 | 1,800 |
| 1 小时 | 3,600 |
| 24 小时 | 86,400 |

| 用途 | 需要 | 默认速率下 |
|------|------|------------|
| 本模组三台 L1 接口 | 6 | 第一批就到（15 秒） |
| eco 一只 MEGA 4G 矩阵，或一个无限存储组件 | 128 | 9 批，约 2 分 15 秒 |
| eco 的无限存储解锁（64 个组件） | 8,192 | 547 批，约 2 小时 17 分 |

## 能调多快

服务端配置的 `singularity_cell` 段里两个键，每次现读：

| 键 | 默认 | 范围 |
|----|------|------|
| `ticks_per_batch` | 300 tick（15 秒） | 最短 60 tick（3 秒） |
| `amount_per_batch` | 15 | 1 到 9,223,372,036,854,775,807，随便填 |

库存数值本身是一个 long：**达到 long 上限 9,223,372,036,854,775,807 后饱和，不再往上走**。

## 库存是算出来的

奇点矩阵内部不累加数量。需要注意修改 `amount_per_batch` 会连历史一起重算、库存立刻变大，调小可能把已存的清掉。

## 限制

只有一种内容物，因此不能在元件工作台里分区，也不能装进另一只存储单元。它属于 L1 这一级，[L1 存储系统](storage_system.md) 直接收，兼容eco 主机。

## 同一族的另一台：陨石粉矩阵

<ItemLink id="neoecoprototype:simplify_sky_stone_dust_cell" /> 是同一套引擎的第二台，产出的是 AE2 自己的陨石粉（`ae2:sky_dust`）：默认也是**每 15 秒产出 15 个**，库存按世界时间自己长。

速度在服务端配置的 `sky_stone_dust_cell` 段里调，两个键与奇点那段同名、同默认值（`ticks_per_batch` 默认 300 tick，最短 60 tick；`amount_per_batch` 默认 15），但**两段互不影响**。

## 同一族的第三台：魔源矩阵

第三台产出的是魔源：默认**每 30 秒产出 120**，配置在服务端配置的 `source_cell` 段，键名和范围与前两台一样，默认值仍按旧的 600 tick / 120，三段互相独立。

它**只在装了 Ars Energistique（`arseng`，以及它的前置 Ars Nouveau）时才会注册**；没装时这只物品不存在，也不会出现在创造栏里。
