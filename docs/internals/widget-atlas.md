# 统一 GUI 组件图集

自绘 GUI 组件贴图按用途共用一张 256×256 的 `assets/neoecoprototype/textures/gui/widget/widgets.png`，格位由 `api/WidgetAtlas` 枚举携带（u、v、宽、高，外部只读 `u()`/`v()`/`width()`/`height()`）。MC GUI 侧用 `graphics.blit(WidgetAtlas.TEXTURE, ...)` 加格位 UV，LDLib2 面板侧用 `SpriteTexture.of(WidgetAtlas.TEXTURE).setSprite(u, v, w, h)`，两条路都指向同一张纹理。

目录按 eco 的口径分成两棵：`textures/gui/` 只放按 UV 切小格的散件，且全部收在子目录里（`widget/`、`tier/`、`vendor/ae2/`、`workstation/`）；`textures/guis/` 放整版界面底图与六张主机面板大图集（`guis/panel/atlas/`）。`WidgetAtlasContractTest.guiAndGuisFollowTheEcoSplit` 钉住这条分工，避免以后又把整版底图塞回 `gui/` 顶层。

名字从 `buttons.png` / `ButtonAtlas` 改成 `widgets.png` / `WidgetAtlas`，是因为这张图里严格意义上只有一部分是按钮：除按钮两态外还有记录仪三态底板与符号、解离器六面状态条、无线模块升级卡收边，以及由 `api/PanelSpriteAtlas` 携带逻辑别名的 16 个主机面板小图标（开关、档位徽章、状态灯、主机括号、计算核心字模）。它们都不是按钮，只是和按钮共享同一张物理纹理以省去纹理绑定切换；命名与 `PanelAtlas` / `PanelSpriteAtlas` 对齐。

与 eco 21.3.3 全量 GUI 散图（`assets/neoecoae/textures/gui/`，48 张 PNG + 3 张 `.mcmeta`，另加 `textures/guis/` 六张整版 atlas）逐格交叉核对过：35 格中只有两格在 eco 散图里能找到视觉逐像素来源——`JEI_STAR` 对应 `widget/upload.png`（旧稿自家 `textures/gui/widget/upload.png` 本就是它的逐字节副本，收进图集只是消掉重复副本；eco 自己命名空间的那张仍由 eco 使用），`BOOSTER_TOP` 对应 `vendor/ae2/context_background.png` 的 (233,0)-(256,6) 色带。其余 33 格是自家按钮、状态条与从我们 L1 六张 atlas 取出的三套主机花纹，不在 eco 散图里；`tier/l1.png` 则是 eco `computation/cpu_overlay/l4.png` 的 L1 绿改色（几何逐像素一致）。

早先的 GUI 底图是整张画完的，不是刻意选的架构：当时 AI 还拼不好按钮组件与 GUI，美术干脆把按钮的普通态和悬停备用格一起画进底图，省得代码再去算偏移。后来新增的按钮才各自出了散图。于是按钮散在五处：盈能箱子底图 `energized_me_chest.png` 里嵌了帮助/齿轮的普通与悬停态，`widget/upload.png` 是 JEI 收藏星标，`music_recorder_buttons.png` 是记录仪的三态底板与三种符号，`wireless_channel_guide_button.png` 是无线模块指南芯片的两帧，解离器则把工具条入口按钮藏在 `meteorite_dissociator.png`、弹窗的重置/关闭按钮藏在 `meteorite_dissociator_faces.png`、六个面按钮的四模式两态单独放 `meteorite_dissociator_face_states.png`。显示区外的备用格占了底图一大片，却只是素材暂存区，根本不参与正常绘制；每张又是独立纹理绑定，加一个按钮就得再交一张图、再对一套坐标。

现在全部收进 `widgets.png`，五张散图删掉，箱子底图和解离器两张底图上的原按钮区域都清掉重复像素，避免同一份像素在两处留副本；箱子背景 `srcRect [19,0,182,168]` 与左侧工具条有 6 像素重叠（x=19..24），这 6 像素仍被图集普通态 25 宽的按钮 blit 盖住。无线模块的 `wireless_channel_boosters.png`（23×90）也是同一类整张画法：四格槽位逐像素一模一样，只留一格 23×20 加顶 6px、底 4px 收边进图集，代码循环画四次，重建结果与原图 diff=0。

