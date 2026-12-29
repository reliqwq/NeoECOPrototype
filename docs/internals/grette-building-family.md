# 格里特版 AE2 建筑族

这族方块是按 AE2 赛特斯石英建筑链的造型、配我们自己的格里特色板做的，不转成 `ae2:quartz_block`。起因很直接：用户想要的是「形如 `ae2:quartz_pillar_wall`、但是格里特版本」的建材，换色和造型都在自己的命名空间下，跟 AE2 石英各走各的。上一轮试过的 `1 格里特水晶块 → 1 ae2:quartz_block` 桥接配方已经撤掉，`grettePillarFamilyHasFullCraftingChain` 里还专门锁了它不存在。

对齐 AE2 的六大族，每族主块加台阶、楼梯、墙，一共 24 个方块，全部进创造栏：

| 族 | 主块 | 台阶 / 楼梯 / 墙 | AE2 对应 |
|---|---|---|---|
| 原块 | `grette_crystal_block` | `grette_crystal_slab` / `_stairs` / `_wall` | `quartz_block` 族 |
| 切制 | `grette_cut_crystal_block` | `grette_cut_crystal_slab` / `_stairs` / `_wall` | `cut_quartz_block` 族 |
| 竖棱柱 | `grette_pillar` | `grette_pillar_slab` / `_stairs` / `_wall` | `quartz_pillar` 族 |
| 砖 | `grette_crystal_bricks` | `grette_crystal_brick_slab` / `_stairs` / `_wall` | `quartz_bricks` 族 |
| 雕纹 | `grette_chiseled_crystal_block` | `grette_chiseled_crystal_slab` / `_stairs` / `_wall` | `chiseled_quartz_block` 族 |
| 光滑 | `grette_smooth_crystal_block` | `grette_smooth_crystal_slab` / `_stairs` / `_wall` | `smooth_quartz_block` 族 |

49 条配方里，普通水晶块切成切制块，切制块再切出柱、砖或雕纹块，进熔炉则烧成光滑块。工作台上，3 块做 6 个台阶，6 块做 4 个楼梯或 6 堵墙；切石机每块出 2 个台阶、1 个楼梯或 1 堵墙。砖、雕纹、光滑块都能拆回 4 颗格里特水晶。楼梯的 40 个状态和墙的 9 个 multipart 分支来自 AE2 19.2.17 的 `quartz_stairs` / `quartz_pillar_wall`，模型路径换成了本模组的，运行时只用原版模板，不需要 Athena。

## 光滑、切制和雕纹共用一张底稿

原先九张加工面直接替换了 AE2 的色板。第一回按亮度拉伸，切制块平均亮度 147.7，比原块的 120.0 亮了一截；按原块同坐标取色压到 120.3，灰蓝阴影又连成片。旧切制面有 191/256 格都挤在三个中间色上，把这三档改成邻近的青蓝，比追着平均亮度调有效。

光滑块最后定在用户手改的 AE2 改编底稿上（`贴图工作区/最新内容/平滑花纹.png` 裁左上 16×16）：`#1C8CB3` 81 格、`#2297BE` 121 格、`#39ACCD` 46 格、`#60CBDF` 8 格，斜向双亮带沿用 AE2 19.2.17 `smooth_quartz_block.png` 的节奏。上一轮的 A 版雾面冰晶是空白 16×16 上排的 `#1C8CB3` 34 格、`#2297BE` 189 格、`#2DA5CB` 33 格（`frost_a.py`），已不再进 jar。`贴图工作区/格力特建筑族_2026-12-28/build_final_family.py` 用这张新底稿重算全族：切制面只换最外圈 60 格，左上亮、右下暗，中间 14×14 和光滑块逐格相同；雕纹双帧是把 `雕纹_A雾面冰晶/dark_overlay.png` 和 `bright_overlay.png` 叠到新底稿上。裸底、倒角、刻槽都在出图时合成，模型没叠第二层，所以换底必须整族重跑，只覆盖光滑一张会让切制和雕纹露出旧底。

旧雕纹参考面有 79 格暗槽、59 段右缘反光。C 稿按手绘轮廓重新分了 68 格暗槽，亮稿的 `edge.png` 沿右缘放 30 格 `#55C2D9` 和 22 格 `#96E2E9`，不是沿槽四周描一圈。暗稿只有 28 格反光，另外 160 格露出雾面。静态的 `grette_chiseled_crystal_block_side.png` 直接取动画第 0 帧，左三列、右两列跟光滑面完全相同。整块的 `grette_chiseled_crystal_block_side_pulse.png` 为 16×32，上暗下亮。

