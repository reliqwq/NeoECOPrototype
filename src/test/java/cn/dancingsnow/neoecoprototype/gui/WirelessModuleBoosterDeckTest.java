package cn.dancingsnow.neoecoprototype.gui;

import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The module panel's booster column is a multi-card stack: it splices FIRST + two MIDDLE + LAST from the
 * four 24x32 mirrored cells of 通用.png (96,0,24,128), sharing one divider row at each seam, while the
 * SINGLE cell is reserved for a one-card column. The 16x16 card icon sits in each window with four
 * invisible slots on top of them. Neither the frame trim nor the icon's offset inside each cell is a
 * compile-time symbol shared with the art, so redrawing a frame or re-spacing the icons would leave every
 * item a few pixels off its card with no error anywhere. So the card geometry is read back out of the
 * shipped sheet instead of being copied into a table here.
 */
class WirelessModuleBoosterDeckTest {

    private static final Path UI = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java");
    private static final Path BLOCK_ENTITY = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/blockentity/wireless/WirelessChannelModuleBlockEntity.java");
    private static final Path SHEET = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/gui/widget/widgets.png");
    private static final Path PLATE = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/guis/wireless_channel_module.png");

    @Test
    void interactiveHitboxesAndNodeCardsMatchThePlateCoordinates() throws Exception {
        // The six node cards: 19x12, thirteen apart, chip and occupancy bar inside each one.
        assertEquals(9, number("PORT_X"));
        assertEquals(39, number("PORT_Y"));
        assertEquals(19, number("PORT_WIDTH"));
        assertEquals(12, number("PORT_HEIGHT"));
        assertEquals(13, number("PORT_PITCH"));
        assertEquals(2, number("PORT_CHIP_X"));
        assertEquals(4, number("PORT_CHIP_DY"));
        assertEquals(3, number("PORT_BAR_X"));
        assertEquals(10, number("PORT_BAR_DY"));
        assertEquals(15, number("PORT_BAR_WIDTH"));
        assertEquals(3, number("PORT_BAR_HEIGHT"));
        // The tree box: four 20-pixel rows inside the plate's white frame, actions on the left edge.
        assertEquals(37, number("TREE_X"));
        assertEquals(39, number("TREE_Y"));
        assertEquals(120, number("TREE_WIDTH"));
        assertEquals(20, number("TREE_ROW_HEIGHT"));
        assertEquals(4, number("TREE_ROWS"));
        assertEquals(162, number("SCROLL_THUMB_X"));
        assertEquals(82, number("SCROLL_TRACK_HEIGHT"));
        assertEquals(192, number("SIDE_GLYPH_U"));
        assertEquals(16, number("SIDE_GLYPH_W"));
        assertEquals(14, number("SIDE_GLYPH_H"));
        assertEquals(4, number("SIDE_GLYPH_X"));
        assertEquals(3, number("SIDE_FACE_X"));
        assertEquals(18, number("SIDE_FACE_W"));
        assertEquals(20, number("SIDE_FACE_H"));
        assertEquals(-19, number("SIDE_X"));
        assertEquals(0, number("SIDE_Y"));
        assertEquals(-19, number("GUIDE_CHIP_X"));
        assertEquals(0, number("GUIDE_CHIP_Y"));
        assertEquals(1, number("SIDE_SHARED_ROW"));
        assertEquals(5, number("SIDE_BUTTONS"));
        String source = Files.readString(UI);
        assertTrue(source.contains("sideButton(0, \"gui.neoecoprototype.wireless_module.tip_prev\""),
                "the pager and actions must be the five left-edge side buttons");
        assertTrue(source.contains("DEVICE_PAGE_FONT") == false,
                "the retired device-pager font must not remain in the UI source");
        assertTrue(source.contains("slotStyle(style -> style.slotOverlay(BOOSTER_CARD_TEXTURE).showSlotOverlayOnlyEmpty(true))"),
                "the booster slot must show its card placeholder only while empty, like eco's upgrade slots");
        assertTrue(source.contains("new ItemSlot(module.boosterSlot(index))"),
                "booster cells must use the validated slot; a plain Slot bypasses the inventory filter");
    }