## 通用按钮组件体系（2027-01-01 按 `贴图工作区/最新内容/通用.png` 切换）

按钮区不再是「一个按钮一整格」，而是按用户分类拆成三层，以后新增按钮只换图案、不重画底板：

1. **按钮框**：`BUTTON_FRAME_SINGLE` / `_FIRST` / `_MIDDLE` / `_LAST`（x=0，22×29/24/22/27，单按钮与竖排按钮组的首/中/尾），以及右侧镜像套 `BUTTON_FRAME_MIRROR_*`（x=96）。只有首尾带深灰收边，中间段不带。
2. **按钮底**：`BUTTON_BASE_NORMAL` / `_HOVER`（18×20，灰 `(154,159,180)` / 浅蓝 `(156,211,255)`，与 AE2 `button.png` / `button_highlighted.png` 主色一致）；`BUTTON_SAMPLE_NORMAL` / `_HOVER` 是同尺寸带 `?` 的示例按钮。
3. **独立图案**：`ICON_GEAR`、`ICON_RESET`、`ICON_TRASH`、`ICON_UPLOAD`、`ICON_GRID`（x=35..76，y=65..93）。悬停在浅蓝底上时图案整体 **y+1**，底缘阴影行不动。
4. 底部还有 `GRAY_CAP_TOP` / `GRAY_CAP_BOTTOM`（各 16×16，即 `GRAY_CAP_TOP` (128,0,16,16) 与 `GRAY_CAP_BOTTOM` (128,16,16,16)）、`GRAY_SWATCHES`（48×16）、`PAGING_ARROWS`（48×8）三组通用小件。`GRAY_CAP_*` 不是普通灰块，而是 `通用.png` (128,0,16,32) 演示的两种升级卡形态：上格是加速卡形态、下格是无线信号增幅卡形态；2027-01-02 17:44 用户定案无线通讯核心用**后者**，于是把 `widgets.png` 的 (128,0,16,32) 整块从 `通用.png` 原样换过来（此前上格少了顶行、空了第 15 行），`BOOSTER_CARD_ICON` (128,104) 是下格的逐像素拷贝，专作空槽占位；`l1_signal_booster_card.png` 后来按 22:44 用户给出的 `无线升级卡.png` 换成真实道具图标。23:22 用户拿这两格问「这个为啥不要」后确认：22:44 把 `无线升级卡.png` 一并贴进 `BOOSTER_CARD_ICON` 是误用，空槽会看起来像装满了卡，已把占位格改回 `通用.png` 下格，`WidgetAtlasContractTest` 钉住「占位格 = 通用.png 下格、物品 = 无线升级卡.png、两者不同」三条，别再手画或错认成灰块。

为了不破坏现有界面的坐标与点击热区，y=144..183 的两行 18×20 格是由上述组件**拼出的复合格**，共 12 个：`CHEST_HELP_*`、`CHEST_GEAR_*`、`WIRELESS_GUIDE_*`、`DISSOCIATOR_FACES_*`、`_RESET_*`、`_CLOSE_*`。`WidgetAtlasContractTest.buttonComponentsFollowTheGenericClassification` 逐像素钉住「复合格 = 底 + 图案」与「悬停图标 y+1」，防止以后又退回手绘整格。

