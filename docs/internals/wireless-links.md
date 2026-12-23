# 无线链路：唤醒突发里的迭代删除

2026-12-13 的一例现场崩溃把这条路径钉死了。玩家在 `allthemodium:the_beyond` 拆掉一条飞线的一端，`latest.log` 先记下 `dropped ... in wake burst because ... is no longer a device; there is air`，紧接着服务端每 tick 都在 `WirelessLinks.tendWakes` 抛 `ConcurrentModificationException`，进世界就闪退。版本是 ECOP 1.5.2 / eco 21.3.0 / AE2 19.2.20 / NeoForge 21.1.256；1.5.6 的源码里这段也还在。

坏在 `urgentUntil` 这张 HashMap 上。区块唤醒把链路塞进 `urgentUntil`，`tendWakes` 拿它的 `entrySet().iterator()` 边走边删。端点已经没了的时候，`rebuildLink` 内部先调 `data.drop(link)`，而 `Data.drop` 也会 `urgentUntil.remove(link)`；回到 `tendWakes` 再 `it.remove()`，HashMap 的 modCount 已经变了，直接 CME。崩之前那条 record 其实已经清对，问题纯粹是同一个 map 被两条路径各删了一次。

还有个不致命但真实的下半截：`Data.drop` 从来不动 `data.links`，谁调谁负责从列表里摘掉。`rebuildNow` 遍历的正是 `data.links`，所以它顺手 `it.remove()` 就对了；`tendWakes` 遍历的是 `urgentUntil`，旧代码只删了唤醒条目，没删 record，断掉的链路会占着那个格子一直到下一轮百 tick 扫描。

现在 `tendWakes` 改成对 `List.copyOf(data.urgentUntil.keySet())` 的快照逐条处理，按 key 删除，幂等且不再碰活迭代器；`rebuildLink` 返回 false 时另外 `data.links.remove(link)`，当场把 record 也摘掉。其它几处 `Data.drop` 调用不用跟着改：`rebuildNow`、`unlinkReply`、`removeGroup`、`unlinkMostRecent` 走的都不是 `urgentUntil` 迭代器；`tendVerifies` 在 `undoLink` 之前已经用 `it.remove()` 退场，也不受影响。

JUnit 守卫是 `WirelessLinkMaintenanceTest.wakeBurstCanDropDeadEndpointsWithoutModifyingTheMapItWalks`：两条 urgent 链路的近端都变成空气，一次 `sweep()` 之后两条 record 和两条唤醒条目都必须清空。把 `tendWakes` 手工改回 `entrySet().iterator()` 跑同一条测试，会红在 `ConcurrentModificationException` 上，控制组成立。完整 JUnit 250/250，GameTest 385/385。

同一个修复也单独回移植到了 1.5.2：`hotfix/1.5.2-wake-cme` 工作树在 `F:/neoecoSimplify-1.5.2-hotfix`，版本号 `1.5.2-hotfix1`，只带这一处代码改动和回归测试。那边 GameTest 347/347（eco 21.3.0），完整 JUnit 195/195。1.5.6 同样已发布并带这个 bug；最新线不叫 hotfix，直接发 **1.5.7**，JUnit 250/250、GameTest 385/385（eco 21.3.1）。早先建的 `hotfix/1.5.6-wake-cme` 工作树和 `1.5.6-hotfix1` jar 被 1.5.7 取代，不再发布；1.5.2-hotfix1 继续留给没升 eco 21.3.1 的包。

新建 worktree 时 Git 按全局 `core.autocrlf=true` 把源码 checkout 成 CRLF，而 `WirelessModuleBoosterDeckTest`、`MusicRecorderResourcesTest`、`InterfaceControllerNetworkTest` 是读源码文本、断言里写死 `\n`，于是会假红。把工作树文本统一成 LF 后全绿；这是验证环境的换行问题，不是代码差异。之前把 1.5.2 工作树的两条假红误记成“基线旧红”，已订正。

## 拒绝反馈：只写日志、不告诉玩家

玩家反馈"无线只能连 4 个频道"，连第 5 台被拒却屏幕上什么都没有。查下来代码里根本没有"4 条链路"的上限——`wireless_max_links_per_device` 默认 0（无限），通讯塔容量 `8 + 4×节数` 最少 8，频道模块 6 个端口。真正的 bug 是**拒绝消息从不发给玩家**：`Reply.asComponent()` 的注释写着"The component the card sends"，但全项目只有测试调它；`cedddbd05`（the wireless family ships）把 `WirelessLinkCardItem.useOn` 里的 `player.sendSystemMessage(report.asComponent())` 连同注释一起删了，只留 `LOGGER.info`。`WirelessLinks.processAutoConnect` 更是直接把 `bindReply` 的返回值丢掉。结果所有拒绝（at_limit / endpoint_full / no_free_port / starvation…）只进服务器日志，玩家只能靠数连上几台猜有个上限，而"4"多半是 AE2 自己的频道算术：DEFAULT 档位普通节点每面 8 频道，星型中心连到几条就满。

修法：`useOn` 恢复对所有 reply 发消息（玩家主动点了卡，成与败都该有反馈）；`processAutoConnect` 只发拒绝——给 `Reply` 加 `isRefusal()`，把 `linked`/`recorded_no_edge`/`recorded_no_node`/`no_node_yet`/`already_linked`/`one_network` 列为安静结果，放一排设备时不刷屏，其余才弹。日志两侧都照写英文原句，守卫和诊断读的还是同一条。

守卫 `WirelessRefusalFeedbackTest`（JUnit）：`isRefusal()` 逐 key 分类、卡片源码在 `LOGGER.info` 之后必须有 `sendSystemMessage(report.asComponent())`、自动连必须接住 `bindReply` 返回值并按 `isRefusal()` 发送。控制组把卡片的发送语句删掉，第一条源码断言精确红在该行，控制组成立。这两条路径都起不了 headless（要真 AE2 网格 + ServerPlayer），所以发送那半用源码级守卫钉住，和本仓其它 contract test 一个路子。

要提醒的是：这次只修"拒绝可见"，没动任何上限或频道判据。玩家修好后能读到具体是哪句（"落点已满 8/8" 还是 "设备链路数已达上限"），那时才能反过来确定"4"到底出自哪条判据——在那之前不要凭一个数去改 AE2 的频道算术。
