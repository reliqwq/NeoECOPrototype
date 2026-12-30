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

52 条配方里，普通水晶块切成切制块，切制块再切出柱、砖或雕纹块，进熔炉则烧成光滑块。工作台上，3 块做 6 个台阶，6 块做 4 个楼梯或 6 堵墙；切石机每块出 2 个台阶、1 个楼梯或 1 堵墙。六族主块都能拆回 4 颗格里特水晶，竖棱柱那条按 AE2 的 `deconstruction_certus_quartz_pillar.json` 在 2026-12-30 补齐。楼梯的 40 个状态和墙的 9 个 multipart 分支来自 AE2 19.2.17 的 `quartz_stairs` / `quartz_pillar_wall`，模型路径换成了本模组的，运行时只用原版模板，不需要 Athena。

## 光滑、切制和雕纹共用一张底稿

原先九张加工面直接替换了 AE2 的色板。第一回按亮度拉伸，切制块平均亮度 147.7，比原块的 120.0 亮了一截；按原块同坐标取色压到 120.3，灰蓝阴影又连成片。旧切制面有 191/256 格都挤在三个中间色上，把这三档改成邻近的青蓝，比追着平均亮度调有效。

光滑块最后定在用户手改的 AE2 改编底稿上（`贴图工作区/最新内容/平滑花纹.png` 裁左上 16×16），斜向双亮带沿用 AE2 19.2.17 `smooth_quartz_block.png` 的节奏。上一轮的 A 版雾面冰晶是空白 16×16 上排的 `#1C8CB3` 34 格、`#2297BE` 189 格、`#2DA5CB` 33 格（`frost_a.py`），已不再进 jar。

实机看着偏暗，回查 `gen_grette_building.py` 的 `PALETTE` 才明白不是色相问题，是明度锚点压太低：AE2 的 `#83B1DF` / `#8ABBEF` / `#97CDFB` 三档（亮度 170 / 180 / 197）被分别映到 `#1C8CB3` / `#2297BE` / `#2DA5CB`（119 / 129 / 142），中间主色一路掉 50 上下；而原格力特晶面中心 36 格里占 16 格的主色是 `#68CEDE`（185.5），还有 6 格 `#AFF0EE`（226.0）和 4 格 `#CAF0F5`（232.3），这套映射整段把它跳过去了。六族平均亮度因此落在 120～135，AE2 对应贴图是 170～182。

用户先选了保守微提，只把主色和中亮档抬一格（`#1C8CB3 → #2297BE`、`#2297BE → #2DA5CB`、`#2DA5CB → #39ACCD`），光滑底稿只提前两档。实机把「格里特水晶砖」墙和原块并排摆出来后仍然对不上：2026-12-29 的 `2026-12-29_22.39.42.png` 里，砖墙主色 `#2DA5CB` 占 118/256、最亮只有 10 格 `#96E2E9`，平均亮度 140.1，而水晶块中心 36 格是 `#68CEDE` ×16、`#AFF0EE` ×6、`#CAF0F5` ×4（中心主色亮度 185.5、高光 222～232）。差的不是色相，是整段高光档没接上。

于是先试着把六族整体重锚到水晶块中心那几档亮青（`#68CEDE` / `#AFF0EE` / `#CAF0F5`），颜色确实都取自 `grette_crystal_block.png` 自己的 14 色，但加工面平均亮度冲到 166.8～168.5，把还停在 120 的原块反倒衬暗了。`2026-12-29_22.53.40.png` 的物品栏里一眼就能分出「深青原块」和「亮青加工族」两截，旁边摆 AE2 光滑石英作参照时更明显；紧接着的楼梯、墙截图也是同一个断层。当时只核了 `_tiled` 与主块的色板一致、48 个模型路径没写错，没看踏面实际切出来的样子，后面才发现相位本身也是错的。