通讯核心左侧 `?` 按钮不再读 `WIRELESS_GUIDE_FRAMED_IDLE` / `_HOVER`（128,40/72，22×29，那是 `BUTTON_FRAME_SINGLE` + 示例按钮的旧合成格，留在表里只是 sheet 清单），改用和五枚动作按钮同一套运行时拼接：`BUTTON_FRAME_FIRST` 外框（17:08 从 `SINGLE` 改来，与下方 `MIDDLE` 共用 1 行分隔边框，整列六枚无空隙）+ 18×20 `BUTTON_BASE_NORMAL` / `_HOVER` 面在 (3,3) + 问号图标取 AE2 vendor `states.png` 的 HELP 格（(176,0,16,16) 透明底，居中叠在 18×20 面上）——面板 sheet 不加格、不动图（16:51 定案，照 eco `GuideButton` 的拼法）。整框放在 (-19,0)，框顶暗行与面板顶暗线齐平，内嵌按钮的右暗列压在面板白高光线 x=1 上，与 eco 集成工作站的三像素对齐一致——之前 (-22,-3) 会让框偏左上各 3px。右侧升级卡列在 22:04 按用户给出的 `通用.png` 组件演示图（逐像素等于 `通用.png` (96,0,24,128)）重做：四帧 `BUTTON_FRAME_MIRROR_SINGLE / FIRST / MIDDLE / LAST` 各占 24×32 源格，各自保留自己的顶帽、白边、蓝灰底条与右缘暗线，`widgets.png` 的 (96,0,24,128) 逐像素替换回 `通用.png` 原样，旧手补的 454 个接缝像素一并作废；22:25 用户补明用法——**第一帧是只有一张卡时才用，剩下三帧给多卡列**。我们四槽列因此拼 `FIRST + 两个 MIDDLE + LAST`（`BOOSTER_FRAMES`），按帧内实际绘制高度 23 / 18 / 18 / 25 与 1 行共享分隔行落位，帧顶 `{0,22,39,56}`、窗口顶 `BOOSTER_ICON_TOP={6,23,40,57}`，总高 81px；22:42 实机截图用户「得往左一个像素」，`BOOSTER_X` 从 175 改 174，使帧的第 1 列落在底板 x=174 填充上、第 2 列白边落在底板 x=175 高光线（242,242,242）上，不再把高光线盖掉；每帧窗口放 `BOOSTER_CARD_ICON`（16×16，空槽占位，逐像素等于 `通用.png` (128,16) 下格灰卡，装卡后由 `ItemSlot` 改画 `textures/item/l1_signal_booster_card.png` 的 `无线升级卡.png`）；17:37 起这枚图标不再由 `addBoosterColumn` 静态贴（旧的 `BOOSTER_TOP` / `BOOSTER_CELL` / `BOOSTER_BOTTOM` 已清掉），21:10 按 eco `IntegratedWorkstationUI` 重查后定成 `slotStyle(style -> style.slotOverlay(BOOSTER_CARD_TEXTURE).showSlotOverlayOnlyEmpty(true))`：空槽显示占位图标、装卡后不叠占位，悬停用 LDLib2 `ItemSlot` 默认高亮；21:30 一度按 17:37 演示恢复图案下移，21:46 用户「右边的卡不需要下移啊，你看ae2原版」定案撤销，升级卡固定不位移，只有左侧按钮列用 `HOVER_ICON_SHIFT=1`（见 `AGENTS.md` §19）；`WidgetAtlasContractTest.framedGuideButtonAndBoosterColumnFollowTheComponentGrammar` 钉住四帧与 `通用.png` 逐像素一致、24×32 尺寸与 32 步进，`WirelessModuleBoosterDeckTest` 钉住 `BOOSTER_ICON_TOP`、窗口白边与 18×18 槽位落点。

升级卡槽的悬停与 tooltip 按 AE2 原版与 eco `IntegratedWorkstationUI` 对齐（21:10 重查高亮，21:46 按 AE2 原版最终定案不下移）：悬停不再自绘 18×18 冰蓝边框（`BOOSTER_HOVER_FRAME`）和 16×16 蓝洗色（`HOVER_TINT`），改用 LDLib2 `ItemSlot` 默认 `hoverOverlay = ColorRectTexture(0x80000000)`，与 eco 升级槽 `slotStyle` 只设 `ECOIcon.BACKGROUND_UPGRADE` + `showSlotOverlayOnlyEmpty(true)` 一致；AE2 19.2.17 的 `AEBaseScreen.renderAppEngSlot` 用 `AppEngSlot.getIcon().getBlitter().dest(slot.x, slot.y)` 固定图标坐标，`drawItem` / `AbstractContainerScreen.renderSlot` 也在固定槽坐标画物品，`renderSlotHighlight` 只画高亮线，`UpgradesPanel.drawSlot` 只画 18×18 背景，都不随 hover 位移，所以升级卡不下移、只保留左侧按钮列的 `HOVER_ICON_SHIFT=1`。tooltip 仍覆写 `HOVER_TOOLTIPS` 为 `GuiText.CompatibleUpgrades` + 灰色 `CompatibleUpgrade`（「可用升级：」/「L1信号增幅卡 <4>」），`tooltipStack` 传 `null`，`event.stopLaterPropagation()` 挡住物品 tooltip 的手册提示与模组名。`WirelessModuleBoosterDeckTest.theBoosterSlotUsesTheDefaultItemSlotHover` / `theBoosterPlaceholderStaysPutUnderThePointer` 与 `WirelessModuleGuideChipTest.theBoosterSlotsUseEcosCompatibleUpgradesTooltip` 钉住这几条。

