package cn.dancingsnow.neoecoprototype.items;

import appeng.api.networking.IGridNode;
import appeng.core.localization.GuiText;
import cn.dancingsnow.neoecoae.gui.common.ECOModularUI;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import cn.dancingsnow.neoecoprototype.blockentity.wireless.WirelessChannelModuleBlockEntity;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.event.WirelessLinks;
import cn.dancingsnow.neoecoprototype.network.HighlightBlockPayload;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.IBindable;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.IDataSource;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import com.lowdragmc.lowdraglib2.gui.texture.ColorBorderTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextField;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import dev.vfyjxf.taffy.style.TaffyPosition;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/**
 * The communication core's panel, redrawn 2027-01-02 around the new one-sheet plate
 * ({@code textures/guis/wireless_channel_module.png}, 512x512): the plate is the left 177x247 block, and every
 * dynamic sprite - the network-state frames, node colour rings, tree row strips, the progress fill,
 * scrollbar thumb, switches, pager and action icons - is a cell of the same sheet's right-hand component
 * column. Nothing is
 * read from a second texture any more, which is what makes the sheet "the working texture": the empty space
 * beyond the components is where the multiblock faces will be drawn once the module grows them.
 *
 * <p>The three regions and what they answer:
 *
 * <ul>
 *   <li>The six small cards down the left edge are the six channel ports - the module's virtual node faces.
 *   Each carries its own colour ring and an occupancy bar; the tooltip names it and quotes its channels. A
 *   card's click selects the port and opens its node in the tree.</li>
 *   <li>The big recessed box in the middle is the tree: a device summary in the Lightning Tech
 *   network-management grammar - devices on the module's AE2 grid grouped by type with an xN count, each
 *   expandable to its individual machines and coordinates. The first device of each wireless link group is
 *   marked as that group's node, the machine the link card brought online rather than the neighbours wired
 *   in around it. A grey strip is a plain row, an ice-blue strip is the selected one, and a device that has
 *   dropped off the network reads in red - the panel's extra-fault colour. The two pager arrows and the
 *   three action buttons hang off the plate's left edge, and the sliver on the box's right edge is the
 *   scrollbar thumb.</li>
 *   <li>The middle band: three switches that read the module's health (controller, free channels, devices all
 *   online), and two recessed bars that meter the whole module - total channel drain on the top one, each
 *   node's share underneath. Only the lower one carries a percentage in the gap above it; the drain bar's
 *   raw channel counts stay in its tooltip.</li>
 * </ul>
 *
 * <p>Nothing here is a GameTest surface - LDLib2 screens never run headless - so the layout claims are intent
 * and the client pass is the reading.
 */
public final class WirelessChannelModuleUI {

    private static final ResourceLocation TEXTURE =
            NeoECOPrototype.id("textures/guis/wireless_channel_module.png");

    /**
     * The three text colours: the amount in use is blue, the ceiling it is measured against is red, and what
     * is left is green. Red doubles as the extra-fault colour of the tree's dead rows.
     */
    private static final int TEXT_USED = 0x337FF0;
    private static final int TEXT_FULL = 0xEC283C;
    private static final int TEXT_FREE = 0x61D389;

    /** RGB, not ARGB: the text renderer keeps the low 24 bits, so an {@code 0xff} prefix would read as pink. */
    private static final int COLOR = 0x404040;

    /** The plate's own size; the art is exactly this, with no transparent margin left. */
    private static final int WIDTH = 177;
    private static final int HEIGHT = 247;

    // ==================== the working sheet's component column ====================

    /**
     * The network-state icons: the sheet's green ring at (192,0) for base range, blue at (200,0) once the
     * range is expanded, orange at (208,0) for unlimited distance, and red at (192,8) for an extra fault.
     * The purple ring at (216,0) stays unused for now - cross-dimension status is not painted on this chip.
     */
    private static final int FRAME_SIZE = 8;
    private static final int FRAME_OK_U = 192;
    private static final int FRAME_OK_V = 0;
    private static final int FRAME_EXPANDED_U = 200;
    private static final int FRAME_UNLIMITED_U = 208;
    private static final int FRAME_FAULT_U = 192;
    private static final int FRAME_FAULT_V = 8;
    /** Status codes: 0 base, 1 expanded, 2 unlimited, 3 fault - fault wins over the range colour. */
    private static final int[] STATUS_U = {
            FRAME_OK_U, FRAME_EXPANDED_U, FRAME_UNLIMITED_U, FRAME_FAULT_U};
    private static final int[] STATUS_V = {
            FRAME_OK_V, FRAME_OK_V, FRAME_OK_V, FRAME_FAULT_V};

    /** One 120x19 grey strip per tree row, and its ice-blue twin for the selected row. */
    private static final int ROW_WIDTH = 120;
    private static final int ROW_HEIGHT = 19;
    private static final int ROW_PLAIN_U = 192;
    private static final int ROW_PLAIN_V = 32;
    private static final int ROW_ACTIVE_V = 64;

    /** Eighteen 8x8 node-colour cards, twelve across then six under: one colour per node face. */
    private static final int CARD_SIZE = 8;

    /**
     * The 15x3 blue fill of an occupancy bar - one dark-blue lip row over two bright-blue rows - drawn
     * across the recessed track by the panel's share of its capacity.
     */
    private static final int FILL_U = 192;
    private static final int FILL_V = 118;
    private static final int FILL_W = 15;
    private static final int FILL_H = 3;

    /**
     * The plate bakes the 5x82 scrollbar track at (162,39) with a two-pixel navy cap on top, framed by
     * white lines at 161 and 167. The moving thumb is the artist's separate 5x15 framed cell at
     * 无线通讯.png (192,128) - navy border, light-blue inner border, slate centre, dark-blue foot -
     * vendored into widgets.png as {@link WidgetAtlas#SCROLL_THUMB}. Drawing only the slate body over the
     * track would make the thumb invisible against its own background, so the framed cell is what travels,
     * and the track behind it is the plate's cap row stretched dark (see {@code TRACK_BODY_TEXTURE}).
     */
    private static final int THUMB_U = WidgetAtlas.SCROLL_THUMB.u();
    private static final int THUMB_V = WidgetAtlas.SCROLL_THUMB.v();
    private static final int THUMB_W = WidgetAtlas.SCROLL_THUMB.width();
    private static final int THUMB_H = WidgetAtlas.SCROLL_THUMB.height();
    private static final int THUMB_TOP_H = 2;
    private static final int THUMB_FOOT_H = 3;

    /** Two 15x23 switch faces: the first pair's green indicator is up, the second pair's is down. */
    private static final int SWITCH_W = 15;
    private static final int SWITCH_H = 23;
    private static final int SWITCH_ON_U = 240;
    private static final int SWITCH_OFF_U = 270;
    private static final int SWITCH_V = 128;

    /**
     * The five action buttons hang off the plate's left edge as the tail of the same framed column the
     * guide chip caps: the guide is FIRST (22x24) at y=0, these five follow with MIDDLE (22x22) and LAST
     * (22x27), all 22 wide, and the panel sheet's 16x14 white glyph cell rides in each frame's open centre.
     * The frames touch: each one's bottom border row is pixel-identical to the next one's top border row,
     * so the two boxes share that one-pixel divider row (the same splice the chest screen's guide and
     * workbench buttons use) and the whole six-button column is 134 tall, from y=0 down to y=134, with
     * no gap between the ? and the first action. Inside each opening sits the widget sheet's own 18x20
     * button face - the resting slate cell at rest, the lit blue cell under the pointer - so the composed
     * column reads the way the sheet's sample buttons do. Row order is ? then prev, next, refresh,
     * highlight, unlink - the same layout eco's HostSideButtonBar uses for its L1 pattern provider.
     */
    private static final int SIDE_X = -19;
    private static final int SIDE_Y = 0;
    /** The one border row two neighbouring frames share instead of stacking doubled. */
    private static final int SIDE_SHARED_ROW = 1;
    /**
     * Panel-wide hover rule, matching eco's AE2IconButton and the lightning toolbar: under the pointer the
     * icon shifts down one pixel while the frame and the face stay put. Applies to the six side buttons and
     * to the four booster upgrade cards alike.
     */
    private static final int HOVER_ICON_SHIFT = 1;
    private static final int SIDE_BUTTONS = 5;
    /** The 18x20 face fills the frame's opening: column 3 from the frame's left, row 1 from the top. */
    private static final int SIDE_FACE_X = 3;
    private static final int SIDE_FACE_W = 18;
    private static final int SIDE_FACE_H = 20;
    private static final int[] SIDE_FACE_Y = {1, 1, 1, 1, 1};
    /** Each frame's interior is 18 wide from column 3; the 16-wide glyph centres on column 4. */
    private static final int SIDE_GLYPH_X = 4;
    /** MIDDLE and LAST both open at row 1, so the 14-tall glyph centres at row 4. */
    private static final int[] SIDE_GLYPH_Y = {4, 4, 4, 4, 4};
    /** The glyph strip in the panel sheet: five 16x14 cells stacked at x=192, each one a clean cut. */
    private static final int SIDE_GLYPH_U = 192;
    private static final int SIDE_GLYPH_W = 16;
    private static final int SIDE_GLYPH_H = 14;
    private static final int[] SIDE_GLYPH_V = {162, 179, 193, 211, 226};

    // ==================== header ====================

    /** The title rides the plate's empty top band, leaving the framed search slot below it for typing. */
    private static final int TITLE_X = 10;
    private static final int TITLE_Y = 4;
    private static final int TITLE_WIDTH = 165;
    private static final int TITLE_HEIGHT = 12;
    private static final float TITLE_FONT = 7;

    /**
     * The framed search slot right of the lattice icon: a white 107x12 recess at (51, 21) whose two-pixel
     * dark header leaves an eight-pixel grey-blue interior at (52, 24). The field's hit box covers the whole
     * recess so clicking the white rim still focuses it, while its padding places the text on the interior.
     */
    private static final int SEARCH_X = 51;
    private static final int SEARCH_Y = 21;
    private static final int SEARCH_WIDTH = 107;
    private static final int SEARCH_HEIGHT = 12;
    private static final int SEARCH_TEXT_X = 52;
    private static final int SEARCH_TEXT_Y = 24;
    private static final int SEARCH_TEXT_WIDTH = 105;
    private static final int SEARCH_TEXT_HEIGHT = 8;

    /**
     * The network-status button is the plate's baked 12x12 chip at (13, 21), left of the dotted lattice.
     * Its 8x8 centre (15, 23) carries the grey broken-corner box; repainting just that centre lets the
     * button answer for the network - one of the five coloured gears for the booster ladder, or the red
     * broken-corner frame for an extra fault - while the chip's frame, its two legs and the dotted lattice
     * at (35, 19) stay as the artist drew them. Child coordinates are parent-relative in Taffy, so the
     * icon's offset is inside the face, not a plate coordinate.
     */
    private static final int STATUS_X = 13;
    private static final int STATUS_Y = 21;
    private static final int STATUS_WIDTH = 12;
    private static final int STATUS_HEIGHT = 12;
    private static final int STATUS_ICON_X = 2;
    private static final int STATUS_ICON_Y = 2;

    // ==================== the six node cards ====================

    private static final int PORT_X = 9;
    private static final int PORT_Y = 39;
    private static final int PORT_WIDTH = 19;
    private static final int PORT_HEIGHT = 12;
    private static final int PORT_PITCH = 13;
    /** The 4x4 hollow ring lands on the plate's baked circle (11,43); the blue bar on its slot (12,49). */
    private static final int PORT_CHIP_X = 2;
    private static final int PORT_CHIP_DY = 4;
    private static final int PORT_BAR_X = 3;
    private static final int PORT_BAR_DY = 10;
    private static final int PORT_BAR_WIDTH = 15;
    private static final int PORT_BAR_HEIGHT = 3;
    private static final int RING_SIZE = 4;

    // ==================== the tree box ====================

    /** The plate's white inner frame is x 36 / 157 and y 38 / 121, so the rows fill x 37..156, y 39..118. */
    private static final int TREE_X = 37;
    private static final int TREE_Y = 39;
    private static final int TREE_WIDTH = 120;
    private static final int TREE_ROW_HEIGHT = 20;
    /** Four 20-pixel rows fill the box's 82 interior pixels with room for the row shadow. */
    private static final int TREE_ROWS = 4;
    private static final int TREE_TOGGLE_X = 2;
    /**
     * The fold arrows come verbatim from 贴图工作区/最新内容/加号与减号.png: a right-pointing chevron at
     * (3,5,8,8) for a folded group and a downward chevron at (19,5,8,8) for an expanded one, replacing the
     * text plus and minus that did not fit the panel's 7-pixel font.
     */
    private static final ResourceLocation TOGGLE_SHEET =
            NeoECOPrototype.id("textures/gui/widget/tree_toggle.png");
    private static final int TOGGLE_SIZE = 8;
    private static final int TOGGLE_COLLAPSED_U = 3;
    private static final int TOGGLE_EXPANDED_U = 19;
    private static final int TOGGLE_V = 5;
    private static final int TREE_CHIP_X = 14;
    private static final int TREE_INDENT = 12;
    private static final int TREE_NAME_X = 30;
    private static final int TREE_NAME_WIDTH = 58;
    private static final int TREE_CHAN_WIDTH = 26;
    private static final int DEVICE_ICON_SIZE = 16;
    private static final float TREE_FONT = 7;

