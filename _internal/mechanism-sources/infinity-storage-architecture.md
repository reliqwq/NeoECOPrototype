# 无限存储的三种架构，以及为什么单类型盘走不通

2026-12-02 量清的三套机制。名字里都有"无限"，但账本落在哪一层、谁能刷新终端列表、能不能混装 AEKey，完全不是一回事。改存储类内容前先分清自己在哪一层。

## eco 的无限存储域：网络级 BigInteger 账本

`grid/storage/infinite/` 那一族是网络级账本，不是一只 cell 提供的容量。`ECOInfiniteStorage` 实现 `MEStorage` + `ECOBigIntegerStorage`，有 `insertBigInteger(...)`；`ECOInfiniteStorageEngine` 用 `BigInteger` 算量，`InfiniteStorageAmounts$WideAmount` 负责落盘。

盘要被征召进域，得过 `ECOStorageCells.isEmptyInfiniteCandidate(stack, saveProvider, hostTier, cell)` 五道闸（`IECOCellHandler.isEmptyInfiniteCandidate` 的 default 体）：`cell instanceof IECOStorageMigrationCell`、`cell.isInfiniteStorageEligible()`（**default 是 true**）、`cell.getTier().supportsFeature(INFINITE_STORAGE_CELL)`、`hostTier.compareTo(cell.getTier()) >= 0`、`migrationCell.isEmptyForInfiniteStorage()`。第三条再看 `IECOTier.supportsFeature` 的 default：`INFINITE_STORAGE_HOST` 与 `INFINITE_STORAGE_CELL` 都落到 `this == ECOTier.L9`，只有 L9 答 true。

全过之后 `ECOInfiniteStorageMember.prepareCell(level, drive, stack, uuid)` 从 NBT 读域 UUID，`ECOInfiniteStorageDomains.acquire(level, uuid)` 拿域，把盘里的量倒进去。**此后盘只是入场券，账在域里**，UUID 相同的盘连同一份库存。

域的生命周期是引用计数，addon 自己负责配对：`acquire` 建 `DomainEntry` 后 `mountCount++`，`release` 在 `> 0` 时减一；减到 0 不删条目、不关账本，只有 `onServerStopped` 一次 `ENGINES.remove(server)` 清全局表。漏配对的后果不是账丢（账在 SavedData 里），而是 `DomainEntry` 永留、`mountedHosts` 虚高。eco 自己的驱动在 `onChunkUnloaded` / `setRemoved` 都调了 `releaseCellInventory`，接域的第三方必须照做。

我们的自产/无限元件一概显式覆写 `isInfiniteStorageEligible() = false`，tier 锁在 `SimplifyTier.L1`，两道闸都过不了——真记账的仓库不该被征召进这张账本。

## eco 的 listing 通知链：为什么第三方 cell 存了也看不见

`ECOStorageCell` 是唯一接进内容变更链的 cell 实现，每次改账本做三件事：`DeferredCellPersistence.neoecoae$onCellContentsChanged(cell)` → 驱动的 `cellContentsChanged` → `CombinedStorage.contentsChanged(MEStorage)`，终端据此重新轮询；`ECOCellMutationBatch.defer(cell)` 进延迟写队列；`container.saveChanges()` 落盘。

**第 1 条参数写死 `ECOStorageCell`**，第三方 `IECOStorageCell` 传不进去。这就是单类型 long 盘"存得进去但取不出来"的根因：它自己实现了 `IECOStorageCell`、`insert` 真记账，但终端列表不知道内容变了。

它的内容闸是 `keyType.contains(what)`（`acceptsKey`），**一个 cell 只认一个 AEKeyType**，装不了"一桶流体加别的"。

## 寂静盘（extendedae_plus）：跨类型 BigInteger 的现成答案

`extendedae_plus:infinity_biginteger_cell`「吞噬万籁的寂静」做到无限类型 + 无限容量：

