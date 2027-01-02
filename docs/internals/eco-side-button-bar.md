# eco 的侧栏按钮列：槽 + 按钮底 + 图标，三层拼

2027-01-02 追 eco 21.3.3 的 `cn.dancingsnow.neoecoae.gui.common.HostSideButtonBar`（L1 样板供应商 / 集成工作站左侧那一列）时读出来的。结论对我们是承重的两条：eco 从不把按钮整图预先烤进宿主面板，也从不往面板图集里补格——按钮列、按钮底、图标全是对现成散图/图集的 `SpriteTexture` 子区拼接。导引 `?` 也不是什么特殊芯片，就是这列里的一枚普通按钮。

`HostSideButtonBar` 的常量（`javap -p -c -constants`）：

| 名字 | 值 | 用处 |
|---|---|---|
| `WIDTH` | 23 | 槽图宽 |
| `BUTTON_WIDTH` / `BUTTON_HEIGHT` / `ICON_SIZE` | 16 | 按钮与图标边长 |
| `BUTTON_LEFT` | 4 | 按钮在槽内的 x |
| `FIRST_BUTTON_TOP` / `OTHER_BUTTON_TOP` | 3 / 2 | 第 0 枚与其余按钮在槽内的 y |
| `TOP_HEIGHT` / `MIDDLE_HEIGHT` / `BOTTOM_HEIGHT` | 30 / 24 / 27 | 三种槽图的高 |
| `FIRST_SEGMENT_STEP` / `MIDDLE_SEGMENT_STEP` | 23 / 22 | 槽顶步进 |

槽的选图与叠放：

- 槽贴图在 `textures/gui/common/side_bar/`，三张 `button_slot_up.png`（23×30）、`button_slot_middle.png`（23×24）、`button_slot_down.png`（23×27），另有 `gray_`、`mirrored_`、`gray_mirrored_` 前缀三套同尺寸变体；`grayLeft()` 传前缀 `"gray_"`。
- `create(...)` 按索引选槽：第 0 枚 `up`、末枚 `down`、其余 `middle`；`segmentTop(i) = (i == 0) ? 0 : 23 + (i - 1) * 22`。所以第 0、1 个槽叠 7 行（up 30 高，第二个从 23 起），此后每个 middle 步进 22，与 24 高的槽叠 2 行。整列高 `heightFor(n)`：`n == 1 → 30`，否则 `23 + (n - 2) * 22 + 27`。
- 每个槽是一个 `UIElement`，底图就是那张槽图；槽里 `addChild` 按钮，`applyButtonStyle` 只对 `Button`（`instanceof`）调 `placeButton(button, 4, i == 0 ? 3 : 2)`。

按钮与灯底：

- `createButton()` 造的是内部类 `AE2IconButton extends Button`。`drawBackgroundAdditional` 按 `State` 选 `ECOIcon.TOOLBAR_BUTTON_BACKGROUND` / `_FOCUS`（`DEFAULT` 且 `isFocused()`）/ `_HOVER`（`HOVERED` / `PRESSED`），画在 `(round(positionX) - 1, round(positionY) + 2)`。这三个格子都在 `textures/gui/vendor/ae2/states.png`：`(176,128)`、`(194,128)`、`(212,128)`，各 18×20。
- `drawContents`：`DEFAULT` 直接 `super`；悬停/按下时 `pose.translate(0, 1, 0)` 后再画，图标整体下沉 1px。按钮的 16×16 图标本身由 `Button` 的 `addPostIcon` 画。
- 图标全在 `states.png`：`ECOIcon` 枚举带 `(x, y)`（默认 16×16），`AETextures.icon(icon)` 就是 `SpriteTexture.of(eco:id("textures/gui/vendor/ae2/states.png")).setSprite(icon.x, icon.y, icon.w, icon.h)`。`ECOIcon.HELP` = `(176,0,16,16)`。

`?` 怎么来的：`GuideButton.create(player, page)` 只有一句组合——`HostSideButtonBar.createButton().noText().addPostIcon(AETextures.icon(ECOIcon.HELP))`，再挂 `setOnServerClick` 开 guide、`hoverTooltips` 填 `ButtonToolTips.OpenGuide` / `OpenGuideDetail`。`IntegratedWorkstationUI` 把 `GuideButton.create(...)` 摆在 `List.of(...)` 的**第 0 位**，和自动导出、输出开关、扩展按钮一起交给一次 `HostSideButtonBar.left(list)`，所以它用的就是 `up` 槽，和下面按钮同一套边框；截图里它看起来像独立块，只是因为一组到这里就结束了。