    /**
     * The scrollbar: the plate's baked 5-pixel column at x 162..166, y 39..120, framed by white lines at
     * 161 and 167. The moving thumb rides on that exact column - not on the 3-pixel groove to its left -
     * and the whole 5x82 column is the wheel, click and drag target.
     */
    private static final int SCROLL_THUMB_X = 162;
    private static final int SCROLL_Y = 39;
    private static final int SCROLL_TRACK_HEIGHT = 82;
    /**
     * The thumb never grows past half the track. A tree that fits would otherwise stretch it over the whole
     * column, and since the framed thumb's slate centre is the plate's own track colour, a full-height thumb
     * reads as baked art rather than as something to grab.
     */
    private static final int THUMB_MAX_H = SCROLL_TRACK_HEIGHT / 2;

    // ==================== the middle band ====================

    /** Three 15x23 switch faces, the plate spacing them twenty-two apart. */
    private static final int[] SWITCH_X = {10, 32, 54};
    private static final int SWITCH_Y = 133;

    /** Two 91x10 recessed bars: actual channel occupancy on top, busy-node share underneath. */
    private static final int BAR_X = 77;
    private static final int BAR_WIDTH = 91;
    /** The reading sits in the gap above the lower recess; the upper bar reads only through its tooltip. */
    private static final int BAR_READING_Y = 142;
    private static final int BAR_READING_HEIGHT = 6;
    private static final int BAR1_Y = 132;
    private static final int BAR2_Y = 149;
    /** Both middle bars start their chip fill on the recess's first inner column, flush against the white frame. */
    private static final int BAR_FILL_X = 77;
    /**
     * Both bars are built from the same eight-by-seven slices of the sheet's port-coloured cards, eleven
     * across. The top bar's fill area is the actual used / total channel share; the lower bar's fill area
     * is the busy / six node share. Each chip is cropped to its visible width so the fill stays proportional.
     */
    private static final int SHARE_CHIP_W = 8;
    private static final int SHARE_CHIP_H = 7;
    private static final int SHARE_CHIP_CELLS = 11;
    private static final int SHARE_CHIP_DY = 2;

    /** The tree's page number still rides the first bar; its arrows and the three actions moved left. */
    private static final int PAGER_Y = 131;
    private static final int PAGE_TEXT_X = 98;
    private static final int PAGE_TEXT_WIDTH = 52;

    // ==================== bottom grid and booster column ====================

    /**
     * The art draws the slot interiors at (8, 167) and every eighteen pixels after, 16x16 each. The widget is
     * an 18-pixel box with one pixel of padding, so the item lands on the recess only when the box starts one
     * pixel left and two above the recess - measured off the plate, not guessed.
     */
    private static final int INVENTORY_X = 7;
    private static final int INVENTORY_Y = 166;
    private static final int INVENTORY_PITCH = 18;
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_PADDING = 1;

    /**
     * The booster column, attached to the plate's right edge: FIRST + two MIDDLE + LAST from the four
     * 24x32 mirrored slot frames in {@link WidgetAtlas}, verbatim from 通用.png (96,0,24,128) and spliced
     * with one shared divider row. The fourth cell SINGLE is for a one-card column and is not used here.
     * Each frame carries a 16-wide transparent window for the 16x16 card icon.
     *
     * <p>It starts at 174, one pixel left of the plate's highlight column: measured, columns 175 and 176
     * of {@code wireless_channel_module.png} are the highlight line (242,242,242) and the dark outline
     * (65,63,84). At 174 the frame's first column (fill) lands on the plate's fill and its second column
     * (white) lands exactly on the highlight line, so the highlight runs unbroken down the seam; the card
     * window starts at 176, right after the highlight. The slot widget is an 18-pixel box with one pixel
     * of padding, so a slot one pixel left and one above an icon lands the 16x16 booster exactly on that
     * window, whether the slot holds a card or not.
     */
    private static final int BOOSTER_X = 174;
    private static final int BOOSTER_Y = 0;
    private static final int BOOSTER_WIDTH = 24;
    private static final int BOOSTER_ICON_INSET_X = 2;
    /**
     * The four mirrored frames in 通用.png (96,0,24,128) are two views of the same grammar: SINGLE is for a
     * one-card column, while FIRST / MIDDLE / LAST splice into a multi-card column. Our four booster slots
     * are the latter, sharing one divider row between neighbours the way the left button column does.
     * Their drawn heights inside the 32-pixel source cells are 23 / 18 / 18 / 25, so the frames land at
     * 0 / 22 / 39 / 56 and each 16-pixel card window starts +6 / +1 / +1 / +1 from its own frame top.
     */
    private static final WidgetAtlas[] BOOSTER_FRAMES = {
            WidgetAtlas.BUTTON_FRAME_MIRROR_FIRST,
            WidgetAtlas.BUTTON_FRAME_MIRROR_MIDDLE,
            WidgetAtlas.BUTTON_FRAME_MIRROR_MIDDLE,
            WidgetAtlas.BUTTON_FRAME_MIRROR_LAST};
    private static final int[] BOOSTER_FRAME_TOP = {0, 22, 39, 56};
    private static final int[] BOOSTER_ICON_TOP = {6, 23, 40, 57};

    /** A pale wash over the selected tree row. */
    private static final ColorRectTexture SELECTED_TINT = new ColorRectTexture(0x55_FF_FF_FF);
    private static final ColorRectTexture HOVER_TINT = new ColorRectTexture(0x66_9C_D3_FF);
    private static final ColorRectTexture PRESSED_TINT = new ColorRectTexture(0x66_9C_D3_FF);
    /** The grey booster placeholder from 通用.png (128,16,16,16), shown only while the slot is empty. */
    private static final SpriteTexture BOOSTER_CARD_TEXTURE = SpriteTexture.of(WidgetAtlas.TEXTURE)
            .setSprite(WidgetAtlas.BOOSTER_CARD_ICON.u(), WidgetAtlas.BOOSTER_CARD_ICON.v(),
                    WidgetAtlas.BOOSTER_CARD_ICON.width(), WidgetAtlas.BOOSTER_CARD_ICON.height());
    /**
     * The chip's baked 12x12 face: a dark 0x787E97 outer ring around the 8x8 broken-corner recess. The
     * status icon covers only the recess, so the outer ring stays visible as the artist drew it.
     */
    private static final SpriteTexture STATUS_FACE = SpriteTexture.of(TEXTURE)
            .setSprite(STATUS_X, STATUS_Y, STATUS_WIDTH, STATUS_HEIGHT);

    /**
     * The guide chip is the FIRST button of the same side column as the five actions, not a separate
     * floating chip: FIRST (22x24) shares its bottom border row with the MIDDLE frame below, so there is
     * no gap between the ? and the column. Like the rest of the column it is spliced from the hollow white
     * frame, the same 18x20 blank face (resting slate, lit blue on hover) in the opening at (3,3), and a
     * 16x16 icon laid centred on the face at device pixel resolution. The icon is AE2's HELP glyph out of
     * the vendored states sheet, which is how eco's HostSideButtonBar stacks its own chips too
     * (button_slot_* + an 18x20 button base + an icon); nothing is painted into our panel sheet for it.
     * The frame starts at (-19, 0), aligning its top dark row with the plate's top outline and its inset
     * button's right dark column with the plate's white highlight at x=1, the same alignment eco's
     * integrated workstation uses. Its 22nd column lands on the plate's fill at x=2.
     *
     * <p>Its bounds are the whole frame, not just the box inside it, so the frame's border and shadow band
     * are part of the hit target as well - at that size the difference is a few pixels nobody aims at, and a
     * button that is smaller than the thing the player sees reads as a dead edge.
     */
    private static final int GUIDE_CHIP_X = -19;
    private static final int GUIDE_CHIP_Y = 0;
    private static final int GUIDE_CHIP_WIDTH = WidgetAtlas.BUTTON_FRAME_FIRST.width();
    private static final int GUIDE_CHIP_HEIGHT = WidgetAtlas.BUTTON_FRAME_FIRST.height();
    /** The FIRST frame's opening is the same 18x20 window, inset 3 from the frame's left and top. */
    private static final int GUIDE_FACE_X = 3;
    private static final int GUIDE_FACE_Y = 3;
    private static final int GUIDE_FACE_WIDTH = WidgetAtlas.BUTTON_BASE_NORMAL.width();
    private static final int GUIDE_FACE_HEIGHT = WidgetAtlas.BUTTON_BASE_NORMAL.height();
    /**
     * The ? glyph is AE2's own HELP icon out of the vendored states sheet, read the way eco's
     * HostSideButtonBar reads its icons: a 16x16 transparent cell at (176,0), no sixth cell on the
     * panel sheet.
     */
    private static final ResourceLocation GUIDE_GLYPH_SHEET =
            NeoECOPrototype.id("textures/gui/vendor/ae2/states.png");
    private static final int GUIDE_GLYPH_U = 176;
    private static final int GUIDE_GLYPH_V = 0;
    private static final int GUIDE_GLYPH_W = 16;
    private static final int GUIDE_GLYPH_H = 16;
    /** eco's third toolbar-button face, ECOIcon.TOOLBAR_BUTTON_BACKGROUND_FOCUS at (212,128,18,20). */
    private static final int ECO_FOCUS_U = 212;
    private static final int ECO_FOCUS_V = 128;
    /** The icon sits centred on the 18x20 face: one pixel either side, two above and two below. */
    private static final int GUIDE_GLYPH_X = 4;
    private static final int GUIDE_GLYPH_Y = 5;

    /**
     * Where the chip takes the player: AE2's guide id, and our own page inside it. Pages are found by the
     * guide folder rather than the namespace, so {@code assets/neoecoprototype/ae2guide/**} is part of the
     * same book as AE2's pages - the id of a page is its namespace plus its path under that folder.
     */
    private static final ResourceLocation AE2_GUIDE_ID = ResourceLocation.fromNamespaceAndPath("ae2", "guide");
    private static final ResourceLocation GUIDE_PAGE =
            NeoECOPrototype.id("neoecoprototype_intro/subsystem_channel_module.md");

    private WirelessChannelModuleUI() {
    }

