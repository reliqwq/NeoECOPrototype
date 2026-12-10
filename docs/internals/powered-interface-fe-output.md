# 两种接口的 FE 输出：白产、只推不收、只方块版有

L1 供能接口（200 AE/t）和盈能超导接口（6000 AE/t）除了被动 AE 发电，还每个 tick 把 FE 推给相邻机器。两档的 FE 速率分别是 **180 FE/t** 和 **4.8k FE/t**（配置 `powered_interface_fe_generation_rate` / `superconductive_fe_generation_rate`，负数按 0）。这是 2026-12-10 加的能力，定位是超前期的免费补能，不是替代真正的 FE 发电设施。两档 FE 的 26 倍差距和两档 AE 发电量的差距（6000/200）一致。

## 为什么是"白产"而不是 AE→FE 转换

玩家在「加 FE」这个方向上先选过 AE→FE 转换（像玩偶充电那样从网络抽 AE 换 FE），最终定成白产。理由：接口本来就是白产 AE 的被动发电机，再叠一层"从 AE 换 FE"会让同一台机器既发 AE 又抽 AE，语义拧巴；直接白产 FE 更符合"纯发电机"的直觉。代价是同一台机器同时白产两种能量，所以默认压到 180 / 4800 FE/t——够给早期机器补能，不动整合包的能源经济。配置无上限，整合包作者要放开随便改。

## 两条实现约束

**不碰 ME 网络。** `serverTick` 只读配置、查相邻 capability、推 FE，完全不调 `getMainNode().getGrid()`。所以没通电、没频道、甚至 ME 网络不存在时 FE 照推——这是白产的直接后果，测试里也不用搭网络。

**满电先排除，不对着满缓冲反复推。** 玩家提的数据能源旧坑：给已经满电的设备每 tick 反复送电，设备吃不下还一直调，白烧 CPU。这里在收集接收方时就加判据 `getEnergyStored() < getMaxEnergyStored()`，满电的面直接不进分摊列表，`receiveEnergy` 一次都不调。6 次 capability 查询还是要做的（得知道对面对不接受），但满电设备不再产生后续开销。GameTest 把解离器灌到 400000 满，验证 `pushFe` 返回 0。

## 只推不收，防两台互刷

关键风险：appflux 的感应卡（induction card）会给 AE2 的 interface 挂 FE 接收面，而我们的方块实体就是 `InterfaceBlockEntity` 的子类。如果我们自己也暴露 `Capabilities.EnergyStorage.BLOCK` 的接收端，两台接口贴在一起就会 A 推 B、B 推 A，凭空产出无限 FE。两道防护：

1. 我们从不给两个 BE 类型注册 `Capabilities.EnergyStorage.BLOCK`（对比 `NeoECOPrototype` 里 dissociator 和 energized chest 是注册了的）。
2. `pushFe` 显式跳过相邻同为 `SimplifyPoweredMEInterfaceBlockEntity` 或 `SimplifySuperconductiveInterfaceBlockEntity` 的方块——两档接口贴在一起也不互推，即便 appflux 给它们挂了接收面。

## 只有方块版有，线缆版没有

tick 挂两个方块类型的 `AEBaseEntityBlock.setBlockEntity(..., ticker)` 上（`ModRegistration`）。线缆版是 AE2 part（`PoweredInterfacePart` / `SuperconductiveInterfacePart`），走 part 的生命周期，没有这个 ticker。指南页中英两版都写明了，别让人以为插在线缆里的那块也发 FE。

## 一套代码，两个速率

两档共用 `InterfaceFeOutput`：节奏、满电过滤、遍历、分摊、互刷防护全在这一处，两个 BE 的 `serverTick` 只差传给它的速率 getter（`poweredInterfaceFePerTick()` / `superconductiveInterfaceFePerTick()`）。新增第三档接口照这个形状接即可，不要复制推送代码。

## 节奏：每 5 tick 扫一次，不是每 tick

一开始是每 tick 都遍历 6 个方向查 capability。玩家担心开销后改成 `FE_SWEEP_TICKS = 5`：每 5 tick 才扫一次，一次推 5 倍预算（速率 × 5），每秒总量不变，但 `getBlockEntity` + `getCapability` 查询降到 1/5。节奏判据 `feSweepDue(gameTime)` 用世界时钟取模，所有接口同步扫。这件事和玩偶充电的 `CHARGE_SWEEP_TICKS = 5` 是同一个套路。

推送逻辑抽成 `pushFe(level, pos, budget)`，和 `serverTick` 分开：`serverTick` 只管节奏和算预算，`pushFe` 管分摊。这样 GameTest 能直接喂一个已知预算，不依赖世界时钟停在哪一 tick。

## 预算怎么分

每次扫描把预算按相邻可接收面的数量均分：`offer = remaining / 剩余接收方数`，最后一个接收方吃掉余数。某个接收方单次 `receiveEnergy` 收不完它的份额时（dissociator 单次上限 8000，而超导接口一次扫 4800×5=24000），在**同一次扫描内继续喂**，直到这份份额落地或它满了才停。这点是 2026-12-10 测出来的：最初对每个接收方只调一次 `receiveEnergy`，结果高档位贴一台 dissociator 只到账 8000，等效 1600 FE/t 而不是 4800。循环是有限界的——预算封顶、返回 0 立即 break、满电的接收方在收集阶段就被排除，和数据能源那种"每 tick 对着满缓冲无限重试"不是一回事。FE 不落地存储——接口本身没有 FE 缓冲，扫一次推出去多少就是多少，相邻没机器就白白不发。

## 怎么验

- JUnit `ServerConfigBeforeLoadedTest.theInterfaceFePayoutsShipAtTheirTierNumbers`：两档默认 180 / 4800、key 默认值与常量一致、未加载配置时读取走默认不抛异常。
- GameTest 两个测试共用 `checkInterfaceFePayout`：`poweredInterfacePushesConfiguredFeToNeighbours` 和 `superconductiveInterfacePushesConfiguredFeToNeighbours`。先验 `feSweepDue` 的节奏；接口贴 dissociator，一次扫描到账速率×5；改配置 1000 下次扫描到账 1000×5（证明现读不缓存）；负数不倒扣接收方；接口自身不暴露 FE 接收面；把 sink 灌满后 `pushFe` 返回 0（满电过滤）。dissociator 默认六面 INPUT，直接能收。
- AE 发电那套 `superconductiveRateComesFromConfig` 与 FE 输出互不干扰——FE 走独立 key，不动 `SUPERCONDUCTIVE_GENERATION_RATE` / `POWERED_INTERFACE_GENERATION_RATE`。