右侧 `x=160..205` 的 16 个 `PanelSpriteAtlas` 格位（升级卡、档位徽章、主机花纹、计算核心字模）按你的要求**只保留图案、不动底板**，与上版逐像素一致。

当前格位：

| 枚举 | 格位 | 内容 |
|---|---|---|
| `BUTTON_FRAME_*` / `BUTTON_FRAME_MIRROR_*` | (0,0..122) / (96,0..120) | 单按钮与竖排首/中/尾按钮框，左右两套 |
| `BUTTON_SAMPLE_*` / `BUTTON_BASE_*` | (32,0)/(64,0) / (32,32)/(64,32)，18×20 | 示例 `?` 按钮与普通/悬停纯底按钮 |
| `ICON_*` | (35..76, 65..93) | 齿轮 / 重置 / 垃圾桶 / 上传 / 点阵五个独立图案 |
| `GRAY_CAP_TOP` / `GRAY_CAP_BOTTOM` / `GRAY_SWATCHES` / `PAGING_ARROWS` | (128,0)/(128,16)，各 16×16；(0,224) / (0,244) | 通用.png 演示的两种升级卡形态（加速卡 / 无线增幅卡）与色卡、翻页三角 |
| `CHEST_HELP_*` / `CHEST_GEAR_*` / `WIRELESS_GUIDE_*` / `DISSOCIATOR_*_NORMAL|HOVER` | (0,144)..(143,183)，各 18×20 | 由组件拼出的 12 个界面按钮格 |
| `DISSOCIATOR_FACE_STATES` | (0,192)，144×20 | 解离器六面按钮 4 模式 × 2 态，代码按 `mode.ordinal() * 18` 与 `+4 * 18` 取格 |
| `MUSIC_PLATES` / `MUSIC_GLYPHS` / `JEI_STAR` | (208,0)/(208,16)/(208,32) | 记录仪三态底板与符号、JEI 收藏星标（原像素搬迁） |
| `WIRELESS_GUIDE_FRAMED_IDLE` / `_HOVER` | (128,40) / (128,72)，22×29 | 旧合成格（`BUTTON_FRAME_SINGLE` + 示例按钮 (3,3)），通讯核心已改为自己拼，不再绘制 |
| `BOOSTER_CARD_ICON` | (128,104)，16×16 | 无线模块升级槽空槽占位，逐像素等于 `通用.png` (128,16) 下格灰卡；真实卡见 `textures/item/l1_signal_booster_card.png` |

解离器关闭按钮的悬停格原本读 `meteorite_dissociator_faces.png` 的 (166,120)，那块在整个 192×160 图里是透明区，鼠标一悬停图标就会消失。收编时先把悬停格按普通态兜底，等美术补一张蓝色高亮版再替换 `DISSOCIATOR_CLOSE_HOVER` 的像素即可，代码不用动。

主机面板的 16 张小图标也并进了这张图，格位另由 `api/PanelSpriteAtlas` 枚举携带：

