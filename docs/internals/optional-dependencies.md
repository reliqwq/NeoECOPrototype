# 不装可选模组的启动边界

把 dev 里所有可选模组摘掉，只剩必需依赖，本模组能正常启动，GameTest 也能全绿。过程中挖出一个只在无 KubeJS 时暴露的发布侧配方 bug，已经修掉。

## 静态口径

`neoecoae` 21.3.3 的 `META-INF/neoforge.mods.toml` 只把 `neoforge`、`minecraft`、`ae2 [19.2.17,)`、`ldlib2 [2.2.40,)` 列为 required；`ae2lt` 是 `type="optional"` 且 `versionRange="[2.1.5,)"`，只在实际装了它的时候才校验版本。之前记过「旧 ae2lt 让 GameTest 起不来」，那是装了 2.1.4 触发区间检查，不是缺它触发的。

本模组自己的 `neoforge.mods.toml` 里，`megacells` / `ae2omnicells` / `appflux` / `arseng` / `curios` / `jade` / `jei` 都是 `type="optional"`，`ordering="AFTER"`；`ae2_pattern_disk` 与 `data_energistics` 是 `NONE`，跟 eco 一致。有一条容易误判的引用：`items/AllItemsCreativeCellHandler.Cell implements IECOStorageCell, ExactAmountSource`，`ExactAmount` 来自 `com.y271727uy.computatio.api.amount.ExactAmount`，看起来要单独跑一颗 computatio，其实 eco 21.3.3 把它 jarjar 在 `META-INF/jarjar/` 里，运行期由 eco 提供，`build.gradle` 里 `compileOnly` + `testImplementation` 就够了。

三只指向可选目标的 Mixin 都用了 `@Pseudo` 加字符串 target（`AdvancedAEPatternUpgradeMixin`、`ExtendedAEPatternUpgradeMixin`、`LightningPatternProviderUpgradeMixin`），目标类不存在就静默跳过，不会报 `apply failed`。`integration/` 下各可选族的第三方类只在对应 `ModList.isLoaded` 的分支里被触及；GameTest 里 `gretteCompatRecipesFollowOptionalMods` 对 `CrystalCatalyzerRecipe` 的直接引用也在 `if (ae2lt)` 分支内，`javap` 确认方法描述符只出现 `GameTestHelper`，没有可选类泄漏到签名或字段。

## 全摘实测与配方标签的坑

做法是把 `build.gradle` 里 12 条可选 `runtimeOnly` 临时注释，3 条同时充当编译依赖的 `implementation`（`megacells` / `jei` / `jade`）临时降成 `compileOnly`，再把 `run-gametest/mods/` 的 10 颗 jar 全部改名 `.disabled`，跑完自动逐字节还原。注意只注释 `implementation` 会让 `compileJava` 直接炸（100 个缺失 import），所以「编译期可见、运行期不可见」必须用 `compileOnly` 模拟。启动出来的 Mod List 只剩 `ae2 19.2.17`、`guideme 21.1.1`、`ldlib2 2.2.40`、`neoecoae 21.3.3`、`neoecoprototype 1.5.9`、`minecraft 1.21.1`、`neoforge 21.1.251`。

这一点最初露出来的是三条装配室测试红，逐层查下去发现是发布侧真 bug，而不是测试前提。原版 `ReloadableServerResources.loadResources` 把 `tagManager` 排在 `recipes` 前面执行，但 `TagManager.reload` 只把结果放 `results`，真正 `bindTags` 是在所有 reload listener 结束之后，由 `MinecraftServer.reloadResources` 调 `updateRegistryTags()` 完成的。首次重载期间 `ConfigurableRegistryLookup.missingTagAccessPolicy` 是 `CREATE_NEW`，于是 `Ingredient.TagValue.getItems()` 读 `BuiltInRegistries.ITEM.getTagOrEmpty` 拿到空标签，NeoForge 给它塞一个 `minecraft:barrier` 占位；`Ingredient.getItems()` 又是懒缓存，第一次求出的 `itemStacks` 会留一辈子。

`ProcessorAssemblerRecipeReloadListener` 原先挂在 `AddReloadListenerEvent`，在首次 `RecipeManager.apply` 阶段就调 `derivedHolders`，为了派生和算 `signature` 遍历了全部 28 条 inscriber 配方与 14 条装配室配方的 ingredient。结果内置 `calculation_processor.json` 的 `c:silicon`、`logic_processor.json` 的 `c:ingots/gold`、`engineering_processor.json` 的 `c:gems/diamond` 全被永久缓存成 `[1 minecraft:barrier]`。诊断读数：全摘时 `calcMatchesSilicon=false`；单变量只留 KubeJS + Rhino 时变 `true`；只摘掉我们的 listener 注册、其余全摘时也变 `true`。KubeJS 并非修复者，只是重建了一遍配方表，让新的 `Ingredient` 在标签绑定后才第一次求值，把这个坑盖住了。

修法是把派生注入从 `AddReloadListenerEvent` 挪到 `TagsUpdatedEvent`（`SERVER_DATA_LOAD`）：这个事件由 `updateRegistryTags()` 在 `bindTags` 之后发出，同一服务端线程、所有 reload listener 之后，因此仍能看到 KubeJS HEAD/TAIL 的配方编辑，且标签已经就位。manager 从 `ServerLifecycleHooks.getCurrentServer().getRecipeManager()` 取，客户端收到标签包引发的 `CLIENT_PACKET_RECEIVED` 直接跳过，客户端依旧不自行派生。`ProcessorAssemblerReloadGameTests` 的 reload 模拟同步改成「先 `SimpleReloadInstance`，再 `applyTo(manager)`」，对应真实时机。

## 测试侧顺手修掉的三件事

- `CpuExecutionBenchmark.NoOpRequester.getActionableNode()` 原先返回 null。benchmark 通过 `logic.trySubmitJob` 提交了一个真实 crafting link，下一 tick AE2 的 `CraftingLinkNexus.isDead()` 调 `getActionableNode().getGrid()` 直接 NPE，把服务端打崩。现在构造时传入 `cluster.getNode()`。
- `ecoDriveShowsSelfGrowStockAfterUpgrade` 无条件调用 `EcoDriveSelfGrowProbe.tooltipOf`，而探针直接加载 `snownee.jade.api.BlockAccessor`；无 Jade 时抛 `NoClassDefFoundError`。现在入口先判 `isLoaded("jade")`，没装就跳过。
- 极寒场三条测试原先放完陨石核心不清理，相邻测试的核心块会越过区域边界串扰，偶发把 5 格外的控制玩家也冻上。现在都用 `try/finally` 移除自己放的核心。

针对这次的配方 bug 补了 `processorAssemblerTagIngredientsResolveToRealItems`，检查内置计算/逻辑/工程处理器配方里 `c:silicon`、`c:ingots/gold`、`c:gems/diamond` 解析到真实物品且不出现 barrier。`derivedRecipesRunOnBothFamilies` 改成自己往 `RecipeManager` 注入一条输出不同的探针压印配方，跑真实派生后再于 `finally` 恢复原配方表；这样最小环境没有第三方 inscriber 配方也能验两个机器家族的分流，不用给它加跳过，也不用往发布配方里塞测试内容。

验证结果：全摘环境 **411/411** 个 GameTest 全绿，全量环境 JUnit **301/301**、GameTest **411/411**，`git diff --check` 干净。纯服务端 `runServer` 用 stdin 送 `stop` 没被转发、进程卡住后已手动终止，没拿到干净退出码；启动链路本身已由 `runGameTestServer` 覆盖。
