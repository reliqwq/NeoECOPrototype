# 彗星结构与尾部晶体分布

`CryotheumMeteoriteStructure.MeteoritePiece` 自己生成整颗彗星，不挂 AE2 的陨石：AE2 那颗是代码里硬搭的，要往里塞方块就得连它的方块实体设置一起抄，上游一改就断。结构由 `worldgen/structure/cryotheum_meteorite.json` 和 `structure_set` 定位，默认开关 `CRYOTHEUM_METEORITE_ENABLED_DEFAULT = true`，在区块生成时读取 `NeoECOPrototypeServerConfig.CRYOTHEUM_METEORITE_ENABLED`；配成 `false` 会停止新陨石生成，已生成的区块不会补生成也不会消失。中心空腔里那块 `METEORITE_CORE` 是解离配方的唯一输入，放在 `postProcess` 最后一步，避免被后面任何 pass 盖掉。

彗星悬在 `small_end_islands` 的虚空里，原本结构 JSON 的 `spawn_overrides` 是空表，于是群系默认刷怪表把末影人铺满了天石和冰壳。现在给 `monster` 类加一条 `bounding_box: "full"`、`spawns: []` 的覆盖：原版 `ChunkGenerator.getMobsAt` 在 `getAllStructuresAt(pos)` 命中结构包围盒且该类别有 override 时直接返回 `spawns()`，不再回退群系表，所以结构范围内不自然刷出末影人（也不会刷其它怪物）。这是纯数据、零每 tick 开销；已有实体不受影响，刷怪蛋/刷怪笼也不受影响。`cryotheumMeteoriteIsRegisteredAndLoaded` 断言运行时结构对象确实带这条空 `monster` 覆盖。

## 陨石头的体量与矿脉

结构 JSON 里 `radius = 10`（codec 上限 10，再大得同时放宽 `CryotheumMeteoriteStructure.CODEC` 的 `intRange(3, 10)`）。原先半径 9 的岩体约 4278 格，外面裹着按 0.5 均匀撒点的 4 格冰晕约 1894 格，加上朝尾面 33.5% 的结霜，亮冰和暗天石几乎等量；天石在末地黑背景下几乎隐身，远看头部就成了「一团有洞的散冰」，这就是实机截图里显得单薄的原因。冰本来就该完整包住陨石，所以不能把冰晕削薄，而是把贴近岩壳的冰做成连续冰壳：

- 参考图里彗星头部的柔和感来自「致密圆核逐层化开」，不是一层硬壳切齐。现在 `comaChance` 按 `COMA_DENSITY * (1 - depth / span)^COMA_FADE_POWER` 算放置概率（0.96、1.4），其中 `span = COMA_LEAD_SPAN + (COMA_SHELL - COMA_LEAD_SPAN) * (0.5 + 0.5 * facing)`，`facing = clamp(tail.along / radius, -1, 1)`，`COMA_LEAD_SPAN = 4.5`、`COMA_SHELL = 7`。贴岩壳正贴处 0.96、首层实际落在 0.72–0.96，保证连续包裹又留下让暗天石透出来的细缝；朝前潜行的一面 span 4.5、朝尾的一面 span 7 接进尾巴。半径 10 时冰晕约 5640 格（朝前 2370、朝尾 3250），逐层量是 1649 / 1470 / 1113 / 794 / 403 / 161 / 29，一层层匀开而不是在第 4 格断掉。
- 材质同样往外变柔：depth < 0.8 走 `frostOf`（20% 冰、25% 打包冰、55% 蓝冰），0.8–2.5 混一半打包冰与一半普通冰，再往外只剩普通透明冰；外层稀疏部分也是普通冰，所以远看是浅色彗发包着深色石核。原先四周均匀 4 格厚（3520 格）会把暗天石糊成一整颗蓝球，收成 2.2/4 又太硬。
- 这里还修掉一个实机可见的坑：`placeComa` 原本只判 `isEmptyBlock` 和外壳边界，没有排除 `insideRock`，而中心 3×3 房间是空心的，负的 `depth` 让概率 > 1，结果整间房被实心冰填满，玩家挖到核心时四周全是冰壁（13:48 截图）。现在 `comaChance` 对岩体内部直接返回 0，母岩地板、晶芽和陨石核心所在的空腔保持敞空。
- 冰壳内两层用 `frostOf`（20% 冰、25% 打包冰、55% 蓝冰）做出深浅层次，外层稀疏部分仍用普通冰，读起来是「冻住的壳 + 化开的彗发」，不是均匀冰沙。`placeComa` 只填 `isEmptyBlock`，不会盖掉岩体、尾巴或核心。
- `CAP_WIDTH_FACTOR` 保持 0.8，朝尾面约 31.5% 结霜，让冰壳和尾巴连成一体。
- 判据在 `MeteoriteGenerationTest`：`comaNeverFillsTheHollowCentreRoom` 与 `theIceMantleWrapsContinuouslyAndThickensTowardTheTail` 分别卡住中心空腔不被误填、第一层连续、朝尾冰量至少比朝前多 30%、外层多 10%，以及 7 层冰量逐层单调递减且第 5、6 层仍有实量（柔和轮廓，防退回硬壳）。

