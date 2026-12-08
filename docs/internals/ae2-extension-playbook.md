# AE2 扩展开发经验与避坑指南

基于 MC 1.21.1 / NeoForge 21.1.x / AE2 19.2.x 的实战经验。

## 1. 核心设计边界

优先复用：能用 AE2 的 InterfaceLogic、PatternProviderLogic、UpgradeableMenu 就别自己写。
禁止全局覆盖：绝不要修改普通 AE2 接口或全局纹理。专用界面请放到 assets/ae2/screens/neoecoprototype/。
贴图与逻辑一致：背景贴图（箭头、凹槽）必须与真实槽位坐标一一对应。

## 2. GUI 与槽位布局（L1 供电接口）

槽位顺序：InterfaceMenu 先创建 9 个 CONFIG 槽，再创建 9 个 STORAGE 槽，不是交错的。
Y 轴坐标：为了实现六行视觉布局，我们在 PoweredInterfaceScreen 里将第二组的 CONFIG 和 STORAGE 槽位整体下移了 36 像素。

修改 GUI 必检三件事：

- 菜单槽位真实的 x/y 坐标。
- amount button 绑定的 CONFIG 索引。
- PNG 贴图的凹槽位置。

## 3. AE2 升级卡白名单

新方块或 Part 不会自动继承 AE2 的升级卡白名单。必须在 common setup 中显式注册：

```java
var group = GuiText.Interface.getTranslationKey();
Upgrades.add(AEItems.CRAFTING_CARD.asItem(), myBlockItem, 1, group);
```

⚠️ 坑点：第四个参数是分组键。如果不传（或传 null），你的机器会显示在别人机器的 Tooltip 里。只有逻辑真正支持的卡才去注册。

第三方升级卡可能根本不读 AE2 的 `Upgrades` 表。AE2 Lightning Tech 的 `OverloadedPatternProviderUpgradeItem` 写死了一个 4 项 block id 白名单（`ae2:pattern_provider`、`extendedae:ex_pattern_provider`、`advanced_ae:small_adv_pattern_provider`、`advanced_ae:adv_pattern_provider`），再加一个 `instanceof PatternContainer` 判据。我们的 L1 供应器继承 `PatternProviderBlockEntity`，而 `PatternProviderLogicHost extends PatternContainer`，所以类型这关本来就过，只差 id 不在表里——右键下去静默 PASS，玩家会以为升级卡坏了。

解法是 `@Pseudo` Mixin 注入它的 `supportsSource(ResourceLocation)` RETURN，放行 `neoecoprototype:simplify_pattern_provider`。`@Pseudo` 是必须的：闪电科技是可选依赖，没装它的环境里目标类不存在，Mixin 会静默跳过而不是崩启动。升级本身仍由 ae2lt 的 `replaceBlockEntity` 完成：旧 BE `saveWithFullMetadata` → 换块 → 新 BE `loadWithComponents`，样板、优先级、推出方向按 NBT 平移；目标 `OverloadedPatternProviderBlockEntity` 也继承同一个 AE2 父类，所以布局兼容。Mixin 只扩白名单，不碰替换过程。

**NBT 搬运会把样板复制一份。** 我们自己的 `Ae2ToL1UpgradeCardItem.upgradeBlock` 用了同样的 `saveWithFullMetadata` → `setBlock` → `loadWithComponents` 三步，实机发现样板既留在升级后的方块里、又掉了一份在地上。根因是 AE2 的 `AEBaseBlockEntity` 在旧块离场时走 `addAdditionalDrops`，`PatternProviderBlockEntity` 覆写它并调 `PatternProviderLogic.addDrops` 把 patternInventory 全倒进掉落列表；而那份 NBT 又被写进了新 BE，于是两份。关键点：`addAdditionalDrops` 只在 `disassembleWithWrench`（扳手拆卸）那条路径被调用，但 `setBlock` 替换同样会触发内容离场，别以为不是扳手就没事。

修法是在 `saveWithFullMetadata` **之后**、`setBlock` **之前**对旧 BE 调 `clearContent()`（public，`PatternProviderBlockEntity` 覆写后清 patternInventory + sendList + returnInv）。数据已经在 NBT 里，清空旧内容不丢状态，但掉落路径再也拿不到东西。守卫 `ae2PatternProviderCardKeepsOnePatternCopy` 装一张编码样板升级后要求 BE 里恰好 1 张、地上 0 张；控制组去掉 `clearContent` 会红在 `dropped 1 encoded pattern(s) on the ground`。

