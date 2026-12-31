# 物品 tooltip 字体统一的作用域（issue #24）

2026-12-31，1.6.0 发布后玩家 watdafawx 报：装上模组后**全游戏所有物品**（含原版与别家模组）的 tooltip 都变成了 Unicode 细字体（`minecraft:uniform`），1.5.9 没有。根因与修法如下。

## 根因

`SimplifyTooltipHandler.onItemTooltipFont`（`ItemTooltipEvent`，LOWEST 优先级）对 `event.getToolTip()` 的**每一行**跑 `TooltipFontStyle.normalize`，从不看 hover 的是谁的物品。`ItemTooltipEvent` 是全局事件，`ItemStack` 挂在 `event.getItemStack()` 上，钩子里不检查就等于把字体统一强加给整个游戏。

字体统一本身是为我们自己物品的排版服务的（中文在默认字体下和英文基线不齐，`uniform` 细字体观感更好，keybind 段黄色高亮），它只该作用于命名空间 `neoecoprototype` 的物品。

## 修法

钩子开头按 hover 物品的注册 id 命名空间提前返回：

```java
if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(NeoECOPrototype.MOD_ID)) {
    return;
}
```

别家物品和原版物品一行都不碰；我们物品的 tooltip 从**第 1 行起**走 normalize——第 0 行是物品自己的名称，默认字体观感更好，2026-12-31 用户定案名称行不参与字体统一，统一只服务名称下方的灰字说明行。

## 坑点与判据

- **全局事件必须自带作用域闸**：`ItemTooltipEvent` 这类「每个物品都发」的事件，钩子里只要改了内容就先问「这物品是谁的」。命名空间比对用 `BuiltInRegistries.ITEM.getKey(...).getNamespace()`，不要用 `instanceof OurItem`（instanceof 会漏掉兼容注册的代理物品，且多一次类加载）。
- **守卫**：`TooltipTypographyTest.theFontPassOnlyTouchesOurOwnItems` 钉住钩子源码——闸必须在 `tooltip.set` 循环之前、比对对象必须是 `NeoECOPrototype.MOD_ID`；原有的 LOWEST 优先级与 normalize 接线断言保留。
- 撤销条件：如果将来需要把字体统一扩到别的命名空间（比如 eco 上游物品），把闸改成集合成员判断而不是删掉。

## 为什么 1.5.9 没有

字体钩子是 1.6.0 新加的（指南重整那条提交），上线前只看了自己物品的观感，没在「装了别的模组」的组合下 hover 别家物品——和可选依赖三条轴一个道理：**只在自家内容下验收，测不出全局事件的越界**。