矿种上原先 `stateFor` 按 `band` 阈值分出钨矿、铝矿、天石版寒冰矿、末地石版寒冰矿四种，实测 40 个随机中心内部 39% 是矿，像 ores bag。现在只留 `SKY_STONE_CRYOTHEUM_ORE_BLOCK`，慢带 `band < -0.9` 决定区域，低频 `grain = sin(dx*1.15 + dy*0.85 + cx*0.07) + cos(dz*1.05 - dy*0.75 + cz*0.09) > -0.15` 把矿带切成较大矿脉：半径 10 下约 15% 内部为矿、约 21 条矿脉、平均 41 格（原来高频颗粒是 12.9%、平均 8.7 格），蓝矿成片嵌在暗天石里，不靠冰晕撑存在感。`isSkin` 保证最外一层和中心房间墙壁都是纯天石，矿石不外露；`surfaceFrostAt` 只在朝尾那一面把岩石外壳换成冰，不动矿点。

## 尾部的收敛与三种水晶块

尾巴是一条 15° 仰角的投影锥（`TAIL_SINE = 0.2588190451`），从陨石表面往外 `TAIL_PAST_HEAD = 108` 格，基宽 `TAIL_BASE_FACTOR * tail.headExtent(radius)`，外面套 3 层稀疏冰晕（`ENVELOPE_STEP = 0.45`、`ENVELOPE_THINNING = 0.45`）。四个水平朝向由 `Mth.getSeed(center) + SALT_DIRECTION` 决定；所有位置判定都用 `Mth.getSeed(pos) + salt`，因为结构按区块逐块写入，共用随机流会让同一个格子在不同区块里得出不同结果。

旧尾巴的矿块只有两种：根部 `along < start` 的 `neoecoae:energized_crystal_block`，和尖端 `fade <= 0.4` 时 50% 的 `ae2:quartz_block`；中段全是冰。头部连到尾巴的那一段靠 `ROOT_DENSITY = 0.175` 填盈能水晶块，量出来根部一大团，尖端零星一点石英。收敛由两层控制：锥宽 `base * fade` 线性收窄，密度 `FROST_DENSITY * fade^1.6` 快速衰减。

现在要的是「水晶少一点、补上格力特水晶块、格力特多且靠近陨石、收敛慢一点」，所以：

- 锥宽改成 `base * pow(fade, TAIL_TAPER_POWER)`，`TAIL_TAPER_POWER = 0.65`（< 1，越靠尾端越晚收细）；密度衰减指数 `FROST_FADE_POWER` 从 1.6 降到 0.9，`FROST_DENSITY` 从 0.35 降到 0.25，`TIP_DENSITY_FLOOR` 从 0.2 降到 0.12，`ROOT_DENSITY` 从 0.175 降到 0.07。
- `tailBlock` 不再按 `fade <= TIP_FADE` 硬切材料，而是在冰核里按 `CRYSTAL_SHARE * pow(fade, CRYSTAL_FADE_POWER)`（0.04，指数 0.8）稀疏嵌水晶块，其余走 `frostOf`（20% 冰、25% 打包冰、55% 蓝冰）。
- `tailCrystal` 负责三种水晶块的配比：`grette = 0.05 + (0.72 - 0.05) * fade`，`energized = 0.22`，余下是 `ae2:quartz_block`。`fade` 从陨石旁的 1 降到尾尖的 0，所以格力特在根部占约 72%、尾尖只剩 5%，赛特斯石英反过来从 6% 升到 73%，盈能赛特斯恒定 22%。根部连接段直接调 `tailCrystal(rolls, 1.0)`，也以格力特为主，不再是一整团盈能水晶。

