# 末地天外寒冰矿的自然生成

`neoecoprototype:end_cryotheum_ore` 在末地石里自然生成，走 `ConfigGatedOreFeature`（原版 `OreFeature` 加一层维度配置闸），`cryotheum_ore.dimensions` 默认 `["minecraft:the_end"]`，配成空表就能整条关掉，不必动数据包。另一只 `sky_stone_cryotheum_ore` 只在彗星岩体里出现，没有 placed feature，别给它重新挂自然生成。

权重照上游 eco 自己的末地钨矿（`neoecoae:ore_tungsten`）定。钨矿的配置是 `count = 60`、`size = 9`、`discard_chance_on_air_exposure = 0.0`，高度 `trapezoid 60–256`，挂在五个末地群系（`the_end`、`end_highlands`、`end_midlands`、`small_end_islands`、`end_barrens`）的 `underground_ores` 步。钨矿在末地石里属于常见矿，直接照抄会让寒冰矿连成一长条矿缝，所以保留它的 `count = 60` 和高度带作为同等权重，把单团块 `size` 从 9 收到 6，再把暴露在空气处的丢弃率从 0 提到 0.5：每区块的尝试次数一样，但每次生成的球串更短、露头的块更多被丢掉，连续成片的情况明显少下来。原先的 `count = 1 / size = 4 / uniform 30–100` 只挂 `end_highlands`，一区块实际上几乎见不到矿。

群系挂载也跟钨矿对齐到那五个，凡能挖到末地石的地方都能碰到；`ConfigGatedOreFeature` 只按维度闸，不按群系闸，所以 `cryotheum_ore_end.json` 就是唯一的群系入口。`OreFeature` 的 `size` 同时决定一次放置的球串长度和球半径上限（1.21.1 源码里半径是 `((sin(πf)+1) * (random * size / 16) + 1) / 2`），调它比调 `count` 更直接地影响矿脉连不连片。

开发环境的 `run/config/neoecoprototype-server.toml` 里 `dimensions` 也已从 `[]` 改成 `["minecraft:the_end"]`，旧配置不会覆盖新默认值的问题在这里不会绊住实机验证。判据在 `NeoECOPrototypeGameTests` 的 `cryotheum_ore_gate` 与 `cryotheum_ore_data` 批次：前者卡默认维度含 `minecraft:the_end` 且彗星也默认开启，后者卡五个群系都真的在 `underground_ores` 请求了这只矿，以及 `count = 60`、`size = 6`、`discard = 0.5` 这三个数值。

两只矿石的标签在方块与物品两侧对称：`#c:ores/cryotheum` 收 `end_cryotheum_ore` 和 `sky_stone_cryotheum_ore`，两侧 `#c:ores` 都嵌套 `"#c:ores/cryotheum"`；方块侧另进 `#minecraft:mineable/pickaxe` 与 `#minecraft:needs_stone_tool`。上游 eco 的钨矿、铝矿都是 block/item 双侧给 `c:ores/*`，只做方块侧会让按 `#c:ores` 物品标签认矿的机械和 JEI 在玩家手里认不出这两只矿。`cryotheum_ore_data` 也锁了这四张标签的内容。
