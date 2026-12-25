# 链路复用连接卡的模式与手势

玩家反馈 Shift+右键设备每次都回「8」，那不是卡写死的数字，是 AE2 给没有密集线缆、也没有提过档的普通节点算出的 `getMaxChannels() == 8`，`WirelessLinks.channelsText` 照读而已。真正别扭的是手势：查频道、标记出口、连线、拆链、提档全挤在右键和 Shift+右键上，拆链还要额外带一张卡。

2026-12-25 把交互收成一张卡、两个模式。`linkCardMode` 存在 `CustomData` 里，值只有 `connect` 和 `disconnect`，缺省按 `connect` 读，所以老卡不用重做。`WirelessLinkCardItem.isConnectMode` 是唯一读口，`toggleMode` 是唯一写口，服务端翻转后回显当前模式，不信任客户端送来的目标值。

Shift+滚轮在客户端 `InputEvent.MouseScrollingEvent` 里拦下并取消事件，避免滚动顺手切了热栏，再发 `WirelessCardModePayload(hand)` 给服务端。只认主手或副手拿着的连接卡，GUI 打开、不在世界里、没按 Shift 时一律放行。服务端 `toggleMode` 翻完模式后给 `CUSTOM_MODEL_DATA` 写 0（连接）或 1（断开），`models/item/wireless_link_card.json` 用 `minecraft:custom_model_data = 1` 覆写到红卡模型 `wireless_link_card_disconnect.json`，贴图复用旧断链卡那张红图；不需要客户端 Java 注册。屏幕提示用 `player.displayClientMessage(..., true)` 打在 actionbar 上，绿色「连接模式」、红色「断开模式」，不进聊天；模式具体说明放在 tooltip 的 `mode_connect_desc` / `mode_disconnect_desc` 里，当前模式那行也跟着染色。

右键空气只做一件事：`balanceReport` 报标记通讯核心还剩多少频道，没标记就回 `balance_none`「链路卡未连接网络节点，请连接网络节点」；标记出口那边查不到节点时 `channels_none` 回「%s 网络节点为空，请绑定正确后再试」。频道数走 `WirelessLinks.remainingChannels`：标记点是 `WirelessChannelModuleBlockEntity` 时读六口总额 `totalPortCapacity()` 减 `totalPortUsed()`（默认 192），其他设备读 AE2 的 `getMaxChannels() - getUsedChannels()`；`status()` 那套完整诊断串仍留给日志与 GameTest。Shift+右键设备按模式分叉：连接模式走原来的标记、连线、控制器提档；断开模式走从 `WirelessUnlinkCardItem` 搬来的 `disconnectReply`，点设备拆掉它身上所有无线链路。`dropped` / `carries_none` 也改为只报剩余频道，不再传链路条数和坐标；点控制器或非设备静默。右键普通设备不再触发卡片逻辑，交还给方块自己的 GUI。

服务端配置 `wireless_links` 关掉时，`disabled` 统一回「服务端配置文件无线 ME 链接（wireless_links）功能未开启，无线链路卡失效。」这句话同时出现在 tooltip、右键空气、Shift+右键设备和 Shift+滚轮里，由 `WirelessLinkCardItem.disabledComponent()` 一处给出；对设备的手势仍返回 PASS，不抢方块自己的 GUI，只是把原因打印给玩家。

屏幕打印和语言键在 2026-12-25 又收了一轮：连接成功不打印，Jade 的 `WirelessLinkProvider` 会在设备上显示「频分复用链路：虚拟化节点已接入 / 等待虚拟化节点接入」，标记成功、提档成功、已经在同一张网等状态也不再刷屏。连接失败（手动点卡与放块自动连）统一只打 `link_failed`「无线链路连接失败，请检查网络节点」，服务端日志也只留一行 `wireless link card: link failed`；断开模式只打 `dropped` 与 `carries_none`，点控制器或非设备静默。模式回显改为 actionbar 两词、右键空气查剩余频道、配置关闭提示保留，中英文 `gui.neoecoprototype.wireless_link.*` 只剩 `mode_connect`、`mode_disconnect`、`link_failed`、`channels`、`channels_none`、`dropped`、`carries_none` 这 7 个键，原来的 34 个细分键全删。

底层 `bindReply` 的十几道合法性校验（距离、跨维度、模块直连、端口、频道上限、落点满等）一个没删，只是返回值从 `Reply.of` 换成 `Reply.diagnostic(english, refusal)`：`langKey == null`，不进语言文件、不渲染给客户端、也不进服务端日志，英文句子只留给 GameTest 断言具体是哪道门拦下的。`Reply.asComponent()` 遇到 diagnostic 会直接抛 `IllegalStateException`，防止内部判断漏到玩家聊天里。`CardReplyLanguageTest` 钉住 5 个 `Reply.of` 键和语言文件里恰好 7 个 `gui` 键，`WirelessRefusalFeedbackTest` 钉住诊断码不可渲染与失败必须送达。

自动连接跟着模式走。`uniqueMarkedCard` 和 `stillMarkedOnPlayer` 都会先过 `isConnectMode`，所以断开模式下卡仍保留标记，但快捷栏和 Curios 饰品栏里的这张卡都不参与放块自动连；切回连接模式立刻恢复。清标记的手势撤掉了，想清掉标记和模式一起清可以用 `wireless_link_card_clear` 配方，它组装出来的新卡默认连接模式、无标记。

独立的 `WirelessUnlinkCardItem`、`wireless_unlink_card` 注册、配方、模型与两条语言键一并删掉。老存档里如果还有玩家拿着这张卡，物品注册消失后它会从容器里消失，升级前最好先提醒整合包玩家。

控制器提档留在连接模式的 Shift+右键控制器分支里。AE2 控制器自带的 6 个面是物理面数，每面按 `ChannelMode` 给频道；这张卡调 `WirelessLinks.raiseModeReply` 改的是整网 `ChannelMode` 档位，不是 AE2 的默认行为，删掉会让无线节点多起来的玩家重新撞上频道上限。

测试上，`CardReplyLanguageTest` 的回复键从 36 涨到 38（新增 `mode_connect` / `mode_disconnect`，`controller_no_edge` 与 `not_a_device` 从删掉的断链卡文件搬进连接卡），后来又补一条 `modeDescriptionsLiveInTheTooltipNotInTheSwitchMessage` 钉住模式说明只在 tooltip、切换走 actionbar；`WirelessCardArtworkTest` 钉住 `minecraft:custom_model_data = 1` 的 override 和红卡贴图都在。`WirelessRefusalFeedbackTest` 靠 `LOGGER.info("wireless link card: {}` 定位发送点，所以模式切换的日志用 `wireless link card mode:` 前缀，免得把断言带到不含 `sendSystemMessage(report.asComponent())` 的分支。`wirelessLinkCardKeepsItsMarkUntilTheHubIsClickedAgain` 改成同一张卡切模式后拆链，并钉住断开模式下 `uniqueMarkedCard` 为空；`craftingAConnectionCardClearsOnlyTheCraftedCopy` 多验一条断开模式卡被清标记配方重置回连接模式；`wirelessCardModeTogglesAndRightClickAirReadsChannels` 钉住新卡默认连接模式、来回切换、`CUSTOM_MODEL_DATA` 在 0/1 之间切换、右键空气读到 `channels` 键且不清掉标记；新增 `cardPrintsTheCommunicationCoresRemainingChannels` 钉住剩余频道来自核心六口总额减已用。`tapWithCard` 辅助方法统一设 Shift，因为现在普通右键设备直接 PASS 给方块 GUI。