两帧都沿用 C 稿的 68 格刻槽。暗帧直接叠 `C_overlay.png`；亮帧叠 `groove.png` 和 `edge.png`，再补《新的.png》手调的 6 格晶核。坐标从左上角 0 起算，最亮一格在 (8, 7)。这 6 格是亮稿相对双色亮边试稿的差异，不能拿双色亮边试稿作暗帧，否则只有晶核在动。换底前后，明暗两帧之间发生变化的仍是同一组 78 格。`.png.mcmeta` 开 `interpolate`，32 刻一帧，64 刻往返。

整块、上下半台阶、双台阶和三种楼梯模型（直、内角、外角，共五种形状）都用切制端面。台阶和楼梯的八份方块、物品模型只改 `top` 和 `bottom`，`side` 仍指向静态侧纹；墙的四个模板只有 `wall` 一个槽，连柱头都取这张静态图。`grette_chiseled_crystal_slab_double` 单独用 `cube_bottom_top`，不继承会动的整块。原来拿来做端面的两张连接侧纹已移回贴图工作区。

`GretteBuildingArtworkTest` 直接开打出来的 jar，逐像素比切制的内外圈、静态侧纹和动画暗帧，再读动画节奏、12 份变体模型及两份许可文件。换图前的三项失败分别指向 (0, 0) 仍是旧底、变体顶底仍绑连接侧纹、jar 缺 `LICENSE`。光查源文件无法发现第三种错误。

`gen_grette_building.py` 最初只从 AE2 换色生成砖和柱的四张静态图。后来 `build_frosted_family.py` 把这四张改成错位砖缝（上下两层错开 8 格）与竖棱柱（暗槽在 x=2、5、10、13），原放在 `建材_A版/格里特_砖与竖纹柱_可选试用.zip` 里。定稿时砖和柱身直接取试稿落地；整柱沿轴的两个端面按老规矩跟切制块走，所以 `grette_pillar_{top,bottom}.png` 用的是换底后的新切制面，柱台阶和楼梯仍保留自己的 `_top`、`_bottom`。试用包不进 jar，`GretteBuildingArtworkTest.releaseIncludesTheActualLicensesAndNoHandoffPack` 会查 jar 里没有 `.zip`。

## 光滑面放到墙上怎么看

原块 `grette_crystal_block.png` 有 14 色，外框和晶面不能放在一起取样。按左上角从 0 算，中心 `x=5…10, y=5…10` 这 36 格只有六色：`#0F7EA6` 2 格、`#2DA5CB` 7 格、`#56C6DA` 1 格、`#68CEDE` 16 格、`#AFF0EE` 6 格、`#CAF0F5` 4 格。最亮四格是 (5,5) 起向右三格、向下一格的折角。A 版光滑面最亮只到 `#2DA5CB`，恰好是原晶面第二暗的一档。拿它给刻槽垫底还看得见亮边，单铺成墙就没了那层浅青反光。

`2026-12-29_00.20.14.png` 里准星选中的一块，按 16×16 纹素中心采样，先对准星盖到的两格做 `255 - RGB`，再数出 `(13,64,74)` 34 格、`(15,69,78)` 189 格、`(20,76,84)` 33 格，和源图逐格吻合。整面墙的光照从角落到中心不同，直接数截图颜色会把游戏调光也当成贴图色阶。`贴图工作区/光滑格里特水晶_2026-12-29/smooth_study.py` 用左墙 3×3 块的 48×48 个采样点估光；合成图用来比稿，不当作进游戏验收。光滑整块、台阶、楼梯和墙只有一个共用纹理路径，覆盖这一张就能试四种形状，不必改切制或雕纹的成品图。

