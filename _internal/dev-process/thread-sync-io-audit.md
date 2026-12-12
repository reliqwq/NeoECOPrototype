# 线程、同步与 IO 审计（2026-12-11）

范围是 `src/main/java` 302 个文件与 `src/test/java` 66 个文件，重点看静态状态、事件回调线程、共享容器、异步 Future 和文件/网络 IO。审计阶段不改代码，只跑可回退的测试；同日按 eco 口径把三条确认问题修掉，落地记录在文末。审计时工作区里 `docs/README.md` 与 `docs/internals/ae2-vanilla-guideme-style.md` 的未提交改动是之前就有的，和这次无关。

## 真问题

**区块加载线程直接写服务端 level attachment（`WirelessLinks`，优先级高）**

NeoForge 21.1.251 的 `ChunkStatusTasks.full` 在区块状态任务里 post `ChunkEvent.Load`，也就是区块工作线程。`NeoECOPrototype.java:207-223` 把 `WirelessLinks.rebuildAround(...)` 挂在这个事件上。`WirelessLinks.java:1866-1882` 在这个回调里遍历 `Data.links`，并对 `Data.urgentUntil` 调 `put`。这两个容器在 `WirelessLinks.java:181` 和 `:195` 分别是普通 `ArrayList` 和 `HashMap`，全部属于 `ServerLevel` 的 attachment，没有锁。

主线程同一批数据上发生了什么：`sweep`（`:1438`）读 `urgentUntil.isEmpty()`，`tendWakes`（`:1767-1792`）用迭代器遍历并 `remove`，`rebuildNow`（`:1809-1814`）遍历 `links` 并删除，`data.drop`（`:282-290`）同时清多个 map。区块加载期间两条线程交错，结果可能是 `ConcurrentModificationException`、丢掉唤醒标记、漏扫链接，或者服务端主线程崩在 tick 上。

现有 `wirelessLinkWakeFromAnotherThreadNeverReadsBlocks`（`NeoECOPrototypeGameTests.java:27863`）只证明工作线程不读方块、不重建边，然后主线程接手；它没有在两条线程同时写数据时施压，所以 384/384 全绿不代表这条路径线程安全。AGENTS §6 写得很清楚：工作线程只做纯内存判断，把标记推入主线程 burst 或队列。现在读方块那半守住了，写 attachment 这半没有。

修的方向不是把 `Data` 所有字段换成并发容器——它还有 serializer、Jade 和面板路径共用这些集合。让 `ChunkEvent.Load` 只把 `chunkX/chunkZ` 或命中的 link 身份塞进一个并发、按 level 身份隔离的待办队列，由 `LevelTickEvent.Post` 的 `sweep` 在主线程 drain 后写 `urgentUntil`，更符合现有主线程 burst 的设计。

**弱引用集合跨线程（`LightningSelfSupplyCells`，优先级中高）**

`LightningSelfSupplyCells.java:11-13` 用 `Collections.newSetFromMap(new WeakHashMap<>())` 装所有活着的 `Refillable`，`register()`（`:34-36`）直接 `add`，`fillAll()`（`:50-56`）每 600 tick 用 `List.copyOf(ACTIVE)` 快照再遍历。容器没有同步。

`LightningSelfSupplyCell.java:56-60` 在构造子里无条件注册。构造子由 `LightningSelfSupplyCellItem.createCellInventory` 调用，而 eco 的 `ECOStorageCellItem.getTooltipImage()` 会为悬浮提示造一个没有 save provider 的库存实例——我们自己 `notifySaved()` 的注释（`:67`）也承认这条路径存在。单机整合服里客户端渲染线程和集成服务端线程是两条线程：玩家在 JEI/创造栏悬停闪电矩阵时，客户端线程 `WeakHashMap.put`，服务端线程可能同时在 `List.copyOf` 里迭代这张表。后果是 CME、散列表损坏，或者服务端 tick 崩在补给阶段。专用服上没有客户端这条写路径，所以只在单机/LAN 主机复现。

把注册限制在有 `ISaveProvider` 的服务端实例，或把 `register()` 与 `fillAll()` 放到同一把锁下，都能收住；前者更直接，因为提示用库存本来就不该参与补给时钟。

**迁移会话只按坐标做键（`MigrationManager`，优先级中）**

`MigrationManager.java:57-58` 的 `SESSIONS` 是 `Map<BlockPos, Session>`，而 SavedData 是每维度一份（`:226-232`），`tick(ServerLevel)` 也是逐维度跑（`:202-216`）。两个维度在同一坐标同时升格时，后一次 `SESSIONS.put`（`:109`）会覆盖前一次会话；前一只任务的 `replace`（`:147`）可能拿到别的维度的 session，`finish`（`:538`）会 `remove` 并 `close` 别人的会话，先开的会话还泄漏。eco 自己的 `ECOMultiblockReplacement.ACTIVE` 是按 `ServerLevel` 做键的，我们这层反而把维度丢了。