- `InfinityBigIntegerCellHandler implements appeng.api.storage.cells.ICellHandler`——**纯 AE2 handler，不接 eco 的 cell 系统**，没有 `keyType.contains()` 单类型闸。
- `InfinityBigIntegerCellInventory implements StorageCell`，账本不在 stack 上：`InfinityStorageManager extends SavedData` 按 `UUID` 索引，**盘上只存 UUID，库存跟着服务端的表走**。`InfinityDataStorage` 用 `Object2LongMap<AEKey>` + `Object2ObjectMap<AEKey, BigInteger>` 记账，落盘形状 `infinity_cell_list`，每条 `infinity_cell_uuid` + `infinity_cell_data`。
- jar 里没有 sqlite / jdbc / h2 / leveldb 依赖，不是真数据库，但设计上就是"盘当钥匙、账在集中表"。
- **它走 AE2 原生驱动，不是 eco 的 L9 主机**：eco 驱动 `mountInventories` 只调 `getCellInventory()` → `ECOStorageCells.getCellInventory()`，那只遍历 `IECOCellHandler`；唯一 AE2 桥 `ECOCreativeCell$Handler` 只认 creative cell。寂静盘既不是 creative cell 也没有 eco handler/mixin，进不了 eco 主机。指南里"终极 ME 存储磁盘"指 AE2 网络，不是 eco 多方块。

`/eap give_infinity_disks` 是 UUID 丢失后的保底：从 SavedData 按 UUID 复制盘。**UUID 就是钥匙**，两只 UUID 相同的盘读同一份库存，复制 UUID 等于复制访问权——生成、绑定和恢复要当正式安全边界设计。

不能直接复用它的类：`createInventory` 是包私有，开发环境也没装 extendedae_plus。要做同类东西得自己实现 SavedData + UUID 绑定 + 跨类型账本 + NBT 序列化。

## 选哪一层

| 需求 | 落点 |
|---|---|
| 一只盘存一种物品/流体，量大到用不完 | 继承 `ECOStorageCellItem`——试过并撤回，单类型闸过不去混装需求 |
| 一只盘混装任意 AEKey，BigInteger 容量 | 照寂静盘写 AE2 `ICellHandler` + SavedData——当前取向 |
| 全局共享一份无限账本，盘只是凭证 | eco 的无限存储域，需要上游开口子给 addon 宿主 |
| 混装 AEKey 且进 eco 的 L9 主机 | **目前没有干净的路**：寂静盘只进 AE2 原生驱动；eco 主机只认 `IECOCellHandler`，那套 card 只支持单 `keyType` |

第三条不是本仓能自己决定的——`ECOInfiniteStorageMember.prepareCell` 硬绑 `ECODriveBlockEntity`，addon 造的宿主不一定进得去域，得先向上游提请求（格式见 `upstream-api-request-format.md`）。

## 为什么不把 addon 的盘混进 eco 的域

看起来省事：`ECOInfiniteStorageDomains.acquire(level, uuid)` 公开，传任意 UUID 就建域，没有"必须来自 eco 迁移流程"的校验；`ECOInfiniteStorageEngine` 也有 `insertBigInteger` / `getAmount`。可以自己造 UUID、写 stack 的 `neoecoae_infinite_domain`，白拿 BigInteger 账本和 SavedData 持久化。2026-12-02 量完后决定不走：

- **账本便宜，挂载才贵**：`acquire` 一行拿到 engine，但 L9 主机凭什么把这只 `MEStorage` 挂进网络、终端凭什么刷新列表？`onCellContentsChanged` 参数写死 `ECOStorageCell`，混域完全不碰这道坎。账本有了、玩家终端看不见，等于解决了一半不重要的问题。
- **挂载一旦解决，账本自己写并不难**：寂静盘那套拆开只是两张 Map 加 NBT 序列化，只依赖 AE2 的 `ICellHandler` 和 MC 的 `SavedData`，都是公开契约。混域反而把命运绑在 `neoecoae_infinite_domain` 这些内部 NBT 键和 `ENGINES` 结构上，eco 改键名我们的盘直接坏。
- **语义错位**：eco 的域是为"多盘共享一份账"设计的，有 `reconcile` 的 roster 对账、restore receipts、重叠量校验，我们的场景是"一只盘自己的库存"，全用不上还得反过来配合它的对账规则。`mountCount` 虚高那类问题正是从这里来的。

唯一值得重新考虑混域的场景是已经决定要 Mixin 挂 provider，那顺手用它的账本能省掉 SavedData 那部分——但必须写清撤销条件：等上游把 `cellContentsChanged` 参数放宽到 `MEStorage`，Mixin 和域接入一起删。为省这点账本代码上 Mixin，不划算。