    /**
     * AE2 19.2.17's upgrade slots use a fixed slot position for both the icon and the item:
     * AEBaseScreen.renderAppEngSlot calls AppEngSlot.getIcon().getBlitter().dest(slot.x, slot.y) and
     * AbstractContainerScreen.renderSlot draws the stack at the same coordinates, while renderSlotHighlight
     * only paints the highlight lines. UpgradesPanel.drawSlot only paints the 18x18 background. Eco's
     * IntegratedWorkstationUI follows the same shape with LDLib2's default hoverOverlay: no ice-blue
     * 1px border ring, no blue wash, no overflow drawing, and no hover shift.
     */
    @Test
    void theBoosterSlotUsesTheDefaultItemSlotHover() throws Exception {
        String source = Files.readString(UI);
        String cell = addBoosterCellSource(source);
        assertTrue(!source.contains("BOOSTER_HOVER_FRAME"),
                "the custom ice-blue hover border must not remain in the UI source");
        assertTrue(!cell.contains("widget.setOverflowVisible(true)"),
                "the slot no longer paints outside its content box");
        assertTrue(!cell.contains("hoverOverlay(HOVER_TINT)"),
                "the booster slot must use LDLib2's default hoverOverlay, like AE2's upgrade slots");
        assertTrue(!cell.contains("protected void drawHover("),
                "the booster slot must not override drawHover");
        assertTrue(cell.contains("slotStyle(style -> style.slotOverlay(BOOSTER_CARD_TEXTURE).showSlotOverlayOnlyEmpty(true))"),
                "the placeholder must be a slotOverlay drawn only while the slot is empty");
    }

    /**
     * The card placeholder stays fixed under the pointer, like AE2's upgrade slot icon and eco's
     * BACKGROUND_UPGRADE overlay; only the side buttons shift their glyphs one pixel down on hover.
     * The card still has to fit its mirror frame without touching the bottom border.
     */
    @Test
    void theBoosterPlaceholderStaysPutUnderThePointer() throws Exception {
        String source = Files.readString(UI);
        String cell = addBoosterCellSource(source);
        assertTrue(!cell.contains("isHover() ? HOVER_ICON_SHIFT : 0"),
                "the booster slot must not shift its placeholder or item on hover");
        assertTrue(!cell.contains("protected void drawItemStack("),
                "the booster slot must not translate the item stack on hover");
        assertTrue(!cell.contains("protected void drawSlotOverlay("),
                "the booster slot must not translate its slotOverlay on hover");
        assertTrue(source.contains("BOOSTER_CARD_TEXTURE = SpriteTexture.of(WidgetAtlas.TEXTURE)"),
                "the placeholder must still cut the shared sheet's card icon");
        assertTrue(!source.contains("atlasTile(WidgetAtlas.BOOSTER_CARD_ICON"),
                "the placeholder must be a slot overlay, not a static tile");

        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        int[] tops = intArray("BOOSTER_ICON_TOP");
        int[] frameTops = intArray("BOOSTER_FRAME_TOP");
        WidgetAtlas icon = WidgetAtlas.BOOSTER_CARD_ICON;
        WidgetAtlas[] frames = boosterFrames();
        for (int i = 0; i < frames.length; i++) {
            assertTrue(tops[i] >= frameTops[i]
                            && tops[i] - frameTops[i] + icon.height() <= drawnHeight(sheet, frames[i]) - 1,
                    "card " + i + " runs past its frame's bottom border");
        }
    }

    @Test
    void theFourFramesAndIconMatchTheCodeConstants() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        WidgetAtlas single = WidgetAtlas.BUTTON_FRAME_MIRROR_SINGLE;
        WidgetAtlas first = WidgetAtlas.BUTTON_FRAME_MIRROR_FIRST;
        WidgetAtlas middle = WidgetAtlas.BUTTON_FRAME_MIRROR_MIDDLE;
        WidgetAtlas last = WidgetAtlas.BUTTON_FRAME_MIRROR_LAST;
        WidgetAtlas icon = WidgetAtlas.BOOSTER_CARD_ICON;
        int inset = number("BOOSTER_ICON_INSET_X");
        int[] frameTops = intArray("BOOSTER_FRAME_TOP");
        int[] tops = intArray("BOOSTER_ICON_TOP");

