# 闪电自产矩阵：有限额度，不是无限资源盘

`lightning_self_supply_matrix` 只在装了 ae2lt 时注册，绑定 `LightningKey.HIGH_VOLTAGE` 和 `LightningKey.EXTREME_HIGH_VOLTAGE` 两档。它走 eco 的 `ECOInfiniteResourceCellItem` 家族，但库存换成 `LightningSelfSupplyCell`：不沿用那份 `Long.MAX_VALUE` 的无限供应，两档各有自己的额度。

## 额度怎么走

- 服务端每 600 tick（30 秒）补货，但两档数量独立：高压默认 60、超高压默认 2，都在服务端配置 `lightning_matrix.high_voltage_per_batch` / `extreme_high_voltage_per_batch`。`LightningSelfSupplyCells.highVoltageBatch()` / `extremeHighVoltageBatch()` 每次补货时 live-read 配置（AGENTS §7：不缓存），下限 1、上限 `Long.MAX_VALUE`。时钟是 `ServerTickEvent.Post → LightningSelfSupplyCells.onServerTick()`，不是墙钟，服务器暂停不补货。用户 2026-12-07 定案：两档批量应该不一样，默认 60 / 2。
- 额度是 `LightningSelfSupplyCell.Budget`，作为数据组件 `neoecoprototype:lightning_matrix_budget` 跟着物品栈走。1.21 的 `ItemStack` 没有 `getOrCreateTag()`，所以这里不用 NBT。
- 每 600 tick 是加法，未取的额度留到下一周期；两档分别饱和加，碰到 `Long.MAX_VALUE` 就停在那里。
- `extract()` 只从额度里扣，`SIMULATE` 不写栈；插入恒返回 0。`getAvailableStacks()` 和 `neoecoae$visitExactAmounts()` 报的是真实额度，不再报 unbounded，`neoecoae$hasSaturatingListing()` 答 false。
- 活跃 cell 放在 `WeakHashMap` 派生的 Set 里。cell inventory 是驱动挂载时才创建的，所以只有装进驱动器的矩阵参与补货；拆下来不补，额度随栈保留，装回去接着算。
- `Refillable` 接口收两个量 `refill(long high, long extreme)`，而不是一个共用值——`fillAll()` 每周期各读一次配置，对所有活跃 cell 用同一对值补货，避免逐 cell 重复读配置造成同一周期里两档不一致。守卫 `lightningMatrixBatchesAreIndependentAndLiveRead` 写入不同的两档值验证互不串扰、无需重启生效、越界钳到 1，再恢复。
- 写额度后不能调 `ECOStorageCell.saveChanges()`：那会走 `flushBatchedChanges() → persist()`，而无限资源子类没初始化 `storedAmounts`，实测 GameTest 在第一次 600 tick 补货时抛 NPE。这里只在 `ISaveProvider` 非空时直接通知外层保存；探针用 null provider 建 cell，跳过通知但数据组件仍写在栈上。
- 状态灯：有额度报 `CellState.NOT_EMPTY`（蓝），两档都空报 `EMPTY`（绿）。不能用 `FULL`——AE2 把 `FULL` 渲染成红色（0xFF0000），语义是"塞满不能再收"，供应盘根本不会满；之前按额度 >0 报 `FULL`，结果第一次补货灯就从绿跳红。项目里其它无限/供应盘（全物品、自定义无限、无限混凝土）恒报 `NOT_EMPTY`，有限供应的奇点盘是 `ready() > 0 ? NOT_EMPTY : EMPTY`，这里跟后者同口径。

## 外观

手持模型 `models/item/lightning_self_supply_matrix.json` 和驱动器模型都走无限家族共用贴图 `creative_cell_housing` + `eco_cell_light_1m` + `eco_cell_status_light`，跟全物品创造元件一致。驱动模型在 `NeoECOPrototypeClient` 用的是 `cellModel("l1_all_items")`——早先图省事挂了 `l1_item`（普通 1M 物品矩阵那张），手持和驱动器外观对不上，已统一。

## 可选依赖怎么隔

`build.gradle` 给 ae2lt 加了 `compileOnly`（保留原来的 `runtimeOnly`），因为矩阵要拿 `LightningKey.HIGH_VOLTAGE` / `EXTREME_HIGH_VOLTAGE` 两个常量。直接引用只在 `integration/lightning/LightningKeys`：对外签名只有 `AEKey` / `List<AEKey>`，物品和 cell 类不出现 ae2lt 类型。`ModRegistration` 在 `ModList.get().isLoaded("ae2lt")` 为真时才注册物品，创造标签和模型注册也跟着这个判据；配方 JSON 自带 `mod_loaded = ae2lt` 条件。没装 ae2lt 时只有数据组件和无害的 tick 空转，没有类连接泄漏。

## 守卫与撤销

`lightningSelfSupplyMatrixRefillsFiniteBudgets` 是 `required=false` 的可选依赖测试：ae2lt 缺席时只断言物品没注册；在场时走 `LightningSelfSupplyProbe`，断言新盘额度为 0、拒收、空盘报绿灯、第一次补货后两档各 30 且报蓝灯（不是红 `FULL`）、高压扣 40 只拿 30、高压见底后不能再拿、超高压仍有 20、两档都取光后回到绿灯。所有 ae2lt 类型只进探针，主测试文件不出现。

## 合成配方：苍穹转换核心

配方 `lightning_self_supply_matrix.json` 从原来的无序合成改成了 `ae2lt:firmament_conversion`：闪电收集器 + 盈能超导接口 + 无限矩阵外壳各 1，`processTime` 200 tick，带 `mod_loaded = ae2lt` 条件。

**苍穹转换核心硬限三个输入**：ae2lt 的配方序列化器直接抛 `firmament conversion supports at most 3 inputs`，写第四个输入会让整条配方在加载时被丢掉。2026-12-07 用户要把无限矩阵外壳加进来，就让它替掉原先的 0 进度电鸣水晶那格——壳是矩阵该有的容器，比催化原料更贴。曾短暂用过 `neoforge:components` 严格匹配 0 进度水晶：电鸣水晶的进度存在 `CustomData.ae2lt.catalysis_value`，只有闪电收集器催化时才写这个组件，配方产出的水晶根本没有 `custom_data`，写 `catalysis_value:0` 反而什么也匹配不到；那套 ingredient 随水晶一起撤了。守卫 `lightningMatrixUsesFirmamentConversion` 走 `LightningConversionRecipeProbe`，直接拿 RecipeManager 里的配方检查三项输入、processTime 和各自匹配的三样物品。

撤销条件：若上游把 `LightningKey` 常量改名，改 `LightningKeys` 一处即可；若不再需要这个内容族，删物品注册、cell 两个类、tick 监听、数据组件、配方、模型、文档和守卫，同时把 `build.gradle` 的 ae2lt `compileOnly` 撤回。