Part 路径（`upgradePart`）没有这个坑：`replacePart` 内部是 `removePartWithoutUpdates` + `addPart`，不走掉落，`AEBasePart` 也没有额外的 drop 方法，所以这边不需要清空。接口卡的方块升级同样加了 `clearContent`，config/storage 走 NBT 平移，GameTest 钉住了内容与升级卡消耗。

## 4. 被动发电竞争

AE2 网络通常只选择一个被动发电源。如果被设置为 suppressed，getRate() 必须返回 0。这是运行时选择，不代表机器坏了。

## 5. 底层配置与注册时机（必坑）

方块默认状态：StateDefinition.any() 给布尔属性默认的是 true！千万不要用它来设置默认方块状态，否则机器落地会闪一下成型面。应该用 defaultBlockState()。

Part 模型注册：PartModels.registerModels(...) 必须在 FMLCommonSetupEvent 里执行。如果放到 Client Setup，会被其他提前解析模型的模组（如 KubeJS）抢先冻结，导致启动崩溃。

机器表登记：AE2 的 Grid.add 是精确类匹配。如果你继承了上游的方块实体类，你的机器会从 AE2 的 CPU 列表中消失。必须直接用上游那个类本身，不能写子类。

## 6. 多方块与渲染

机壳隐藏：计算集群的机壳在成型后是"全部隐藏"的（hideAllCasingsWhenFormed）。如果改成"部分隐藏"，露出来的机壳因为没有成型态模型，会出现闪烁和贴图错误。

镜像模型：几何可以镜像，但动画贴图的 UV 不能镜像，否则动画会反向播放。

## 7. EMI 与 JEI 支持

EMI 工作台：上游硬编码了登记表，我们需要自己用 addWorkstation 登记。注意重载选择：用 .create() 进百科表，用 .create(Consumer) 则不进（Trinity 故意用这个隐藏自己）。

JEI 转移按钮：ae2jeiintegration 的通用处理器认不出我们的自定义配方类型，必须自己写转移按钮。

## 8. 版本下限设定

编译基线 = 运行地板：不要写版本上限，一旦写上限，所有升级了 eco 的玩家都会被挡在门外。

不要只量符号：即使类名和方法都在，构造器参数数量变了也会在运行时断掉。必须"用目标 jar 编译 + 跑测试 + 开客户端"三条一起过。

## 9. 装配室底层机制（仅限仍继承 AE2 装配室时）

myPlan.assemble() 必须是纯函数（只返回产出，不产生副作用）。它会在一轮合成中被反复调用探询。

所有的"余量交付/额外产物"副作用必须放在 getRemainingItems() 里，全类只有这一个调用点。

## 10. 存储单元（FE 与自产）的硬核机制

FE 存储算错一个量级：appflux 的 1m/16m 数的是字节，不是 FE。1 字节 = 1 Mi FE。fe_1m_cell 是 1,048,576 字节，约合 1.1e12 FE。如果你照着名字抄数字，会少算一个量级。

自产单元没有 tick：IECOStorageCell 没有 tick 入口，无法靠时间累加。唯一的解法是推导：库存 = (当前时间 - 起始时间) / 间隔 × 每批量 - 已取走量。

客户端的时间延迟：服务端每 20 tick 才同步一次时间给客户端。所以客户端 Hover 看到的库存最多比实际晚 20 tick（只会显示略多，不会少付）。

## 11. 频道上限写在节点上，不在边上

GridNode.getMaxChannels()：普通节点 8，密线节点 32。
GridConnection.getMaxChannels()：死数 32，全 Jar 0 调用。
结论：想突破 32，只能上 Mixin 改 GridNode 或者多开边、加宽落点。DE（数据能源）的"6 面 × 32"是它自己建的账本，AE2 本身没有这个逻辑。

## 12. 冷却配方与 KubeJS

eco 的冷却配方（neoecoae:cooling）已经支持 KJS 了。冷却液白名单也是公开的。

化学品进不去：冷却机的输入/输出罐都是 FluidTank，整条链上没有 IChemicalTank 的入口。如果想让化学品当冷却液，只能去改 eco 的机器，加 KJS 字段解决不了。
