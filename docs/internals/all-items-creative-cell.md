# 全物品创造元件：一份清单跨多种 AEKey 类型

`all_items_creative_cell` 是挂在驱动器上的无限源，按无限量供应清单里的每个 key、拒绝一切存入。清单由 `AllItemsCreativeCellHandler.keys()` 懒扫描一次后缓存，判据是**key 的 id 属于 `neoecoprototype` 或 `neoecoae` 两个命名空间**——这条线由用户定死，不按类型放宽。

## 三种 key 类型怎么进清单

- **物品**：`BuiltInRegistries.ITEM`，`AEItemKey.of(item)`。原来的全部范围。
- **流体**：`BuiltInRegistries.FLUID`，`AEFluidKey.of(new FluidStack(fluid, 1))`。两个 mod 各有流体——我们的 `dissolution_solution`、eco 的 `cryotheum_solution`。每条流体在注册表里都有 source 和 `flowing_` 两个 id，两者都在白名单命名空间里。`AllItemsCreativeCellHandler.canonicalFluid()` 先用 `BaseFlowingFluid.getSource()` 把两条都折到 source，再建 key。**不能指望 AE2 自己合并**：19.2.17 的 `AEFluidKey.of(FluidStack)` 只做 `copyWithAmount(1)`，`equals()` 走 `FluidStack.isSameFluidSameComponents()`，而 `FluidStack.is(Fluid)` 是 `if_acmpne` 的引用比较。Source 和 Flowing 是两个 Fluid 对象，不先归一就会出现两条不同的 `AEFluidKey`，`LinkedHashSet` 拦不住。
- **音乐数据**：`MusicKey.INSTANCE`，id 是 `neoecoprototype:music_data`，我们的命名空间，符合口径。但它的 key type 是 Data Energistics 的 entrypoint 注册的，没装那个 mod 时 list 一个未注册的 type 会渲染/解析不了，所以用 `ModList.isLoaded("data_energistics")` 守卫。

**明确不列**：源质（`ars_nouveau:source`）、化学品（`mekanism:*`）等第三方命名空间的类型。它们虽然是本项目/eco 的介质族，但 key 的 id 不在两个白名单命名空间里。用户三次确认这条口径，别按"类型属于 eco 体系"放宽。

## 多类型 cell 的两个声明点

清单扩到多类型后，光在 handler 里列 key 不够，item 侧也要声明类型：

- `AllItemsCreativeCellItem.getKeyTypes()` 从 `keys()` 的 `key.getType()` 推导 Set，不硬编码。没有 data_energistics 的包自然少一个 type。eco 的 `IBasicECOCellItem.getKeyTypes()` 默认只返回 `Set.of(getKeyType())`，不覆写的话主机只认 items，流体/音乐的 key 装上去会被拒。
- `getKeyType()` 仍返回 `AEKeyType.items()`，作为单 type 视角的兼容答案（很多 UI 和工具只问这个）。

`EcoSupplyCellItem` 是现成范例：它也是从已解析的 key 列表用 `key.getType()` 推导 `getKeyTypes()` 的多类型 cell。

守卫 `allItemsCreativeCellListsBothModsAndNeverAbsorbs` 复用同一个 `canonicalFluid()`，所以归一规则只写一处；按流表整体去重后比较 `listed`，多出来的 flowing key 会让数量对不上。只靠 `LinkedHashSet` 或者按 id 的 `flowing_` 前缀删都不够稳——前者拦不住不同的 Fluid 对象，后者只认命名约定。

## 无状态源的边界

`Cell.extract()` 对清单内的 key 返回请求量（无限供应），`insert()` 恒返回 0、`isPreferredStorageFor()` 恒 false——否则它一挂上去就把网络里的东西全吸走，别的存储矩阵永远存不进。`neoecoae$visitExactAmounts()` 对每个 key 报 `ExactAmount.unbounded()`，eco 才不会按有限量向电网计费。这两条对物品、流体、音乐一视同仁，扩类型时没改。

守卫 `allItemsCreativeCellListsBothModsAndNeverAbsorbs` 用同一套命名空间+类型规则重建期望 Set，钉住"每个注册的物品/流体/音乐 key 都在清单里、清单里没有别的、拒绝存入、无限量上报"。