两套参数在 `.workbuddy/tail_stats_1228.py` 里按 2 个随机彗心量过：旧版（半径 9）水晶块 303 个（盈能 207、赛特斯 96、格力特 0），新版（半径 10）267 个（格力特 170、盈能 60、赛特斯 37），总数少约 12%，格力特占 64% 且其中 148 个落在最靠近陨石的四分之一段；冰块 9497 对旧版 7991，尾巴整体因为锥宽收得慢、头也变大而更修长。参数不是照眼睛拍的，改权重时先跑这个统计再落代码。

`GRETTE_CRYSTAL_BLOCK` 直接取 `ModRegistration` 的 Supplier，与 `SKY_STONE_CRYOTHEUM_ORE_BLOCK`、`METEORITE_CORE` 同口径；`energized_crystal_block` 和 `quartz_block` 仍走 `state(namespace, path, fallback)` 查注册表，依赖缺失时退回末地石/蓝冰，不让结构生成崩掉。

## 陨石核心的硬度与工具等级

陨石核心现在需要钻石镐才会掉落：从 `needs_stone_tool.json` 移出、加进 `data/minecraft/tags/block/needs_diamond_tool.json`，`mineable/pickaxe.json` 保留。原版黑曜石也只在钻石档那一个标签里，两处都列会让「只有钻石档」在标签上失真。标签文件按同路径合并且不写 `replace`，原版成员照旧。后来无线通讯核心（`subsystem_channel_module`）按黑曜石同款挖掘参数也进了同一份钻石档标签，见 [wireless-module-ui.md](wireless-module-ui.md)。

`ModRegistration.METEORITE_CORE` 的 `strength` 从 4.0 / 12.0 改到 200.0 / 2400.0：200.0 是黑曜石 50.0 的四倍，用同一把镐挖就是四倍时间；2400.0 是黑曜石 1200.0 的两倍，所以陨石核心既挖得慢也炸不掉（原先 12.0 连石头都不如，末地水晶或凋灵一炸就没，配方唯一输入会被顺手清掉）。`everyPlacedBlockIsStonePickaxeGated` 原先断言「本模组没有任何方块高于石镐」，现在加了 `DIAMOND_GATED_BLOCKS` 例外并把断言收紧成：钻石档恰好是 `DIAMOND_GATED_BLOCKS` 列出的集合，成员运行时 `BlockTags.NEEDS_DIAMOND_TOOL` 与 `requiresCorrectToolForDrops()` 都为真；陨石核心的 `getDestroySpeed` 对黑曜石之比是 4.0、`getExplosionResistance` 是 2.0，无线通讯核心两项都与黑曜石相等。

核心默认发光 6（`lightLevel(state -> 6)`），让它在末地空腔里能直接被看见。这个数刻意压在下面两条方块光判据之下：原版结冰要方块光 `< 10`，普通冰 `randomTick` 化水要方块光 `> 11 - lightBlock`（冰的 lightBlock 为 1，即 `> 10`），所以核心自身和紧邻的 5 格光都不会把极寒场的冰化掉。`meteoriteCoreLandsAtTheCometCentre` 里钉住 `getLightEmission() == 6`。

## 陨石核心的极寒场

按设定陨石核心是极寒的，靠近就该冻伤、旁边的水就该结冰。原版这两件事都不是「温度场」，`MeteoriteColdField` 照着真实机制绕开了它们在末地不生效的原因。

原版水结冰走 `ServerLevel#tickPrecipitation`：每个随机刻列里只有 `random.nextInt(48) == 0` 才抽一次，取 `MOTION_BLOCKING` 高度图最高遮挡物的下面一格，问 `Biome#shouldFreeze`。后者要同时满足温度 `< 0.15`（`warmEnoughToRain` 的反面）、Y 在可建造高度内、方块光 `< 10`、方块是 `LiquidBlock` 且流体是 `Fluids.WATER`，默认还要四周**不全是水**才冻；通过才 `setBlockAndUpdate(pos, Blocks.ICE)`。末地没有降水、生物群系也不冷，深水更会被四面环水的条件挡掉，所以彗星附近靠原版永远不会结冰。普通冰还会在 `IceBlock#randomTick` 里因方块光 `> 11 - lightBlock` 化成水，旁边点个火把就化。