    public static ModularUI create(WirelessChannelModuleBlockEntity module, Player player) {
        Panel panel = new Panel(player);
        panel.pin(module);

        UIElement root = new UIElement()
                .layout(layout -> layout.width(WIDTH).height(HEIGHT))
                // The guide chip sits left of the plate, so the root must not clip what falls outside it.
                .style(style -> style.overflowVisible(true).backgroundTexture(
                        SpriteTexture.of(TEXTURE).setSprite(0, 0, WIDTH, HEIGHT)));

        // Header: title flush left on the plate's empty top band, the search slot and network status below it.
        root.addChild(label(Component.translatable("gui.neoecoprototype.wireless_module.title"),
                Horizontal.LEFT, TITLE_X, TITLE_Y, TITLE_WIDTH, TITLE_HEIGHT, COLOR, TITLE_FONT));
        root.addChild(panel.searchField());
        root.addChild(panel.levelDisplay());

        // Left edge: the six node cards, each a click target with its colour ring and occupancy bar.
        for (int index = 0; index < WirelessChannelModuleBlockEntity.MAX_PORTS; index++) {
            root.addChild(panel.portCard(index));
        }

        // The tree box: four visible rows over the plate's recess, plus the framed scrollbar on its groove.
        ScrollBar scrollBar = panel.scrollBar();
        for (int slot = 0; slot < TREE_ROWS; slot++) {
            root.addChild(panel.treeRow(slot));
        }
        root.addChild(scrollBar);
        root.addChild(panel.scrollRequest());
        // A drag continues even when the pointer leaves the narrow groove, so mouse move and release are
        // watched on the root, which every mouse event bubbles up to.
        root.addEventListener(UIEvents.MOUSE_MOVE, scrollBar::onMouseMove);
        root.addEventListener(UIEvents.MOUSE_UP, scrollBar::onMouseUp);
        root.addChild(panel.portTooltip());
        root.addEventListener(UIEvents.MOUSE_MOVE,
                event -> panel.updatePortTooltip(event.x, event.y));

        // Middle band: three health switches, two metered bars, pager and actions riding the bars.
        root.addChild(panel.healthSwitch(0, "gui.neoecoprototype.wireless_module.tip_switch_controller"));
        root.addChild(panel.healthSwitch(1, "gui.neoecoprototype.wireless_module.tip_switch_free"));
        root.addChild(panel.healthSwitch(2, "gui.neoecoprototype.wireless_module.tip_switch_fault"));
        root.addChild(panel.drainBar());
        root.addChild(bound(() -> panel.portReading, Horizontal.RIGHT,
                BAR_X, BAR_READING_Y, BAR_WIDTH, BAR_READING_HEIGHT, COLOR, 7, TextWrap.NONE));
        root.addChild(panel.shareBar());
        root.addChild(bound(() -> panel.treePageText, Horizontal.CENTER,
                PAGE_TEXT_X, PAGER_Y + 3, PAGE_TEXT_WIDTH, TITLE_HEIGHT, COLOR, 7, TextWrap.NONE));

        // The guide chip and the five action buttons hang off the plate's left edge.
        root.addChild(guideButton(panel::openGuidePage));
        root.addChild(panel.guideChipPulse());
        root.addChild(sideButton(0, "gui.neoecoprototype.wireless_module.tip_prev",
                () -> panel.turnTreePage(-1)));
        root.addChild(sideButton(1, "gui.neoecoprototype.wireless_module.tip_next",
                () -> panel.turnTreePage(1)));
        root.addChild(sideButton(2, "gui.neoecoprototype.wireless_module.tip_refresh", panel::refresh));
        root.addChild(sideButton(3, "gui.neoecoprototype.wireless_module.tip_highlight",
                panel::highlightSelected));
        root.addChild(sideButton(4, "gui.neoecoprototype.wireless_module.tip_unlink", panel::unlinkSelected));

        // Four L1 signal booster cards, in the column AE2 keeps for upgrades. What they buy is the bind range:
        // the config's limit doubled per card installed, and no limit once all four are in.
        addBoosterColumn(root);
        for (int index = 0; index < WirelessChannelModuleBlockEntity.MAX_BOOSTERS; index++) {
            addBoosterCell(root, module, index);
        }

        // Bottom: the player's own inventory, drawn by the plate as a nine-by-four block.
        Inventory inventory = player.getInventory();
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                root.addChild(inventorySlot(inventory, 9 + row * 9 + column,
                        INVENTORY_X + column * INVENTORY_PITCH, INVENTORY_Y + row * INVENTORY_PITCH));
            }
        }
        for (int column = 0; column < 9; column++) {
            root.addChild(inventorySlot(inventory, column,
                    INVENTORY_X + column * INVENTORY_PITCH, INVENTORY_Y + 3 * INVENTORY_PITCH));
        }

        panel.refresh();
        return ECOModularUI.create(root, player);
    }

    // ==================== widgets ====================

    private static Label label(Component text, Horizontal align, int x, int y, int width, int height,
                               int color, float fontSize) {
        Label label = new Label();
        label.setText(text);
        label.textStyle(style -> style.textWrap(TextWrap.NONE).textShadow(false)
                .textColor(color).fontSize(fontSize).textAlignHorizontal(align));
        label.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(x).top(y).width(width).height(height));
        label.setAllowHitTest(false);
        return label;
    }

    /** A label whose text is pushed from the server: the whole panel's read-outs travel this way. */
    private static Label bound(java.util.function.Supplier<Component> getter, Horizontal align,
                               int x, int y, int width, int height, int color, float fontSize,
                               TextWrap wrap) {
        Label label = new Label();
        label.setText(getter.get());
        label.textStyle(style -> style.textWrap(wrap).textShadow(false)
                .textColor(color).fontSize(fontSize).textAlignHorizontal(align));
        label.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(x).top(y).width(width).height(height));
        label.setAllowHitTest(false);
        label.bind(DataBindingBuilder.componentS2C(getter).build());
        return label;
    }

    /**
     * One side button, spliced rather than painted: the widget sheet's hollow white frame is the button
     * texture, the same sheet's 18x20 button face fills the frame's opening, and the panel sheet's white
     * glyph cell rides on the face. The face swaps the resting slate for the lit blue one while the
     * pointer is over the button, and the glyph shifts down one pixel under the pointer. Row order is prev,
     * next, refresh, highlight, unlink.
     */
    private static Button sideButton(int row, String tooltipKey, Runnable action) {
        WidgetAtlas frame = sideFrame(row);
        FramedButton button = new FramedButton(frame,
                WidgetAtlas.BUTTON_BASE_NORMAL, WidgetAtlas.BUTTON_BASE_HOVER);
        button.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(SIDE_X).top(sideTop(row))
                .width(frame.width()).height(frame.height()).paddingAll(0));
        UIElement face = new UIElement();
        face.setAllowHitTest(false);
        face.style(style -> style.backgroundTexture(widgetFace(WidgetAtlas.BUTTON_BASE_NORMAL)));
        face.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(SIDE_FACE_X).top(SIDE_FACE_Y[row])
                .width(SIDE_FACE_W).height(SIDE_FACE_H));
        UIElement glyph = new UIElement();
        glyph.setAllowHitTest(false);
        glyph.style(style -> style.backgroundTexture(SpriteTexture.of(TEXTURE)
                .setSprite(SIDE_GLYPH_U, SIDE_GLYPH_V[row], SIDE_GLYPH_W, SIDE_GLYPH_H)));
        glyph.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(SIDE_GLYPH_X).top(SIDE_GLYPH_Y[row])
                .width(SIDE_GLYPH_W).height(SIDE_GLYPH_H));
        button.addChild(face);
        button.addChild(glyph);
        button.setGlyph(glyph);
        button.setFace(face);
        button.setOnServerClick(event -> action.run());
        button.addEventListener(UIEvents.HOVER_TOOLTIPS, event ->
                event.hoverTooltips = new HoverTooltips(List.of(Component.translatable(tooltipKey)),
                        null, null, null));
        return button;
    }

    /**
     * A framed button: the frame stays put as the button's own texture, and the state is spent on the face
     * cell sitting in the opening and on the icon, which shifts down one pixel under the pointer - the same
     * translation eco's AE2IconButton.drawContents applies. The three face cells follow eco's
     * drawBackgroundAdditional: resting slate (DEFAULT), eco's focus face (DEFAULT && isFocused), and the
     * lit blue face (HOVERED / PRESSED).
     */
    private static final class FramedButton extends Button {
        private final WidgetAtlas idleFace;
        private final WidgetAtlas litFace;
        private UIElement face;
        private UIElement glyph;
        private State paintedState;
        private boolean paintedFocus;

        private FramedButton(WidgetAtlas frame, WidgetAtlas idleFace, WidgetAtlas litFace) {
            super();
            noText();
            this.idleFace = idleFace;
            this.litFace = litFace;
            buttonStyle(style -> style
                    .baseTexture(widgetFace(frame))
                    .hoverTexture(widgetFace(frame))
                    .pressedTexture(widgetFace(frame)));
        }

        private void setGlyph(UIElement glyph) {
            this.glyph = glyph;
        }

        private void setFace(UIElement face) {
            this.face = face;
            paintFace(State.DEFAULT);
        }

        @Override
        protected void setButtonState(State state) {
            super.setButtonState(state);
            paintFace(state);
        }

        /** Focus changes do not go through setButtonState, so the face is re-checked on the draw pass. */
        @Override
        public void drawBackgroundAdditional(GUIContext context) {
            super.drawBackgroundAdditional(context);
            if (getState() != paintedState || isFocused() != paintedFocus) {
                paintFace(getState());
            }
        }

        private void paintFace(State state) {
            paintedState = state;
            paintedFocus = isFocused();
            if (face == null) {
                return;
            }
            IGuiTexture faceTexture;
            if (state == State.DEFAULT && isFocused()) {
                faceTexture = SpriteTexture.of(GUIDE_GLYPH_SHEET)
                        .setSprite(ECO_FOCUS_U, ECO_FOCUS_V,
                                WidgetAtlas.BUTTON_BASE_NORMAL.width(),
                                WidgetAtlas.BUTTON_BASE_NORMAL.height());
            } else {
                faceTexture = widgetFace(state == State.DEFAULT ? idleFace : litFace);
            }
            face.style(style -> style.backgroundTexture(faceTexture));
            if (glyph != null) {
                glyph.transform(transform -> transform.translate(
                        0, state == State.DEFAULT ? 0 : HOVER_ICON_SHIFT));
            }
        }
    }

    /** The action rows continue the column the guide chip caps with FIRST: MIDDLE fills it, LAST closes it. */
    private static WidgetAtlas sideFrame(int row) {
        if (row == SIDE_BUTTONS - 1) {
            return WidgetAtlas.BUTTON_FRAME_LAST;
        }
        return WidgetAtlas.BUTTON_FRAME_MIDDLE;
    }

    /**
     * The first action starts right below the guide chip's FIRST frame, sharing its bottom border row;
     * each later frame's own height pushes the next down minus that same shared row.
     */
    private static int sideTop(int row) {
        int top = SIDE_Y + WidgetAtlas.BUTTON_FRAME_FIRST.height() - SIDE_SHARED_ROW;
        for (int index = 0; index < row; index++) {
            top += sideFrame(index).height() - SIDE_SHARED_ROW;
        }
        return top;
    }

    /** One button cell off the shared widget sheet at its own native size. */
    private static IGuiTexture widgetFace(WidgetAtlas cell) {
        return SpriteTexture.of(WidgetAtlas.TEXTURE).setSprite(
                cell.u(), cell.v(), cell.width(), cell.height());
    }

    /**
     * The chip is spliced the same way the side buttons are: the FIRST white frame (22x24) caps the column
     * and shares its bottom border row with the first action below, the same blank 18x20 face fills the
     * opening at (3,3) - resting slate, lit blue under the pointer - and the vendored states sheet's HELP
     * icon rides on the face at device pixel resolution. The frame never moves and the pointer swaps the
     * face under the ? while shifting the icon down one pixel, the same way eco's AE2IconButton answers.
     * Pressed reuses the hovered face and shift: the art carries no third state.
     */
    private static Button guideButton(Runnable action) {
        WidgetAtlas frame = WidgetAtlas.BUTTON_FRAME_FIRST;
        FramedButton button = new FramedButton(frame,
                WidgetAtlas.BUTTON_BASE_NORMAL, WidgetAtlas.BUTTON_BASE_HOVER);
        button.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(GUIDE_CHIP_X).top(GUIDE_CHIP_Y)
                .width(GUIDE_CHIP_WIDTH).height(GUIDE_CHIP_HEIGHT).paddingAll(0));
        UIElement face = new UIElement();
        face.setAllowHitTest(false);
        face.style(style -> style.backgroundTexture(widgetFace(WidgetAtlas.BUTTON_BASE_NORMAL)));
        face.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(GUIDE_FACE_X).top(GUIDE_FACE_Y)
                .width(GUIDE_FACE_WIDTH).height(GUIDE_FACE_HEIGHT));
        UIElement glyph = new UIElement();
        glyph.setAllowHitTest(false);
        glyph.style(style -> style.backgroundTexture(SpriteTexture.of(GUIDE_GLYPH_SHEET)
                .setSprite(GUIDE_GLYPH_U, GUIDE_GLYPH_V, GUIDE_GLYPH_W, GUIDE_GLYPH_H)));
        glyph.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(GUIDE_GLYPH_X).top(GUIDE_GLYPH_Y)
                .width(GUIDE_GLYPH_W).height(GUIDE_GLYPH_H));
        button.addChild(face);
        button.addChild(glyph);
        button.setGlyph(glyph);
        button.setFace(face);
        button.setOnServerClick(event -> action.run());
        button.addEventListener(UIEvents.HOVER_TOOLTIPS, event ->
                event.hoverTooltips = new HoverTooltips(
                        List.of(
                                Component.translatable("gui.tooltips.ae2.OpenGuide"),
                                Component.translatable("gui.tooltips.ae2.OpenGuideDetail")
                                        .withStyle(ChatFormatting.GRAY)),
                        null, null, null));
        return button;
    }

    /** A flat coloured box or sprite slice, used where the plate has no art to sit a widget on. */
    private static UIElement filled(IGuiTexture texture, int x, int y, int width, int height) {
        UIElement element = new UIElement();
        element.setAllowHitTest(false);
        element.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(x).top(y).width(width).height(height));
        element.style(style -> style.backgroundTexture(texture));
        return element;
    }

    private static UIElement atlasTile(WidgetAtlas cell, int x, int y) {
        return filled(SpriteTexture.of(WidgetAtlas.TEXTURE)
                .setSprite(cell.u(), cell.v(), cell.width(), cell.height()), x, y, cell.width(), cell.height());
    }

    /** The art draws every cell, so the widget contributes no recess of its own. */
    private static ItemSlot inventorySlot(Inventory inventory, int index, int x, int y) {
        ItemSlot widget = new ItemSlot(new Slot(inventory, index, 0, 0));
        widget.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        widget.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(x).top(y).width(SLOT_SIZE).height(SLOT_SIZE).paddingAll(SLOT_PADDING));
        return widget;
    }

    /** The multi-card booster column: FIRST + two MIDDLE + LAST, sharing one divider row at each seam. */
    private static void addBoosterColumn(UIElement root) {
        for (int index = 0; index < BOOSTER_FRAMES.length; index++) {
            root.addChild(atlasTile(BOOSTER_FRAMES[index], BOOSTER_X,
                    BOOSTER_Y + BOOSTER_FRAME_TOP[index]));
        }
    }

    /**
     * One booster cell: the shared sheet paints the mirror frame, and LDLib2's ItemSlot paints the 16x16
     * card placeholder only while empty with its default hover highlight, matching AE2's upgrade slots.
     * Placing the 18-pixel box one pixel left and one above the window makes the one-pixel padding land
     * the 16x16 item exactly on that icon. Unlike eco's side buttons, upgrade slots do not shift on hover.
     */
    private static void addBoosterCell(UIElement root, WirelessChannelModuleBlockEntity module, int index) {
        int cellTop = BOOSTER_Y + BOOSTER_ICON_TOP[index];
        // The mirrored frame's window is transparent and sits outside the plate's 176px body, so an empty
        // slot relied on its grey card overlay to cover the world behind it. Once a card is placed that
        // overlay disappears and the dark world shows through; give the 16x16 window the plate's own slot
        // interior so the card always sits on the same slate backing.
        root.addChild(filled(new ColorRectTexture(0xFF_ADB0_C4),
                BOOSTER_X + BOOSTER_ICON_INSET_X, cellTop, 16, 16));
        ItemSlot widget = new ItemSlot(module.boosterSlot(index));
        widget.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
        widget.slotStyle(style -> style.slotOverlay(BOOSTER_CARD_TEXTURE).showSlotOverlayOnlyEmpty(true));
        // Same recipe as eco's IntegratedWorkstationUI: replace the slot's vanilla item tooltip (which
        // brings GuideME's handbook hint and the mod name) with AE2's compact compatible-upgrades list.
        // ItemSlot registers its own hoverTooltips listener in its constructor, and listeners added later
        // run first, so stop the remaining listeners on this element or the item tooltip wins back.
        widget.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            List<Component> lines = new ArrayList<>();
            lines.add(GuiText.CompatibleUpgrades.text());
            lines.add(GuiText.CompatibleUpgrade.text(
                    ModRegistration.L1_SIGNAL_BOOSTER_CARD.get().getDescription(),
                    WirelessChannelModuleBlockEntity.MAX_BOOSTERS).withStyle(ChatFormatting.GRAY));
            event.hoverTooltips = new HoverTooltips(lines, null, null, null);
            event.stopLaterPropagation();
        });
        widget.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                .left(BOOSTER_X + BOOSTER_ICON_INSET_X - SLOT_PADDING)
                .top(cellTop - SLOT_PADDING)
                .width(SLOT_SIZE).height(SLOT_SIZE)
                .paddingAll(SLOT_PADDING));
        root.addChild(widget);
    }

    // ==================== sheet-driven widgets ====================

    /**
     * The colour card for one node face: twelve across on the sheet's first strip, six on the second.
     */
    private static int cardU(int slot) {
        return slot < 12 ? 192 + slot * CARD_SIZE : 192 + (slot - 12) * CARD_SIZE;
    }

    private static int cardV(int slot) {
        return slot < 12 ? 96 : 104;
    }

    /** The eighteen port bases, read off the sheet's colour cards: index i is port i's own colour. */
    private static final int[] PORT_COLOURS = {
            0xFF17B86D, 0xFF3894FF, 0xFFEC8600, 0xFFCCCCCC, 0xFFCC493D, 0xFFFFB2D8,
            0xFF2CCDB1, 0xFFCC4BBD, 0xFF6056AF, 0xFF6F8259, 0xFF508457, 0xFFEFC700,
            0xFF72B036, 0xFF3AD8CB, 0xFFC93BED, 0xFF06DFFF, 0xFF15BFAE, 0xFF72E567};

    /** The bright tone of each port's card in the shipped sheet, used to colour that card's used reading. */
    private static final int[] RING_BRIGHT = {
            0xFF3BE557, 0xFF5ECCFF, 0xFFFFC472, 0xFFFFFFFF, 0xFFFF8492, 0xFFFFEAF2,
            0xFF8CF4E2, 0xFFFF89F1, 0xFFBE93FF, 0xFF9EAD85, 0xFF74A574, 0xFFFFE875,
            0xFFB8E45A, 0xFF8EFFF6, 0xFFF7A3FF, 0xFF74FFFF, 0xFF61EDCC, 0xFFC0F7AD};

    /**
     * The 4x4 hollow ring on each node card: four two-pixel midbars cut from that port's own 8x8 colour card
     * in the shipped sheet, so the card's baked circle and face show through the centre and corners. The
     * bright pixels at (2, 3) of the card's upper band supply the paint; no separate ring strip or hand-picked
     * colour is needed.
     */
    private static final class RingMark extends UIElement {
        private final SpriteTexture bar;
        private final SpriteTexture dot;

        private RingMark(int port, int x, int y) {
            int u = cardU(port) + 2;
            int v = cardV(port) + 3;
            bar = SpriteTexture.of(TEXTURE).setSprite(u, v, 2, 1);
            dot = SpriteTexture.of(TEXTURE).setSprite(u, v, 1, 1);
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(x).top(y).width(RING_SIZE).height(RING_SIZE));
        }

        @Override
        public void drawBackgroundAdditional(GUIContext context) {
            float x = getPositionX();
            float y = getPositionY();
            context.drawTexture(bar, x + 1, y, 2, 1);
            context.drawTexture(bar, x + 1, y + 3, 2, 1);
            context.drawTexture(dot, x, y + 1, 1, 2);
            context.drawTexture(dot, x + 3, y + 1, 1, 2);
        }
    }


    /** The network-state frame: green base, blue expanded, orange unlimited, red only on a fault. */
    private static IGuiTexture statusTexture(int status) {
        int index = Math.max(0, Math.min(STATUS_U.length - 1, status));
        return SpriteTexture.of(TEXTURE).setSprite(
                STATUS_U[index], STATUS_V[index], FRAME_SIZE, FRAME_SIZE);
    }

    /**
     * The network-state icon inside the chip. The face and its words are the panel's job; this element owns
     * the icon because one element binds one value.
     */
    private static final class NetworkStatusFace extends UIElement implements IBindable<Integer> {
        private int status = -1;

        private NetworkStatusFace() {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(STATUS_ICON_X).top(STATUS_ICON_Y).width(FRAME_SIZE).height(FRAME_SIZE));
            paint();
        }

        @Override
        public Integer getValue() {
            return status;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            int next = value == null ? 0 : value;
            if (next == status) {
                return this;
            }
            status = next;
            paint();
            return this;
        }

        private void paint() {
            style(style -> style.backgroundTexture(statusTexture(status)));
        }
    }

    /**
     * The row's hover text, which is the far block's whole name - the row itself has 43 pixels, enough for the
     * position and nothing else. A widget of its own because the name is a {@link Component} and the icon is a
     * string, and one element can only be bound to one of them.
     */
    private static final class RowTooltip extends UIElement implements IBindable<Component> {
        private final UIElement row;
        /** When set, the tooltip is mirrored into a client-side holder instead of riding the pointer. */
        private final java.util.function.Consumer<Component> sink;
        private Component last;

        private RowTooltip(UIElement row, Component initial) {
            this(row, initial, null);
        }

        private RowTooltip(UIElement row, Component initial, java.util.function.Consumer<Component> sink) {
            this.row = row;
            this.sink = sink;
            this.last = initial;
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(0).top(0).width(0).height(0));
            if (sink != null) {
                sink.accept(initial);
            } else if (!initial.getString().isEmpty()) {
                row.style(style -> style.tooltips(initial));
            }
        }

        @Override
        public Component getValue() {
            return last;
        }

        @Override
        public IDataSource<Component> setValue(@Nullable Component value) {
            if (value == null || value.getString().isEmpty()) {
                return this;
            }
            last = value;
            if (sink != null) {
                sink.accept(value);
            } else {
                row.style(style -> style.tooltips(value));
            }
            return this;
        }
    }

    /** The group row's fold chevron: a right arrow when folded, a down arrow when expanded, empty otherwise. */
    private static final class TreeToggleMark extends UIElement implements IBindable<Integer> {
        private int state = -1;

        private TreeToggleMark() {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(0).top(0).width(TOGGLE_SIZE).height(TOGGLE_SIZE));
            paint();
        }

        @Override
        public Integer getValue() {
            return state;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            int next = value == null ? 0 : value;
            if (next == state) {
                return this;
            }
            state = next;
            paint();
            return this;
        }

        private void paint() {
            if (state == 1) {
                IGuiTexture arrow = SpriteTexture.of(TOGGLE_SHEET)
                        .setSprite(TOGGLE_COLLAPSED_U, TOGGLE_V, TOGGLE_SIZE, TOGGLE_SIZE);
                style(style -> style.backgroundTexture(arrow));
            } else if (state == 2) {
                IGuiTexture arrow = SpriteTexture.of(TOGGLE_SHEET)
                        .setSprite(TOGGLE_EXPANDED_U, TOGGLE_V, TOGGLE_SIZE, TOGGLE_SIZE);
                style(style -> style.backgroundTexture(arrow));
            } else {
                style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
            }
        }
    }

    /**
     * A tooltip pinned to the right of the hovered port card. The shared tooltip renderer follows the pointer
     * and dropped this reading onto the device tree two rows below the card the player was pointing at; a
     * fixed overlay beside the card keeps the reading next to its own node instead.
     */
    private static final class PortTooltipOverlay extends UIElement {
        private static final int WIDTH = 58;
        private static final int HEIGHT = 12;
        private final Label text;
        private int slot = -1;

        private PortTooltipOverlay() {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(PORT_X + PORT_WIDTH + 1).top(PORT_Y)
                    .width(WIDTH).height(HEIGHT).paddingAll(0));
            text = label(Component.empty(), Horizontal.LEFT, 2, 2, WIDTH - 4, HEIGHT - 3,
                    0xF2F2F2, 7);
            addChild(text);
            hide();
        }

        private void show(int index, Component tip) {
            if (index == slot) {
                return;
            }
            slot = index;
            if (index < 0 || tip == null || tip.getString().isEmpty()) {
                hide();
                return;
            }
            transform(transform -> transform.translate(0, index * PORT_PITCH));
            style(style -> style.backgroundTexture(new ColorRectTexture(0xF2_1A_0F_2B)));
            text.setText(tip);
        }

        private void hide() {
            slot = -1;
            transform(transform -> transform.translate(0, 0));
            style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
            text.setText(Component.empty());
        }
    }

    /** The row's background strip: the sheet's grey strip plain, its ice-blue twin when selected. */
    private static final class RowStrip extends UIElement implements IBindable<Integer> {
        private int active = -1;

        private RowStrip() {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(0).top(0).widthPercent(100).heightPercent(100));
            paint();
        }

        @Override
        public Integer getValue() {
            return active;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            int next = value == null ? 0 : value;
            if (next == active) {
                return this;
            }
            active = next;
            paint();
            return this;
        }

        private void paint() {
            style(style -> style.backgroundTexture(SpriteTexture.of(TEXTURE).setSprite(
                    ROW_PLAIN_U, active == 1 ? ROW_ACTIVE_V : ROW_PLAIN_V, ROW_WIDTH, ROW_HEIGHT)));
        }
    }

    /** A node row's colour card, hidden on device rows by a negative index. */
    private static final class RowChip extends UIElement implements IBindable<Integer> {
        private int colour = -1;

        private RowChip() {
            setAllowHitTest(false);
            paint();
        }

        @Override
        public Integer getValue() {
            return colour;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            int next = value == null ? -1 : value;
            if (next == colour) {
                return this;
            }
            colour = next;
            paint();
            return this;
        }

        private void paint() {
            if (colour < 0) {
                setDisplay(false);
                return;
            }
            setDisplay(true);
            style(style -> style.backgroundTexture(SpriteTexture.of(TEXTURE).setSprite(
                    cardU(colour), cardV(colour), CARD_SIZE, CARD_SIZE)));
        }
    }

    /** The sheet's blue bar cell: one dark-blue lip row over two bright-blue rows. */
    private static final SpriteTexture BLUE_FILL_TEXTURE = SpriteTexture.of(TEXTURE)
            .setSprite(FILL_U, FILL_V, FILL_W, FILL_H);

    /**
     * Turns a share in permille into the number of pixels to paint, rounding up so any nonzero usage
     * shows at least one pixel and a full bar reaches the recess's exact width.
     */
    private static int areaWidth(int sharePermille, int width) {
        if (sharePermille <= 0) {
            return 0;
        }
        return Math.min(width, (sharePermille * width + 999) / 1000);
    }

    private static int sharePermille(long used, long max) {
        return max <= 0 || used <= 0 ? 0 : (int) Math.min(1000, Math.round(used * 1000.0 / max));
    }

    /**
     * A node card's occupancy bar: the sheet's blue bar cell scaled to the share of that port's capacity
     * currently in use. The plate paints the recess; this element paints only the blue fill.
     */
    private static final class OccupancyFill extends UIElement implements IBindable<Integer> {
        private final int x;
        private final int y;
        private final int width;
        private final int height;

        private OccupancyFill(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            setAllowHitTest(false);
            style(style -> style.backgroundTexture(BLUE_FILL_TEXTURE));
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(x).top(y).width(0).height(height));
            paint(0);
        }

        @Override
        public Integer getValue() {
            return 0;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            paint(value == null ? 0 : Math.max(0, value));
            return this;
        }

        private void paint(int share) {
            int visible = areaWidth(share, width);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(x).top(y).width(visible).height(height));
            setDisplay(visible > 0);
        }
    }

    /** One port-coloured share chip cut off the sheet's colour card, cropped to its visible pixel width. */
    private static IGuiTexture shareChipTexture(int port, int width) {
        int index = Math.max(0, Math.min(port, PORT_COLOURS.length - 1));
        return SpriteTexture.of(TEXTURE).setSprite(
                cardU(index), cardV(index) + 1, Math.max(1, Math.min(SHARE_CHIP_W, width)), SHARE_CHIP_H);
    }

    /**
     * The chip fill shared by both middle bars: eleven 8x7 port-coloured chips. The server sends one
     * int-array tag whose first entry is the fill share in permille and whose remaining entries are port
     * indices in left-to-right order, or -1 for an unused chip. The visible width is areaWidth(share, 88),
     * so a 1% channel drain shows a one-pixel tick while the lower bar's busy-node share stays proportional
     * to its percentage instead of filling the whole recess whenever any node is online.
     */
    private static final class ShareChips extends UIElement implements IBindable<Tag> {
        private final UIElement[] chips = new UIElement[SHARE_CHIP_CELLS];
        @Nullable
        private Tag last;

        private ShareChips(int x, int y) {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(x).top(y).width(SHARE_CHIP_CELLS * SHARE_CHIP_W).height(SHARE_CHIP_H));
            for (int i = 0; i < SHARE_CHIP_CELLS; i++) {
                int slot = i;
                UIElement chip = new UIElement();
                chip.setAllowHitTest(false);
                chip.setDisplay(false);
                chip.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                        .left(slot * SHARE_CHIP_W).top(0).width(SHARE_CHIP_W).height(SHARE_CHIP_H));
                addChild(chip);
                chips[i] = chip;
            }
        }

        @Override
        public Tag getValue() {
            return last == null ? new IntArrayTag(new int[SHARE_CHIP_CELLS + 1]) : last;
        }

        @Override
        public IDataSource<Tag> setValue(@Nullable Tag value) {
            if (value == null || last == value) {
                return this;
            }
            last = value;
            if (!(value instanceof IntArrayTag intArray) || intArray.size() < SHARE_CHIP_CELLS + 1) {
                return this;
            }
            int[] data = intArray.getAsIntArray();
            int visible = areaWidth(data[0], SHARE_CHIP_CELLS * SHARE_CHIP_W);
            for (int i = 0; i < SHARE_CHIP_CELLS; i++) {
                int port = data[i + 1];
                int width = Math.min(SHARE_CHIP_W, Math.max(0, visible - i * SHARE_CHIP_W));
                UIElement chip = chips[i];
                boolean show = width > 0 && port >= 0 && port < PORT_COLOURS.length;
                chip.setDisplay(show);
                if (show) {
                    int slot = i;
                    int portion = width;
                    chip.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                            .left(slot * SHARE_CHIP_W).top(0).width(portion).height(SHARE_CHIP_H));
                    chip.style(style -> style.backgroundTexture(shareChipTexture(port, portion)));
                }
            }
            return this;
        }
    }

    /**
     * The plate's own two-pixel cap row, stretched over the whole column: the groove has to sit darker than
     * the framed thumb's slate centre, or a capped thumb still blends into the track it travels on.
     */
    private static final SpriteTexture TRACK_BODY_TEXTURE = SpriteTexture.of(TEXTURE)
            .setSprite(SCROLL_THUMB_X, SCROLL_Y, THUMB_W, THUMB_TOP_H);
    /** The 5x15 framed thumb, split into three horizontal slices so stretching keeps its borders crisp. */
    private static final SpriteTexture THUMB_TOP_TEXTURE = SpriteTexture.of(WidgetAtlas.TEXTURE)
            .setSprite(THUMB_U, THUMB_V, THUMB_W, THUMB_TOP_H);
    private static final SpriteTexture THUMB_MIDDLE_TEXTURE = SpriteTexture.of(WidgetAtlas.TEXTURE)
            .setSprite(THUMB_U, THUMB_V + THUMB_TOP_H, THUMB_W,
                    THUMB_H - THUMB_TOP_H - THUMB_FOOT_H);
    private static final SpriteTexture THUMB_FOOT_TEXTURE = SpriteTexture.of(WidgetAtlas.TEXTURE)
            .setSprite(THUMB_U, THUMB_V + THUMB_H - THUMB_FOOT_H, THUMB_W, THUMB_FOOT_H);

    /**
     * The client's scroll request: an int bound C2S to the server panel's row offset. Wheel, groove clicks
     * and drags all write here, and the server clamps it, rebuilds the visible rows and ships the state
     * back down.
     */
    private static final class ScrollRequest extends UIElement implements IBindable<Integer> {
        private int requested;

        private ScrollRequest() {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(0).top(0).width(0).height(0));
        }

        @Override
        public Integer getValue() {
            return requested;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            requested = value == null ? 0 : value;
            return this;
        }

        private void request(int scroll) {
            requested = scroll;
        }
    }

    /**
     * A webpage-style scrollbar: the framed thumb's height follows the visible share of the tree but stops at
     * half the track, so a tree that fits still shows a grabbable block over a darker groove; the wheel
     * moves a row at a time, a groove click jumps there, and dragging tracks the pointer continuously. The
     * server owns the actual row offset, so every gesture sends a C2S request; a local preview keeps the
     * thumb moving smoothly until the reply lands.
     */
    private static final class ScrollBar extends UIElement implements IBindable<Integer> {
        private final ScrollRequest request;
        private int scroll;
        private int maxScroll;
        private int preview = -1;
        private boolean dragging;
        private float grab;

        private ScrollBar(ScrollRequest request) {
            this.request = request;
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(SCROLL_THUMB_X).top(SCROLL_Y)
                    .width(THUMB_W).height(SCROLL_TRACK_HEIGHT));
            addEventListener(UIEvents.MOUSE_WHEEL, event -> wheel(event.deltaY));
            addEventListener(UIEvents.MOUSE_DOWN, this::onMouseDown);
        }

        @Override
        public Integer getValue() {
            return 0;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            int packed = value == null ? 0 : value;
            scroll = packed & 0xFFFF;
            maxScroll = (packed >>> 16) & 0xFFFF;
            if (preview > maxScroll) {
                preview = maxScroll;
            }
            if (!dragging && preview == scroll) {
                preview = -1;
            }
            return this;
        }

        private int thumbHeight() {
            int total = maxScroll + TREE_ROWS;
            int share = SCROLL_TRACK_HEIGHT * TREE_ROWS / Math.max(TREE_ROWS, total);
            return Math.min(THUMB_MAX_H, Math.max(THUMB_H, share));
        }

        private int offsetFor(int row) {
            int travel = SCROLL_TRACK_HEIGHT - thumbHeight();
            if (maxScroll <= 0 || travel <= 0) {
                return 0;
            }
            int clamped = Math.max(0, Math.min(maxScroll, row));
            return travel * clamped / maxScroll;
        }

        private int visibleRow() {
            return preview >= 0 ? preview : scroll;
        }

        @Override
        public void drawBackgroundAdditional(GUIContext context) {
            // Flatten the plate's baked resting cap so it does not linger once the thumb scrolls away.
            context.drawTexture(TRACK_BODY_TEXTURE,
                    getPositionX(), getPositionY(), THUMB_W, SCROLL_TRACK_HEIGHT);
            int top = offsetFor(visibleRow());
            int height = thumbHeight();
            context.drawTexture(THUMB_TOP_TEXTURE,
                    getPositionX(), getPositionY() + top, THUMB_W, THUMB_TOP_H);
            context.drawTexture(THUMB_MIDDLE_TEXTURE,
                    getPositionX(), getPositionY() + top + THUMB_TOP_H,
                    THUMB_W, height - THUMB_TOP_H - THUMB_FOOT_H);
            context.drawTexture(THUMB_FOOT_TEXTURE,
                    getPositionX(), getPositionY() + top + height - THUMB_FOOT_H,
                    THUMB_W, THUMB_FOOT_H);
        }

        private void wheel(double deltaY) {
            int step = deltaY > 0 ? -1 : deltaY < 0 ? 1 : 0;
            if (step == 0 || maxScroll <= 0) {
                return;
            }
            send(Math.max(0, Math.min(maxScroll, visibleRow() + step)));
        }

        private void onMouseDown(com.lowdragmc.lowdraglib2.gui.ui.event.UIEvent event) {
            if (event.button != 0 || maxScroll <= 0) {
                return;
            }
            float localY = event.y - getPositionY();
            int top = offsetFor(visibleRow());
            int height = thumbHeight();
            if (localY >= top && localY < top + height) {
                dragging = true;
                grab = localY - top;
            } else {
                int travel = SCROLL_TRACK_HEIGHT - height;
                int row = travel <= 0 ? 0 : (int) Math.round((localY - height / 2f) * maxScroll / travel);
                send(Math.max(0, Math.min(maxScroll, row)));
            }
            event.stopPropagation();
        }

        private void onMouseMove(com.lowdragmc.lowdraglib2.gui.ui.event.UIEvent event) {
            if (!dragging) {
                return;
            }
            int travel = SCROLL_TRACK_HEIGHT - thumbHeight();
            if (travel <= 0) {
                return;
            }
            float desiredTop = event.y - getPositionY() - grab;
            int row = (int) Math.round(desiredTop * maxScroll / travel);
            send(Math.max(0, Math.min(maxScroll, row)));
        }

        private void onMouseUp(com.lowdragmc.lowdraglib2.gui.ui.event.UIEvent event) {
            dragging = false;
        }

        private void send(int row) {
            preview = row;
            request.request(row);
        }
    }

    /** One health switch: the sheet's green-up face when the answer is yes, its grey face when not. */
    private static final class SwitchFace extends UIElement implements IBindable<Integer> {
        private int state = -1;

        private SwitchFace() {
            setAllowHitTest(false);
            paint();
        }

        @Override
        public Integer getValue() {
            return state;
        }

        @Override
        public IDataSource<Integer> setValue(@Nullable Integer value) {
            int next = value == null ? 0 : value;
            if (next == state) {
                return this;
            }
            state = next;
            paint();
            return this;
        }

        private void paint() {
            style(style -> style.backgroundTexture(SpriteTexture.of(TEXTURE).setSprite(
                    state == 1 ? SWITCH_ON_U : SWITCH_OFF_U, SWITCH_V, SWITCH_W, SWITCH_H)));
        }
    }

    /**
     * The 16x16 icon at the head of a tree device row.
     *
     * <p>The server ships the item id - {@code IGridNode.getVisualRepresentation()}, the same answer the
     * Network Tool gives for "what is this node", so a cable bus shows its cable rather than a generic block
     * icon - and this turns it into the stack the client can draw.
     */
    private static final class DeviceIcon extends UIElement implements IBindable<String> {
        private final ItemStackTexture texture = new ItemStackTexture();
        private String last = "";

        private DeviceIcon(int x, int y) {
            setAllowHitTest(false);
            // Hard against the left edge of the row; the row is 19 tall, so a 16-pixel icon rides centred.
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(x).top(y).width(DEVICE_ICON_SIZE).height(DEVICE_ICON_SIZE));
            style(style -> style.backgroundTexture(texture));
            setDisplay(false);
        }

        @Override
        public String getValue() {
            return last;
        }

        @Override
        public IDataSource<String> setValue(@Nullable String value) {
            String id = value == null ? "" : value;
            if (id.equals(last)) {
                return this;
            }
            last = id;
            if (id.isEmpty()) {
                texture.setItems();
                setDisplay(false);
                return this;
            }
            var stack = new net.minecraft.world.item.ItemStack(
                    BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
            texture.setItems(stack);
            setDisplay(!stack.isEmpty());
            return this;
        }
    }

    // ==================== the screen's state ====================

    /**
     * Everything the panel shows, and the only object that reads the world.
     *
     * <p>Holds the mark rather than the block entity: the panel outlives the chunk it was opened over, so each
     * refresh re-resolves it and a square whose chunk is gone answers "no module" instead of loading anything.
     *
     * <p>The client half never reads the world ({@code acting == null}); it is filled by the S2C bindings.
     */
    private static final class Panel {
        private final Player player;
        @Nullable
        private final ServerLevel acting;
        @Nullable
        private GlobalPos pinned;

        // header: the chip's green/blue/orange/red frame, and the words that explain the booster ladder on hover
        private int rangeLevel;
        private int networkStatus;
        private Component levelTip = Component.empty();

        // the six node cards
        private final int[] portFill = new int[WirelessChannelModuleBlockEntity.MAX_PORTS];
        private final Component[] portTips = new Component[WirelessChannelModuleBlockEntity.MAX_PORTS];
        /** Client-side mirror of the port readings, fed by the tooltip bindings for the fixed overlay. */
        private final Component[] clientPortTips = new Component[WirelessChannelModuleBlockEntity.MAX_PORTS];
        private PortTooltipOverlay portTooltip;
        /** The card's own used/max readout, coloured with that node's ring. */
        private final Component[] portReadings = new Component[WirelessChannelModuleBlockEntity.MAX_PORTS];
        /** Each port's occupancy bar share in permille, so the fill follows used / max by area. */
        private final int[] portShare = new int[WirelessChannelModuleBlockEntity.MAX_PORTS];
        /** Each port's raw channel counts, kept so the two metered bars can share by port. */
        private final long[] portUsed = new long[WirelessChannelModuleBlockEntity.MAX_PORTS];
        private final long[] portMax = new long[WirelessChannelModuleBlockEntity.MAX_PORTS];
        /** Which ports carry a link, driving the lower bar's busy-node colours. */
        private final boolean[] portBusy = new boolean[WirelessChannelModuleBlockEntity.MAX_PORTS];

        // the tree, as four visible rows the server fills
        private final Component[] treeNames = new Component[TREE_ROWS];
        private final Component[] treeChans = new Component[TREE_ROWS];
        private final Component[] treeTips = new Component[TREE_ROWS];
        /** 0 empty, 1 folded (right chevron), 2 expanded (down chevron). */
        private final int[] treeMarks = new int[TREE_ROWS];
        private final String[] treeIcons = new String[TREE_ROWS];
        /** Per visible row: the strip (0 plain, 1 selected) and the colour card (-1 hides it). */
        private final int[] treeActive = new int[TREE_ROWS];
        private final int[] treeChip = new int[TREE_ROWS];
        private Component treePageText = Component.empty();

        // middle band
        private final int[] switchStates = new int[SWITCH_X.length];
        /** Both bars carry a share permille followed by eleven port indices (-1 for an unused chip). */
        private Tag drainBar = new IntArrayTag(new int[SHARE_CHIP_CELLS + 1]);
        private Tag sharePorts = new IntArrayTag(new int[SHARE_CHIP_CELLS + 1]);
        private final Component[] barTips = new Component[2];
        /** The always-visible percentage above the lower recess; the upper bar's numbers stay in its tooltip. */
        private Component portReading = Component.empty();

        /** Every recorded link, bucketed under the port it hangs off; the spare group holds unbuilt edges. */
        @SuppressWarnings("unchecked")
        private final List<WirelessLinks.ModuleLink>[] portDevices =
                new List[WirelessChannelModuleBlockEntity.MAX_PORTS + 1];

        /** One device on the module's AE2 grid: linked by a wireless card, or wired in around it. */
        private record DeviceRow(GlobalPos pos, String icon, Component name, Component coords,
                                 long used, long max, boolean live, boolean linkedByCard, boolean node) {
        }

        /** A type of device, the way Lightning Tech's network management groups them. */
        private record TypeGroup(String key, Component name, String icon, List<DeviceRow> devices) {
        }

        /** One flattened tree row: a type group header or one of its devices. */
        private record TreeEntry(int group, int deviceIndex, boolean groupRow) {
        }

        /** The flattened tree the four visible rows page through. */
        private final List<TreeEntry> tree = new ArrayList<>();
        private final List<TypeGroup> typeGroups = new ArrayList<>();
        /** Keyed by type key rather than index so filtering never shifts a group's expanded state. */
        private final java.util.Map<String, Boolean> expandedGroups = new java.util.HashMap<>();
        /** The header's search text, filtered case-insensitively against each device's names and coordinates. */
        private String searchText = "";
        /** Saved expansion state so clearing the search restores the groups the player had opened. */
        private final java.util.Map<String, Boolean> expandedBeforeSearch = new java.util.HashMap<>();
        private boolean expandAllOnSearch;
        private int treeScroll;
        private int selectedGroup = -1;
        private int selectedDevice = -1;
        private final ScrollRequest scrollRequest = new ScrollRequest();
        @Nullable
        private ScrollBar scrollBar;

        /** The guide chip's own counter: one press, one new string, one client that opens the page. */
        private String guidePulse = "";
        private int guideSeq;

        private Panel(Player player) {
            this.player = player;
            this.acting = player instanceof ServerPlayer server ? server.serverLevel() : null;
            for (int index = 0; index < portTips.length; index++) {
                portTips[index] = Component.empty();
                clientPortTips[index] = Component.empty();
                portReadings[index] = Component.empty();
                portDevices[index] = new ArrayList<>();
            }
            portDevices[WirelessChannelModuleBlockEntity.MAX_PORTS] = new ArrayList<>();
            for (int index = 0; index < treeTips.length; index++) {
                treeTips[index] = Component.empty();
                treeNames[index] = Component.empty();
                treeChans[index] = Component.empty();
                treeMarks[index] = 0;
                treeIcons[index] = "";
            }
            for (int index = 0; index < barTips.length; index++) {
                barTips[index] = Component.empty();
            }
        }

        private void pin(WirelessChannelModuleBlockEntity module) {
            this.pinned = GlobalPos.of(module.getLevel().dimension(), module.getBlockPos());
        }

        @Nullable
        private WirelessChannelModuleBlockEntity module() {
            if (acting == null || pinned == null || !WirelessLinks.mayReadBlocks(acting)) {
                return null;
            }
            ServerLevel owner = levelOf(pinned.dimension());
            if (owner == null || owner.getChunkSource().getChunkNow(
                    pinned.pos().getX() >> 4, pinned.pos().getZ() >> 4) == null) {
                return null;
            }
            return owner.getBlockEntity(pinned.pos()) instanceof WirelessChannelModuleBlockEntity module
                    ? module
                    : null;
        }

        /** Re-reads the module and every link touching it. A no-op on the client, which has no world to read. */
        private void refresh() {
            if (acting == null || pinned == null) {
                return;
            }
            WirelessChannelModuleBlockEntity module = module();
            bucketDevices(module);
            fillLevel(module);
            fillPorts(module);
            fillSwitchesAndBars(module);
            rebuildTree(module);
        }

        /** The tooltip explains the booster ladder: 50 / 100 / 200 / 400 / unlimited. */
        private void fillLevel(@Nullable WirelessChannelModuleBlockEntity module) {
            int boosters = module == null ? 0 : module.boosterCount();
            int configured = NeoECOPrototypeServerConfig.current(
                    NeoECOPrototypeServerConfig.WIRELESS_MAX_RANGE_BLOCKS);
            long range = module == null
                    ? WirelessChannelModuleBlockEntity.rangeWithBoosters(configured, boosters)
                    : module.rangeBlocks(configured);
            rangeLevel = range == 0 ? 2 : boosters == 0 ? 0 : 1;
            if (range == 0) {
                levelTip = Component.translatable("gui.neoecoprototype.wireless_module.level_tip_unlimited");
            } else if (boosters == 0) {
                levelTip = Component.translatable("gui.neoecoprototype.wireless_module.level_tip_base",
                        displayNumber(range));
            } else {
                levelTip = Component.translatable("gui.neoecoprototype.wireless_module.level_tip_range",
                        displayNumber(range));
            }
            if (crossDimensionLink()) {
                levelTip = levelTip.copy().append("\n").append(Component.translatable(
                        "gui.neoecoprototype.wireless_module.level_tip_crossdim")
                        .withStyle(ChatFormatting.GRAY));
            }
        }

        private boolean crossDimensionLink() {
            if (pinned == null) {
                return false;
            }
            for (List<WirelessLinks.ModuleLink> links : portDevices) {
                for (WirelessLinks.ModuleLink link : links) {
                    if (!link.far().dimension().equals(pinned.dimension())) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** Each card answers for one port: its occupancy is the channels it has spent. */
        private void fillPorts(@Nullable WirelessChannelModuleBlockEntity module) {
            List<IGridNode> live = module == null ? List.of() : module.livePortNodes();
            for (int index = 0; index < WirelessChannelModuleBlockEntity.MAX_PORTS; index++) {
                IGridNode node = index < live.size() ? live.get(index) : null;
                long used = node == null ? 0 : node.getUsedChannels();
                long max = node == null ? 0 : node.getMaxChannels();
                portUsed[index] = used;
                portMax[index] = max;
                portBusy[index] = node != null && node.getConnections().size() > 1;
                portShare[index] = sharePermille(used, max);
                portTips[index] = Component.translatable("gui.neoecoprototype.wireless_module.port_card_tip",
                        index + 1, displayNumber(used), displayNumber(max));
                portReadings[index] = coloured(displayNumber(used), RING_BRIGHT[index] & 0xFFFFFF);
            }
        }

        /** The three switches read health; the two bars meter the whole module. */
        private void fillSwitchesAndBars(@Nullable WirelessChannelModuleBlockEntity module) {
            String controller = WirelessLinks.controllerState(acting, pinned);
            switchStates[0] = "CONTROLLER_ONLINE".equals(controller) ? 1 : 0;
            long total = module == null ? 0 : module.totalPortCapacity();
            long used = module == null ? 0 : module.totalPortUsed();
            switchStates[1] = total > 0 && used < total ? 1 : 0;
            boolean allLive = true;
            for (List<WirelessLinks.ModuleLink> links : portDevices) {
                for (WirelessLinks.ModuleLink link : links) {
                    allLive &= link.live();
                }
            }
            switchStates[2] = allLive ? 1 : 0;
            // Only an extra fault turns the chip's frame red: a lost controller or a device off the network.
            networkStatus = switchStates[0] == 0 || switchStates[2] == 0 ? 3 : rangeLevel;
            int busy = module == null ? 0 : module.busyPorts();
            // The top bar meters actual channel occupancy; the bottom bar meters the busy-node ratio.
            drainBar = shareChipTag(sharePermille(used, total), channelSharePorts());
            sharePorts = shareChipTag(sharePermille(busy, WirelessChannelModuleBlockEntity.MAX_PORTS),
                    busyPortsOrder());
            barTips[0] = Component.translatable("gui.neoecoprototype.wireless_module.tip_bar_channels",
                    displayNumber(used), displayNumber(total));
            int nodePct = busy * 100 / WirelessChannelModuleBlockEntity.MAX_PORTS;
            barTips[1] = Component.translatable("gui.neoecoprototype.wireless_module.tip_bar_ports",
                    nodePct + "%");
            // The lower reading is percent-only like eco's meters; the raw channel counts stay in the tooltip.
            portReading = Component.translatable("gui.neoecoprototype.wireless_module.bar_ports",
                    nodePct + "%");
        }

        /** Packs a bar's fill share in permille ahead of its eleven port-coloured chip indices. */
        private static Tag shareChipTag(int share, int[] ports) {
            int[] data = new int[SHARE_CHIP_CELLS + 1];
            data[0] = share;
            System.arraycopy(ports, 0, data, 1, SHARE_CHIP_CELLS);
            return new IntArrayTag(data);
        }

        /**
         * The top bar's chip colours: each port gets a slice of the eleven chips in proportion to the
         * channels it spent, using largest remainders. The bar's visible width stays tied to used / total,
         * so the colours show which port is spending the channels without overstating the occupancy.
         */
        private int[] channelSharePorts() {
            int ports = WirelessChannelModuleBlockEntity.MAX_PORTS;
            int[] chips = new int[SHARE_CHIP_CELLS];
            java.util.Arrays.fill(chips, -1);
            long sum = 0;
            for (int i = 0; i < ports; i++) {
                sum += portUsed[i];
            }
            if (sum <= 0) {
                return chips;
            }
            double[] exact = new double[ports];
            int[] count = new int[ports];
            int assigned = 0;
            for (int i = 0; i < ports; i++) {
                exact[i] = portUsed[i] * (double) SHARE_CHIP_CELLS / sum;
                count[i] = (int) exact[i];
                assigned += count[i];
            }
            while (assigned < SHARE_CHIP_CELLS) {
                int best = -1;
                double bestRemainder = -1;
                for (int i = 0; i < ports; i++) {
                    double remainder = exact[i] - count[i];
                    if (remainder > bestRemainder) {
                        bestRemainder = remainder;
                        best = i;
                    }
                }
                if (best < 0 || bestRemainder <= 0) {
                    break;
                }
                count[best]++;
                assigned++;
            }
            int cursor = 0;
            for (int i = 0; i < ports && cursor < SHARE_CHIP_CELLS; i++) {
                for (int n = 0; n < count[i] && cursor < SHARE_CHIP_CELLS; n++) {
                    chips[cursor++] = i;
                }
            }
            return chips;
        }

        /** The lower bar's chip colours: busy ports in order, cycling only across the occupied share. */
        private int[] busyPortsOrder() {
            int[] chips = new int[SHARE_CHIP_CELLS];
            java.util.Arrays.fill(chips, -1);
            int[] busy = new int[WirelessChannelModuleBlockEntity.MAX_PORTS];
            int count = 0;
            for (int i = 0; i < busy.length; i++) {
                if (portBusy[i]) {
                    busy[count++] = i;
                }
            }
            for (int i = 0; i < SHARE_CHIP_CELLS && count > 0; i++) {
                chips[i] = busy[i % count];
            }
            return chips;
        }

        /** Buckets every recorded link under the port it hangs off; unbuilt edges land in the spare group. */
        private void bucketDevices(@Nullable WirelessChannelModuleBlockEntity module) {
            for (List<WirelessLinks.ModuleLink> links : portDevices) {
                links.clear();
            }
            for (WirelessLinks.ModuleLink row : WirelessLinks.linksOnModule(acting,
                    ModRegistration.WIRELESS_LINKS, pinned,
                    module == null ? List.of() : module.livePortNodes())) {
                int port = row.port() >= 0 && row.port() < WirelessChannelModuleBlockEntity.MAX_PORTS
                        ? row.port()
                        : WirelessChannelModuleBlockEntity.MAX_PORTS;
                portDevices[port].add(row);
            }
        }

        /**
         * Collects every device on this module's AE2 grid, plus every link-card-bound device whose chunk is
         * asleep, so the tree is a device summary the way Lightning Tech's network management is - not a list
         * of virtual node faces. The first device in each wireless link group is flagged as that group's node:
         * it is the machine the link card brought online, not the neighbours connected around it.
         */
        private List<DeviceRow> collectDevices(@Nullable WirelessChannelModuleBlockEntity module) {
            java.util.Map<GlobalPos, WirelessLinks.ModuleLink> byCard = new java.util.HashMap<>();
            java.util.Map<String, List<WirelessLinks.ModuleLink>> byGroup = new java.util.TreeMap<>();
            for (List<WirelessLinks.ModuleLink> links : portDevices) {
                for (WirelessLinks.ModuleLink link : links) {
                    byCard.put(link.far(), link);
                    byGroup.computeIfAbsent(link.group(), ignored -> new ArrayList<>()).add(link);
                }
            }
            java.util.Set<GlobalPos> nodePositions = new java.util.HashSet<>();
            for (List<WirelessLinks.ModuleLink> links : byGroup.values()) {
                links.sort(java.util.Comparator.comparing(
                        (WirelessLinks.ModuleLink link) -> WirelessLinks.describe(link.far()),
                        String.CASE_INSENSITIVE_ORDER));
                if (!links.isEmpty()) {
                    nodePositions.add(links.get(0).far());
                }
            }
            java.util.Set<GlobalPos> positions = new java.util.LinkedHashSet<>(byCard.keySet());
            appeng.api.networking.IGrid grid = module == null ? null : module.networkGrid();
            if (grid != null) {
                for (IGridNode node : grid.getNodes()) {
                    Object owner = node.getOwner();
                    if (owner == module || !(owner instanceof net.minecraft.world.level.block.entity.BlockEntity be)
                            || be.getLevel() == null) {
                        continue;
                    }
                    positions.add(GlobalPos.of(be.getLevel().dimension(), be.getBlockPos()));
                }
            }
            List<DeviceRow> rows = new ArrayList<>();
            for (GlobalPos pos : positions) {
                if (pinned != null && pos.equals(pinned)) {
                    continue;
                }
                WirelessLinks.ModuleLink link = byCard.get(pos);
                IGridNode node = WirelessLinks.node(acting, pos);
                WirelessLinks.Channels channels = WirelessLinks.channelsOf(acting, pos);
                rows.add(new DeviceRow(pos, WirelessLinks.iconId(acting, pos),
                        WirelessLinks.typeName(acting, pos),
                        Component.literal(WirelessLinks.coordinates(pos)),
                        channels == null ? 0 : channels.used(), channels == null ? 0 : channels.max(),
                        link != null ? link.live() : node != null && node.isActive(),
                        link != null, nodePositions.contains(pos)));
            }
            rows.sort(java.util.Comparator
                    .comparing((DeviceRow row) -> row.name().getString(), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(row -> WirelessLinks.describe(row.pos()), String.CASE_INSENSITIVE_ORDER));
            return rows;
        }

        /** A device matches when the search text appears in its type name, coordinates, or full block name. */
        private boolean matchesSearch(DeviceRow row, String needle) {
            if (needle.isEmpty()) {
                return true;
            }
            return containsIgnoreCase(row.name().getString(), needle)
                    || containsIgnoreCase(row.coords().getString(), needle)
                    || containsIgnoreCase(WirelessLinks.describe(row.pos()), needle);
        }

        private static boolean containsIgnoreCase(String text, String needle) {
            return text.toLowerCase(java.util.Locale.ROOT).contains(needle);
        }

        private void rebuildTree(@Nullable WirelessChannelModuleBlockEntity module) {
            typeGroups.clear();
            java.util.Map<String, TypeGroup> groups = new java.util.LinkedHashMap<>();
            String needle = searchText.trim().toLowerCase(java.util.Locale.ROOT);
            for (DeviceRow row : collectDevices(module)) {
                if (!matchesSearch(row, needle)) {
                    continue;
                }
                String key = row.icon().isEmpty() ? row.name().getString() : row.icon();
                TypeGroup group = groups.computeIfAbsent(key,
                        ignored -> new TypeGroup(key, row.name(), row.icon(), new ArrayList<>()));
                group.devices().add(row);
            }
            typeGroups.addAll(groups.values());
            if (expandAllOnSearch) {
                for (TypeGroup group : typeGroups) {
                    expandedGroups.put(group.key(), true);
                }
                expandAllOnSearch = false;
            }
            tree.clear();
            for (int group = 0; group < typeGroups.size(); group++) {
                tree.add(new TreeEntry(group, -1, true));
                if (expandedGroups.getOrDefault(typeGroups.get(group).key(), false)) {
                    List<DeviceRow> devices = typeGroups.get(group).devices();
                    for (int index = 0; index < devices.size(); index++) {
                        tree.add(new TreeEntry(group, index, false));
                    }
                }
            }
            int pages = pageCount(tree.size(), TREE_ROWS);
            treeScroll = Math.min(treeScroll, Math.max(0, tree.size() - TREE_ROWS));
            treePageText = Component.translatable("gui.neoecoprototype.wireless_module.page",
                    treeScroll / TREE_ROWS + 1, pages);
            fillTreeRows();
        }

        /** Fills the four visible rows off the flattened tree; an empty slot answers nothing at all. */
        private void fillTreeRows() {
            for (int slot = 0; slot < TREE_ROWS; slot++) {
                int index = treeScroll + slot;
                if (index >= tree.size()) {
                    treeActive[slot] = 0;
                    treeChip[slot] = -1;
                    treeMarks[slot] = 0;
                    treeIcons[slot] = "";
                    treeTips[slot] = Component.empty();
                    treeNames[slot] = Component.empty();
                    treeChans[slot] = Component.empty();
                    continue;
                }
                TreeEntry entry = tree.get(index);
                TypeGroup group = typeGroups.get(entry.group());
                if (entry.groupRow()) {
                    boolean expanded = expandedGroups.getOrDefault(group.key(), false);
                    treeChip[slot] = -1;
                    treeMarks[slot] = expanded ? 2 : 1;
                    treeIcons[slot] = group.icon();
                    treeNames[slot] = group.name();
                    treeChans[slot] = coloured("\u00d7" + group.devices().size(), TEXT_USED);
                    treeTips[slot] = Component.translatable(
                            expanded
                                    ? "gui.neoecoprototype.wireless_module.tip_group_collapse"
                                    : "gui.neoecoprototype.wireless_module.tip_group_expand",
                            group.devices().size());
                } else {
                    treeChip[slot] = -1;
                    treeMarks[slot] = 0;
                    DeviceRow row = group.devices().get(entry.deviceIndex());
                    treeIcons[slot] = row.icon();
                    treeChans[slot] = row.max() <= 0
                            ? Component.literal("--")
                            : reading(row.used(), row.max());
                    treeTips[slot] = deviceTip(row);
                    // The row's own words are the fault: a device that has dropped off the network reads in
                    // red, the panel's extra-fault colour, instead of pretending nothing happened.
                    if (!row.live()) {
                        treeNames[slot] = Component.translatable(
                                "gui.neoecoprototype.wireless_module.device_offline")
                                .withStyle(ChatFormatting.RED);
                    } else if (row.node()) {
                        treeNames[slot] = Component.translatable(
                                "gui.neoecoprototype.wireless_module.link_node_badge")
                                .append(Component.literal(" " + row.coords().getString()))
                                .withStyle(ChatFormatting.DARK_GREEN);
                    } else {
                        treeNames[slot] = row.coords();
                    }
                }
                treeActive[slot] = isActive(entry) ? 1 : 0;
            }
        }

        private boolean isActive(TreeEntry entry) {
            return !entry.groupRow() && entry.group() == selectedGroup
                    && entry.deviceIndex() == selectedDevice;
        }

        // ==================== widget builders ====================

        /** The network-status chip: the plate's face, the green or red frame, and the ladder words on hover. */
        private UIElement levelDisplay() {
            UIElement face = filled(STATUS_FACE, STATUS_X, STATUS_Y, STATUS_WIDTH, STATUS_HEIGHT);
            // filled() turns hit testing off for pure decoration; this chip owns a tooltip, so it must take hits.
            face.setAllowHitTest(true);
            NetworkStatusFace icon = new NetworkStatusFace();
            icon.bind(DataBindingBuilder.intValS2C(() -> networkStatus).build());
            face.addChild(icon);
            RowTooltip tip = new RowTooltip(face, levelTip);
            tip.bind(DataBindingBuilder.componentS2C(() -> levelTip).build());
            face.addChild(tip);
            return face;
        }

        /**
         * One node card: the plate paints the body, the code paints the colour ring and the occupancy fill,
         * and a click selects the port and opens it in the tree.
         */
        private UIElement portCard(int slot) {
            int top = PORT_Y + slot * PORT_PITCH;
            Button card = new Button().noText();
            card.buttonStyle(style -> style
                    .baseTexture(IGuiTexture.EMPTY)
                    .hoverTexture(HOVER_TINT)
                    .pressedTexture(PRESSED_TINT));
            card.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(PORT_X).top(top).width(PORT_WIDTH).height(PORT_HEIGHT).paddingAll(0));
            card.setOnServerClick(event -> selectPort(slot));

            card.addChild(new RingMark(slot, PORT_CHIP_X, PORT_CHIP_DY));
            OccupancyFill fill = new OccupancyFill(PORT_BAR_X, PORT_BAR_DY,
                    PORT_BAR_WIDTH, PORT_BAR_HEIGHT);
            int index = slot;
            fill.bind(DataBindingBuilder.intValS2C(() -> portShare[index]).build());
            card.addChild(fill);
            // The card's own used reading sits right of the ring, in that node's ring colour, pinned to the
            // card's right edge so the six numbers line up in one column whatever their digit count.
            card.addChild(bound(() -> portReadings[index], Horizontal.RIGHT,
                    PORT_CHIP_X + RING_SIZE, PORT_CHIP_DY,
                    PORT_WIDTH - PORT_CHIP_X - RING_SIZE - 1, 6,
                    COLOR, 6, TextWrap.NONE));
            RowTooltip tip = new RowTooltip(card, portTips[slot],
                    value -> clientPortTips[index] = value);
            tip.bind(DataBindingBuilder.componentS2C(() -> portTips[index]).build());
            card.addChild(tip);
            return card;
        }

        private UIElement portTooltip() {
            portTooltip = new PortTooltipOverlay();
            return portTooltip;
        }

        /** Shows the node reading beside the card under the pointer, or hides it outside the port column. */
        private void updatePortTooltip(float x, float y) {
            if (portTooltip == null) {
                return;
            }
            int slot = -1;
            if (x >= PORT_X && x < PORT_X + PORT_WIDTH
                    && y >= PORT_Y && y < PORT_Y + WirelessChannelModuleBlockEntity.MAX_PORTS * PORT_PITCH) {
                int row = (int) ((y - PORT_Y) / PORT_PITCH);
                if (row >= 0 && row < WirelessChannelModuleBlockEntity.MAX_PORTS
                        && y - PORT_Y - row * PORT_PITCH < PORT_HEIGHT) {
                    slot = row;
                }
            }
            portTooltip.show(slot, slot < 0 ? null : clientPortTips[slot]);
        }

        /**
         * One tree row over the box: the strip sprite answers for plain and selected, a node row adds its
         * colour card and its +/- mark, a device row adds the far block's icon, and both carry bound words.
         */
        private UIElement treeRow(int slot) {
            int top = TREE_Y + slot * TREE_ROW_HEIGHT;
            Button row = new Button().noText();
            row.buttonStyle(style -> style
                    .baseTexture(IGuiTexture.EMPTY)
                    .hoverTexture(HOVER_TINT)
                    .pressedTexture(PRESSED_TINT));
            row.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(TREE_X).top(top).width(TREE_WIDTH).height(TREE_ROW_HEIGHT).paddingAll(0));
            row.setOnServerClick(event -> treeRowClick(slot));
            row.addEventListener(UIEvents.MOUSE_WHEEL,
                    event -> scrollBar.wheel(event.deltaY));

            RowStrip strip = new RowStrip();
            int index = slot;
            strip.bind(DataBindingBuilder.intValS2C(() -> treeActive[index]).build());
            row.addChild(strip);

            RowChip chip = new RowChip();
            chip.bind(DataBindingBuilder.intValS2C(() -> treeChip[index]).build());
            chip.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(TREE_CHIP_X).top((TREE_ROW_HEIGHT - CARD_SIZE) / 2)
                    .width(CARD_SIZE).height(CARD_SIZE));
            row.addChild(chip);

            DeviceIcon icon = new DeviceIcon(TREE_INDENT, (TREE_ROW_HEIGHT - DEVICE_ICON_SIZE) / 2);
            icon.bind(DataBindingBuilder.stringS2C(() -> treeIcons[index]).build());
            row.addChild(icon);

            RowTooltip tooltip = new RowTooltip(row, treeTips[slot]);
            tooltip.bind(DataBindingBuilder.componentS2C(() -> treeTips[slot]).build());
            row.addChild(tooltip);

            TreeToggleMark toggle = new TreeToggleMark();
            int markSlot = slot;
            toggle.bind(DataBindingBuilder.intValS2C(() -> treeMarks[markSlot]).build());
            toggle.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(TREE_TOGGLE_X).top((TREE_ROW_HEIGHT - TOGGLE_SIZE) / 2)
                    .width(TOGGLE_SIZE).height(TOGGLE_SIZE));
            row.addChild(toggle);
            // Long device names wrap onto a second line inside the row instead of running over the count.
            Label name = bound(() -> treeNames[slot], Horizontal.LEFT,
                    TREE_NAME_X, 2, TREE_NAME_WIDTH, TREE_ROW_HEIGHT - 4,
                    COLOR, TREE_FONT, TextWrap.WRAP);
            name.textStyle(style -> style.lineSpacing(0));
            row.addChild(name);
            row.addChild(bound(() -> treeChans[slot], Horizontal.RIGHT,
                    TREE_WIDTH - TREE_CHAN_WIDTH - 2, 4, TREE_CHAN_WIDTH, TITLE_HEIGHT, COLOR,
                    TREE_FONT, TextWrap.NONE));
            return row;
        }

        private ScrollBar scrollBar() {
            scrollBar = new ScrollBar(scrollRequest);
            scrollBar.bind(DataBindingBuilder.intValS2C(this::scrollState).build());
            return scrollBar;
        }

        private ScrollRequest scrollRequest() {
            scrollRequest.bind(DataBindingBuilder.intValC2S(this::scrollTo).build());
            return scrollRequest;
        }

        /** The row offset and its ceiling packed into one int for the client's scrollbar. */
        private Integer scrollState() {
            int maxScroll = Math.max(0, tree.size() - TREE_ROWS);
            return (Math.min(maxScroll, treeScroll) & 0xFFFF) | ((maxScroll & 0xFFFF) << 16);
        }

        /** A wheel or drag request from the client, clamped to the tree's current range. */
        private void scrollTo(int requested) {
            int maxScroll = Math.max(0, tree.size() - TREE_ROWS);
            int next = Math.max(0, Math.min(maxScroll, requested));
            if (next == treeScroll) {
                return;
            }
            treeScroll = next;
            refresh();
        }

        /** A text request from the header's search slot; an empty string restores the whole tree. */
        private void setSearch(String value) {
            String next = value == null ? "" : value;
            if (next.equals(searchText)) {
                return;
            }
            if (searchText.isEmpty() && !next.isEmpty()) {
                expandedBeforeSearch.clear();
                expandedBeforeSearch.putAll(expandedGroups);
                expandAllOnSearch = true;
            } else if (!searchText.isEmpty() && next.isEmpty()) {
                expandedGroups.clear();
                expandedGroups.putAll(expandedBeforeSearch);
            }
            searchText = next;
            treeScroll = 0;
            refresh();
        }

        /** The header's search slot: a plain text field over the plate's recessed frame. */
        private UIElement searchField() {
            TextField field = new TextField();
            field.setAnyString();
            field.textFieldStyle(style -> style.fontSize(8).textColor(COLOR).textShadow(false)
                    .placeholder(Component.translatable("gui.neoecoprototype.wireless_module.search_hint"))
                    .focusOverlay(IGuiTexture.EMPTY));
            field.style(style -> style.backgroundTexture(IGuiTexture.EMPTY));
            field.bind(DataBindingBuilder.stringC2S(this::setSearch).build());
            field.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(SEARCH_X).top(SEARCH_Y).width(SEARCH_WIDTH).height(SEARCH_HEIGHT)
                    .paddingTop(SEARCH_TEXT_Y - SEARCH_Y)
                    .paddingBottom(SEARCH_Y + SEARCH_HEIGHT - SEARCH_TEXT_Y - SEARCH_TEXT_HEIGHT)
                    .paddingHorizontal(SEARCH_TEXT_X - SEARCH_X));
            return field;
        }

        /** One health switch: the sheet's faces answer for it, the tooltip names what green means. */
        private UIElement healthSwitch(int index, String tooltipKey) {
            SwitchFace face = new SwitchFace();
            int slot = index;
            face.bind(DataBindingBuilder.intValS2C(() -> switchStates[slot]).build());
            face.layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(SWITCH_X[slot]).top(SWITCH_Y).width(SWITCH_W).height(SWITCH_H));
            face.addEventListener(UIEvents.HOVER_TOOLTIPS, event ->
                    event.hoverTooltips = new HoverTooltips(List.of(Component.translatable(tooltipKey)),
                            null, null, null));
            return face;
        }

        /** The top bar: actual channel occupancy in the lower bar's chips, with its tooltip. */
        private UIElement drainBar() {
            UIElement bar = filled(IGuiTexture.EMPTY, BAR_X, BAR1_Y, BAR_WIDTH, 10);
            bar.setAllowHitTest(true);
            ShareChips chips = new ShareChips(BAR_FILL_X - BAR_X, SHARE_CHIP_DY);
            chips.bind(DataBindingBuilder.tagS2C(() -> drainBar).build());
            bar.addChild(chips);
            RowTooltip tip = new RowTooltip(bar, barTips[0]);
            tip.bind(DataBindingBuilder.componentS2C(() -> barTips[0]).build());
            bar.addChild(tip);
            return bar;
        }

        /** The lower bar: the busy-node ratio in the same port-coloured chips, with its tooltip. */
        private UIElement shareBar() {
            UIElement bar = filled(IGuiTexture.EMPTY, BAR_X, BAR2_Y, BAR_WIDTH, 10);
            bar.setAllowHitTest(true);
            ShareChips chips = new ShareChips(BAR_FILL_X - BAR_X, SHARE_CHIP_DY);
            chips.bind(DataBindingBuilder.tagS2C(() -> sharePorts).build());
            bar.addChild(chips);
            RowTooltip tip = new RowTooltip(bar, barTips[1]);
            tip.bind(DataBindingBuilder.componentS2C(() -> barTips[1]).build());
            bar.addChild(tip);
            return bar;
        }

        // ==================== interactions ====================

        /**
         * A row click: type groups fold and unfold, and a device row just selects the target. Highlighting,
         * coordinate printing and remotely opening its GUI belong to the left-hand highlight button, the way
         * Lightning Tech's network management separates selecting a row from its locate action.
         */
        private void treeRowClick(int slot) {
            int index = treeScroll + slot;
            if (index >= tree.size()) {
                return;
            }
            TreeEntry entry = tree.get(index);
            if (entry.groupRow()) {
                String key = typeGroups.get(entry.group()).key();
                expandedGroups.put(key, !expandedGroups.getOrDefault(key, false));
                selectedGroup = -1;
                selectedDevice = -1;
            } else {
                selectedGroup = entry.group();
                selectedDevice = entry.deviceIndex();
            }
            refresh();
        }

        /**
         * Opens the selected device's own GUI through its normal right-click behaviour. Menu hosts only
         * resolve a {@link BlockPos} in the player's own dimension, so a cross-dimension or unloaded link gets
         * a message instead of a broken menu packet.
         */
        private void openDeviceMenu(GlobalPos at) {
            if (acting == null || !(player instanceof ServerPlayer server)) {
                return;
            }
            if (!at.dimension().equals(acting.dimension())) {
                server.displayClientMessage(Component.translatable(
                        "message.neoecoprototype.wireless_module.open_cross_dimension"), true);
                return;
            }
            BlockPos pos = at.pos();
            if (acting.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) == null) {
                server.displayClientMessage(Component.translatable(
                        "message.neoecoprototype.wireless_module.open_unloaded"), true);
                return;
            }
            BlockState state = acting.getBlockState(pos);
            if (state.isAir()) {
                server.displayClientMessage(Component.translatable(
                        "message.neoecoprototype.wireless_module.open_unloaded"), true);
                return;
            }
            var before = server.containerMenu;
            var result = state.useItemOn(ItemStack.EMPTY, acting, server,
                    InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            if (!result.consumesAction() || server.containerMenu == before) {
                server.displayClientMessage(Component.translatable(
                        "message.neoecoprototype.wireless_module.open_no_menu"), true);
                return;
            }
        }

        /**
         * Lightning Tech's chat grammar: a plain selectable {@code dimension x y z} line plus a coloured
         * location line whose dimension and coordinates copy to the clipboard on click and explain that
         * on hover.
         */
        private void announceCoords(GlobalPos at) {
            if (!(player instanceof ServerPlayer server)) {
                return;
            }
            String address = at.dimension().location() + " " + at.pos().getX() + " "
                    + at.pos().getY() + " " + at.pos().getZ();
            Component hover = Component.translatable("message.neoecoprototype.wireless_module.copy_coords")
                    .append("\n").append(address);
            Style copy = Style.EMPTY
                    .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, address))
                    .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover));
            Component coords = Component.literal("[" + at.pos().toShortString() + "]").withStyle(copy);
            Component dimension = Component.literal(at.dimension().location().toString()).withStyle(copy);
            server.displayClientMessage(Component.literal(address), false);
            server.displayClientMessage(Component.translatable(
                    "message.neoecoprototype.wireless_module.location_message", coords, dimension), false);
        }

        /**
         * A device row's tooltip in Lightning Tech's network-management grammar: display name, registry id
         * and working state, with no coordinate - the coordinate goes to chat on highlight instead.
         */
        private Component deviceTip(DeviceRow row) {
            ServerLevel owner = levelOf(row.pos().dimension());
            BlockState state = owner == null || !owner.isLoaded(row.pos().pos())
                    ? null : owner.getBlockState(row.pos().pos());
            if (state == null || state.isAir()) {
                return Component.translatable("gui.neoecoprototype.wireless_module.device_offline")
                        .withStyle(ChatFormatting.RED);
            }
            Component tip = state.getBlock().getName().copy()
                    .append("\n")
                    .append(Component.literal(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString()));
            if (row.node()) {
                tip = tip.copy().append("\n").append(Component.translatable(
                        "gui.neoecoprototype.wireless_module.tip_link_node"));
            }
            return row.live()
                    ? tip.copy().append("\n").append(Component.translatable(
                            "gui.neoecoprototype.wireless_module.tip_working"))
                    : tip.copy().append("\n").append(Component.translatable(
                            "gui.neoecoprototype.wireless_module.device_offline")
                            .withStyle(ChatFormatting.RED));
        }

        /** A card click opens the type group carrying that port's link, so the tree answers the card. */
        private void selectPort(int index) {
            int port = Math.max(0, Math.min(index, WirelessChannelModuleBlockEntity.MAX_PORTS - 1));
            String key = null;
            for (WirelessLinks.ModuleLink link : portDevices[port]) {
                String icon = WirelessLinks.iconId(acting, link.far());
                key = icon.isEmpty() ? WirelessLinks.typeName(acting, link.far()).getString() : icon;
                break;
            }
            if (key != null) {
                for (int group = 0; group < typeGroups.size(); group++) {
                    if (typeGroups.get(group).key().equals(key)) {
                        expandedGroups.put(key, true);
                        break;
                    }
                }
            }
            selectedGroup = -1;
            selectedDevice = -1;
            refresh();
        }

        /** The arrows page the tree a screen at a time; with everything folded there is nothing to page. */
        private void turnTreePage(int delta) {
            int maxScroll = Math.max(0, tree.size() - TREE_ROWS);
            if (maxScroll == 0) {
                return;
            }
            int pages = pageCount(tree.size(), TREE_ROWS);
            int page = Math.floorMod(treeScroll / TREE_ROWS + delta, pages);
            treeScroll = Math.min(page * TREE_ROWS, maxScroll);
            refresh();
        }

        @Nullable
        private WirelessLinks.ModuleLink selectedLink() {
            if (selectedGroup < 0 || selectedGroup >= typeGroups.size()) {
                return null;
            }
            List<DeviceRow> devices = typeGroups.get(selectedGroup).devices();
            if (selectedDevice < 0 || selectedDevice >= devices.size()) {
                return null;
            }
            GlobalPos pos = devices.get(selectedDevice).pos();
            for (List<WirelessLinks.ModuleLink> links : portDevices) {
                for (WirelessLinks.ModuleLink link : links) {
                    if (link.far().equals(pos)) {
                        return link;
                    }
                }
            }
            return null;
        }

        /**
         * The left-hand highlight button: locate both ends of the selected link for ten seconds, print their
         * coordinates in chat, and remotely open the selected device's own GUI. The outline goes over a packet
         * instead of a UI binding because opening the menu switches {@code server.containerMenu} on this very
         * tick, so the panel's sync pass would never reach the client.
         */
        private void highlightSelected() {
            if (acting == null || !(player instanceof ServerPlayer server)) {
                return;
            }
            if (selectedGroup < 0 || selectedGroup >= typeGroups.size()) {
                return;
            }
            List<DeviceRow> devices = typeGroups.get(selectedGroup).devices();
            if (selectedDevice < 0 || selectedDevice >= devices.size()) {
                return;
            }
            GlobalPos at = devices.get(selectedDevice).pos();
            WirelessLinks.ModuleLink link = selectedLink();
            if (link != null) {
                sendHighlight(server, pinned);
                sendHighlight(server, link.far());
                announceCoords(pinned);
                announceCoords(link.far());
            } else {
                sendHighlight(server, at);
                announceCoords(at);
            }
            openDeviceMenu(at);
        }

        /** One ten-second world outline, delivered to the player who pressed the button. */
        private static void sendHighlight(ServerPlayer server, GlobalPos at) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(server,
                    new HighlightBlockPayload(at.dimension(), at.pos(), HighlightBlockPayload.OPEN_MENU_TICKS));
        }

        private void unlinkSelected() {
            if (acting == null) {
                return;
            }
            WirelessLinks.ModuleLink link = selectedLink();
            if (link == null) {
                return;
            }
            WirelessLinks.Reply reply = WirelessLinks.unlinkLinkReply(acting,
                    ModRegistration.WIRELESS_LINKS, pinned, link.far());
            NeoECOPrototype.LOGGER.info("wireless module unlink: {}", reply.english());
            selectedDevice = -1;
            refresh();
        }

        /** The chip's press: no world effect, no reply, just a number for the client that asked. */
        private void openGuidePage() {
            guidePulse = Integer.toString(++guideSeq);
        }

        /**
         * The widget that turns the guide counter into an open page on this client only - the other players
         * looking at the same module keep their screen.
         */
        private UIElement guideChipPulse() {
            GuidePulse pulse = new GuidePulse();
            pulse.bind(DataBindingBuilder.stringS2C(() -> guidePulse).build());
            return pulse;
        }

        @Nullable
        private ServerLevel levelOf(ResourceKey<Level> dimension) {
            if (acting == null) {
                return null;
            }
            if (acting.dimension().equals(dimension)) {
                return acting;
            }
            MinecraftServer server = acting.getServer();
            return server == null ? null : server.getLevel(dimension);
        }
    }

    /**
     * The guide chip's client half: when the counter moves, this client opens our module page in AE2's
     * guidebook. Same shape as the old highlight pulse - opening a page is a client action while every panel
     * click arrives on the server, and the counter is the value so a second press still fires.
     *
     * <p>The actual {@code Minecraft.getInstance().player} and {@code GuidesCommon.openGuide} calls live in
     * {@link cn.dancingsnow.neoecoprototype.client.ChannelModuleGuideBridge}, reached behind a physical-side
     * check and a fully qualified name. This class is instantiated on the dedicated server when the panel
     * is built, so a client-only field descriptor such as {@code Minecraft.player : LocalPlayer} here would
     * make JVM verification load {@code LocalPlayer} on {@code DEDICATED_SERVER} and kill the server.
     */
    private static final class GuidePulse extends UIElement implements IBindable<String> {
        private String last = "";

        private GuidePulse() {
            setAllowHitTest(false);
            layout(layout -> layout.positionType(TaffyPosition.ABSOLUTE)
                    .left(0).top(0).width(1).height(1));
        }

        @Override
        public String getValue() {
            return last;
        }

        @Override
        public IDataSource<String> setValue(@Nullable String value) {
            if (value == null || value.isEmpty() || value.equals(last)) {
                return this;
            }
            last = value;
            if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
                cn.dancingsnow.neoecoprototype.client.ChannelModuleGuideBridge.openGuide(AE2_GUIDE_ID, GUIDE_PAGE);
            }
            return this;
        }
    }

    private static int pageCount(int entries, int perPage) {
        return Math.max(1, (entries + perPage - 1) / perPage);
    }

    /**
     * {@code used/max} with the amount in blue and the ceiling in red. Numbers only: they are not translated,
     * and a label in front of them is what pushed this line out of its recess in the client.
     */
    private static Component reading(long used, long max) {
        return Component.empty()
                .append(coloured(displayNumber(used), TEXT_USED))
                .append(Component.literal("/"))
                .append(coloured(displayNumber(max), TEXT_FULL));
    }

    private static Component coloured(String text, int rgb) {
        return Component.literal(text).withStyle(style -> style.withColor(rgb));
    }

    /** AE2 reports an unbounded budget as {@link Integer#MAX_VALUE}; printing that number helps nobody. */
    private static String displayNumber(long value) {
        return value >= Integer.MAX_VALUE ? "∞" : Long.toString(value);
    }
}
