# 处理器装配室：九宫格从只读预览改成手动装料

2026-12-21。用户要"材料真能装入"，选定行为是：**九宫格能手动放料，放料就自动合成**（像 vanilla 熔炉那样），不需要 AE2 下单。AE2 供应器推料路径保留不动。

## 改之前是什么样

装配室的真实材料从来不进 BE 物品栏。`pushPattern` 收到 AE2 推来的 `KeyCounter`，`consumeJobInputs` 直接从中扣掉，在幕后起一个 `activeJob`。九宫格是 `DisplayOnlyGridSlot`（AE2 `FakeSlot` 的只读子类），`fillPreview` 往里塞配方 `ingredients[0]` 的副本当装饰，`completeJob` 再 `clearPreview` 清掉。`ProcessorAssemblerMenu` 的注释写得很直白："the machine has no crafting grid to fill"。所以玩家看得见格子，却放不进东西。

这里还有个历史坑：2026-12-14 修过一次"预览格借走配方原料引用导致整台服务器配方被污染"（见 assembler-preview-alias.md），当时选的解法是"预览格只读 + copy"。这次把格子改成真输入栏，那份 copy 依然必须保留——`previewStacks()` 现在只用于 AE2 路径的装饰，而手动路径读的是玩家真实放入的 stack，两条路都不该碰 `Ingredient.getItems()` 的内部数组。

## 改成什么样

- **九宫格 = 真实输入栏**：`ProcessorAssemblerMenu` 把 9 个 `DisplayOnlyGridSlot` 换成 `AppEngSlot`（可写可取）。`DisplayOnlyGridSlot` 类随之删除。`getExposedInventoryForSide` 仍只暴露 outputInventory，外部自动化不会往手动槽塞东西。
- **按输入反查配方**：`ProcessorAssemblerRecipes.resolveByInputs(level, ItemStack[], ec9)` 遍历 `getAllRecipesFor(TYPE)`（JSON + 压印器推导 + KubeJS 都在里面，推导配方由 reload listener 注入），用 `recipe.matches(units)` 找 ingredients 恰好被满足的那条。空 stack 先剔除，所以稀疏九宫格按实际放入的 3~4 个材料匹配。只认有 item 输出的配方——流体配方没有物品产物，手动没法指定。
- **自动开工**：`serverTick` 每 tick 调 `tryStartManualJob()`：`activeJob == null`、无待排流体、通电、输出槽没被上一批占着时，读九宫格 → 反查配方 → 命中就从每个非空格 `shrink(1)`（一格一单位，留着栈里的第二个让机器下 tick 能接着做）→ 起 `activeJob`（`pattern = null` 标记手动）→ 走原有的 `completeJob` 产出链。
- **完成不清格**：`completeJob` 里 `handFed = job.pattern() == null`。手动 job 完成时不调 `clearPreview()`——材料在起 job 时已扣，剩下的堆叠是玩家的，清了就吞料。AE2 路径的装饰预览照旧填/清。
- **持久化**：九宫格材料存 NBT（`assemblerGrid`），`onChangeInventory` 对 previewInventory 也 `saveChanges()`。断电时材料留在槽里，通电后自动开工。

## 为什么 pattern 可以是 null

`completeJob` 里 `CraftingEvent.fireAutoCraftingEvent(level, job.pattern(), ...)` 看着像要用 pattern，但反编译 AE2 19.2.17 的实现，那个参数根本没进 `ItemCraftedEvent`（只用 player/stack/container），传 null 安全。`getCurrentPattern()` 的调用方都在 GameTest 里检查 null，手动 job 返回 null 符合预期。

## 验证

`assemblerGridAcceptsMaterialsAndStartsJob`（batch `assembler_hand_feed`，替换掉原来验证"只读"的 `assemblerGridSlotsRefuseEveryWritePath`）：验证菜单槽可放可取、写入能落到 BE 物品栏、放满一条真实配方的原料后 `serverTick` 能起 job、每格扣一份留一份。测试用反射把 `powered` 设 true（empty 模板没有 AE2 电网），只验证到"起 job + 扣料"；产出走的是未改动的 `completeJob`，由 AE2 路径的既有测试覆盖。

JUnit 全绿；GameTest 387 条，`assembler_hand_feed` 通过，唯一红的 `wirelesslinkcardjoinstwodeviceswithoutacable` 是无线批次共享全局状态的既有干扰，与本改动无关。改动留在工作区，未提交。

## 2027-01-03：完工投递改成网络优先（三族共用）

用户定案「默认 L1 装配室把输出返回到网络」+「三族一起改」。`completeJob` 的物品半原先是**先往六向邻居推一份**，推不掉的余量进输出格，超出「一份」的批量部分才进网络（`deliverSurplus`），网络不收再掉地上；流体半一直走 pending 队列进网络。现在物品半先整批问网格：

1. `insertIntoGrid(key, total)` —— `getMainNode().getGrid()` 为 null（离线）直接答 0，全批落到第 2 步。
2. 被拒的量 `refused` 走旧路径：`key.toStack(min(refused, maxStackSize))` 向六向 `pushTo`，剩下的写输出格（`tickingRequest` 在输出格非空时不起第二批，所以这一格此刻必定空着）。
3. 连输出格都装不下的（`refused - first`）才 `dropOnFloor`。

`deliverSurplus` 拆成 `insertIntoGrid`（返回收了多少）+ `dropOnFloor`，没有别处调用它。`CraftingEvent.fireAutoCraftingEvent` 仍传 `job.itemOutput()`（封顶一栈），事件描述的是造出什么，不是送到哪儿。

**雪球的算术**：`minecraft:snowball` 上限 16，所以 4 份 ×16 = 64 单位在**没有存储的网格**上是「输出格 16 + 地上 48」，不是整批进格子——新守卫按这个数断言，别按 64 写死。

**手动喂料同路**：`tryStartManualJob` 起的是同一个 `activeJob`、走同一个 `completeJob`，所以玩家手放的料完工后也先进网络。上面那句「产出走的是未改动的 `completeJob`」到此作废。

**守卫**：新增 `assemblerDeliversItemJobsIntoTheStorageNetwork`（batch `processor_assembler_item_network`，template `empty`，两套并排 rig）——rig 0 带 `ITEM_CELL_1K`，断言网络 64 且输出格空；rig 1 空驱动器，断言网络 0、输出格 16、地上 48。`assemblerCanPushItsProductIntoOurProvider` 不改名也不改断言：它验的是 provider 答不答 `GENERIC_INTERNAL_INV`，本来就只碰能力不碰装配室，现在只在 javadoc 里说明「网络优先后这条邻居路径只承载被拒的部分」。