| 分组 | 格位 | 内容 |
|---|---|---|
| 开关与模式键 | (160,0) / (160,32) / (160,64) / (160,96)，15×26 | `COMPUTATION_SWITCH_ON[_HOVER]`、`CRAFTING_MODE_BUTTON_ON[_HOVER]` |
| 档位徽章与状态灯 | (160,128) / (160,152) / (160,176)，13×18；(160,200)，12×12 | `COMPUTATION_TIER`、`CRAFTING_TIER`、`STORAGE_TIER`、`COMPUTATION_STATUS_0_ENERGIZED` |
| 主机括号 | (192,0) / (192,24) / (192,48) / (192,72)，13×16 | `COMPUTATION_MARKER`、`CRAFTING_MARKER`、`HOST_MARKER`、`STORAGE_MARKER`（两行 13×8，eco 读 (0,0) 与 (0,8)；前 3 格分别取自 `cpu_widget` / `crafting_widgets` / `storage_widget` 的 L1 花纹，三主机各不相同，后两格同用 storage 花纹） |
| 计算核心字模 | (192,96) / (192,108) / (192,120)，10×6；(192,132)，10×5 | `COMPUTATION_CORE[_ENERGIZED]`、`COMPUTATION_LOWER`、`COMPUTATION_UPPER` |

这四格曾全部贴成同一个自造通用角标（29 个非透明像素），是 2027-01-01 用户对照 eco 后揪出来的：eco 的 `HostPanelTextureState.capture` 按 `Panel` 分别向 `IHostPanelTextureProvider.Part` 要 `STORAGE_MARKER` / `COMPUTATION_MARKER` / `CRAFTING_MARKER`，拿到非空路径就用 `SpriteTexture.of(marker).setSprite(0 或 8, 0, 13, 8)` 画两态，三种主机从各自 atlas 取不同的花纹（计算 `cpu_widget.png` (17,19/43)、合成 `crafting_widgets.png` (17,19/43)、存储 `storage_widget.png` (18,19/43)，各 32 / 33 / 35 像素）。`IECOTier.getHostMarkerTexture()` 则只服务 tier 级角标，归到 storage 花纹。旧稿把三套真实花纹留置在 `widgets.png` 的 x=224 列却没登记到 `PanelSpriteAtlas`，四格反而填了同一个通用角标，于是三主机显示成了一样。现在按自家三张 L1 atlas 逐像素搬进 (192,0/24/48/72)，并清掉 x=224 列那段未登记残留；`WidgetAtlasContractTest.hostMarkersCarryTheThreeEcoMachinePatterns` 逐像素钉住来源并断言三主机花纹不能塌缩成一种。教训是判断「是否贴错」不能只看自家 HEAD 散图是否一致，得往 eco 的 `Part` 分发与三张 widget atlas 核。

eco 对这批图标的 UV 是写死的：`SpriteTexture.of(loc).setSprite(0, 0, w, h)`（括号第二态是 `(0, 8, 13, 8)`），四个开关都要落在 (0,0)，直接把同一个 `ResourceLocation` 交回去会互相覆盖。解法是逻辑别名：`PanelSpriteAtlas` 给每个图标发一个 `textures/gui/panel_atlas/<key>.png` 的路径，磁盘上并不存在这个文件；客户端 Mixin `SpriteTexturePanelAtlasMixin` 拦住 `SpriteTexture.of(alias)`，把 `imageLocation` 换成 `WidgetAtlas.TEXTURE` 并返回 `PanelAtlasSpriteTexture`，后者在每次 `setSprite(x, y, w, h)` 上叠加格位原点，于是 eco 的 (0,0) 和 (0,8) 原样保留相对含义，而所有面板图标共用同一张物理纹理。别把别名和物理文件搞混：别名只在 `getPanelTexture` / `getHostMarkerTexture` 的返回值里出现，运行时纹理表里只有 `widgets.png` 一份。

`ECOCpuTierGlyph` 是例外：eco 在 `ECOCraftConfirmScreen` 和 `ComputationCpuStatusPanel.drawTier` 里直接 `GuiGraphics.blit(glyph.texture(), ..., glyph.u(), glyph.v(), 13, 18, glyph.textureWidth(), glyph.textureHeight())`，不经过 `SpriteTexture.of`。所以两个 `SimplifyTier` 枚举直接回答 `new ECOCpuTierGlyph(WidgetAtlas.TEXTURE, CRAFTING_TIER.u(), CRAFTING_TIER.v(), SIZE, SIZE)`，不走别名。

