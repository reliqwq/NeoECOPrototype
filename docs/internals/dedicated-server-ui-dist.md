# 独立服务端打开 LDLib2 面板：客户端字段描述符会在类验证期炸服

issue #23，2026-12-30 玩家在 Youer 1.21.1-35ae06a4（NeoForge 21.1.269）独立服务端空手右键 `neoecoprototype:subsystem_channel_module`，服务端构建菜单时抛 `NoClassDefFoundError: net/minecraft/client/player/LocalPlayer`，`RuntimeDistCleaner` 打出 `Attempted to load class net/minecraft/client/player/LocalPlayer for invalid dist DEDICATED_SERVER`，主线程退出、全员断线。触发时没点指南按钮。1.5.8 和 1.5.9 的 `WirelessChannelModuleUI` 都有同一处访问。

崩的不是点击回调。`GuidePulse.setValue` 原来直接写 `Minecraft.getInstance().player`，编译出来在 `GuidePulse.class` 常量池里留下 `Fieldref net/minecraft/client/Minecraft.player:Lnet/minecraft/client/player/LocalPlayer;`。LDLib2 的 `ModularUIContainerMenu` 在服务端就要构造整棵控件树（`WirelessChannelModuleUI.create` → `Panel.guideChipPulse()` → `new GuidePulse()`），JVM 链接、验证 `GuidePulse` 时为了核对 `getfield` 结果赋给 `Player` 的兼容性去解析 `LocalPlayer`，NeoForge 的 `RuntimeDistCleaner` 当场拦下。所以把调用包在 `if (level.isClientSide)` 或挪到按钮回调里都救不了——只要共享类里留着这个字段描述符，服务端走到这条验证就炸。

开发环境其实复现得出来，只是之前没有测试真正驱动这条绑定。`runGameTestServer` 用的是 `forgeserverdev` 启动目标，`Env=SERVER`，`RuntimeDistCleaner` 在启动时就活跃（日志里早有 `Attempted to load class net/minecraft/client/Minecraft for invalid dist DEDICATED_SERVER`）；先前 421 条全绿只是因为没有任何 GameTest 打开频道核心面板并触发指南计数器。新增的 `channelModuleGuidePulseLinksOnDedicatedServer` 先断言 `FMLEnvironment.dist == Dist.DEDICATED_SERVER` 且 `Class.forName("net.minecraft.client.Minecraft")` 被 `RuntimeDistCleaner` 以 `invalid dist DEDICATED_SERVER` 拒绝，再在服务端建面板、调 `GuidePulse.setValue("42")`。把旧 `setValue` 临时放回去跑这条测试，服务端精确报 `Attempted to load class net/minecraft/client/player/LocalPlayer for invalid dist DEDICATED_SERVER`，和玩家日志一字不差；换回桥接实现后 422/422 全绿。

同一个文件里的 `OutlinePulse` 没出事，原因是它只按全限定名调 `cn.dancingsnow.neoecoprototype.client.render.LinkOutline.highlight(String)`，常量池里没有客户端类的字段描述符，服务端验证 `OutlinePulse` 时不需要解析 `LinkOutline`。这也和 `HighlightBlockPayload.handle` 的写法一致：共享类用 `FMLEnvironment.dist == Dist.CLIENT` 守卫，再按全限定名点 `client/` 下的独立类。顺带量了一遍编译产物，`WirelessChannelModuleUI*.class` 里 `HoverTooltips` 构造子的 `(..., Lnet/minecraft/client/gui/Font, ...)` 描述符来自 LDLib2 自身，不是 `getfield` 的结果类型，没有触发解析；别据此把「任何 `net/minecraft/client` 字样都必然炸」当成结论，真正的判据是客户端字段/局部变量类型在验证期被解析。

修法是把 `Minecraft.getInstance().player` 和 `GuidesCommon.openGuide` 一起搬进 `client/ChannelModuleGuideBridge`，方法签名只收两个 `ResourceLocation`：`AE2_GUIDE_ID` 和 `GUIDE_PAGE` 仍留在 `WirelessChannelModuleUI`，避免动 `WirelessModuleGuideChipTest` 读取的常量位置。`GuidePulse.setValue` 只剩

```java
if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
    cn.dancingsnow.neoecoprototype.client.ChannelModuleGuideBridge.openGuide(AE2_GUIDE_ID, GUIDE_PAGE);
}
```

