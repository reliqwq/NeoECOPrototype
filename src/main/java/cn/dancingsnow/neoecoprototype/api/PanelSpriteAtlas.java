package cn.dancingsnow.neoecoprototype.api;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The 16 small host-panel icons eco cuts with a hardcoded {@code setSprite(0, 0, w, h)}: tier badges,
 * host brackets, mode switches, the energised status lamp and the computation core glyphs.
 *
 * <p>They are not buttons - switches, tier badges, status lamps, host brackets and core glyphs - but they
 * all live as cells on {@link WidgetAtlas#TEXTURE}, so one texture bind and one upload serve every
 * panel icon and every button in our own screens. eco asks each icon by a {@link ResourceLocation}
 * and then applies its own UV, so each constant carries a logical {@link #alias()} path that never exists
 * as a file on disk. {@code SpriteTexturePanelAtlasMixin} intercepts
 * {@code SpriteTexture.of(alias)} on the client, swaps the image location to the shared sheet and adds
 * the cell's origin to every subsequent {@code setSprite} call - which also preserves eco's (0, 8)
 * second row on the two-row 13x16 markers.
 *
 * <p>The six full-size panel sheets in {@link PanelAtlas} are separate: eco reads dozens of fixed
 * rectangles out of those, and they still answer {@code IECOTier#getPanelAtlas}.
 */
public enum PanelSpriteAtlas {
    COMPUTATION_SWITCH_ON("computation_switch_on", 160, 0, 15, 26),
    COMPUTATION_SWITCH_ON_HOVER("computation_switch_on_hover", 160, 32, 15, 26),
    CRAFTING_MODE_BUTTON_ON("crafting_mode_button_on", 160, 64, 15, 26),
    CRAFTING_MODE_BUTTON_ON_HOVER("crafting_mode_button_on_hover", 160, 96, 15, 26),
    COMPUTATION_TIER("computation_tier", 160, 128, 13, 18),
    CRAFTING_TIER("crafting_tier", 160, 152, 13, 18),
    STORAGE_TIER("storage_tier", 160, 176, 13, 18),
    COMPUTATION_STATUS_0_ENERGIZED("computation_status_0_energized", 160, 200, 12, 12),
    COMPUTATION_MARKER("computation_marker", 192, 0, 13, 16),
    CRAFTING_MARKER("crafting_marker", 192, 24, 13, 16),
    HOST_MARKER("host_marker", 192, 48, 13, 16),
    STORAGE_MARKER("storage_marker", 192, 72, 13, 16),
    COMPUTATION_CORE("computation_core", 192, 96, 10, 6),
    COMPUTATION_CORE_ENERGIZED("computation_core_energized", 192, 108, 10, 6),
    COMPUTATION_LOWER("computation_lower", 192, 120, 10, 6),
    COMPUTATION_UPPER("computation_upper", 192, 132, 10, 5);

    private final String key;
    private final int u;
    private final int v;
    private final int width;
    private final int height;
    private final ResourceLocation alias;

    PanelSpriteAtlas(String key, int u, int v, int width, int height) {
        this.key = key;
        this.u = u;
        this.v = v;
        this.width = width;
        this.height = height;
        this.alias = NeoECOPrototype.id("textures/gui/panel_atlas/" + key + ".png");
    }

    public String key() {
        return key;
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

    /** The logical path we hand eco; no PNG exists here, the mixin resolves it to {@link WidgetAtlas#TEXTURE}. */
    public ResourceLocation alias() {
        return alias;
    }

    @Nullable
    public static PanelSpriteAtlas fromAlias(ResourceLocation location) {
        if (!NeoECOPrototype.MOD_ID.equals(location.getNamespace())
                || !location.getPath().startsWith("textures/gui/panel_atlas/")
                || !location.getPath().endsWith(".png")) {
            return null;
        }
        String name = location.getPath().substring("textures/gui/panel_atlas/".length(),
                location.getPath().length() - ".png".length());
        for (var cell : values()) {
            if (cell.key.equals(name)) {
                return cell;
            }
        }
        return null;
    }
}
