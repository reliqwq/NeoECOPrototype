package cn.dancingsnow.neoecoprototype.api;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import net.minecraft.resources.ResourceLocation;

/**
 * The one 256x256 sheet holding every custom GUI widget our own code draws. The button section follows the
 * component classification in {@code 贴图工作区/最新内容/通用.png}: white button frames (single, first, middle,
 * last, plus their mirrored counterparts), 20x20 normal/hover bases (sample with a {@code ?} glyph and plain
 * base), standalone glyphs that shift down by one pixel on the light-blue hover base, and the palette/paging
 * strips. The composed cells at y=144..183 are assembled from those components so existing screens keep their
 * exact hit boxes and coordinates while sharing one texture bind. Non-button art (music recorder plates and
 * glyphs, dissociator face-state strip, wireless booster card icon, JEI star) and the 16 small host-panel icons of
 * {@link PanelSpriteAtlas} also live here. Each constant carries its pixel rect on that sheet; screens read it
 * with {@code blit} and LDLib2 panels with {@code SpriteTexture.of(TEXTURE).setSprite(u, v, width, height)}.
 *
 * <p>Two families intentionally stay outside this sheet. AE2 and eco standard widgets
 * ({@code IconButton}, {@code ActionButton}, {@code ToggleButton}, {@code UpgradesPanel}, the priority
 * button) are drawn by their own upstream classes; the screen styles that used to point at
 * {@code ae2:textures/guis/...} instead ship byte-identical local copies under
 * {@code textures/gui/vendor/ae2/}, the way eco vendors its AE2 component art. The host-panel icons eco
 * cuts with hardcoded {@code setSprite(0, 0, w, h)} are on this same sheet as cells of
 * {@link PanelSpriteAtlas}, resolved through logical aliases by {@code SpriteTexturePanelAtlasMixin}.
 */
public enum WidgetAtlas {
    // --- Component library: button frames, bases, glyphs and palette (通用.png) ---
    BUTTON_FRAME_SINGLE(0, 0, 22, 29),
    BUTTON_FRAME_FIRST(0, 32, 22, 24),
    BUTTON_FRAME_MIDDLE(0, 64, 22, 22),
    BUTTON_FRAME_LAST(0, 96, 22, 27),
    BUTTON_SAMPLE_NORMAL(32, 0, 18, 20),
    BUTTON_SAMPLE_HOVER(64, 0, 18, 20),
    BUTTON_BASE_NORMAL(32, 32, 18, 20),
    BUTTON_BASE_HOVER(64, 32, 18, 20),
    ICON_GEAR(35, 65, 12, 13),
    ICON_RESET(52, 66, 8, 11),
    ICON_TRASH(67, 67, 10, 11),
    ICON_UPLOAD(35, 83, 10, 11),
    ICON_GRID(52, 84, 8, 9),
    // Four 24x32 mirrored booster-slot cells, 32 apart, verbatim from 通用.png (96,0,24,128).
    BUTTON_FRAME_MIRROR_SINGLE(96, 0, 24, 32),
    BUTTON_FRAME_MIRROR_FIRST(96, 32, 24, 32),
    BUTTON_FRAME_MIRROR_MIDDLE(96, 64, 24, 32),
    BUTTON_FRAME_MIRROR_LAST(96, 96, 24, 32),
    // Empty-slot card placeholders from 通用.png (128,0,16,32): accel card on top, wireless booster below.
    // BOOSTER_CARD_ICON is a verbatim copy of GRAY_CAP_BOTTOM; the real card item is 无线升级卡.png.
    GRAY_CAP_TOP(128, 0, 16, 16),
    GRAY_CAP_BOTTOM(128, 16, 16, 16),
    GRAY_SWATCHES(0, 224, 48, 16),
    PAGING_ARROWS(0, 244, 48, 8),

    // --- Composed button cells assembled from the components above (18x20 each) ---
    CHEST_HELP_NORMAL(0, 144, 18, 20),
    CHEST_HELP_HOVER(18, 144, 18, 20),
    CHEST_GEAR_NORMAL(36, 144, 18, 20),
    CHEST_GEAR_HOVER(54, 144, 18, 20),
    WIRELESS_GUIDE_IDLE(72, 144, 18, 20),
    WIRELESS_GUIDE_HOVER(90, 144, 18, 20),
    // Legacy composite of FRAME_SINGLE + BUTTON_SAMPLE_*: still on the sheet, no longer drawn by the chip.
    WIRELESS_GUIDE_FRAMED_IDLE(128, 40, 22, 29),
    WIRELESS_GUIDE_FRAMED_HOVER(128, 72, 22, 29),
    DISSOCIATOR_FACES_NORMAL(108, 144, 18, 20),
    DISSOCIATOR_FACES_HOVER(126, 144, 18, 20),
    DISSOCIATOR_RESET_NORMAL(0, 164, 18, 20),
    DISSOCIATOR_RESET_HOVER(18, 164, 18, 20),
    DISSOCIATOR_CLOSE_NORMAL(36, 164, 18, 20),
    DISSOCIATOR_CLOSE_HOVER(54, 164, 18, 20),

    // --- Non-button art kept verbatim on the same sheet ---
    DISSOCIATOR_FACE_STATES(0, 192, 144, 20),
    MUSIC_PLATES(208, 0, 48, 16),
    MUSIC_GLYPHS(208, 16, 48, 16),
    JEI_STAR(208, 32, 16, 16),
    BOOSTER_CARD_ICON(128, 104, 16, 16),
    /** The 5x15 framed scrollbar thumb from 无线通讯.png (192,128), verbatim. */
    SCROLL_THUMB(148, 104, 5, 15);

    public static final int SIZE = 256;
    public static final ResourceLocation TEXTURE =
            NeoECOPrototype.id("textures/gui/widget/widgets.png");

    private final int u;
    private final int v;
    private final int width;
    private final int height;

    WidgetAtlas(int u, int v, int width, int height) {
        this.u = u;
        this.v = v;
        this.width = width;
        this.height = height;
    }

    public int u() {
        return u;
    }

    public int v() {
        return v;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }
}