物理端判断挡住服务端进入分支，全限定名保证 `GuidePulse` 的常量池里连 `ChannelModuleGuideBridge` 都不作为方法签名拖拽；桥接类只在客户端加载，仍用 `Minecraft.getInstance().player` 取本地玩家，所以每个客户端只给自己开指南，多人同屏时其他玩家不受影响。`CommunicationBaseBlock` 和 `WirelessChannelModuleBlock` 共用这套 UI，一并修好。

两层守卫叠在一起。一层是 `DedicatedServerGuideBridgeTest`，扫编译后的每个 `WirelessChannelModuleUI*.class`（ASM `ClassNode`，含指令、`desc`、局部变量表），断言不含 `Minecraft`、`net/minecraft/client/player`、`LocalPlayer`、`guideme/`；再钉住 `GuidePulse.setValue` 里 `FMLEnvironment.dist` 与 `Dist.CLIENT` 出现在 `ChannelModuleGuideBridge.openGuide` 之前，且桥接类仍在 `client/` 下并保留取本地玩家与打开指南两半。控制组往 `GuidePulse.setValue` 塞回一行 `LocalPlayer` 局部变量，守卫精确红在 `WirelessChannelModuleUI$GuidePulse still carries a dedicated-server-hostile reference: Lnet/minecraft/client/player/LocalPlayer;`。另一层是上面那条真实 GameTest，控制组是整段旧 `setValue` 放回服务端，红在原始崩溃信息上——静态字节码防回归，动态 GameTest 证明 `RuntimeDistCleaner` 下的真实链接行为。另扫了全部含 `UI` / `Screen` / `Menu` 的编译类，带 `LocalPlayer` 描述符的只剩 `client/` 下的六类，共享侧没有漏网。

## 全仓同类排查（2026-12-30）

把 `build/classes/java/main` 下所有编译类过了一遍常量池与指令，非 `client/` 包里带 `net/minecraft/client/`、`guideme/` 或 `net/neoforged/neoforge/client/` 的一共 30 个类，逐个按「服务端会不会加载、加载时会不会解析」分完，没有再找到 #23 那种一打开就炸的地方。

服务端根本走不到的是大多数：`client/` 下 26 个类；`particle/MigrationParticle` 和它的 `Provider`（只在 `NeoECOPrototypeClient.registerParticleProviders` 注册）；`integration/curios/CuriosDollClientSupport$DollHeadRenderer`；`integration/kubejs/InfiniteMatrixClientModels` 和 `ComputationCellModels.registerAdditional`（只由 client 包的模型事件调用）；`mixin/FixedBlockEntityRenderersMixin` 与 `RenderChunkRegionAccess`（client mixin 配置）；`integration/jei` 与 `integration/emi` 的插件和 Renderer。`NeoECOPrototypeJeiPlugin`、`NeoECOPrototypeEmiPlugin` 里确实有 `Minecraft.getInstance().level:Lnet/minecraft/client/multiplayer/ClientLevel;`，但 JEI/EMI 的插件注册只跑在客户端，GameTest 服务端虽然装着 JEI 19.57，也没加载这两个类。

共享类里剩两种安全形态。`SimplifySingularityCellItem` 的 `Screen.hasShiftDown:()Z` 在 `FMLEnvironment.dist == Dist.CLIENT` 之后才执行，返回基本类型，服务端不进分支就解析不到 `Screen`；`MeteoriteDissociatorUI`、`MusicRecorderUI`、`WirelessChannelModuleUI` 的 `HoverTooltips.<init>` 描述符里带 `Font`，来自 LDLib2 自身，服务端构造面板已实测通过。

最像 #23 的是 `MusicRecorderUI$ArrowFlow` 和 `$ProgressBar`：它们在服务端 `MusicRecorderUI.create()` 里就被 `new`，`drawContents` 的字节码含 `getfield GUIContext.graphics:Lnet/minecraft/client/gui/GuiGraphics;`、`getfield GUIContext.mc:Lnet/minecraft/client/Minecraft;`、`getfield Minecraft.level:Lnet/minecraft/client/multiplayer/ClientLevel;`。新增的 `sharedPanelsLinkOnDedicatedServer` 在真实 `RuntimeDistCleaner` 下依次构造音乐录制器、通讯核心、频道通讯核心三块面板，全绿。实测服务端 `GUIContext.class.getDeclaredFields()` 只剩 `lastFBO:int`，`mc` 和 `graphics` 已被 cleaner 剥离，绘制路径服务端只构造不调用，所以那些字段描述符不会在服务端解析。和 `GuidePulse` 的差别在于：`Minecraft.player:LocalPlayer` 的 owner 本身是被清理的 MC 客户端类，cleaner 转换共享类时主动去解析了 `LocalPlayer`；`GUIContext` 是 LDLib2 的共享类，cleaner 按字段存在性剥离其客户端成员，不会去加载 `GuiGraphics`。判据还是那句：别按「共享类里有没有 `net/minecraft/client` 字样」判生死，要看真实 dist cleaner 下的构造与驱动。

