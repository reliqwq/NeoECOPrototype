# 守卫台账

`AGENTS.md` 正文只引守卫 ID；每条守卫验哪一层、控制组怎么改红、撤销条件是什么，全在这张表里，一行一守卫。改守卫前先确认它在套件里真的被引用，套件 0 次引用只证编译面。

| 守卫 ID | 验哪一层 | 控制组红法 / 撤销条件 |
|---|---|---|
| `wirelessLinkWakeFromAnotherThreadNeverReadsBlocks` | 工作线程不读方块（§6） | 摘掉 `mayReadBlocks` 闸，6 条里正好 1 条红在“5 秒答不上来”；装上闸 6/6 绿 |
| `wirelessChunkWakeFromWorkerIsAppliedOnServerThread` | 区块唤醒调度回主线程（§6） | 钉住 `ChunkEvent.Load → WirelessLinks.wakeChunk → ServerTaskUtil.executeIfServerRunning` 后的边重建；撤销条件是工作线程直接碰 level attachment |
| `l1ComputationNumbersComeFromConfig` | 配置每次现读（§7） | 静态缓存 `Config.L1_CPU_THREADS.get()` 即红；正确写法是每次钩子内 `Config.X.get()` |
| `mixinListMatchesShippedMixinClasses` | Mixin 类与 json 双向一致（§8） | 增删 Mixin 类或 json 条目不同步即红；撤销条件是解除双向比对 |
| `FixedBlockEntityRenderersMixin` | 标准路径渲染（§8） | 撤销条件写在类头、`javap` 可判：标准 `RenderChunkRegion` 路径调用前预检真实 3×3 缓存原点，catch 只留给非标准 `BlockAndTintGetter`；上游改缓存索引布局仍须实机读数，跟版必须起客户端 |
| `EnergyService.injectProviderPower` | 注入点留撤判据（§8） | 撤销条件按字节码判：是否仍在 `iterator.remove()` 前只判余量 |
| `ourTiersAnswerTheCraftConfirmTierBadge` | CPU 角标覆写与 tier 注册（§9） | 删掉 CPU 角标覆写 → 正好 1 条红：“L1 still answers eco's interface default (null)”；短路 tier 注册 → 同一条红在 `getId=-1, byId=null` |
| `everyRungFillsToItsOwnBudget` | 容量读引擎自报预算（§9） | 量子 1K 退回 1024 → 正好 1 条红：“quantum 1k reports total=1024” |
| `GuiHotPathContractTest.aFullProgressBarRemainsVisibleForOneTickBeforeCompletion` | 装配室完成条件 `> 100`（§9 §15.2） | 把 `> 100` 改回 `>= 100` 即红，满进度条会少显示一刻 |
| `unfinishedGuidePagesStayHidden` | 未完成指南入口隐藏（§9 §15.2） | 恢复隐藏指南入口即红；页面做好后从 `_removed_sources/` 恢复并删这条断言 |
| `fluxGuideUsesAnAlwaysRegisteredNavigationIcon` | FE 页导航图标无条件注册（§9 §15.2） | 把 FE 图标改回 AppliedFlux-only 物品即红；换图标必须保证无 AppliedFlux 时也有模型 |
| `shippedAssetReferencesResolve` | 模型 / 贴图 / 语言 / atlas / GuideME 引用闭合（§11 §15.2） | 空扫描必须 `fail`；引用闭包破即红。工作站 atlas 例外只允许经 `WorkstationPaletteSource` 委托 eco 公开 `WorkstationSpriteSource`，资源文件仍不许点名上游路径 |
| `FluidHatchPanelTitleContractTest` | 输出仓标题覆写（§13 §15.2） | 同时钉上游字面量、我们的工厂调用、方向旗和 #143 访问器；上游补输出仓标题时第三条守卫红 ⇒ 删覆写、撤稿、删发版说明里的 caveat，不许两边都留 |
| `NoBorrowedItemNameTest` | 显示名不抄上游（§14） | 拿我们的 `item.*` / `block.*` 值对 AE2 与 eco jar 同名值，出现撞名即红；可选 mod 不在这把尺范围内 |
| `addonPatternBusStaysOutOfTheMigrationSourcePool` | 样板迁移源池不进附属母线（§15.1） | 保持 false；答 true 会让同一 `PatternStorageHost` 同时进可写目标缓存与源池，可能自匹配吞样板。重开需装回子类、答 true、补守恒测试、翻守卫，四件缺一不可 |
| `formedComputationHostIsTheGateForEcosFastPlanner` | 玩偶 CPU 快速规划前置闸（§15.1） | 缺成型计算主机时启用快速规划即红 |
| `ecoPlanEligibilityReadsTheSameJobPlannedBothWays` | 两条规划路径同判据（§15.1） | 同一作业走快速规划与常规路径的资格判定不一致即红 |
| `processorRecipesDeriveFromInscriberMaterials` | 压印推导规则（§15.2） | 只有 `count == 1` 的压印进材料表；同一产物有两条 1:1 来源整条丢弃；再红先查是否有人把压印改成批量 |
| `derivedRecipesRunOnTheEc9Only` | L1 / EC9 装配室分档（§15.2） | 推导配方在 L1 跑起来即红 |
| `processorAssemblerRefusesPatternsAboveTheConfiguredBatchCap` | 显示格拒绝手写（§15.2） | 手工写入超批量样板即红 |
| `processorAssemblerBatchCannotOverspend` | 批量不超支（§15.2） | 在途产物过量消耗即红 |
| `assemblerDeliversFluidJobsIntoTheStorageNetwork` | 流体作业进网络（§15.2） | 装配室流体产物不进存储网络即红 |
| `assemblerDeliversItemJobsIntoTheStorageNetwork` | 物品作业先进网络、邻居只兜底（§15.2，2027-01-03） | 两套 rig：带 `ITEM_CELL_1K` 的那台必须网络 64 且输出格空；空驱动器那台必须网络 0、输出格 16（雪球上限 16）、地上 48。控制组：把 `insertIntoGrid` 的返回值从 `total - refused` 改成恒 0（等于退回旧的邻居优先）⇒ 红在第一套 rig 的 stored=0 |
| `assembler_ghost_write` | 在途产物只预览不可提取（§15.2） | 真实余量优先且可正常取出；预览格可被提取即红 |
| `processorAssemblerOutputPreviewCannotBeTakenButRemaindersCan` | 预览与余量区分（§15.2） | 取走预览即红，余量不可取即红 |
| `migrationDriveReplacesFromHostToFarEdgeOverTwoSeconds` | 升格延迟迁移（§15.2） | 撤掉 `updateCluster` 守卫正好 6 条最终未成型红 |
| `rungNineCraftingDriveFillsTheTargetShapeBeforeForming` | 目标档位成型顺序（§15.2） | 只冻结 moved 清单会让它在第 1 tick 报目标模型未成型；anchor 与完整目标 plan 的方块状态必须保持 `formed=true` |
| `MigrationDriveContractTest` | 正面投影、文案与档位颜色（§15.2） | 正面投影消失、完成文案着色不对即红；撤销条件是删掉正面投影或 L4/L6/L9 颜色分支 |
| `panelTakeFollowsTheShiftSplit` | 存储盘取出与 Shift 转移（§15.2） | 改回无条件 `copyWithCount(1)` 会插入但不扣光标 → 红 |
| `panelDropSpendsTheHeldCell` | 存储盘放入扣光标（§15.2） | 单颗 stack 必须保留传入引用，清空用 `setCellStack(null)`；改回 `copyWithCount(1)` 红 |
| `everyPartitionedCellTakesTheFilterCardsAndVoidSkipsSmallBulk` | 升级卡适用范围（§15.2） | 扫描谓词改回 `IBasicECOCellItem` ⇒ 正好 omni 八只红；去掉小宗前缀 ⇒ 正好小宗六只红 |
| `ecosWorkbenchLocatorAcceptsOurInstalledCell` | #156 元件工作台定位（§15.2） | 只到 locator；真实窗口仍需客户端读数 |
| `onlyFourWirelessBoostersFillTheBoosterColumn` | 频道核心升级槽过滤（§15.2） | 必须走 `module.boosterSlot(index)` 让 `mayPlace` 委托 `boosters.isItemValid`；把 `mayPlace` 改成 `return true` ⇒ GameTest 红在“accepted an arbitrary stone” |
| `WirelessModuleBoosterDeckTest` | 升级槽列容量（§15.2） | 同上，普通 `Slot` 包 `toContainer()` 绕过过滤器即红 |
| `DedicatedServerGuideBridgeTest` | 共享类不携带 `LocalPlayer` / guideme 客户端引用（§6，issue #23） | ASM 扫 `WirelessChannelModuleUI*.class` 的全部客户端字段描述符，再递归扫主源码全部非 `client/` 类禁 `LocalPlayer` 与 `guideme/`；往 `GuidePulse.setValue` 或 `MusicRecorderUI.create` 塞一行 `LocalPlayer` 变量即红在 `Lnet/minecraft/client/player/LocalPlayer;`；撤销条件是去掉 dist 守卫或把 `Minecraft.getInstance().player` 搬回共享类 |
| `channelModuleGuidePulseLinksOnDedicatedServer` | `RuntimeDistCleaner` 下的真实面板链接（§6，issue #23） | 先钉 `DEDICATED_SERVER` dist 且 `Minecraft` 已被剥离，再在服务端建面板并调 `GuidePulse.setValue`；把旧 `setValue` 放回即红在 `Attempted to load class net/minecraft/client/player/LocalPlayer for invalid dist DEDICATED_SERVER` |
| `sharedPanelsLinkOnDedicatedServer` | 其余共享面板在 `RuntimeDistCleaner` 下可构造（§6，issue #23 全仓排查） | 先钉 `DEDICATED_SERVER` dist 且 `Minecraft` 已被剥离，再在服务端依次构造音乐录制器、通讯核心、频道通讯核心三块面板；任一共享面板引入无法剥离的客户端字段描述符即红 |
| `clientUpdateCarriesInstalledCellItem` | 盈能 ME 箱子矩阵渲染（§15.2） | 更新包不同步矩阵物品 ID 即红 |
| `networkChannelPriorityAndUnreadyMountWork` | 离线供电判定（§15.2） | 按节点或缓存判定失效即红；节点销毁后不再改初始化数据 |
| `clientCellRenderingReadsTheSyncedCellEveryFrame` | 动态 BER 每帧读 synced cell（§15.2） | 改回靠邻块更新 / 资源重载即红 |
| `chestRegistersItsDynamicCellRendererAndGuidePage` | 动态渲染器与指南页注册（§15.2） | 缺注册即红 |
| `EnergizedMEChestResourceContractTest` | EC1 新贴图权威稿（§15.2） | 钉文件哈希、alpha 与绿色色相；控制组改坏源蓝像素会红；只有用户确认的新稿才能改 `side.png` / `back.png` 的哈希 |
| `communicationTowerModulesStayWithheld` | 通讯核心塔模块隐藏（§15.2） | 恢复隐藏模块即红；恢复时移回 `_removed_sources/` 四份配方、恢复两条 `output.accept`、补回双语指南与 `docs/guides/配方总览.md` |
| `ourWorkstationModuleUnlocksOurOwnRecipes` | 工作站模块卡外观与配方（§15.2） | 恢复本地重烤动画副本即红；`shippedAssetReferencesResolve` 同时检查模型槽、palette、atlas 闭包 |
| `addonMachineIdlePowerInventory` | 机器 idle power 逐行等价（§15.2） | 只改 tier 会让 `tier == null` 的机器退回 eco 的 16.0；必须逐行等价 |
| `EnhancedWorkstationSupportTest` | 强化卡期望换算与条件注册（§15.2） | 改坏 chance 倍数、去掉 `extendedae` 门控或漏掉别名 Mixin 的 `require = 1` 即红；`ourWorkstationModuleUnlocksOurOwnRecipes` 同时钉住两张卡解析到同一模块且内置卡拿不到 L1 与扩展 AE 配方 |
| `enhancedWorkstationAdaptsCuttingAndExpectedFixing` | 真实工作站目录里的适配产物（§15.2） | 直接扫 `LargeWorkstationRecipes.getAvailable`：`extendedae:cutter/logic_processor` 必须 2000 AE 单入单出，`extendedae:fixer/certus_flawed` 必须 20 进 1 出、40000 AE；适配器静默返回 null 即红 |
