# 无限存储的三种架构，以及为什么单类型盘走不通

这一页收的是 2026-12-02 量清楚的三套机制。它们名字里都有「无限」，但账本落在哪一层、谁能刷新终端列表、能不能混装 AEKey，完全不是一回事。改存储类内容之前先分清自己在哪一层。

## eco 的无限存储域：网络级 BigInteger 账本

eco 21.3.1-beta2 里 `grid/storage/infinite/` 那一族是网络级账本，不是一只 cell 提供的容量。`ECOInfiniteStorage` 实现 `MEStorage` + `ECOBigIntegerStorage`，有 `insertBigInteger(...)`；`ECOInfiniteStorageEngine` 用 `BigInteger` 算量，`InfiniteStorageAmounts$WideAmount` 负责落盘。

盘要被征召进域，得过 `ECOStorageCells.isEmptyInfiniteCandidate(stack, saveProvider, hostTier, cell)` 五道闸。判据在 `IECOCellHandler.isEmptyInfiniteCandidate` 的 default 体里，逐条是：

1. `cell instanceof IECOStorageMigrationCell`（偏移 0-5）
2. `cell.isInfiniteStorageEligible()`（偏移 15-22）——**接口 default 是 true**，不是 false
3. `cell.getTier().supportsFeature(INFINITE_STORAGE_CELL)`（偏移 25-40）
4. `hostTier.compareTo(cell.getTier()) >= 0`（偏移 43-56）
5. `migrationCell.isEmptyForInfiniteStorage()`（偏移 59-66）

第 3 条再看 `IECOTier.supportsFeature` 的 default：`INFINITE_STORAGE_HOST` 与 `INFINITE_STORAGE_CELL` 都落到同一支——`this == ECOTier.L9`。只有 L9 答 true。

全过之后 `ECOInfiniteStorageMember.prepareCell(level, drive, stack, uuid)` 从 stack 的 NBT 读域 UUID，`ECOInfiniteStorageDomains.acquire(level, uuid)` 拿 `SavedDataInfiniteStorageEngine`，把盘里的量倒进域。**此后盘只是入场券，账在域里**，谁拿到这只 UUID 相同的盘都连到同一份库存。

### 域的生命周期是引用计数，addon 自己负责配对

`acquire` 和 `release` 是一对，操作的是 `ENGINES.get(server).get(uuid)` 里的 `DomainEntry`：

- `acquire(level, uuid)` 用 `computeIfAbsent` 建 `DomainEntry`，然后 `mountCount++`（偏移 39-46）
- `release(server, uuid)` 找到条目、且 `mountCount > 0` 时 `mountCount--`（偏移 32-46）；找不到或已经是 0 就什么也不做
- `mountedHosts(server, uuid)` 读这个计数，`exists(server, uuid)` 还会去 `data/` 下找持久化的域文件

计数减到 0 **不会**删掉 `DomainEntry`，也不会关账本——它只是记「没有宿主还挂着」。真正清全局表的是 `onServerStopped(server)`，一次 `ENGINES.remove(server)`（偏移 0-10）。

所以「生命周期自己管」的意思是：addon 每次 `acquire` 必须记住配对一次 `release`，通常挂在 cell 卸载 / 盘被拔出 / `onChunkUnloaded` / `setRemoved` 这些点上。漏配对的后果不是账丢——账在 SavedData 里——而是 `DomainEntry` 永远留着、`mountedHosts` 虚高，域被当成还挂着。eco 自己的驱动在这几个点都调了 `releaseCellInventory`，接域的第三方必须照做。

我们的自产 / 无限元件一概显式覆写 `isInfiniteStorageEligible() = false`，并且 tier 锁在 `SimplifyTier.L1`，两道闸都过不了——真记账的仓库不该被征召进这张账本。`AGENTS.md` §2 那句「无限元件新钩子不会触发」说的就是这件事。

## eco 的 listing 通知链：为什么第三方 cell 存了也看不见

`ECOStorageCell` 是唯一接进 eco 内容变更链的 cell 实现。它每次改账本会做三件事：