A 版以后试过的几稿把「光滑」和「高光」的关系摸清了。01 在中心留 4 格 `#96E2E9`，01b 缩到 2 格，相邻绿通道还会跳 28 / 24，每块都像嵌了一颗小亮点；01c 收掉亮点并把相邻跳变压到 7，又变成一条每块重复的斜带，用户评价「哪里平滑了」。对照 AE2 19.2.17 的 `smooth_quartz_block.png`：四色分别 88 / 104 / 56 / 8 格，绿通道跨度 56，色阶最多跨 2 档，20 片连通区域里最大 73 格。它能显得平滑，靠的不是把一块压成孤立亮斑或斜纹，而是各档占比均衡、过渡细碎。后来再分出 03 净面（三色相近、绿通道 154…172，世界光照主导平滑感）和 04 宽光（六色连续长波、绿通道 140…202，没有单点反光）两个方向，仍放在可选试用包里等实机选。04 被评价「很好，但是太明显」，原因不在反差数字本身，而在最亮一档占 60 格，按周期边界接成一条 100 格的贯通斜带，连铺后一眼能数出重复条纹；AE2 最亮色只占 8 格。于是从同一走势分出两版：`04a` 场和分档完全不动，只把六色压到绿通道 154…188、相邻平均跳从 7.23 降到 3.97；`04b` 在次级波上补 `.32` 和 `.14` 两项打断长带，最亮一档降到 8 格、最大连片从 100 格降到 35 格，色板 158…186、相邻平均跳 2.58。两版都没有点状高光，只覆盖共用的一张光滑纹理，仍等实机选。

手绘的 `平滑花纹.png` 是 2×2 连铺，裁左上 16×16 即可，缩放会丢线。`hand_shade.py` 把 68 格亮纹分到七色中的上三档，底面用下四档，按跨边界 5×5 邻域里亮纹的密度选色。`smooth_study.mockups()` 返回原截图和两个模拟槽，只填一个试稿时要取 `[1]`；取 `[2]` 会拿到没换过纹理的原墙面。比稿时先检查两列与原截图两两不同。

定稿前专门比过这张跟 AE2 的相似度：把 AE2 柔化换色版做 8 种旋转镜像 × 256 次循环平移，最高 206/256 同色（80.5%），亮带 37/54、高光 1/8；指纹不在「平滑」这种通用画法，而在 16 格单周期、两条等宽斜带的相位和间距——前面几轮从 Inverse 补亮带到 Hand-Twin 双亮带等距，正是往这个排布靠过去的。调色、柔化亮带或挪几个高光都改不掉骨架，所以按改编稿走 CC BY-NC-SA 3.0 署名发布，并写进 `THIRD_PARTY_NOTICES.md`。真要独立原创得换骨架重画：同一四色下横向柔波、错位晶面、柔光晶斑三个方向草图与 AE2 的最高重合分别是 118、110、137/256（都在 `贴图工作区/光滑格里特水晶_2026-12-29/原创方向_对照板.png`）。

## 贴图来源怎么查

`tools/artwork_census.py` 从 `build.gradle` 取 AE2 和 ECO 的 jar，比较同尺寸图的同色位置。两只 ME 箱子的 `lights_on_dark/medium/bright` 每张只有一种可见颜色，按三色门槛会全漏掉。交接脚本 `ME箱子工作态顶面灯带_2026-12-26/make_me_chest_lights.py` 直接取了 AE2 的透明轮廓，分别是 40、36、24 格，六张都按 AE2 改编记录。处理器装配室的 `processor_assembly_circuit.png` 只有两色，来自 ECO 工作站图集。同一类问题，所以先认来源记录，再筛少色图。砖和柱四张落地后也脱离了 AE2 的布局命中，连同光滑/切制/雕纹四张一起进 `PROVENANCE_AE2`，主树 AE2 记录才稳在 31 张、未匹配 255 张，跟 `THIRD_PARTY_NOTICES.md` 对得上。`unmatched` 和 `low-colour` 都不是原创证明，回退包也不能按同名路径套用现稿来源。

## 放置和掉落

`RotatedPillarBlock` 只负责把放置方向写入 `axis`。原来 `grette_pillar.json` 用空串吃掉所有状态，横放也把端面画在上下。现在 Y 轴不转，Z 轴绕 X 转 90°，X 轴再绕 Y 转 90°，三向共用 `cube_column`，不锁 UV，竖纹才会跟着柱身走。`grettePillarTextureFollowsAxis` 查的是发给客户端的三条模型绑定，不是方块的 Java 类型。

客户端验收还要查烘焙结果。`贴图工作区/格力特建筑族_2026-12-28/建材_A版/验收/GretteClientCheck.java` 在 `ClientTickEvent.Post` 等 `isGameLoadFinished()` 且遮罩已撤，读 `BlockRenderDispatcher.getBlockModel` 的定向和无方向四边形。三根柱子各有 2 个切制端面、4 个柱身面，每个侧面都能沿柱轴找到 U 相同、V 不同的一对顶点。雕纹整块四侧各 2 帧，三种台阶、五种楼梯形状和连接墙都是静态。`SpriteContents.getUniqueFrames()` 对静态图返回 `IntStream.of(1)`，所以这里数帧，不能断言静态帧编号为 0。

