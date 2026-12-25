# 线缆接口的子网 capability

玩家反馈供能接口在子网里做接口对接口传物品不生效，方块版能用、线缆版不行。差别不在逻辑，在 capability 注册。

AE2 把接口对外暴露的能力绑在 BlockEntityType 或 Part 的精确类上。`InitCapabilityProviders.initInterface` 给原版 `AEBlockEntities.INTERFACE` 注册两条：`GENERIC_INTERNAL_INV` 取 `getInterfaceLogic().getStorage()`，`ME_STORAGE` 取 `getInterfaceLogic().getInventory()`；`registerPartCapabilities` 对 `InterfacePart.class` 是同样两条。`RegisterPartCapabilitiesEvent$BlockCapabilityRegistration.handlePart` 里是 `parts.get(part.getClass())`，不沿继承链找，所以继承 `InterfacePart` 拿不到父类的注册。

我们方块版在 `NeoECOPrototype.registerCapabilities` 的 `registerInterface` 里给 `SIMPLIFY_POWERED_ME_INTERFACE_BE` 和 `SUPERCONDUCTIVE_INTERFACE_BE` 补过这两条，线缆版 `PoweredInterfacePart` / `SuperconductiveInterfacePart` 漏了。`SimplifyPatternProviderPart` 早期踩过同一个坑，注释里写明了「lookup is by exact class」，但当时只补了 provider，没顺手检查另外两只接口部件。漏注册的表现很有迷惑性：线缆供能接口自己能发电、GUI 能装标记、灯也亮，只是从子网另一头看过来它根本不存在，接口对接口和贴着它的存储总线都读不到任何库存。

两条能力各管一侧。`GENERIC_INTERNAL_INV` 是外部管道、相邻接口和存储总线读到的 storage 槽；`ME_STORAGE` 是网络侧，走到 `InterfaceLogic.getInventory()`：config 槽非空时返回包住 storage 的 `InterfaceInventory`，它的 `insert` / `extract` 用 `InterfaceRequestContext` 和 `isSameGrid` 按优先级避开同网格循环；config 槽全空时直接返回整个所在网格的 `networkStorage`，这就是「无标记接口 + 存储总线」能把两张网络接起来的原理。`InterfaceLogic$Ticker` 只负责把 config 计划从本网格搬进 storage 槽，不会主动把物品推给邻居，邻居能不能读到全看上面这两条 capability。

修法是在 `NeoECOPrototype.registerPartCapabilities` 里给两只线缆接口部件各补 `GENERIC_INTERNAL_INV` 和 `ME_STORAGE`，取值和 AE2 对 `InterfacePart` 的注册一致。

守卫是 `poweredInterfacePartsExposeSubnetInterfaceCapabilities`（batch `interface_part_caps_probe`），AE2 原版 `AEParts.INTERFACE` 放在表里当控制组，三只部件都查 `GENERIC_INTERNAL_INV`、`ME_STORAGE` 和 `Capabilities.ItemHandler.BLOCK`。写探针时撞了一个时序坑：空 config 的 `getInventory()` 返回 `networkStorage`，节点还没 boot 时它是 null，NeoForge 会当成「没有 capability」，连 AE2 原版部件都报 `meStorage:false`。给 config[0] 放一个苹果让 `hasConfig` 变成 true，之后 `getInventory()` 走本地 `InterfaceInventory`，测的才是注册本身。撤掉四条注册后表格精确变成 `InterfacePart=generic:true,meStorage:true,itemHandler:true; PoweredInterfacePart=generic:false,meStorage:false,itemHandler:false; SuperconductiveInterfacePart=generic:false,meStorage:false,itemHandler:false`；补回后 389/389 全绿。

补完这次又顺着 AE2 的 `InterfaceBlockEntity` / `InterfacePart` 全部方法面复查了一遍，还漏一处：方块版 `getMainMenuIcon()` 没覆写。AE2 的 `InterfaceBlockEntity` 把它写死成 `AEBlocks.INTERFACE.stack()`，`AESubScreen.addBackButton` 拿这个图标的显示名当「返回主菜单」按钮的提示，所以两只方块接口进优先级、数量设置这类子菜单后，返回按钮一直写着原版 ME Interface。线缆版 `InterfacePart` 恰好相反，它返回 `new ItemStack(getPartItem())`，自动就是我们的物品。给 `SimplifyPoweredMEInterfaceBlockEntity` 和 `SimplifySuperconductiveInterfaceBlockEntity` 各补一个覆写返回自己的物品，守卫是 `interfaceMainMenuIconsUseTheirOwnItems`（batch `interface_main_menu_icon`），把两处覆写撤掉就会红在原版 ME Interface 上。

其余按 AE2 原版口径对齐，没有再补：FE 输出只有方块版有（`powered_interface.md` 明确写了线缆部件不推 FE），误挖保留配置的 `InterfacePreserveDrop` 也只作用于方块掉落（线缆部件本来就自带 NBT 掉落），Jade 的 `InterfaceControllerNetworkProvider` 注册到两只方块 BE 上，升级卡 `Ae2ToL1UpgradeCardItem` 的方块路径走 `saveWithFullMetadata` / `loadWithComponents`、部件路径走 `writeToNBT` / `readFromNBT`。

光证明 capability 存在还不够，后来在 `interface_subnet_end_to_end` 批次里补了两张真实网络的端到端测试：子网 drive 装 1k cell 放 64 钻石，接口站在边界，主网存储总线贴着接口读；判据是两网 `IGrid` 不同且主网 `getInventory().extract(..., SIMULATE, ...)` 读到 64。六条覆盖 AE2 原版方块、我方两只方块、AE2 原版部件、我方两只线缆部件，AE2 原版当控制组。线缆版夹具有个坑：被测线缆接口所在的 cable bus 中心必须装玻璃缆接子网，但主网那只 cable bus 中心不能装线缆，只能靠 NORTH 面的存储总线和 EAST 面的玻璃缆分别接接口面与主网，否则两个 cable bus 的中心缆直接把两网并了，测试就变成测自己。撤掉四条注册做控制组时，两条线缆双网测试精确红在「主网读不到钻石」，方块版三条和 AE2 线缆版仍绿。

同批还补了 `cableInterfacePartsCarryFullMarkerContract`：三只线缆部件逐只查 config/storage 槽数、物品和流体标记上限，AE2 原版是 9 槽 / 64，我方都是 18 槽，超导线缆是 8192（流体按 4000 mB × 128）。`AddonProviderConversionTestProbe.checkPartUpgrade` 也补上了接口配置保留：源部件写 config[0]=苹果、priority=7，升级成供能或超导线缆部件后两样都要还在。恢复后 JUnit 260/260、GameTest 397/397。