最后定成压回原块整个 14 色的亮度分布，不动作者亲绘的原块：`#1E5575 → #1D313F`、`#266A97 → #26475C`、`#0F7EA6 → #266A97`、`#1C8CB3 → #0F7EA6`、`#2297BE → #3E87AC`、`#2DA5CB / #39ACCD → #2DA5CB`、`#55C2D9 → #68CEDE`、`#60CBDF / #96E2E9 → #AFF0EE`、`#CAF0F5 → #CAF0F5`。手绘光滑底稿的四档落在 `#0F7EA6 / #3E87AC / #2DA5CB / #AFF0EE`，平均亮度 123.7，对原块的 120.0；切制 128.0、砖 126.2、柱 130.6、雕纹侧纹 110.5（暗槽占比大），亮带还在，只是不再整面铺亮青。落地脚本是 `贴图工作区/格力特建筑族_2026-12-28/build_crystal_aligned_family.py`，`build_reanchored_family.py`、`build_brightened_family.py`、`build_final_family.py` 的映射和 `gen_grette_building.py` 的 `PALETTE` 都同步改过，重跑不会退回亮青版。切制面只换最外圈 60 格，左上亮、右下暗，中间 14×14 和光滑块逐格相同；雕纹双帧是把 `雕纹_A雾面冰晶/dark_overlay.png` 和 `bright_overlay.png` 经同一映射后叠到底稿上，78 格变化位置没动。裸底、倒角、刻槽都在出图时合成，模型没叠第二层，所以换底必须整族重跑，只覆盖光滑一张会让切制和雕纹露出旧底。对照板 `格力特建筑族_压回水晶块色板对照.png`。顺带把 `THIRD_PARTY_NOTICES.md` 里还停在保守微提阶段的四色数字（`#2297BE` / `#2DA5CB` / `#39ACCD` / `#60CBDF`）更正成这四档。

`2026-12-29_23.10.11.png` 里砖墙和光滑面看着脏，问题就出在 `#3C6580` 这个低饱和灰蓝：它在光滑面占 81/256、切制面 61/256，跟 `#3E87AC` 并排读成一块块灰斑。这个色虽然来自原块自己的 14 色，大面积铺开却发浊，于是加工六族统一改用同亮度档更通透的 `#0F7EA6`（123.7 对 120.0），原块仍未动。`#266A97` 也试过，但它和 MAP 里 `#0F7EA6` 的落点撞色，切制面外圈会有 5 格倒角与底同色而消失，所以没选；`#26475C` 又会压暗 12 个亮度点。

`2026-12-29_23.21.57.png` 连铺之后仍嫌脏，这回大面积铺底的那档 `#3E87AC` 本身成了问题：光滑面占 121/256、砖 118/256、切制 98/256、雕纹侧纹 74/256，R=62、饱和度只有 64%、色相 202°，夜景光照下读成 `#234559` 一类的暗灰蓝，跟 `#0F7EA6` / `#2DA5CB` 的 196～197° 青蓝不是一路。于是把 MAP 的 `#2297BE` 落点改到 `#1E9CC2`（30,156,194，饱和度 85%、色相 195°、亮度 138.5），红通道砍半、色相拉回晶面主线，明度只比原来高 13.5，不破坏跟原块 120.0 的对齐。光滑四档成 `#0F7EA6` / `#1E9CC2` / `#2DA5CB` / `#AFF0EE`，平均亮度 128.3；切制 131.7、砖 130.7、柱 133.4、雕纹侧纹 113.3。这是加工族第一次主动用原块 14 色以外的颜色，原块仍一粒未动；`build_crystal_aligned_family.py`、`build_reanchored_family.py`、`build_brightened_family.py`、`build_final_family.py` 和 `gen_grette_building.py` 的 `PALETTE` 都同步改过，重跑不会退回灰蓝。守卫 `GretteBuildingArtworkTest.midTonesStayAlignedWithTheCrystalFace` 改为钉住 `#0F7EA6` 与 `#1E9CC2`、同时禁掉 `#3C6580` 和 `#3E87AC`，防灰蓝回潮；对照板仍是 `格力特建筑族_压回水晶块色板对照.png`，左旧版中当前右连铺。