1. `DeferredCellPersistence.neoecoae$onCellContentsChanged(cell)` → 驱动的 `ECOStorageInterfaceTransfer.cellContentsChanged(ECOStorageCell)` → `CombinedStorage.contentsChanged(MEStorage)`，终端据此重新轮询挂载
2. `ECOCellMutationBatch.defer(cell)` 进入延迟写队列
3. `container.saveChanges()` → `cachedCellInventory.persist()` → 落盘

**第 1 条的参数写死 `ECOStorageCell`**，第三方 `IECOStorageCell` 传不进去。这就是 2026-12-02 那个单类型 long 盘「存得进去但取不出来」的根因：它自己实现了 `IECOStorageCell`，`insert` 真记账，但终端列表不知道内容变了。

修法有两条：继承 `ECOStorageCellItem` 用 eco 的账本（试过，能存，但 `ECOStorageCell` 的 `keyType.contains(what)` 把一只盘钉死在单类型上），或者照寂静盘走 AE2 原生 handler。我们最终选了后者——需求是「一只盘混装任意 AEKey」，前者从根上做不到。前者那条线已经全撤，`Long.MAX_VALUE / 2` 字节那套容量口径也随之作废，别再从旧稿里抄。

`ECOStorageCell` 的内容闸是 `keyType.contains(what)`（`acceptsKey`，偏移 0-8），**一个 cell 只认一个 AEKeyType**。单 keyType 的盘装不了「一桶流体加别的」。

## 寂静盘（extendedae_plus）：跨类型 BigInteger 的现成答案

`extendedae_plus:infinity_biginteger_cell`「吞噬万籁的寂静」做到无限类型 + 无限容量，架构在 `extendedae_plus-1.6.3.jar` 里量到：

- `InfinityBigIntegerCellHandler implements appeng.api.storage.cells.ICellHandler`——**纯 AE2 handler，不接 eco 的 cell 系统**，所以没有 `keyType.contains()` 单类型闸
- `InfinityBigIntegerCellInventory implements StorageCell`，账本不在 stack 上：`InfinityStorageManager extends SavedData` 按 `UUID` 索引，**本质是一张外置账本表**——盘上只存 UUID，库存跟着服务端的表走，不跟着盘走。落盘形状是 `infinity_cell_list`，每条 `infinity_cell_uuid` + `infinity_cell_data`（`InfinityDataStorage.serializeNBT`）。`InfinityDataStorage` 用 `Object2LongMap<AEKey>` + `Object2ObjectMap<AEKey, BigInteger>` 记账
- jar 里没有 sqlite / jdbc / h2 / leveldb 任何依赖，所以不是真数据库——但设计上就是「盘当钥匙、账在集中表」那一路，跟 eco 无限域同形，只是没有多盘对账那一套
- 它走 AE2 原生 `ICellHandler`，**进的是 AE2 自己的驱动器，不是 eco 的 L9 主机**。2026-12-02 量清了这一点：eco 驱动 `mountInventories`（偏移 37-41）只调 `getCellInventory()` → `ECOStorageCells.getCellInventory()`，那只遍历 `IECOCellHandler` 数组；`canInsertStorageCell` 同样只问 `ECOStorageCells.isCellHandled`。eco 里唯一的 AE2 桥是 `ECOCreativeCell$Handler`，它委托 `appeng.me.cells.CreativeCellHandler` 并包成 `ECOCreativeCell`——**只认 creative cell，不认一般 `ICellHandler`**。寂静盘既不是 creative cell 也没有 eco handler 或 eco mixin，所以进不了 eco 主机；指南里说的「终极 ME 存储磁盘」指 AE2 网络，不是 eco 多方块

它的「数据安全」指令 `/eap give_infinity_disks` 是 UUID 丢失后的保底：从 SavedData 按 UUID 复制一份盘出来。这同时说明了外置账本的一个后果——**UUID 就是钥匙**，两只 UUID 相同的盘读同一份库存，复制 UUID 等于复制访问权。实现同类东西时要把 UUID 生成、绑定和恢复当成正式的安全边界来设计，不能只是随手存个随机值。

