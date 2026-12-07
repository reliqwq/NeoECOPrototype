# 升格驱动的"外来方块"高亮

升格盘点遇到不属于这台机器的方块时，卡片会在聊天里报出坐标。坐标是精确的，但玩家还得照着数字在世界里找——这条路径现在多送一个 S2C 包，让客户端在那个方格上画个框。

## 为什么不能复用无线模块那套

`LinkOutline` 已经是现成的描边渲染器，但无线模块的触发方式是 `WirelessChannelModuleUI.OutlinePulse`：服务端把坐标写进 UI 的 S2C binding，客户端控件 `setValue` 时调 `LinkOutline.highlight(String)`。那套依赖模块面板正开着——升格驱动点下去时没有 GUI，没有 binding 可搭，所以得走独立的网络包。

`LinkOutline.highlight(ResourceKey<Level>, BlockPos, int)` 是客户端方法，只画框不管谁让它画。包里因此只带维度和坐标，不带持续时间：每个客户端收到包时自己起计时器，服务端不跟踪任何人看没看见。

## 包与注册

`network/HighlightBlockPayload` 带 `ResourceKey<Level>` + `BlockPos`，`StreamCodec` 用维度的字符串 id 加 `BlockPos.STREAM_CODEC`。`reportBlocked` 在发聊天消息之后用 `PacketDistributor.sendToPlayer` 发给点击者——只给点卡片的人，不广播，别人不需要看这个框。

注册在 mod 构造器的 `RegisterPayloadHandlersEvent`，`registrar("1").playToClient(...)`。

## 一个启动崩溃的坑

最初把 handler 写成 `NeoECOPrototypeClient::handleHighlightBlock` 的方法引用。编译干净，但专用服务端一启动就在 payload 注册阶段炸：

```
BootstrapMethodError: Attempted to load class net/minecraft/client/resources/model/BakedModel
for invalid dist DEDICATED_SERVER
```

原因：方法引用会在 mod 类的常量池里留下客户端类的符号引用，服务端注册事件执行时就地解析，连带把 `NeoECOPrototypeClient` 整个类及其静态字段（`BakedModel` 那些）拉进来。项目原本用 `FMLEnvironment.dist == Dist.CLIENT` 条件调客户端代码，正是躲这个。

解法：handler 放在共享的 payload 类里，内部用 `FMLEnvironment.dist` 判断，命中客户端才调 `NeoECOPrototypeClient.handleHighlightBlock`。这个字段是编译期常量，javac 会把服务端分支内联掉，class 文件里不留客户端类引用。守卫 `blockedSquareHintSurvivesTheWire` 钉的是包的编解码往返，服务端启动本身由整个 GameTest 批次覆盖——那次崩溃就是全套跑不起来的形式。