`2026-12-29_23.29.42.png` 里十字准星正落在一块暗青斑上（光照后 `#084055`，对应贴图 `#0F7EA6`，光滑面占 81/256）——这块跟周围 `#1E9CC2` 亮度差 28.5，一片片嵌在砖和切制面上就把整面墙读成了斑斓花斑。把 MAP 的 `'1C8CB3'` 落点提到 `#168BB4`（22,139,180，色相 195°、L≈126），落差缩到 12.5，纹理起伏还在、不再一块块跳出来；砖缝和雕纹暗槽仍由 `#1D313F` / `#26475C` / `#266A97` 负责轮廓，不会糊成一片。光滑四档成 `#168BB4` / `#1E9CC2` / `#2DA5CB` / `#AFF0EE`，meanL 132.0；切制 134.6、砖 132.1、柱 134.9、雕纹侧纹 115.9，仍贴着原块 120.0。四份生成脚本和 `gen_grette_building.py` 同步，守卫改为钉 `#168BB4` / `#1E9CC2` 并禁 `#3C6580` / `#3E87AC` / `#0F7EA6`。

00:23 用户要求单独压暗平滑面的最亮档。光滑四档里 `#AFF0EE` 只有 8 格，亮度 226，比次高档 `#2DA5CB`（145）高出 81，斜向连铺后在暗青墙面上拉出一条发白的亮带。只把 `grette_smooth_crystal_block.png` 这 8 格换成原块晶面自己的主色 `#68CEDE`（104,206,222，亮度 185.5），落差缩到 40，高光仍看得见但不再发白，光滑 meanL 从 132.0 落到 130.8。切制、雕纹、砖、柱的倒角、刻槽和砖缝高光仍留 `#AFF0EE`，重跑 `build_crystal_aligned_family.py` 时只有光滑这一张变化 8 格、其余七张 `changed 0`；四个生成脚本都在 `group` 里单独给光滑面换高光，不牵动共用底稿。此时原块尚未同步（meanL 120.0）。守卫 `midTonesStayAlignedWithTheCrystalFace` 对光滑面钉 `#68CEDE`、禁 `#AFF0EE`；`cutAndCarvedFacesKeepTheFrostedField` 在逐格比对光滑与切制/雕纹时把光滑的 `#68CEDE` 对应到未压暗的 `#AFF0EE`，其余格子仍严格相等，防有人把整族底稿一起改掉。

2026-12-30 用户从双选里挑了 B 清透作新底稿，整族换底重跑。B 清透原稿是 7 色插值，落在原块 13 色之外，不能直接喂 `build_crystal_aligned_family.py`（`align()` 会拒掉未映射色），所以先量化到平滑四档。先试过 RGB 最近邻，高光 8 格定成 `#AFF0EE`（最亮 7 格 `#56C1D8` 加紧邻的 1 格次亮），其余按最近色分档，结果切制面 meanL 冲到 136.33，被 `midTonesStayAlignedWithTheCrystalFace` 的 135 上限挡下——B 清透的中亮格比手绘底稿多，整段色板没破但整体亮了 1.7 点。改成按亮度分位数量化：最亮 8 格仍是那 7 格 `#56C1D8` 加最贴近的 1 格 `#40B2D1`，定成 `#AFF0EE`；剩下 248 格按亮度排序，依次分 81 格 `#168BB4`、121 格 `#1E9CC2`、46 格 `#2DA5CB`，占比与旧底稿一致，外圈 60 格与 `ring` 倒角色 0 撞色。这样保留的是 B 清透的折光位置和走势，不是原底稿的构图，色阶亮度却仍贴着原块。量化稿存 `平滑_B清透_底稿.png`，旧的 32×32 手绘 `最新内容/平滑花纹.png` 备份为 `最新内容/平滑花纹_B清透换底前.png`，四格都换成新底稿的 2×2 平铺，四份生成脚本不用改路径，重跑也不会退回旧底。重跑 `build_crystal_aligned_family.py` 的输出：光滑 43 格变化、meanL 130.8，切制 32 格、134.7，雕纹静态侧纹 30 格、115.4，脉动两帧 53 格、120.7，柱端面跟切制同步变 32 格；砖面和柱身用独立定稿，一格没动。配方侧同轮按 AE2 补了 `grette_crystal_from_pillar.json`，`grettePillarFamilyHasFullCraftingChain` 的 `links` 跟着加一条，`tools/recipe_overview.py` 重生成总览。