        assertEquals(middle.width(), number("BOOSTER_WIDTH"),
                "the code draws the booster column at another width than the shared frames");
        assertEquals(icon.width(), number("SLOT_SIZE") - 2 * number("SLOT_PADDING"),
                "the card icon no longer matches the 16x16 item box");
        for (var frame : new WidgetAtlas[]{single, first, middle, last}) {
            assertEquals(24, frame.width(), frame + " is no longer 24 pixels wide");
            assertEquals(32, frame.height(), frame + " is no longer one 32-pixel booster cell");
        }
        assertEquals(2, inset, "the card icon must sit inside the mirror frame's white border columns");
        assertEquals(4, maxBoosters(), "the booster column still has four slots");
        assertArrayEquals(new WidgetAtlas[]{first, middle, middle, last}, boosterFrames(),
                "the four-slot column must splice FIRST + two MIDDLE + LAST; SINGLE is for one card only");
        assertArrayEquals(new int[]{0, 22, 39, 56}, frameTops,
                "the frames must share one divider row at each seam");
        assertArrayEquals(new int[]{6, 23, 40, 57}, tops,
                "each card window must start at its own frame's opening row");
        int[] window = {6, 1, 1, 1};
        for (int i = 0; i < tops.length; i++) {
            assertEquals(window[i], tops[i] - frameTops[i],
                    "card " + i + " no longer sits at its frame's own window top");
        }
        assertEquals(drawnHeight(sheet, first) + 2 * drawnHeight(sheet, middle) + drawnHeight(sheet, last) - 3,
                frameTops[3] + drawnHeight(sheet, last),
                "the spliced column must share one divider row at each of its three seams");

        String source = Files.readString(UI);
        assertTrue(source.contains("int cellTop = BOOSTER_Y + BOOSTER_ICON_TOP[index];"),
                "each slot must land on its own frame's window top");
        assertTrue(source.contains("root.addChild(atlasTile(BOOSTER_FRAMES[index], BOOSTER_X,"),
                "the column must draw the frames in the order BOOSTER_FRAMES declares");