`clearSessions()` 只挂在 `ServerStoppingEvent`（`NeoECOPrototype.java:165-170`），level unload 不清；eco 在 `LevelEvent.Unload` 会丢自己的会话，我们的引用还在，下一次同坐标迁移可能读到旧句柄。把键换成 `(ResourceKey<Level>, BlockPos)` 的 record，并在 level unload/finish 时释放，是最小改动。

## 复测更正：装配器样式的监听器挂错了事件（2026-12-12）

原审计只追了客户端重载的执行器。MC 1.21.1 的 `ResourceManagerReloadListener.reload` 用 `thenRunAsync(..., p_10785_)` 执行回调，`SimpleReloadInstance` 传给它的第二个执行器来自 `Minecraft.reloadResourcePacks` 的 `this`（游戏线程）。这只能说明客户端监听器会在哪条线程执行，不能证明 `ProcessorAssemblerScreen.forgetStyle()` 已注册给它。

旧版用 `AddReloadListenerEvent` 监听服务端数据。客户端换包后，资源里的进度条横坐标已是 132，开屏仍读到旧对象的 148。改挂 `RegisterClientReloadListenersEvent` 后，同一客户端启用再禁用资源包，样式读数为 148 → 132 → 148。两次清缓存均在渲染主线程，无需给 `cachedStyle` 加锁。
## 复核后没问题的点

`LinkOutline.MARKS` 的写入口是 S2C 包经 `enqueueWork` 切回客户端主线程、`ClientTickEvent.Post` 和 `RenderLevelStageEvent`，没有工作线程参与。`AllItemsCreativeCellHandler.cachedKeys` 是 volatile 引用加不可变 `List.copyOf`，两条线程首次同时构建最多浪费一次扫描，发布安全。`StorageMatrixRegistry` 的 register/freeze/get/definitions 全部 `synchronized`，对外给快照。`EcoCellTypes.WARNED` 是 `ConcurrentHashMap.newKeySet()`。

`SimplifyComputationSystemBlock.PENDING_SHAPE` 仍是 AGENTS 记过的有界例外：计算器在服务端成型判定里 `publishShape`，`onRemove` 清条目，`ServerStoppingEvent` 清整表，没有新的跨线程证据。`TrinityCraftingExecutor` 的 `Future.get()` 只在 `isDone()` 之后、服务端 tick 上调用，超时 `cancel(true)` 是有意的；唯一小瑕疵是 `InterruptedException` 分支没恢复中断标志，优先级低。

IO 面和 `wireless-channel-ceiling.md` 附录里的复查一致：生产代码没有真实磁盘/网络 IO。只有 `ProcessorAssemblerScreen`（资源管理器 reader）与 `EnergizedMEChestScreen`（classpath stream）两处 GUI 样式读取，都关了流；`GuiGrooveAlignment` 的 ImageIO 只被测试调用。GameTest 的临时 recipe 文件写在 `Files.createTempDirectory` 下并在 finally 里倒序删干净。一个很小的健壮性缺口是 `EnergizedMEChestScreen.loadStyle()` 把 `getResourceAsStream` 的返回值直接交给 `InputStreamReader`，资源缺失时抛 NPE，`catch (IOException)` 接不到；发布包里该资源存在，目前不影响运行。

`ScriptedComputationCores.BY_ID` 与 `ComputationCellModels.PAIRS` 是普通 `LinkedHashMap`，写入发生在 KubeJS 启动脚本建对象时，读取分别在计算器/升级卡和 `ModelEvent.RegisterAdditional`。正常生命周期里两侧同线程，没看到运行期并发写；如果整合包做了运行时 startup 脚本重载，需要按实际线程再量一次。这是复核项，不是已确认缺陷。

## 学 eco 后的更稳方案

翻 21.3.1 的字节码，eco 对这三类问题的口径比“换个并发容器”更统一：**写操作回服务端主线程，读侧用 `isSameThread` 闸；per-level 状态外层 `ConcurrentHashMap`、内层普通集合，卸载/停服逐 level discard**。