冻伤也不是药效，1.21.1 的 `MobEffects` 里没有冻结。`Entity#setTicksFrozen` 管一个计数器，`LivingEntity#tick` 每刻把不在细雪里的计数 `-2`，到 `getTicksRequiredToFreeze()`（140）才在 `tickCount % 40 == 0` 打 1 点 `damageSources().freeze()`；屏幕霜花和 `-0.05 * getPercentFrozen()` 减速都读同一个计数器，而 `setTicksFrozen` 本身**不封顶**。

`MeteoriteColdField.onPlayerTick` 挂在 `PlayerTickEvent.Post`（NeoForge 在 `Player#tick()` 尾部发布），判据是 `Player` 且非客户端侧，全从玩家当前位置找核心，不缓存核心坐标、不按世界/维度留静态状态。判据特意不写 `ServerPlayer`：`GameTestHelper#makeMockPlayer` 造的是匿名 `Player` 子类而不是 `ServerPlayer`，用 `ServerPlayer` 会让测试全部静默早退，量不到任何效果。默认 `freeze_radius = 3`、`ice_radius = 6`、`cold_field_enabled = true`，都在 `NeoECOPrototypeServerConfig` 的 `cryotheum_meteorite` 分组里现读：

- 3 格内把 `ticksFrozen` 顶到 `required + 2`。多给 2 是为了让下一刻原版先减 2 仍落在 140 上，霜条满格、减速生效、每 40 刻 1 点冻伤照常走原版，不再另起一套伤害时钟。进入时若计数还不到 140，立刻补 1 点 `damageSources().freeze()`，不用等最多 2 秒的 40 刻边界；此后计数已满，不会每 tick 重复扣血。离开后按原版每刻 -2 自然退霜。
- 每 10 tick 以核心为中心扫球形冰半径，把 `Blocks.WATER` 换成 3 格内 `BLUE_ICE`、3–6 格 `PACKED_ICE`。这两种冰都不是 `IceBlock` 子类，没有光照融化的 `randomTick`，火把烤不化，挖掉也不会变回水；成员身上有 `LivingEntity` 的水格跳过，免得玩家泡在水里时脚下的水结冰把人封住窒息。
- 冻伤只针对玩家，半径按方块中心的球形距离算（`dx² + dy² + dz² <= r²`）。`nearestCore` 先扫切比雪夫盒再按距离过滤，3 格扫描每 tick 343 格，6 格水扫描分摊到每 10 tick，不做全服实体或全服方块遍历。

判据在 `NeoECOPrototypeGameTests` 的 `meteorite_cold_field` 批次：`meteoriteCoreFreezesPlayerWithinThreeBlocks` 确认 3 格内满霜且进寒区立刻掉 1 点、同处再 tick 不叠加、5 格外不受影响（mock player 默认无敌，测试里显式关掉 `getAbilities().invulnerable` 才能量到伤害）；`meteoriteCoreFreezesNearbyWaterSolid` 确认 2 格水变蓝冰、4 格变打包冰、8 格仍是水。

## 「寒星掠影」成就

`data/neoecoprototype/advancement/meteorite_sighting.json`，中文「寒星掠影 / 连时间也被冻结」，英文 "A Comet in the Dark / Even time was frozen"，图标 `meteorite_core`，`goal` 框、`hidden: true`、弹窗但不往聊天刷。parent 挂 `neoecoprototype:root`（拿到绿晶晶格）：能进末地找彗星的玩家基本都过了绿晶开局，这条顺着自家成就树走，不另挂原版 `minecraft:end/root`。隐藏起来是为了让第一次靠近时的弹窗本身成为发现，成就页不提前剧透末地有这颗彗星。

判据用 `minecraft:impossible` + criterion `easter_egg`，由 `MeteoriteColdField.awardSighting(Player)` 发。授予点搭在极寒场已有的两条扫描上——3 格冻伤判据命中和每 10 tick 的 6 格结冰扫描命中，所以玩家走到水开始结冰的距离就弹窗，不用为「靠近判定」再起一次十几格半径的全遍历。是否发过靠 `getOrStartProgress(holder).isDone()` 自判，不留 per-player 静态集合；只有真 `ServerPlayer` 带 `PlayerAdvancements`，GameTest 的 mock player 会跳过这条。`meteoriteCoreAwardsSightingAdvancementOnce` 用 `placeAdvancementProbePlayer` 造真 `ServerPlayer` 探针，同时拿 12 格外的探针做控制组，确认成就不会在寒区外乱发、进寒区发一次且不重复。