        for (var frame : new WidgetAtlas[]{single, first, middle, last, icon}) {
            assertTrue(frame.u() + frame.width() <= sheet.getWidth()
                            && frame.v() + frame.height() <= sheet.getHeight(),
                    frame + " runs outside the shared sheet");
        }
    }

    /**
     * Every slot has to land on its frame's 16-wide window, and the item it holds has to stay inside that
     * frame's drawn border. The frames come straight from 通用.png (96,0,24,128), and the window tops are
     * read out of the code so a repaint of the frames or a re-spacing of the icons moves the assertions.
     */
    @Test
    void everySlotLandsOnACardAndTheItemStaysInsideItsFrame() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        WidgetAtlas icon = WidgetAtlas.BOOSTER_CARD_ICON;
        int white = 0xF2F2F2;
        int inset = number("BOOSTER_ICON_INSET_X");
        int padding = number("SLOT_PADDING");
        int[] frameTops = intArray("BOOSTER_FRAME_TOP");
        int[] tops = intArray("BOOSTER_ICON_TOP");
        WidgetAtlas[] frames = boosterFrames();

        int deckHeight = frameTops[frames.length - 1] + drawnHeight(sheet, frames[frames.length - 1]);
        BufferedImage deck = new BufferedImage(frames[0].width(), deckHeight, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames.length; i++) {
            WidgetAtlas frame = frames[i];
            int frameTop = frameTops[i];
            int drawn = drawnHeight(sheet, frame);
            for (int y = 0; y < drawn; y++) {
                for (int x = 0; x < frame.width(); x++) {
                    deck.setRGB(x, frameTop + y, rgb(sheet, frame.u() + x, frame.v() + y));
                }
            }
            int iconTop = tops[i];
            assertTrue(iconTop >= frameTop && iconTop + icon.height() <= frameTop + drawn,
                    "icon " + i + " runs into a neighbouring frame");
            assertEquals(white, rgb(deck, 1, iconTop + 1),
                    "frame " + i + " lost its white left border beside the card");
            assertEquals(white, rgb(deck, 18, iconTop + 1),
                    "frame " + i + " lost its white right border beside the card");
            int clearRows = 0;
            for (int dy = 0; dy < icon.height(); dy++) {
                boolean blank = true;
                for (int dx = inset; dx < inset + icon.width(); dx++) {
                    if ((deck.getRGB(dx, iconTop + dy) >>> 24) != 0) {
                        blank = false;
                        break;
                    }
                }
                if (blank) {
                    clearRows++;
                }
            }
            assertTrue(clearRows >= 15,
                    "frame " + i + "'s window is too short for the 16x16 card icon");
            copy(sheet, icon, inset, iconTop, deck);
        }
        for (int i = 1; i < frames.length; i++) {
            assertEquals(0x413F54, rgb(deck, deck.getWidth() - 1, frameTops[i]),
                    "the shared divider at seam " + i + " lost its right dark edge");
        }

        // The slot box is one pixel wider on each side than the icon, with one pixel of padding.
        assertEquals(18, number("SLOT_SIZE"), "the slot box is no longer 18 pixels wide");
        assertEquals(1, padding, "the slot padding is no longer one pixel");
        String source = Files.readString(UI);
        assertTrue(source.contains("BOOSTER_X + BOOSTER_ICON_INSET_X - SLOT_PADDING"),
                "the slot's horizontal padding must land the item on the card icon");
        assertTrue(source.contains("top(cellTop - SLOT_PADDING)"),
                "the slot's vertical padding must land the item on the card icon");
    }

    /**
     * The five side buttons are spliced at runtime, not baked into the panel sheet: the shared widget
     * sheet's hollow white frames carry the column - FIRST on top, MIDDLE between, LAST closing it, 22
     * wide at their own heights - the sheet's 18x20 base face fills each opening (slate at rest, lit blue
     * under the pointer), and one 16x14 white glyph cell cut out of the panel sheet rides centred on that
     * face. The frames touch with no gap, sharing the single border row the sheet drew identical on both
     * sides of every seam. The column hangs off the plate at the guide chip's own left edge, and the
     * spare sheet area the old hand-composed cells used has to stay clear.
     */
    @Test
    void theLeftEdgeActionsSpliceTheHollowWidgetFramesWithThePanelGlyph() throws Exception {
        BufferedImage widgets = ImageIO.read(SHEET.toFile());
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        int u = number("SIDE_GLYPH_U");
        int glyphW = number("SIDE_GLYPH_W");
        int glyphH = number("SIDE_GLYPH_H");
        int glyphX = number("SIDE_GLYPH_X");
        int faceX = number("SIDE_FACE_X");
        int faceW = number("SIDE_FACE_W");
        int faceH = number("SIDE_FACE_H");
        int rows = number("SIDE_BUTTONS");
        int shared = number("SIDE_SHARED_ROW");
        int[] glyphV = intArray("SIDE_GLYPH_V");
        int[] glyphY = intArray("SIDE_GLYPH_Y");
        int[] faceY = intArray("SIDE_FACE_Y");
        WidgetAtlas[] frames = {
                WidgetAtlas.BUTTON_FRAME_MIDDLE, WidgetAtlas.BUTTON_FRAME_MIDDLE,
                WidgetAtlas.BUTTON_FRAME_MIDDLE, WidgetAtlas.BUTTON_FRAME_MIDDLE,
                WidgetAtlas.BUTTON_FRAME_LAST};
        WidgetAtlas cap = WidgetAtlas.BUTTON_FRAME_FIRST;

        assertEquals(24, cap.height(),
                "the first frame is no longer the 24-tall cap the column is built on");
        assertEquals(22, WidgetAtlas.BUTTON_FRAME_MIDDLE.height(), "the middle frame is no longer 22 tall");
        assertEquals(27, WidgetAtlas.BUTTON_FRAME_LAST.height(), "the last frame is no longer the 27-tall cap");
        for (WidgetAtlas frame : frames) {
            assertEquals(22, frame.width(), frame + " is no longer 22 wide");
        }
        assertEquals(rows, frames.length, "one frame per side button");
        assertEquals(number("GUIDE_CHIP_X"), number("SIDE_X"),
                "the side column must share the guide chip's 22-wide frame edge");
        assertEquals(number("GUIDE_CHIP_Y"), number("SIDE_Y"),
                "the guide chip and the action column must start on the same top row");

        String source = Files.readString(UI);
        assertTrue(source.contains("sideButton(4,"), "all five left-edge buttons must be wired");
        assertTrue(source.contains("WidgetAtlas frame = WidgetAtlas.BUTTON_FRAME_FIRST;"),
                "the guide chip must be the FIRST frame capping the same column");
        assertTrue(source.contains("int top = SIDE_Y + WidgetAtlas.BUTTON_FRAME_FIRST.height() - SIDE_SHARED_ROW;"),
                "the first action must start directly below the guide's cap, sharing its divider row");
        assertTrue(source.contains("WidgetAtlas.BUTTON_FRAME_LAST"), "the column's foot must be the last frame");
        assertTrue(source.contains("WidgetAtlas.BUTTON_FRAME_MIDDLE"), "the column between uses middle frames");
        assertTrue(source.contains("widgetFace(WidgetAtlas.BUTTON_BASE_NORMAL)"),
                "the resting button face must be the sheet's slate 18x20 base cell");
        assertTrue(source.contains("WidgetAtlas.BUTTON_BASE_HOVER"),
                "the pointer state must swap the face to the sheet's lit blue 18x20 base cell");
        assertTrue(!source.contains("GuiTextureGroup.of(widgetFace"),
                "the frames must no longer be tinted by a wash over the hollow box");
        assertTrue(source.contains("protected void setButtonState(State state)"),
                "the inner face must follow the button's own pointer state");
        assertEquals(1, number("HOVER_ICON_SHIFT"),
                "the icon must drop one pixel under the pointer, like eco's and lightning's toolbar buttons");
        assertTrue(source.contains("button.setGlyph(glyph);"),
                "each side button must hand its glyph to FramedButton so the pointer can shift it");
        assertTrue(source.contains("glyph.transform(transform -> transform.translate("),
                "the pointer must translate the glyph instead of moving the frame or the face");
        assertTrue(source.contains(".setSprite(SIDE_GLYPH_U, SIDE_GLYPH_V[row], SIDE_GLYPH_W, SIDE_GLYPH_H)"),
                "the glyph must be cut out of the panel sheet at the parsed cell");

        assertEquals(WidgetAtlas.BUTTON_BASE_NORMAL.width(), faceW,
                "the face must be the resting base cell's own width");
        assertEquals(WidgetAtlas.BUTTON_BASE_NORMAL.height(), faceH,
                "the face must be the resting base cell's own height");
        assertEquals(WidgetAtlas.BUTTON_BASE_HOVER.width(), faceW,
                "the lit base cell no longer matches the face box");
        assertEquals(WidgetAtlas.BUTTON_BASE_HOVER.height(), faceH,
                "the lit base cell no longer matches the face box");
        assertEquals(rows, faceY.length, "one face top per side button");
        assertEquals(rows, glyphV.length, "one glyph row per side button");
        assertEquals(rows, glyphY.length, "one glyph top per side button");
        for (int row = 0; row < rows; row++) {
            WidgetAtlas frame = frames[row];
            int[] opening = hollowOpening(widgets, frame);
            assertEquals(opening[0], faceX, "face " + row + " does not fill the frame's opening from the left");
            assertEquals(opening[1], faceY[row], "face " + row + " does not fill the frame's opening from the top");
            assertEquals(opening[2], faceW, "face " + row + " does not span the frame's opening");
            assertEquals(opening[3], faceH, "face " + row + " does not fill the frame's opening's height");
            assertEquals(2 * opening[0] + opening[2], 2 * glyphX + glyphW,
                    "glyph cell " + row + " is not centred across the frame's opening");
            assertEquals(2 * opening[1] + opening[3], 2 * glyphY[row] + glyphH,
                    "glyph cell " + row + " is not centred down the frame's opening");
            assertEquals(2 * faceX + faceW, 2 * glyphX + glyphW,
                    "glyph cell " + row + " is not centred across the face");
            assertEquals(2 * faceY[row] + faceH, 2 * glyphY[row] + glyphH,
                    "glyph cell " + row + " is not centred down the face");
        }

        for (int row = 0; row < rows; row++) {
            int v = glyphV[row];
            int opaque = 0;
            int brightest = 0;
            for (int y = v; y < v + glyphH; y++) {
                for (int x = u; x < u + glyphW; x++) {
                    int argb = plate.getRGB(x, y);
                    if ((argb >>> 24) != 0) {
                        opaque++;
                        brightest = Math.max(brightest, Math.max((argb >> 16) & 0xFF,
                                Math.max((argb >> 8) & 0xFF, argb & 0xFF)));
                    }
                }
            }
            assertTrue(opaque > 20, "glyph cell " + row + " at (" + u + "," + v + ") is blank");
            assertTrue(brightest > 0xD0, "glyph cell " + row + " must carry a light glyph");
            for (int x = u; x < u + glyphW; x++) {
                assertEquals(0, plate.getRGB(x, v - 1) >>> 24,
                        "glyph cell " + row + " has neighbour art in the row above it");
                assertEquals(0, plate.getRGB(x, v + glyphH) >>> 24,
                        "glyph cell " + row + " has neighbour art in the row below it");
            }
        }

        // No gap between frames: the guide's FIRST cap and every action frame share one divider row with
        // the next, so the whole ? + five-action column reads as one continuous stack like eco's side bar.
        assertEquals(1, shared, "neighbouring frames share exactly one border row");
        WidgetAtlas[] stack = new WidgetAtlas[rows + 1];
        stack[0] = cap;
        System.arraycopy(frames, 0, stack, 1, rows);
        for (int row = 1; row < stack.length; row++) {
            WidgetAtlas upper = stack[row - 1];
            WidgetAtlas lower = stack[row];
            int upperRow = upper.v() + upper.height() - 1;
            int lowerRow = lower.v();
            for (int x = 0; x < upper.width(); x++) {
                assertEquals(widgets.getRGB(upper.u() + x, upperRow), widgets.getRGB(lower.u() + x, lowerRow),
                        "frame " + row + "'s top border row is not the shared divider row of frame " + (row - 1));
            }
        }

        // The column has to end above the inventory block, and the plate sheet must not bake composed
        // button art: the spare area the retired 23x20 cells used has to stay fully transparent.
        int bottom = number("SIDE_Y");
        for (int row = 0; row < stack.length; row++) {
            bottom += stack[row].height();
            if (row > 0) {
                bottom -= shared;
            }
        }
        assertEquals(134, bottom, "the six frames no longer run from y=0 to y=134");
        assertTrue(bottom <= number("INVENTORY_Y"),
                "the last frame at " + bottom + " runs into the inventory block at " + number("INVENTORY_Y"));
        for (int y = 150; y < 290; y++) {
            for (int x = 310; x < 350; x++) {
                assertEquals(0, plate.getRGB(x, y) >>> 24,
                        "the panel sheet still bakes button art at (" + x + "," + y + ")");
            }
        }
    }

    /**
     * A frame's open centre, read off its cell in the shared sheet: the transparent run across the cell's
     * middle row and down its middle column, returned as {x, y, width, height}.
     */
    private static int[] hollowOpening(BufferedImage sheet, WidgetAtlas frame) {
        int midRow = frame.v() + frame.height() / 2;
        int midCol = frame.u() + frame.width() / 2;
        int left = midCol;
        while (left > frame.u() && (sheet.getRGB(left - 1, midRow) >>> 24) == 0) {
            left--;
        }
        int right = midCol;
        while (right < frame.u() + frame.width() - 1 && (sheet.getRGB(right + 1, midRow) >>> 24) == 0) {
            right++;
        }
        int top = midRow;
        while (top > frame.v() && (sheet.getRGB(midCol, top - 1) >>> 24) == 0) {
            top--;
        }
        int bottom = midRow;
        while (bottom < frame.v() + frame.height() - 1 && (sheet.getRGB(midCol, bottom + 1) >>> 24) == 0) {
            bottom++;
        }
        assertTrue(left - frame.u() >= 2, frame + "'s left frame is no longer solid");
        assertTrue(right - left + 1 >= 16, frame + "'s opening is narrower than the 16-wide glyph");
        return new int[]{left - frame.u(), top - frame.v(), right - left + 1, bottom - top + 1};
    }

    /** One integer-array constant out of the UI source, e.g. {@code SIDE_GLYPH_V} or {@code SIDE_GLYPH_Y}. */
    private static int[] intArray(String name) throws Exception {
        Matcher matcher = Pattern.compile(Pattern.quote(name) + "\\s*=\\s*\\{([^}]*)\\}")
                .matcher(Files.readString(UI));
        assertTrue(matcher.find(), UI + " no longer declares " + name + " as a literal array");
        String[] parts = matcher.group(1).split(",");
        int[] values = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            values[i] = Integer.parseInt(parts[i].trim());
        }
        return values;
    }

    private static void copy(BufferedImage sheet, WidgetAtlas cell, int dx, int dy, BufferedImage deck) {
        for (int y = 0; y < cell.height(); y++) {
            for (int x = 0; x < cell.width(); x++) {
                deck.setRGB(dx + x, dy + y, rgb(sheet, cell.u() + x, cell.v() + y));
            }
        }
    }

    private static int maxBoosters() throws Exception {
        Matcher matcher = Pattern.compile("MAX_BOOSTERS\\s*=\\s*(\\d+)")
                .matcher(Files.readString(BLOCK_ENTITY));
        assertTrue(matcher.find(),
                BLOCK_ENTITY + " no longer declares MAX_BOOSTERS, so this guard is checking a shape the code"
                        + " does not have");
        return Integer.parseInt(matcher.group(1));
    }

    /** The body of addBoosterCell, up to the next method declaration. */
    private static String addBoosterCellSource(String source) {
        int start = source.indexOf("private static void addBoosterCell(");
        assertTrue(start > 0, "the panel no longer builds booster cells");
        int end = source.indexOf("\n    }\n", start);
        assertTrue(end > start, "addBoosterCell has no closing brace");
        return source.substring(start, end);
    }

    /** The BOOSTER_FRAMES array in the UI source, read back so the test follows the code's own sequence. */
    private static WidgetAtlas[] boosterFrames() throws Exception {
        Matcher matcher = Pattern.compile("BOOSTER_FRAMES\\s*=\\s*\\{([^}]*)\\}")
                .matcher(Files.readString(UI));
        assertTrue(matcher.find(), UI + " no longer declares BOOSTER_FRAMES");
        String[] names = matcher.group(1).split(",");
        WidgetAtlas[] frames = new WidgetAtlas[names.length];
        for (int i = 0; i < names.length; i++) {
            frames[i] = WidgetAtlas.valueOf(names[i].trim().replace("WidgetAtlas.", ""));
        }
        return frames;
    }

    @Test
    void theBoosterWindowKeepsItsSlateBackingWhenACardIsPlaced() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("filled(new ColorRectTexture(0xFF_ADB0_C4),\n"
                        + "                BOOSTER_X + BOOSTER_ICON_INSET_X, cellTop, 16, 16)"),
                "the 16x16 booster window needs a slate backing behind the item slot, since the mirrored"
                        + " frame's window is transparent and outside the plate");
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        assertEquals(0xADB0C4, rgb(plate, 10, 170),
                "the backing must match the plate's own inventory slot interior");
    }

    @Test
    void theChannelCoreMinesLikeObsidian() throws Exception {
        String registration = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/registration/ModRegistration.java"));
        assertTrue(registration.contains("strength(50.0F, 1200.0F)"),
                "the channel core must carry obsidian's hardness and blast resistance");
        assertTrue(registration.contains(
                "new WirelessChannelModuleBlock(OBSIDIAN_MACHINE_PROPS)"),
                "the channel core must be the block that uses obsidian strength");
        String diamond = Files.readString(Path.of(
                "src/main/resources/data/minecraft/tags/block/needs_diamond_tool.json"));
        String stone = Files.readString(Path.of(
                "src/main/resources/data/minecraft/tags/block/needs_stone_tool.json"));
        assertTrue(JsonParser.parseString(diamond).getAsJsonObject()
                        .getAsJsonArray("values").toString()
                        .contains("neoecoprototype:subsystem_channel_module"),
                "the channel core must require a diamond-tier pickaxe like obsidian");
        assertFalse(JsonParser.parseString(stone).getAsJsonObject()
                        .getAsJsonArray("values").toString()
                        .contains("neoecoprototype:subsystem_channel_module"),
                "the channel core must no longer sit in the stone-tier tool tag");
    }

    /** Last non-transparent row of a frame inside its 32-pixel source cell on the shared sheet. */
    private static int drawnHeight(BufferedImage sheet, WidgetAtlas frame) {
        int height = 0;
        for (int y = frame.v(); y < frame.v() + frame.height(); y++) {
            for (int x = frame.u(); x < frame.u() + frame.width(); x++) {
                if ((sheet.getRGB(x, y) >>> 24) != 0) {
                    height = y - frame.v() + 1;
                    break;
                }
            }
        }
        return height;
    }

    private static int number(String constant) throws Exception {
        Matcher matcher = Pattern.compile("\\b" + constant + "\\s*=\\s*(-?\\d+)").matcher(Files.readString(UI));
        assertTrue(matcher.find(),
                UI + " no longer declares " + constant + ", so this guard is checking a shape the code does"
                        + " not have");
        return Integer.parseInt(matcher.group(1));
    }

    private static int rgb(BufferedImage image, int x, int y) {
        return image.getRGB(x, y) & 0xFFFFFF;
    }
}