这套探针只经单次 `grette-client.gradle` 挂到开发进程。它用 `renderSingleBlock` 离屏画完 12 个样本就主动 `stop()`，不是给人进世界的启动方式。试用包那轮从 `Resource.sourcePackId()` 核过 4 个覆盖项；普通 `runClient` 不挂脚本、不自动关窗。

台阶不能照搬 AE2 19.2.17 的 `quartz_slab` 掉落表，它只出一件。六种格里特台阶照原版 1.21.1 `quartz_slab` 写：`minecraft:block_state_property` 要点名本台阶，`type=double` 时 `set_count` 置 2，再用 `explosion_decay` 按件算损耗。`gretteSlabsReturnEachHalf` 让服务端拿钻石镐对每种台阶的下半、上半、双层调用 `Block.getDrops`，检查物品和数量。旧表的六个双层状态全都只给 1 个，光查掉落表文件在不在查不出这个问题。

几个实打实撞过的坑：

第一版柱族只换了 `models/block/`，没改 blockstate 里的 `"model": "ae2:block/quartz_pillar*"`，结果注册、配方、测试全绿，进游戏却是白色赛特斯石英。`everyBlockShipsItsModels` 只校验 `"neoecoprototype:"` 命名空间的模型引用，上游模型的引用直接跳过，所以这类错它抓不到。现在全套 blockstate 都指向自己的模型，改完用 `grep -rn "ae2:" src/main/resources/assets/neoecoprototype/blockstates/` 自查必须为空；以后复制上游 blockstate 一律全文替换模型名。

雕纹整块的端面错过两次。最初 `cube_column` 只认 `end` 和 `side`，传 `top/bottom/side` 就出品红黑格。换成 `cube_bottom_top` 后有图了，顶面却是一截横纹，底面中间几乎是空的。AE2 19.2.17 在 `blockstates/chiseled_quartz_block.json` 里把 `_top` 和 `_bottom` 分给 `athena:limited_pillar` 的连接纹理槽；常规模型 `models/block/chiseled_quartz_block.json` 的 `end` 实际用的是 `cut_quartz_block`。格里特整块现在用 `cube_column`，`end` 绑 `grette_cut_crystal_block`，`side` 绑独立动画。`everyBlockShipsItsModels` 只查模板需要的键有没有，`gretteChiseledCapsStaySeparateFromSlabs` 才查整块实际绑的是哪张图，以及双台阶有没有跟着单台阶。

墙类统一用 `GretteWallBlock`（原 `GrettePillarWallBlock` 泛化）。原版 `WallBlock` 默认 `up=true`，放置时会先闪一下柱头；覆写默认状态为 `up=false, waterlogged=false` 后既消掉闪柱，也过全模「默认布尔不为 true」的守卫。24 个方块各自补了 `loot_table/blocks/` 掉落表，并进 `#minecraft:mineable/pickaxe` 与 `#minecraft:needs_stone_tool`，否则 `everyBlockShipsItsModels`、`collapsedBlockstatesStillCoverEveryState` 和掉落表守卫会红。

语言键也出过一次错位：生成脚本原先按 `主块名 + _slab` 拼出 `grette_crystal_block_slab`，而注册名是 `grette_crystal_slab`，导致 16 条新配方在总览里显示原始 id。现在语言键按注册的 `main / slab / stairs / wall` 四个名字直接生成，并与 `ModRegistration` 的 `BLOCKS.register` 清单对过一遍。`tools/recipe_overview.py` 的 `TYPE_LABEL` 补齐了 `minecraft:stonecutting`（切石）、`minecraft:smelting`（熔炉）等八个类型中文名，不然重生成总览会把一览表打回原始 recipe type。

`quartz_glass` / `quartz_vibrant_glass` 没纳入这轮：AE2 玻璃靠 16 帧连接纹理和自己的渲染器，配方还要 `ae2:all_quartz_dust` 石英粉，跟这批纯原版模型的建筑块不是一个做法。要加格里特玻璃得单独开一轮，顺带定好格里特粉进玻璃链的口径。