还有一族有意不进这张图。AE2/eco 标准 widget（`IconButton`、`ActionButton`、`ToggleButton`、`SettingToggleButton`、`UpgradesPanel`、优先级按钮）由上游类按自己的路径绘制，跟 eco 一样不动它们；但屏幕样式里原先直接写 `ae2:textures/guis/cellworkbench.png` 和 `extra_panels.png` 的三处，已照 eco 的 `vendor/ae2` 口径逐字节复制进 `assets/neoecoprototype/textures/gui/vendor/ae2/`，屏幕 JSON 改读自有副本，运行时不再向 AE2 命名空间要图；第四份副本 `states.png` 是 16:51 为导引芯片的 `?` 加的，只取 (176,0,16,16) 的 HELP 图标（和 eco `GuideButton` 同一格），同样逐字节来自 AE2，`screenStylesShipTheirOwnCopiesOfAe2ComponentArt` 一并核对。六张 288×256 / 256×256 的主机面板大图集（`PanelAtlas`）仍由 `IECOTier.getPanelAtlas` 逐张提供，eco 从中按几十个固定矩形取格子，不是小图标这一层。

代价也说明白：盈能箱子原本一张 `energized_me_chest.png` 同时画背景和按钮，拆开后这一屏会多一次纹理绑定；换来的是独立按钮与面板图标贴图文件从 20 张降到 1 张、底图里不再留重复像素、以后新增按钮只改格位不改底图。单屏绑定数不是唯一目标，长期维护成本和显存里的重复副本一起算才划算。

`WidgetAtlasContractTest` 钉住图集尺寸、SHA-256、`WidgetAtlas` 与 `PanelSpriteAtlas` 全部格位不越界不重叠且都有像素、图集里没有落在任何登记格之外的有像素点（早先 x=224 列曾留过三格未登记花纹），核对五个自绘入口和七处面板提供者都读共享图集/别名、五张旧散图与 16 张 `textures/gui/panel/*.png` 已不存在、别名路径没有物理文件、客户端 Mixin 已注册；`hostMarkersCarryTheThreeEcoMachinePatterns` 另把四格 marker 与三张 L1 atlas 逐像素对齐并断言三主机花纹互不相同；另核对两张 `vendor/ae2` 副本与 AE2 jar 逐字节一致、屏幕 JSON 不再出现 `ae2:textures`；`WirelessModuleGuideChipTest` 从共享图集裁出 (0,0)-(54,30) 两帧继续验芯片配色与位置，并把顶/底收边与四格卡面拼回 23×90 验接缝；`WirelessModuleBoosterDeckTest` 验卡面凹槽与槽位间距；`MusicRecorderResourcesTest` 和 `EnergizedMEChestResourceContractTest` 同步改到新图集与新绘制代码；解离器的 GameTest 改为从 `widgets.png` 取 (0,192,144,20) 校验面状态条每格底边，原 `meteorite_dissociator_face_states.png` 不再随包分发。

切割最怕的就是回到「AI 拼不齐组件和底图」的老问题。这次避开它的办法是：代码里只换纹理来源和 UV，屏幕坐标、点击热区、悬停偏移、状态切换逻辑一行没动，切割本身只是把原图像素原样搬格位。搬完拿 HEAD 原图逐像素比对过 12 组状态（解离器 6 组、箱子帮助 2 组、记录仪 2 组、无线模块 2 组），全部 diff=0。三处预期差异单独记着：齿轮按钮换成用户修复版（悬停态补回右上星芒 8 像素，普通态改内框配色）；解离器关闭按钮悬停原本读透明区，暂按普通态兜底；解离器左上角那个从未渲染过的 `?` 死像素清成槽底色。

所以底图仍然是界面主体，槽位、凹槽、进度条沟、弹窗面板都留在原图，只有带状态切换的按钮像素交给图集。以后加按钮只加格位，别再往底图角落塞备用格；真要退回某个按钮到原底图也不影响其他入口，但状态图会裂成两处，不建议开这个口子。