`ServerTaskUtil.executeIfServerRunning(ServerLevel, Runnable)` 是公开入口，实现就是 `server.executeIfPossible(...)` 并吞 `RejectedExecutionException`。`ECOMultiblockReplacement.isActive(Level, BlockPos)` 先按 `ServerLevel` 找外层表，再要求 `server.isSameThread()` 才查内层 `byPosition`，否则答 false。`begin`/`Session.close` 都先 `requireServerThread`。所以无线唤醒最稳的做法不是自己造并发队列：事件回调里用 `ServerTaskUtil` 把整次 `rebuildAround` 调度回服务端主线程，`rebuildAround` 自己保留同步语义并加同线程闸；两条要求立刻 `isUrgent` 的 GameTest 继续调用原方法，另把模拟工作线程的用例改成走调度入口。代价是最坏多等一个服务端 tick，换来零新增共享可变状态。

`ECOMultiblockReplacement` 的会话表是 `ConcurrentHashMap<ServerLevel, Reservations>`，`Reservations` 里放普通 `Set<Session>` 和 `Map<BlockPos, Session>`；`onServerTick` 用 `List.copyOf` 快照后按 game time 过期，`onLevelUnload`/`onServerStopping` 都对具体 level 调 `discard`，`Session.release()` 用两参 `remove(key, session)` 把自己从表里摘掉，不会误删后注册的同键会话。迁移会话照这个形状重做最省事：外层按 `ServerLevel`，内层按 `BlockPos`，`start/finish/replace` 加同线程闸，level unload 逐 level 清，完成时用两参 remove。这里静态键是 level 实例，属于要写进 AGENTS §6 例外清单的有界状态，前提就是 unload 和 stop 两条清理都在。

补给集合这边，eco 的 `StorageReturnBudget.forGrid` 也是 WeakHashMap，但工厂方法是 `synchronized`；`MenuDataTransport` 干脆把客户端入口 `INCOMING` 和服务端出口 `OUTGOING` 分成两张表，各自只在一个线程碰。我们暂时做不到按侧分表：`LightningSelfSupplyProbe` 明确用 `getCellInventory(stack, null)` 在服务端线程造库存并要它参与 `refillAllForTest()`，拿 `ISaveProvider` 判服务端会误伤这条路径。先按 `StorageReturnBudget` 的样子同步 `register()` 与快照，是同等口径里代价最小的。若以后要把提示库存彻底排除，得先给 `createCellInventory` 传一个明确的 side 标志，而不是猜。

一句话收口：eco 没把并发问题交给容器类型，而是交给“谁能在什么时候碰这块状态”的硬边界。我们照这条边界改，比自造并发结构更稳，也更少新测试面。

## 落地记录（14:20）

三处都按 eco 口径改完，没有提交。`WirelessLinks` 新增 `wakeChunk`：`ChunkEvent.Load` 可能落在区块工作线程，那里只用 `ServerTaskUtil.executeIfServerRunning` 把整次唤醒交回服务端主线程；`rebuildAround` 保留同步语义并加 `requireServerThread`。`LightningSelfSupplyCells` 的 `register()` 与 `fillAll()` 快照共用一把锁，refill 放在锁外，避免 `notifySaved()` 在锁里回调 BE。`MigrationManager.SESSIONS` 改成外层按 `ServerLevel`、内层按 `BlockPos`，`start/replace/finish` 加同线程闸，finish 用两参 remove；新增 `LevelEvent.Unload → discard(level)`，与 `ServerStoppingEvent → clearSessions()` 配对。

新增两条守卫：`wirelessChunkWakeFromWorkerIsAppliedOnServerThread` 看工作线程唤醒最终有没有把边建回来；`LightningSelfSupplyCellsTest` 用四个注册线程和三个 refill 线程压弱引用表。控制组都跑过：把唤醒改成工作线程直接调 `rebuildAround`，385 条 GameTest 里 3 条红（新增用例、原离线程用例，以及同批一条连带断言）；把补给锁摘掉，并发 JUnit 红在“有单元没进快照”。控制组都是反向替换字面量再 Edit 回来，没用 `git checkout --`。

## 最终验证

`JAVA_HOME=F:/java ./gradlew test --offline`：66 份 XML，249 个 JUnit 测试，0 失败。

`JAVA_HOME=F:/java ./gradlew runGameTestServer --offline`：`385 GAME TESTS COMPLETE IN 13.08 s`，385/385 required tests passed，BUILD SUCCESSFUL。跑前后 `java.exe` 进程数都是 1，没有残留游戏 JVM。原 `run-gametest/world` 先备份再放回；本轮新世界留在 `world.audit-control-run`、`world.audit-run2`、`world.audit-final`，没有删任何东西。

ABI 审计：21.3.1 下 `ServerTaskUtil.executeIfServerRunning` 不在缺成员列表；构造子审计 71 条描述符、0 缺。改动只落在四个主源文件、一个 GameTest 文件和一个新 JUnit 文件，加上早先的审计文档与索引；工作区原有的指南文档改动未碰。