旧雕纹参考面有 79 格暗槽、59 段右缘反光。C 稿按手绘轮廓重新分了 68 格暗槽，亮稿的 `edge.png` 沿右缘放 30 格 `#55C2D9` 和 22 格 `#96E2E9`，不是沿槽四周描一圈。暗稿只有 28 格反光，另外 160 格露出雾面。静态的 `grette_chiseled_crystal_block_side.png` 直接取动画第 0 帧，左三列、右两列跟光滑面完全相同。整块的 `grette_chiseled_crystal_block_side_pulse.png` 为 16×32，上暗下亮。

两帧都沿用 C 稿的 68 格刻槽。暗帧直接叠 `C_overlay.png`；亮帧叠 `groove.png` 和 `edge.png`，再补《新的.png》手调的 6 格晶核。坐标从左上角 0 起算，最亮一格在 (8, 7)。这 6 格是亮稿相对双色亮边试稿的差异，不能拿双色亮边试稿作暗帧，否则只有晶核在动。换底前后，明暗两帧之间发生变化的仍是同一组 78 格。`.png.mcmeta` 开 `interpolate`，32 刻一帧，64 刻往返。

整块、上下半台阶、双台阶和三种楼梯模型（直、内角、外角，共五种形状）现在六个面都带回纹：整块 `cube_column` 的 `end` 绑脉动侧纹，跟四侧同步亮暗；台阶和楼梯的八份方块、物品模型把 `top` / `bottom` 从切制端面改指静态侧纹，`side` 不变；墙的四个模板只有 `wall` 一个槽，连柱头都取这张静态图。`grette_chiseled_crystal_slab_double` 单独用 `cube_bottom_top`，不继承会动的整块。原来拿来做端面的两张连接侧纹已移回贴图工作区。

`GretteBuildingArtworkTest` 直接开打出来的 jar，逐像素比切制的内外圈、静态侧纹和动画暗帧，再读动画节奏、12 份变体模型及两份许可文件。换图前的三项失败分别指向 (0, 0) 仍是旧底、变体顶底仍绑连接侧纹、jar 缺 `LICENSE`。光查源文件无法发现第三种错误。

`gen_grette_building.py` 最初只从 AE2 换色生成砖和柱的四张静态图。后来 `build_frosted_family.py` 把这四张改成错位砖缝（上下两层错开 8 格）与竖棱柱（暗槽在 x=2、5、10、13），原放在 `建材_A版/格里特_砖与竖纹柱_可选试用.zip` 里。定稿时砖和柱身直接取试稿落地；整柱沿轴的两个端面按老规矩跟切制块走，所以 `grette_pillar_{top,bottom}.png` 用的是换底后的新切制面，柱台阶和楼梯仍保留自己的 `_top`、`_bottom`。试用包不进 jar，`GretteBuildingArtworkTest.releaseIncludesTheActualLicensesAndNoHandoffPack` 会查 jar 里没有 `.zip`。

## 光滑面放到墙上怎么看

原块 `grette_crystal_block.png` 同步去灰蓝后有 13 色（同步前是 14 色），外框和晶面不能放在一起取样。按左上角从 0 算，中心 `x=5…10, y=5…10` 这 36 格只有六色：`#168BB4` 2 格、`#2DA5CB` 7 格、`#56C6DA` 1 格、`#68CEDE` 16 格、`#AFF0EE` 6 格、`#CAF0F5` 4 格。最亮四格是 (5,5) 起向右三格、向下一格的折角。A 版光滑面最亮只到 `#2DA5CB`，恰好是原晶面第二暗的一档。拿它给刻槽垫底还看得见亮边，单铺成墙就没了那层浅青反光。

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