**不能直接复用它的类**：`createInventory` 是包私有，开发环境也没装 extendedae_plus。要做同类东西得自己实现 SavedData + UUID 绑定 + 跨类型账本 + NBT 序列化。

## 选哪一层

| 需求 | 落点 |
|---|---|
| 一只盘存一种物品/流体，量大到用不完 | 继承 `ECOStorageCellItem`——试过并撤回，单类型闸过不去混装需求 |
| 一只盘混装任意 AEKey，BigInteger 容量 | 照寂静盘写 AE2 `ICellHandler` + SavedData——当前取向 |
| 全局共享一份无限账本，盘只是凭证 | eco 的无限存储域，需要上游开口子给 addon 宿主 |
| 混装 AEKey 且进 eco 的 L9 主机 | **目前没有干净的路**：寂静盘架构只进 AE2 原生驱动；eco 主机只认 `IECOCellHandler`，而那套 card 只支持单 `keyType` |

第三条不是本仓能自己决定的——`ECOInfiniteStorageMember.prepareCell` 硬绑 `ECODriveBlockEntity`，addon 造的宿主不一定进得去域。要走这条得先向上游提请求，按 `docs/internals/upstream-api-request-format.md` 的五段写。

### 为什么不建议把 addon 的盘混进 eco 的域

有一条看起来很省事的路：`ECOInfiniteStorageDomains.acquire(level, uuid)` 是公开的，传任意 UUID 就 `computeIfAbsent` 建域，没有任何「必须来自 eco 迁移流程」的校验；`ECOInfiniteStorageEngine` 也是公开接口，有 `insertBigInteger` 和 `getAmount`。于是可以自己造 UUID、写 stack 的 `neoecoae_infinite_domain`，白拿 BigInteger 账本和 SavedData 持久化。2026-12-02 量完后决定不走这条，理由如下。

**账本便宜，挂载才贵。** `acquire` 一行拿到 engine，但拿到之后 L9 主机凭什么把这只 `MEStorage` 挂进网络、终端凭什么刷新列表？`DeferredCellPersistence.neoecoae$onCellContentsChanged` 的参数写死 `ECOStorageCell`，混域完全不碰这道坎。账本有了、玩家终端里还是看不见，等于解决了一半不重要的问题。

**挂载一旦解决，账本自己写并不难。** 寂静盘那套拆开只是 `Object2LongMap<AEKey>` 加 `Object2ObjectMap<AEKey, BigInteger>` 加一份 NBT 序列化，UUID 存 stack 上。它只依赖 AE2 的 `ICellHandler` 和 MC 的 `SavedData`，都是公开契约。混域反而把命运绑在 `neoecoae_infinite_domain` 这些内部 NBT 键和 `ENGINES` 结构上——eco 改了键名或表结构，我们的盘直接坏；自己的 SavedData 出问题能自己修。

**语义错位。** eco 那个域是为「多盘共享一份账」设计的，所以才有 `reconcile` 那套 roster 对账、restore receipts、重叠量校验。我们的场景是「一只盘自己的库存」，这些全用不上，还得反过来配合它的对账规则。`mountCount` 虚高那类问题正是从这里来的：`acquire` 每次 `mountCount++`、`release` 每次减一、归零也不删条目，只有 `onServerStopped` 一次 `ENGINES.remove(server)` 清表。漏配对的后果不是账丢（账在 SavedData 里），而是域被永远当成还挂着。eco 自己的驱动在 `onChunkUnloaded` / `setRemoved` 都调了 `releaseCellInventory`，接域的第三方得照做——又是一份必须记住的配对义务。

唯一值得重新考虑混域的场景是：已经决定要 Mixin 挂 provider 了，那顺手用它的账本能省掉 SavedData 那部分。但那样必须写清撤销条件——等上游把 `cellContentsChanged` 的参数放宽到 `MEStorage`，Mixin 和域接入一起删。为省这点账本代码上 Mixin，不划算。
