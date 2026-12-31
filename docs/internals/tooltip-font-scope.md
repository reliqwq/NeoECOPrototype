# tooltip 字体统一实验的完整撤除（issue #24 与后续）

2026-12-31，一天内三改定案：**模组的 tooltip 字体统一实验整体撤除**，所有 tooltip 恢复默认字体。

## 时间线

1. **1.6.0（2026-12-26 `74b00dba2` 引入）**：`SimplifyTooltipHandler.onItemTooltipFont`（`ItemTooltipEvent`，LOWEST）对 tooltip 每一行跑 `TooltipFontStyle.normalize`，把字体统一成 `minecraft:uniform`（Unicode 细字体），并把 keybind 段染黄（`TooltipTypography.splitKeybinds`）。上线后玩家 watdafawx 报 issue #24：**全游戏所有物品**（含原版与别家模组）的 tooltip 都变成细字体——钩子从不检查 hover 物品归属。
2. **第一次修复（17:18）**：钩子按 `BuiltInRegistries.ITEM.getKey(stack).getNamespace().equals(NeoECOPrototype.MOD_ID)` 提前返回，只处理我们物品。
3. **第二次收紧（17:26）**：用户嫌名称行也是细字体，跳过第 0 行，只统一说明行。
4. **最终撤除（18:08）**：用户发现我们物品上 eco 代码追加的「字节已使用」「类型」行（`ECOStorageCellItem.appendHoverText` 产出的）依然是细字体（它们长在我们物品的 tooltip 里，normalize 照改；eco 自家物品因命名空间闸跳过，才是正常字体），要求全部检查——**实验整体删掉**：`TooltipFontStyle`、`TooltipTypography`、`TooltipTypographyTest` 删除，钩子留空壳 + 守卫。

## 现状

- 所有 tooltip（我们的、别家的）一律默认字体。
- 钩子 `onItemTooltipFont` 保留为**空壳**（LOWEST 注册位仍在），给守卫一个锚点。
- 守卫 `TooltipFontRemovalTest`：tooltip 包内任何类不得出现 `withFont(` / `minecraft:uniform` / `normalize(`；钩子体内不得有 `tooltip.set(`；两个排版类文件不得复活。

## 教训

- 全局事件钩子（`ItemTooltipEvent` 这类每物品都发的）改内容前必须自带作用域闸；且**只在自家内容下验收测不出越界**——#24 就是上线前没在装了别家模组的环境里 hover 过别家物品。
- 字体统一这类「全局观感改动」要先用一两个物品试玩再铺开：实验做了全局→命名空间→跳过名称→整体删除四轮返工，直接从「默认不动」出发会省掉全部四轮。
- 撤销条件：无。用户已明确否定该观感；若未来要给特定行加颜色（如 keybind 黄），用 `withStyle` 单行处理，不要再引入字体切换。