雕纹整块的端面错过两次。最初 `cube_column` 只认 `end` 和 `side`，传 `top/bottom/side` 就出品红黑格。换成 `cube_bottom_top` 后有图了，顶面却是一截横纹，底面中间几乎是空的。AE2 19.2.17 在 `blockstates/chiseled_quartz_block.json` 里把 `_top` 和 `_bottom` 分给 `athena:limited_pillar` 的连接纹理槽；常规模型 `models/block/chiseled_quartz_block.json` 的 `end` 实际用的是 `cut_quartz_block`。格里特整块一直用 `cube_column`，`end` 最初也照 AE2 绑 `grette_cut_crystal_block`，2026-12-30 改绑脉动的 `grette_chiseled_crystal_block_side_pulse`，跟四侧同步动画。`everyBlockShipsItsModels` 只查模板需要的键有没有，`slabAndStairCapsCarryTheCarvedPatternAndWallsStayStatic` 才查整块端面与台阶、楼梯、墙各槽实际绑的是哪张图，GameTest `gretteChiseledCapsStaySeparateFromSlabs` 也跟着钉整块脉动端面与双台阶静态回纹，防止双台阶继承会动的整块。

墙类统一用 `GretteWallBlock`（原 `GrettePillarWallBlock` 泛化）。原版 `WallBlock` 默认 `up=true`，放置时会先闪一下柱头；覆写默认状态为 `up=false, waterlogged=false` 后既消掉闪柱，也过全模「默认布尔不为 true」的守卫。24 个方块各自补了 `loot_table/blocks/` 掉落表，并进 `#minecraft:mineable/pickaxe` 与 `#minecraft:needs_stone_tool`，否则 `everyBlockShipsItsModels`、`collapsedBlockstatesStillCoverEveryState` 和掉落表守卫会红。

只加挖掘标签不够，墙还会不连。原版 `WallBlock.connectsTo` 判的是 `neighbour.is(BlockTags.WALLS) || (!isExceptionForConnection(neighbour) && neighbour.isFaceSturdy(...))`；墙自身的碰撞形状不是完整面，`isFaceSturdy` 对墙返回 false，所以两堵墙必须都在 `#minecraft:walls` 里才会把 `north/east/south/west` 从 `none` 推成 `low` 或 `tall`。我们最初只给了挖掘标签，六堵墙并排放置时状态全是 `none`，只剩孤立的 `up` 柱头。`data/minecraft/tags/block/walls.json` 补齐后，顺带把六族台阶和楼梯也放进 `slabs.json` / `stairs.json`。`grettePillarFamilyHasFullCraftingChain` 现在除了查三个标签，还会在空模板里真放两堵相邻墙、断言 `EAST_WALL` / `WEST_WALL` 都不是 `none`，光比 JSON 字符串抓不到这类漏标签。

AE2 石英的「连」分两层：`cut_quartz_block` 和 `quartz_pillar` 整块靠 blockstate 里的 `athena:loader`（`athena:ctm` / `athena:pillar`）配 `ctm_textures` 做动态拼角，楼梯和墙都没有 loader，只用 `template_wall_side` / `minecraft:block/stairs` 加同一张 16×16 贴图平铺。AE2 19.2.17 既没声明 Athena 依赖、jar 里也没有 Athena 类，开发环境 `run/mods` 同样没装；那些 `athena:loader` 键在没有 Athena 时会被忽略，不报错也不连接。所以格里特楼梯和墙要连成整片，不能指望照抄这两个键，得从贴图本身的跨块衔接入手。原版楼梯 UV 其实是按方块内世界坐标切的（下阶顶面 `[0,0,16,16]`、上阶顶面 `[8,0,16,16]`、下阶侧面 `[0,8,16,16]`、上阶侧面 `[8,0,16,8]`），同一块内部折角处连续，跨块时接的就是贴图自身的左右/上下边界；`template_wall_side` 则把整张 16×16 压到 6×14×8 的侧板上，水平相邻两块墙接的也是贴图左右边界。实测边界色阶跳变：光滑面横 9 / 竖 7（最大 2 档）、砖横 29 / 竖 62（最大 6 档）、柱身横 10 / 竖 6、雕纹侧纹横 18 / 竖 8。

