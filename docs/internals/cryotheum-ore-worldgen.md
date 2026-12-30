# 末地天外寒冰矿的自然生成

`neoecoprototype:end_cryotheum_ore` 在末地石里自然生成，走 `ConfigGatedOreFeature`（原版 `OreFeature` 加一层维度配置闸），`cryotheum_ore.dimensions` 默认 `["minecraft:the_end"]`，配成空表就能整条关掉，不必动数据包。另一只 `sky_stone_cryotheum_ore` 只在彗星岩体里出现，没有 placed feature，别给它重新挂自然生成。

权重照上游 eco 的末地小矿带（`neoecoae:ore_tungsten_small` / `ore_aluminum_small`）定：`count = 10`、`trapezoid 10–70`，单团块 `size = 6`、暴露丢弃率 `0.5`，挂在五个末地群系（`the_end`、`end_highlands`、`end_midlands`、`small_end_islands`、`end_barrens`）的 `underground_ores` 步。

之前照抄的是大矿带 `ore_tungsten`（`count = 60`、`size = 9`、`discard = 0.0`、`trapezoid 60–256`），实机末地几乎看不到矿。原因在 `TrapezoidHeight.sample`：`plateau = 0` 时是 `60 + rand(0..98) + rand(0..98)` 的三角分布，峰值落在 Y=158，而末地主岛地表只有 Y≈64、外岛更低到 Y≈40。按真实公式采样 20 万次，Y≤64 的命中率是 0.152%，每区块 60 次尝试平均只有 0.09 个矿脉原点落在末地石里，再乘 0.5 空气暴露丢弃基本等于不出矿；Y≤40 更是 0。eco 自己能出矿是因为同时挂了 `_small`（10–70），在主岛命中率 97.8%、外岛 51.6%，大矿带只补高地。只抄大矿带漏掉小矿带，是这次「末地没矿」真正的生成侧根因。

改到 10–70 / count 10 后，每区块约 9.8 个矿脉原点落进主岛末地石、`size = 6` 加 0.5 丢弃率把单团压短并削掉露头块，量级和 eco 铝/钨小矿相当且不会连成大片。原先的 `count = 1 / size = 4 / uniform 30–100` 只挂 `end_highlands`，同样一区块几乎见不到矿。

群系挂载也跟钨矿对齐到那五个，凡能挖到末地石的地方都能碰到；`ConfigGatedOreFeature` 只按维度闸，不按群系闸，所以 `cryotheum_ore_end.json` 就是唯一的群系入口。`OreFeature` 的 `size` 同时决定一次放置的球串长度和球半径上限（1.21.1 源码里半径是 `((sin(πf)+1) * (random * size / 16) + 1) / 2`），调它比调 `count` 更直接地影响矿脉连不连片。

配置侧还有两处和存档绑在一起，容易和上面这条混在一起：NeoForge 不会替已有 `config/neoecoprototype-server.toml` 套新默认值，从 1.5.9 升上来的存档里 `cryotheum_ore.dimensions = []`、`cryotheum_meteorite.enabled = false` 会原样留着把生成整条关掉；另外已生成过的末地区块不会因改配置或改数据包补矿，必须去新区域找。没有做老配置自动迁移，因为磁盘上 `[]` 分不清是 1.5.9 的旧默认还是玩家主动关掉，自动改会覆盖玩家意图，只能在更新日志里写明。

判据在 `NeoECOPrototypeGameTests` 的 `cryotheum_ore_gate` 与 `cryotheum_ore_data` 批次：前者卡默认维度含 `minecraft:the_end` 且彗星也默认开启；后者卡五个群系都真的在 `underground_ores` 请求了这只矿、`count = 10`、`size = 6`、`discard = 0.5`，并直接从注册表解码 `PlacedFeature` 的 `HeightRangePlacement` 采样 20000 次，卡 Y≤64 命中率 ≥ 6000 与每区块 ≥ 5 个落进主岛末地石的矿脉原点——把高度改回 60–256 会精确红在这里。另有一条真实 `OreFeature.place` 断言卡解码后的 `OreConfiguration` 确实能替换末地石。

两只矿石的标签在方块与物品两侧对称：`#c:ores/cryotheum` 收 `end_cryotheum_ore` 和 `sky_stone_cryotheum_ore`，两侧 `#c:ores` 都嵌套 `"#c:ores/cryotheum"`；方块侧另进 `#minecraft:mineable/pickaxe` 与 `#minecraft:needs_stone_tool`。上游 eco 的钨矿、铝矿都是 block/item 双侧给 `c:ores/*`，只做方块侧会让按 `#c:ores` 物品标签认矿的机械和 JEI 在玩家手里认不出这两只矿。`cryotheum_ore_data` 也锁了这四张标签的内容。
