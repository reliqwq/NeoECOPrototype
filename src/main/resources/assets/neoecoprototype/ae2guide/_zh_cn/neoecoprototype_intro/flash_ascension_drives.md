---
navigation:
  title: 闪速升格驱动
  icon: neoecoprototype:migration_drive_1_4
  position: 60
  parent: neoecoprototype_intro/index.md
item_ids:
  - neoecoprototype:migration_drive_empty
  - neoecoprototype:migration_drive_1_4
  - neoecoprototype:migration_drive_4_6
  - neoecoprototype:migration_drive_6_9
  - neoecoprototype:migration_drive_creative
---

# 闪速升格驱动

作为eco研究系统最新成果，闪速升格驱动可将已成型且达到满配边长的存储、计算或合成系统原地升档。手持对应驱动，对主机按住 Shift+右键即可生效。
<ItemGrid>
  <ItemIcon id="neoecoprototype:migration_drive_1_4" />
  <ItemIcon id="neoecoprototype:migration_drive_4_6" />
  <ItemIcon id="neoecoprototype:migration_drive_6_9" />
  <ItemIcon id="neoecoprototype:migration_drive_creative" />
</ItemGrid>
- <ItemLink id="neoecoprototype:migration_drive_1_4" />：L1 → L4
- <ItemLink id="neoecoprototype:migration_drive_4_6" />：L4 → L6
- <ItemLink id="neoecoprototype:migration_drive_6_9" />：L6 → L9
- <ItemLink id="neoecoprototype:migration_drive_creative" />：创造模式驱动：L1、L4 或 L6 → L9

档位不匹配、机器未满配或已经是 L9 时的操作会被拒绝且驱动不会消耗；升格成功后，驱动会被消耗。
> 有合成任务正在执行时也会拒绝操作。

## 升级会保留什么

驱动器中安装的存储矩阵和智能样板总线中的样板会保留在新机器中，除此之外还有网络拉取卡也会保留；<br/>
但通讯接口设置信息不在保留范围内。

## 升级会返还什么

默认只会返还已经安装的盈能强化计算机核心，被换下的方块不会返还。

> 在服务端配置中启用 `migration_drive.refund_replaced_blocks` 后，换下的方块也会装入备份驱动返还。

## 配方

具体配方可在 JEI 查看。