曾经给楼梯和墙另做过循环相位平移：`build_tiled_family.py` 枚举 16×16 种偏移挑边界色阶差最小的一组，输出六张 `grette_*_tiled.png`（原块 `(0,6)`、切制 `(8,6)`、砖 `(4,4)` 等），48 个楼梯/墙模型改指这些图。这个做法在 `2026-12-29_23.04.53.png` 里露了馅：原块本身是「中心亮晶 + 四周暗框」的定心构图，往下平移 6 行就把顶部那条亮带挪到了纹理下缘，而原版 `minecraft:block/stairs` 的踏面读整张 16×16、侧面读上下半，于是每级踏面边上被切出一个假的白色 L 形角，跟手里物品看到的完整方框完全对不上。接缝分数只能量边界跳变，量不出定心构图被平移切开后的观感。

回查 AE2 19.2.17，`quartz_stairs`、`cut_quartz_stairs`、`quartz_brick_stairs`、`smooth_quartz_stairs` 的 top/bottom/side 全都直接绑对应主块贴图，`chiseled_quartz_stairs` 和 `quartz_pillar_stairs` 才把 top/bottom 绑各自的 `_top`、side 绑 `_side`，`quartz_wall_*` 也直接绑主块或侧纹；AE2 是靠 `athena:loader` 给主块做连角，楼梯和墙本身从不做相位平移。我们没装 Athena，但照 AE2 的逐面绑法才不会把图案切反。`贴图工作区/格力特建筑族_2026-12-28/restore_ae2_stair_wall_bindings.py` 据此把 48 个楼梯与墙模型（每族 3 个楼梯 block + 3 个墙 block + 2 个物品模型）恢复成直接绑主块贴图：柱楼梯顶底取 `grette_pillar_top`、侧面取 `grette_pillar_side`，雕纹楼梯顶底取 `grette_cut_crystal_block`、侧面取 `grette_chiseled_crystal_block_side`，其余各族三面同图；六张 `_tiled.png` 和旧脚本一并删掉，`THIRD_PARTY_NOTICES.md` 与 `tools/artwork_census.py` 的 AE2 登记回到 31 张。守卫换为 `GretteBuildingArtworkTest.stairAndWallFacesBindTheMainBlockArtworkLikeAE2`：开打出来的 jar 逐一核对 48 个模型每个贴图槽的主块目标，并断言包里没有残留 `_tiled.png`。

2026-12-30 `run/screenshots/2026-12-30_10.17.37.png` 里雕纹楼梯并排摆开，侧面是黑回纹，踏面却是 `grette_cut_crystal_block` 那套带白点的切面，实机读成两种材质拼在一起。按用户要求把雕纹族的端面也换成回纹：整块 `end` 绑 `grette_chiseled_crystal_block_side_pulse`，上下半台阶、双台阶、三种楼梯的方块与物品模型共八份加上整块共九份，`top`/`bottom` 或 `end` 改指回纹，没有另画顶面图。这里有意偏离 AE2 `chiseled_quartz_stairs` 用切制端面那一半绑法，因为 AE2 的 `_top` 本身是雕纹顶面，我们没有独立顶面图，复用侧纹才能让六个面连成一套。守卫 `stairAndWallFacesBindTheMainBlockArtworkLikeAE2` 的雕纹项与 `slabAndStairCapsCarryTheCarvedPatternAndWallsStayStatic` 同步换期望，仍逐一核对 48 个楼梯/墙模型和 12 份台阶/楼梯/墙模型的每个贴图槽。

语言键也出过一次错位：生成脚本原先按 `主块名 + _slab` 拼出 `grette_crystal_block_slab`，而注册名是 `grette_crystal_slab`，导致 16 条新配方在总览里显示原始 id。现在语言键按注册的 `main / slab / stairs / wall` 四个名字直接生成，并与 `ModRegistration` 的 `BLOCKS.register` 清单对过一遍。`tools/recipe_overview.py` 的 `TYPE_LABEL` 补齐了 `minecraft:stonecutting`（切石）、`minecraft:smelting`（熔炉）等八个类型中文名，不然重生成总览会把一览表打回原始 recipe type。