对我们的影响：面板 sheet 的第六个 `?` 字形格是多余的。按 eco 的做法改成 `?` 用 vendor 来的 AE2 `states.png` `(176,0,16,16)` HELP 格，`SpriteTexture` 切子区叠在 18×20 面上（居中 `(4,5)`）；`widgets.png` 里 `WIRELESS_GUIDE_IDLE` 面内那枚 `?` 之所以不能直接切，是因为它嵌在不透明底色 `9a9fb4` 上，切 6×9 会带一块底色。

17:08 实机截图还暴露了第二处差距：我们让 `?` 用 `BUTTON_FRAME_SINGLE`（22×29）单独挂在 (-19,0)，五枚动作按钮从 (-19,34) 起另起一列，中间留了 5px 空隙；而 eco 的 `?` 是同一个 `HostSideButtonBar.left(list)` 的第 0 枚，用 `up` 槽与下面紧挨着。于是把 `?` 换成 `BUTTON_FRAME_FIRST`（22×24）当列头，五枚动作用 `MIDDLE`×4 + `LAST`，从 `SIDE_Y=0` 起共用 1 行分隔边框、整列 134 高无空隙；逐像素核对过 `FIRST` 末行与 `MIDDLE` 首行完全相同（`SINGLE` 与 `FIRST` 不同，所以不能用 `SINGLE` 拼列）。细节和取舍记在 [wireless-module-ui.md](wireless-module-ui.md)。

17:18 用户又指出第三条：eco `AE2IconButton.drawContents` 在悬停/按下时把图标整体 `pose.translate(0, 1, 0)`，17:20 贴出的闪电科技（ae2lt）网络管理顶部工具栏按钮也是同一规则（亮蓝面 + 图标下移 1px），而我们之前把 `?` 的 1px 下移删掉了、五枚动作按钮也从没做过。定案：`FramedButton` 持有 glyph 子元素，在 `setButtonState(State)` 里除换面层外按面板级 `HOVER_ICON_SHIFT = 1` 调 `glyph.transform(t -> t.translate(0, ...))`（LDLib2 的 `Transform2D.translate` 是绝对像素平移，不累加、不触发 Taffy 重排，图标不参与命中测试），框和面不动，按下沿用悬停态。17:37 用户要求把这条定成硬约束（`AGENTS.md` §19），右侧四枚升级卡也一并接上：静态 `atlasTile` 读不到 `isHover()`，于是占位图案改由 `ItemSlot` 覆写 `drawSlotOverlay` 画 `BOOSTER_CARD_TEXTURE`、槽内卡片由 `drawItemStack` 画，两者在 `isHover()` 时平移 `HOVER_ICON_SHIFT`；`drawHover` 的冰蓝边框与蓝色洗色不动。

21:10 用户悬停升级槽后要求对照 eco 重查，撤掉了升级卡的冰蓝边框和蓝洗色：`IntegratedWorkstationUI` 的升级槽只设 `slotStyle` 的 `ECOIcon.BACKGROUND_UPGRADE` + `showSlotOverlayOnlyEmpty(true)`，hoverOverlay 用 LDLib2 默认的 `0x80000000`，没有自绘高亮。21:30 用户贴 eco 工作站截图和放大的槽列演示图说「我演示过啊……这个怎么放」，一度按 17:37 的演示把升级卡 1px 下移加了回来；21:46 用户直接定「右边的卡不需要下移啊，你看ae2原版」，于是再次撤掉匿名 `ItemSlot` 的 `drawSlotOverlay` / `drawItemStack` 覆写，回到 `new ItemSlot(module.boosterSlot(index))` + `slotStyle(style -> style.slotOverlay(BOOSTER_CARD_TEXTURE).showSlotOverlayOnlyEmpty(true))`。AE2 19.2.17 的原版判据：`AEBaseScreen.renderAppEngSlot` 用 `AppEngSlot.getIcon().getBlitter().dest(slot.x, slot.y)` 画占位图标、`drawItem` 与 `AbstractContainerScreen.renderSlot` 在固定槽坐标画物品，`renderSlotHighlight` 只画高亮线，`UpgradesPanel.drawSlot` 只画 18×18 背景，全都不随 hover 位移。1px 下移只属于 eco 侧栏按钮和我们的左侧按钮列，`AGENTS.md` §19 与 `WirelessModuleBoosterDeckTest.theBoosterPlaceholderStaysPutUnderThePointer` 同步，详见 [wireless-module-ui.md](wireless-module-ui.md)。