`DedicatedServerGuideBridgeTest` 因此多了一层 `noSharedClassAnywhereReferencesLocalPlayerOrGuideme`：递归扫 `build/classes/java/main` 全部非 `client/` 编译类的指令、描述符、局部变量表，禁 `LocalPlayer` 与 `guideme/`。控制组往 `MusicRecorderUI.create` 塞一行 `LocalPlayer` 局部变量，精确红在 `MusicRecorderUI still carries a dedicated-server-hostile reference: Lnet/minecraft/client/player/LocalPlayer;`。静态守卫挡住同款回归到任意共享类，两条真实 GameTest 分别验指南脉冲的驱动和其余共享面板的构造。

## 按 owner 再查一遍（2026-12-30）

只盯 `LocalPlayer` 这个字段名会漏掉另一种形态：owner 本身是被 `RuntimeDistCleaner` 剥离的客户端类。把 `build/classes/java/main` 非 `client/` 编译类的 `CONSTANT_Fieldref` / `Methodref` / `InterfaceMethodref` 的 class_index 和 `CONSTANT_Class` 全枚举一遍，客户端 owner 一共落在这些地方：

`net/minecraft/client/Minecraft` 有 8 条引用、5 个类。`MusicRecorderUI$ArrowFlow` 的 `level:ClientLevel` 在上面已经量过；`NeoECOPrototypeJeiPlugin` / `NeoECOPrototypeEmiPlugin` 的 `getInstance()` 与 `level:ClientLevel` 属于 JEI/EMI 客户端插件，服务端虽然装着 JEI 19.57 也不会注册插件；`ArsSourceIngredient$Renderer` 和 `CuriosDollClientSupport$DollHeadRenderer` 的 `getInstance()` 只在客户端 ingredient renderer / Curios 渲染器加载时触达，主类 `ArsSourceIngredient` 和 `CuriosDollClientSupport` 的常量池里没有客户端引用。

其余 owner 都在客户端专用路径或被 dist 守卫挡住：`net/minecraft/client/gui/screens/Screen.hasShiftDown:()Z` 在 `SimplifySingularityCellItem` 的 `FMLEnvironment.dist == Dist.CLIENT` 之后；`GuiGraphics.fill` 与 `ClientLevel.getGameTime` 在 `MusicRecorderUI$ArrowFlow` / `$ProgressBar` 的绘制路径；`ModelResourceLocation.standalone` 和 `ModelEvent$RegisterAdditional.register` 只在 `ComputationCellModels` / `InfiniteMatrixClientModels` 的客户端模型事件回调里（`ComputationCellModels.remember` 服务端会跑，但那条路径不碰这两个方法）；`RenderChunkRegion.getBlockEntity` 在 client mixin；`ModelData` / `ModelProperty` 出现在 GameTest 中，NeoForge 这两个类没有 `@OnlyIn(CLIENT)`，423 条服务端测试已跑通。

为了确认 owner 维度不是纸面判据，往 `MusicRecorderUI.create` 临时塞一行 `net.minecraft.client.Minecraft.getInstance().level.getGameTime()`（服务端必然执行到），`sharedPanelsLinkOnDedicatedServer` 精确红在 `Attempted to load class net/minecraft/client/Minecraft for invalid dist DEDICATED_SERVER`，还原后全绿。也就是说，只要服务端类转换或执行触达了 owner 为被剥离客户端类的字段/方法，无论字段类型是 `LocalPlayer` 还是 `ClientLevel`，都会崩；`ArrowFlow` 的 `Minecraft.level` 之所以例外，是 `GUIContext` 的 `mc` / `graphics` 字段先被 cleaner 剥离、绘制路径服务端又不调用，根本没触达那条引用。静态守卫因此没有一刀切禁 `Minecraft` owner（会误伤已实测安全的 `ArrowFlow`），靠 `channelModuleGuidePulseLinksOnDedicatedServer` 与 `sharedPanelsLinkOnDedicatedServer` 两条真实 GameTest 兜住服务端会执行到的路径。