`quartz_glass` / `quartz_vibrant_glass` 没纳入这轮：AE2 玻璃靠 16 帧连接纹理和自己的渲染器，配方还要 `ae2:all_quartz_dust` 石英粉，跟这批纯原版模型的建筑块不是一个做法。要加格里特玻璃得单独开一轮，顺带定好格里特粉进玻璃链的口径。

## 原块也跟着去灰蓝

00:44 用户点出前面一直漏了同步 `grette_crystal_block.png`：加工族几轮把 `#3C6580` / `#3E87AC` / `#0F7EA6` 当脏灰蓝退掉，原块自己还留着这 79 格，摆在加工块旁边仍是旧的浊调。这轮按作者亲绘的逐格轮廓只换颜色、不动构图，`sync_crystal_block.py` 落地四条映射：`#3C6580`（22 格）与 `#3D6681`（11 格）→ `#1A789E`，`#3E87AC`（8 格）→ `#1E9CC2`，`#0F7EA6`（38 格）→ `#168BB4`，共 79 格，14 色减到 13 色，meanL 120.0 → 123.1。`#3C6580` 没有直接压到 `#168BB4`：它在 y=13 连成 12 格暗横带，抬到 L≈126 会把这条带子变成亮青条、削平「中心亮晶 + 四周暗框」的构图，所以选了同色相、L≈107 的 `#1A789E` 守住暗部层次。晶面高光 `#AFF0EE` / `#CAF0F5` 不动，那是光滑面单独压暗的范围，不牵连原块。同步后原块和加工六族落在同一条干净青蓝色阶上，`build_crystal_aligned_family.py` 的 `CRYSTAL_PALETTE` 改成这 13 色，守卫 `midTonesStayAlignedWithTheCrystalFace` 由「原块 14 色 + 加工族额外两色」简化为直接以原块色板校验六族，钉住 13 色、meanL 118～130 并禁 `#3C6580` / `#3E87AC` / `#0F7EA6`。对照板 `格力特水晶块_同步去灰蓝对照.png`。

砖面后来也换了稿。作者手绘的 `大砖.png`（17×17，尾行尾列全透明）与修整后的 `大大专.png`（16×16）把砖缝改成上半一整条长砖、下半左右两块，横缝 y=7、竖缝 x=7/8，去掉了每格重复、连铺成竖贯白线的 `x=1` 亮边；色板 8 色全在原块系内，但 `#CAF0F5` 21 + `#AFF0EE` 20 共 41/256 格压在 y=0 与 y=8 两条缝沿，连铺后仍是白横带。按光滑面同一手法只降亮沿一档：`#CAF0F5 → #AFF0EE`、`#AFF0EE → #68CEDE`，并把 `(15,0)` 孤立的 1 格 `#68CEDE` 并回 `#AFF0EE`，meanL 141.3 → 137.8，暗缝 `#26475C`/`#266A97` 一格没动。定稿存 `贴图工作区/格力特建筑族_2026-12-28/建材_A版/砖柱试稿/grette_crystal_bricks_final.png`，`build_crystal_aligned_family.py` 直接读它并断言色板与两档高光格数，`gen_grette_building.py` 也从这张稿写主树而非再按 AE2 `quartz_bricks` 映射，另外三份生成脚本同步读定稿，重跑不会退回旧砖。守卫 `midTonesStayAlignedWithTheCrystalFace` 给砖单独放宽到 135～140（其余四面仍 100～135），钉住 `#AFF0EE` 22 格、`#68CEDE` 20 格并禁 `#CAF0F5`。砖面自此是作者原创 ARR 图，不是 AE2 改编，`THIRD_PARTY_NOTICES.md` 与 `tools/artwork_census.py` 的 `PROVENANCE_AE2` 同步移出，`artwork_census` 变为 eco=37 / ae2=30 / unmatched=256 / TOTAL=374（新砖既不再命中 AE2 布局，也从登记中移出）；`THIRD_PARTY_NOTICES.md` 里的 30 张与 374 条分项同步更新。对照板 `贴图工作区/最新内容/大大专_亮沿对照.png`。
