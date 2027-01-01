# F1 通讯接口「一键整理样板总线」为什么对 F1 有效

2026-12-31 用户问「合成主机整理样板的通讯接口按钮能正常生效吗」。结论：能。按钮全部逻辑跑在 eco 自己的类上，F1 的三个关键 BE 都继承/复用这些类，整理链路每一环都按 `instanceof` 收集，没有按 BlockEntityType 或方块白名单过滤的环节。同时查清了 `allowsPatternMigrationSource` 的真实作用域——它只挡「样板转移」，不挡「一键整理」，我们 F1 总线的 `false` 覆写是安全且有意的。

## 按钮在哪、点了走哪

按钮只在**通讯接口 GUI**（eco `CraftingInterfaceUI`）的预览区，lang 键 `gui.neoecoae.crafting_interface.preview.organize`（zh_cn：一键整理样板总线）。合成主机面板没有这个按钮，问「主机上的按钮」实际是问 F1 的通讯接口。

服务端入口 `ECOMachineInterfaceBlockEntity.organizePatternBuses(ServerPlayer)`，前置五条：

1. `level instanceof ServerLevel`；
2. `formed`；
3. `supportsCraftingInterfaceUi()`：cluster `instanceof NECraftingCluster` **或** calculator `instanceof NECraftingClusterCalculator`；
4. `patternTransferTask == null && patternOrganizeTask == null`（两个任务互斥）；
5. `isPatternInterfacePlayer` 权限检查。

F1 成型后五条全过：我们的接口 BE 注册的就是 eco 原类 `ECOMachineInterfaceBlockEntity<NECraftingCluster>`（`ModRegistration.registerCraftingInterfaceBe`，同一个 BE 类型同时挂 `simplify_crafting_interface` 和 `simplify_crafting_network_interface` 两个方块），cluster 由 `SimplifyCraftingClusterCalculator extends NECraftingClusterCalculator` 成型。

## 整理的参与名单怎么收集

`organizePatternBuses` 构造 `PatternOrganizeTask(this, patternSlotRefs, catalog.occupiedPatterns(domain), catalog.auxiliaryPatternKeys(domain), coordinator, playerUUID)`，逐环看：

- `patternSlotRefs` ← `ensurePatternInterfaceMapping()` ← 成型时 `cluster.getPatternDomainBuses()`。`NECraftingCluster.addBlockEntity` 按 `instanceof ECOCraftingPatternBusBlockEntity` 把总线加进 `patternBuses` 列表——我们的 `SimplifyCraftingPatternBusBlockEntity extends ECOCraftingPatternBusBlockEntity` 在内。**没有按 BE 类型或方块过滤**。
- `occupiedPatterns(domain)` 读 catalog 的 `busPatternRecords`。这些记录由各总线在槽位变化时经 `notifyPatternCatalog` 上报，路径同样走继承，不被任何迁移开关拦截。按 `instanceof ECOCraftingPatternBusBlockEntity` + `matchesDomain` 过滤后逐槽建 record。
- `auxiliaryPatternKeys(domain)` 读 `busAuxiliaryPatternKeys`，也是总线注册表。

整理任务对每个 record 分类 VALID / DUPLICATE / INVALID：VALID 压实写回 `patternSlotRefs` 的写槽（`beginPatternBatch`/`endPatternBatch`），DUPLICATE 和 INVALID 抽出物品还给玩家（背包满则计入 `patternOrganizeRecoveryBlocked`）。

## `allowsPatternMigrationSource` 到底管什么

全 jar 只有三个类引用它：`PatternStorageHost`（接口声明）、`ECOCraftingPatternBusBlockEntity`（实现，返回 true）、`PatternCatalog`（唯一调用点）。唯一调用点在 `PatternCatalog.beginExternalPatternIndexBuild(IGrid)`：遍历 grid 上所有 `PatternContainer`（AE2 的 pattern provider 一族），是 `PatternStorageHost` 且 `allowsPatternMigrationSource() == false` 的**跳过**，只把放行者收进 `externalPatternSlots` / `externalAvailable` 外部索引。

这个外部索引喂的是**样板转移**（`PatternTransferTask`，把外部提供器上的样板收编进本接口的总线），不是一键整理。整理任务类里根本没有这个方法的引用。

所以 F1 样板总线的这个覆写：

```java
@Override
public boolean allowsPatternMigrationSource() {
    return false;
}
```

效果只有一个：F1 总线不会被当成「外部样板来源」被转移功能抽走样板——这正是注释写的目的（源/目标重叠未验证前不卷进转移）。整理按钮把 F1 总线当**目标**和**分类对象**，两条路径互不相干。

## 复查方法

没有实机时用字节码复查三条就够：

```bash
javap -c -p cn.dancingsnow.neoecoae.blocks.entity.ECOMachineInterfaceBlockEntity  # organizePatternBuses + PatternOrganizeTask 构造
javap -c -p cn.dancingsnow.neoecoae.grid.pattern.PatternCatalog                   # occupiedPatterns / auxiliaryPatternKeys / beginExternalPatternIndexBuild
javap -c -p cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster          # addBlockEntity 的 instanceof 收集
```

判据：`organizePatternBuses` 的五条前置、参与名单三处（slotRefs / occupiedPatterns / auxiliaryKeys）均无 BlockEntityType 白名单；`allowsPatternMigrationSource` 的调用点数量。哪天跟版后按钮失效，先看这五条前置和三个收集点有没有被上游改成类型过滤。
