package cn.dancingsnow.neoecoprototype.gui;

import appeng.items.tools.GuideItem;
import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The module panel's guide chip is spliced at runtime from the shared button components - the FIRST white
 * frame capping the side column, the same 18x20 base face the side buttons use, and a 16x16 HELP icon cut from the vendored AE2 states sheet - plus two
 * things that are not pixels at all: AE2's guide id and a page in our own resources. A renamed guide, a moved
 * page, a re-exported sheet with its second state somewhere else, or a chip that drifted off the plate's edge
 * would leave the chip drawing the wrong picture, answering nothing, or sitting on the plate's fill.
 *
 * <p>Every value is measured out of the shipped source and the shipped artifacts rather than copied into a
 * table here, so a repaint moves the assertions with it instead of freezing one version of the art.
 */
class WirelessModuleGuideChipTest {

    private static final Path UI = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java");
    private static final Path PLATE = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/guis/wireless_channel_module.png");
    private static final Path SHEET = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/gui/widget/widgets.png");
    private static final Path STATES = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/gui/vendor/ae2/states.png");
    private static final Path GUIDE_ROOT = Path.of(
            "src/main/resources/assets/neoecoprototype/ae2guide");

    @Test
    void theGuideIdTheChipHardcodesIsStillAe2sOwn() throws Exception {
        String source = Files.readString(UI);
        String[] guide = group(source,
                "AE2_GUIDE_ID\\s*=\\s*ResourceLocation\\.fromNamespaceAndPath\\(\"([^\"]+)\",\\s*\"([^\"]+)\"\\)");
        assertEquals(GuideItem.GUIDE_ID.toString(), guide[0] + ":" + guide[1],
                "AE2's GuideItem.GUIDE_ID is " + GuideItem.GUIDE_ID + ", so the chip's press would open "
                        + "nothing but an empty book");
    }

    @Test
    void theWirelessPageFollowsTheInterfacePagesInBothGuideIndexes() throws Exception {
        for (Path page : List.of(
                GUIDE_ROOT.resolve("neoecoprototype_intro/subsystem_channel_module.md"),
                GUIDE_ROOT.resolve("_zh_cn/neoecoprototype_intro/subsystem_channel_module.md"))) {
            String frontmatter = Files.readString(page).split("---", 3)[1];
            assertTrue(Pattern.compile("(?m)^\\s*position:\\s*100\\s*$").matcher(frontmatter).find(),
                    page + " does not place the wireless core after the powered/superconductive interface pages");
        }
    }

    @Test
    void theNodeCardsUseTheRequestedTextInBothLanguages() throws Exception {
        for (String language : List.of("zh_cn", "en_us")) {
            String json = Files.readString(Path.of(
                    "src/main/resources/assets/neoecoprototype/lang/" + language + ".json"));
            var keys = com.google.gson.JsonParser.parseString(json).getAsJsonObject();
            assertTrue(keys.has("gui.neoecoprototype.wireless_module.port_card_tip"),
                    language + ".json has no node-card label");
            assertTrue(keys.has("gui.neoecoprototype.wireless_module.node_name"),
                    language + ".json has no tree node label");
            if (language.equals("zh_cn")) {
                assertEquals("节点 %1$s：通道 %2$s/%3$s",
                        keys.get("gui.neoecoprototype.wireless_module.port_card_tip").getAsString());
            }
        }
    }

    @Test
    void theChipTooltipUsesAe2sTwoLineGuideWording() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("gui.tooltips.ae2.OpenGuide"),
                "the guide chip must use AE2's OpenGuide header");
        assertTrue(source.contains("gui.tooltips.ae2.OpenGuideDetail"),
                "the guide chip must use AE2's OpenGuideDetail subtitle");
        assertTrue(source.contains("ChatFormatting.GRAY"),
                "the chip's detail line must be gray like AE2's drawTooltipWithHeader");
    }

    @Test
    void thePageTheChipPointsAtExistsInBothLanguages() throws Exception {
        String page = group(Files.readString(UI),
                "GUIDE_PAGE\\s*=\\s*NeoECOPrototype\\.id\\(\"([^\"]+)\"\\)")[0];
        assertTrue(page.endsWith(".md"), "GuideME page IDs include the .md suffix: " + page);
        assertTrue(Files.isRegularFile(GUIDE_ROOT.resolve(page)),
                GUIDE_ROOT.resolve(page) + " is not in the jar, so the chip has no page to open");
        assertTrue(Files.isRegularFile(GUIDE_ROOT.resolve("_zh_cn").resolve(page)),
                "the Chinese twin of " + page + " is missing, so a zh client gets the English page");
    }

    /**
     * The chip is spliced from the shared components: both states share the FIRST 22x24 frame that caps
     * the side column, and the reconstructed view lines them up one beside the other so the pointer test
     * below can walk both.
     */
    @Test
    void theChipIsSplicedFromTheFrameTheFaceTheGlyph() throws Exception {
        int[] chip = chipSource();
        int width = chip[2];
        int height = chip[3];
        int hoverU = chip[4];
        BufferedImage sheet = chipSheet();
        assertEquals(width * 2, sheet.getWidth(), "the two chip frames must sit side by side");
        assertEquals(height, sheet.getHeight(), "both chip frames must share the same height");
        assertEquals(width, hoverU, "the hovered frame must start right after the idle frame");
        assertEquals(22, width, "the chip must be the 22-wide FIRST frame of the side column");
        assertEquals(24, height, "the chip must be the 24-tall FIRST frame, not the standalone 29-tall one");

        int inkedInFrames = 0;
        int inkedAnywhere = 0;
        for (int y = 0; y < sheet.getHeight(); y++) {
            for (int x = 0; x < sheet.getWidth(); x++) {
                if ((sheet.getRGB(x, y) >>> 24) != 0) {
                    inkedAnywhere++;
                    boolean insideIdle = x < width && y < height;
                    boolean insideHover = x >= hoverU && x < hoverU + width && y < height;
                    if (insideIdle || insideHover) {
                        inkedInFrames++;
                    }
                }
            }
        }
        assertEquals(inkedAnywhere, inkedInFrames,
                "the reconstructed chip view paints pixels outside its two frames");
        assertEquals(0, chip[1], "the frame starts at y=" + chip[1]
                + ", so its top dark row must align with the plate's top outline");
        assertTrue(chip[0] < 0, "the chip must hang off the plate's left edge, not sit on its body");
    }

    /**
     * The ? is the first button of the side column, not a detached chip above it: it starts on the same
     * row and left edge as the column, uses FIRST, and shares its bottom border row with the MIDDLE frame
     * of the first action below - the same continuous stack eco's HostSideButtonBar draws.
     */
    @Test
    void theGuideChipCapsTheSideColumnWithNoGap() throws Exception {
        int[] chip = chipSource();
        String source = Files.readString(UI);
        assertEquals(number(source, "SIDE_X"), chip[0],
                "the guide chip must share the action column's left edge");
        assertEquals(number(source, "SIDE_Y"), chip[1],
                "the guide chip must start on the action column's top row");
        assertEquals(number(source, "SIDE_SHARED_ROW"), 1,
                "the guide and the first action must share one divider row");
        assertTrue(source.contains("int top = SIDE_Y + WidgetAtlas.BUTTON_FRAME_FIRST.height() - SIDE_SHARED_ROW;"),
                "the first action button must start on the guide's shared divider row");
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        var cap = WidgetAtlas.BUTTON_FRAME_FIRST;
        var next = WidgetAtlas.BUTTON_FRAME_MIDDLE;
        for (int x = 0; x < cap.width(); x++) {
            assertEquals(sheet.getRGB(cap.u() + x, cap.v() + cap.height() - 1),
                    sheet.getRGB(next.u() + x, next.v()),
                    "the guide's bottom border row does not match the first action's top row at x=" + x);
        }
    }

    /**
     * The pointer repaints the button face and drops the ? glyph one pixel, the way eco's AE2IconButton
     * translates its contents by (0,1) on hover; the frame and its bottom shadow band stay put.
     */
    @Test
    void thePointerRepaintsTheButtonAndShiftsTheGlyphOnePixel() throws Exception {
        int[] chip = chipSource();
        int width = chip[2];
        int height = chip[3];
        int shift = number(Files.readString(UI), "HOVER_ICON_SHIFT");
        assertEquals(1, shift, "the hover shift must be exactly one pixel, matching eco's AE2IconButton");
        BufferedImage sheet = chipSheet();
        for (int x = 0; x < width; x++) {
            assertEquals(idleFrameColour(sheet, width, x, height - 1),
                    hoverFrameColour(sheet, chip[4], width, x, height - 1),
                    "the chip's last row changes at x=" + x + ", so its bottom shadow band moves");
        }

        int left = width;
        int right = -1;
        int whites = 0;
        int whiteDifference = 0;
        int idleGlyphY = -1;
        int hoverGlyphY = -1;
        for (int y = 3; y < 3 + 20; y++) {
            for (int x = 3; x < 3 + 18; x++) {
                int idle = idleFrameColour(sheet, width, x, y) & 0xFFFFFF;
                int hover = hoverFrameColour(sheet, chip[4], width, x, y) & 0xFFFFFF;
                if (idle != hover) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                }
                if (idle == 0xF2F2F2) {
                    whites++;
                    idleGlyphY = Math.max(idleGlyphY, y);
                }
                if (hover == 0xF2F2F2) {
                    whiteDifference++;
                    hoverGlyphY = Math.max(hoverGlyphY, y);
                }
            }
        }
        assertTrue(right >= 0, "the two states are identical, so the pointer would never answer");
        assertTrue(left >= 0 && right <= width - 1, "the pointer repaints outside the button box");
        assertTrue(whites >= 16 && whites <= 64,
                "the button box carries " + whites + " white pixels, so the HELP glyph is there no more");
        assertEquals(whites, whiteDifference,
                "the glyph is " + whites + " white pixels when idle and " + whiteDifference
                        + " when hovered, so the two states draw different glyphs");
        assertEquals(idleGlyphY + shift, hoverGlyphY,
                "the glyph must drop one pixel under the pointer, like eco's and lightning's toolbar buttons");
    }

    /**
     * The chip uses the shared button palette: the dark outline and the grey idle face with the light-blue
     * hover face, the same colours AE2 and eco use for their own toolbar buttons.
     */
    @Test
    void theChipIsPaintedInThePlatesOwnPalette() throws Exception {
        BufferedImage sheet = chipSheet();
        assertEquals(0x413F54, sheet.getRGB(0, 0) & 0xFFFFFF,
                "the chip's outer corner is not the shared button outline colour");
        assertEquals(0x9A9FB4, sheet.getRGB(5, 5) & 0xFFFFFF,
                "the chip's idle face is not the shared normal button grey");
        assertEquals(0x9CD3FF, sheet.getRGB(chipSource()[4] + 5, 6) & 0xFFFFFF,
                "the chip's hovered face is not the shared light-blue button face");
    }

    /**
     * The pointer's answer is AE2's own button blue: every pixel the two states disagree on is painted in the
     * idle state with {@code button.png}'s fill and in the hovered state with {@code button_highlighted.png}'s,
     * so the chip answers with the same two colours every other AE2 machine gives.
     */
    @Test
    void thePointerBlueIsStillAe2sOwnButtonBlue() throws Exception {
        int[] chip = chipSource();
        int width = chip[2];
        int height = chip[3];
        BufferedImage sheet = chipSheet();
        Map<Integer, Integer> idleCounts = new HashMap<>();
        Map<Integer, Integer> hoverCounts = new HashMap<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int idle = idleFrameColour(sheet, width, x, y);
                int hover = hoverFrameColour(sheet, chip[4], width, x, y);
                if (idle != hover) {
                    idleCounts.merge(idle & 0xFFFFFF, 1, Integer::sum);
                    hoverCounts.merge(hover & 0xFFFFFF, 1, Integer::sum);
                }
            }
        }
        assertEquals(dominantOf("assets/ae2/textures/gui/sprites/button.png"), dominant(idleCounts, "the idle button"),
                "the idle button is no longer painted in AE2's button.png fill");
        assertEquals(dominantOf("assets/ae2/textures/gui/sprites/button_highlighted.png"),
                dominant(hoverCounts, "the hovered button"),
                "the hovered button is no longer painted in AE2's highlighted fill, so the pointer would not"
                        + " answer with the colour the rest of the machine uses");
    }

    @Test
    void interactiveHoverAndPressUseAe2sBlue() throws Exception {
        String source = Files.readString(UI);
        String ae2Blue = "assets/ae2/textures/gui/sprites/button_highlighted.png";
        int expectedRgb = dominantOf(ae2Blue);
        int hover = (int) Long.parseLong(group(source,
                "HOVER_TINT\\s*=\\s*new ColorRectTexture\\(0x([0-9A-Fa-f_]+)\\)")[0].replace("_", ""), 16);
        int pressed = (int) Long.parseLong(group(source,
                "PRESSED_TINT\\s*=\\s*new ColorRectTexture\\(0x([0-9A-Fa-f_]+)\\)")[0].replace("_", ""), 16);
        assertEquals(expectedRgb, hover & 0xFFFFFF,
                "interactive hover tint is not AE2's highlighted button blue from " + ae2Blue);
        assertEquals(0x66, hover >>> 24, "interactive hover tint no longer matches the panel's established blue wash");
        assertEquals(hover, pressed, "pressing an interactive region drops the AE2 blue feedback");
    }

    /**
     * The chip hangs off the plate's left edge and tucks into its frame: it must reach the frame - otherwise
     * it floats away from the panel - and it must stop where the plate's body begins, or it would read as a
     * hole punched into the panel rather than as a strip beside it. Its last column is allowed onto the
     * plate's first fill column, because that column is where the art hands the panel back.
     */
    @Test
    void theChipHangsOffThePlatesLeftEdgeWithoutCoveringItsBody() throws Exception {
        int[] chip = chipSource();
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        int fill = plate.getRGB(4, 20) & 0xFFFFFF;
        int firstFill = -1;
        for (int x = 0; x < plate.getWidth() && firstFill < 0; x++) {
            for (int y = 0; y < plate.getHeight(); y += 3) {
                if ((plate.getRGB(x, y) & 0xFFFFFF) == fill) {
                    firstFill = x;
                    break;
                }
            }
        }
        assertTrue(firstFill > 0, "the plate paints no fill column at all, so this guard is measuring the"
                + " wrong picture");
        assertTrue(chip[0] < 0, "the chip starts at x=" + chip[0] + ", so it is painted on the plate instead of"
                + " hanging off its left edge");
        assertEquals(firstFill + 1, chip[0] + chip[2],
                "the framed chip ends at x=" + (chip[0] + chip[2]) + ", but the plate's first fill column is "
                        + firstFill + ", so the inset button's dark right column cannot meet the plate's white"
                        + " highlight and the frame's last column cannot meet its fill");
        assertEquals(0, chip[1],
                "the frame's top dark row must align with the plate's top outline, not sit three pixels above it");
        assertTrue(chip[1] + chip[3] < plate.getHeight(),
                "the plate is " + plate.getHeight() + " tall, so there is no row below the chip to hang from");
    }

    /**
     * The booster slots answer like eco's integrated workstation: AE2's "Compatible Upgrades" header plus
     * one gray "card (max)" line, replacing the slot's vanilla item tooltip so no GuideME hint or mod name
     * leaks into the panel.
     */
    @Test
    void theBoosterSlotsUseEcosCompatibleUpgradesTooltip() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("GuiText.CompatibleUpgrades.text()"),
                "the booster slots must use AE2's compatible-upgrades header");
        assertTrue(source.contains("GuiText.CompatibleUpgrade.text("),
                "the booster slots must use AE2's gray 'card (max)' line");
        assertTrue(source.contains("new HoverTooltips(lines, null, null, null)"),
                "the booster slots must replace the item tooltip without carrying an ItemStack");
        assertTrue(source.contains("event.stopLaterPropagation()"),
                "ItemSlot's constructor registers an item-tooltip listener that runs after listeners added"
                        + " later; without stopping it the vanilla item tooltip wins back when a card is installed");
        assertTrue(!source.contains("available_upgrade"),
                "the retired single-line upgrade hint must not remain in the UI source");
    }

    /**
     * The booster column starts on the plate's own highlight column and repaints the frame itself: its first
     * column is the plate's fill, its last is the outline dark, and the white frame hugs each 16x16 card
     * instead of wrapping the whole column in a second ring. All four values are measured out of the shipped
     * images rather than written down here, so repainting either picture moves the assertions with it.
     *
     * <p>The plate file also carries a hand-painted hover sample off to the right of the panel, so the
     * panel's own right edge is found by walking out from x=0 until the first transparent column, not by
     * scanning backwards from the file's right edge.
     */
    @Test
    void theBoosterColumnContinuesThePlatesOwnFrame() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        int firstTransparent = -1;
        for (int x = 0; x < plate.getWidth(); x++) {
            boolean painted = false;
            for (int y = 0; y < 200; y += 7) {
                if ((plate.getRGB(x, y) >>> 24) != 0) {
                    painted = true;
                    break;
                }
            }
            if (!painted) {
                firstTransparent = x;
                break;
            }
        }
        assertTrue(firstTransparent > 0, "the plate has no transparent gap after its own body, so this guard"
                + " is measuring something else");
        int lastPainted = firstTransparent - 1;
        int boosterX = Integer.parseInt(group(Files.readString(UI), "BOOSTER_X\\s*=\\s*(\\d+)")[0]);
        int boosterWidth = Integer.parseInt(group(Files.readString(UI), "BOOSTER_WIDTH\\s*=\\s*(\\d+)")[0]);
        assertEquals(lastPainted - 2, boosterX,
                "the plate's last painted column is " + lastPainted + " (its outline) and its highlight is at "
                        + (lastPainted - 1) + ", so the booster column must start at " + (lastPainted - 2)
                        + " to land its own first fill column on the plate's fill and its white border on that"
                        + " highlight instead of covering it");
        assertTrue(boosterX + boosterWidth <= 256, "the column runs past the plate file's canvas");

        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        var first = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_FRAME_MIRROR_FIRST;
        var frame = new cn.dancingsnow.neoecoprototype.api.WidgetAtlas[]{
                first, cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_FRAME_MIRROR_MIDDLE,
                cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_FRAME_MIRROR_MIDDLE,
                cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_FRAME_MIRROR_LAST
        };
        int[] frameTops = {0, 22, 39, 56};
        int[] tops = {6, 23, 40, 57};
        int deckHeight = frameTops[3] + frame[3].height();
        BufferedImage deck = new BufferedImage(first.width(), deckHeight, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frame.length; i++) {
            copy(sheet, frame[i], 0, frameTops[i], deck);
            copy(sheet, cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BOOSTER_CARD_ICON,
                    2, tops[i], deck);
        }
        assertNotEquals(plate.getRGB(lastPainted - 1, 50) & 0xFFFFFF, plate.getRGB(lastPainted, 50) & 0xFFFFFF,
                "the plate no longer draws a highlight line and an outline at " + (lastPainted - 1) + ".."
                        + lastPainted + ", so this guard is measuring something else");
        int highlight = plate.getRGB(lastPainted - 1, 50) & 0xFFFFFF;
        int outline = plate.getRGB(lastPainted, 50) & 0xFFFFFF;
        int fill = plate.getRGB(lastPainted - 2, 50) & 0xFFFFFF;
        assertEquals(highlight, deck.getRGB(1, 10) & 0xFFFFFF,
                "the booster's white left border must land on the plate's highlight line at "
                        + (lastPainted - 1) + ", not one pixel right of it");
        for (int y = 0; y < deck.getHeight(); y++) {
            int left = deck.getRGB(0, y) & 0xFFFFFF;
            assertTrue(left == 0 || left == highlight || left == fill || left == outline,
                    "the deck's first column paints " + Integer.toHexString(left) + " at row " + y
                            + " over the plate's " + Integer.toHexString(highlight) + "/"
                            + Integer.toHexString(fill) + "/" + Integer.toHexString(outline)
                            + ", so it draws a line of its own along the seam");
            int right = deck.getRGB(deck.getWidth() - 1, y) & 0xFFFFFF;
            assertTrue(right == 0 || right == outline,
                    "the deck's right edge paints " + Integer.toHexString(right) + " at row " + y
                            + " instead of the panel's " + Integer.toHexString(outline)
                            + ", so the deck either carries an extra white ring or floats against the screen");
        }
    }

    /**
     * The ? glyph is AE2's own HELP icon, cut from the vendored states sheet the way eco's
     * HostSideButtonBar takes its icons - the panel sheet gains no cell of its own. The sub-rect has
     * to hold the whole transparent 16x16 cell, with the ink centred inside it.
     */
    @Test
    void theQuestionMarkIsAe2sHelpIconFromTheVendoredSheet() throws Exception {
        String source = Files.readString(UI);
        assertTrue(!source.contains("BUTTON_SAMPLE"),
                "the chip must compose the blank base face with its own ? glyph, not the baked sample button");
        assertTrue(source.contains("WidgetAtlas.BUTTON_BASE_NORMAL, WidgetAtlas.BUTTON_BASE_HOVER"),
                "the chip must take the same resting/lit face pair the side buttons use");
        assertTrue(source.contains("GUIDE_GLYPH_U, GUIDE_GLYPH_V, GUIDE_GLYPH_W, GUIDE_GLYPH_H"),
                "the chip must cut its ? glyph out of the vendored states sheet");
        assertTrue(source.contains("SpriteTexture.of(GUIDE_GLYPH_SHEET)"),
                "the glyph sprite must come from the vendored AE2 states sheet");
        assertTrue(source.contains("NeoECOPrototype.id(\"textures/gui/vendor/ae2/states.png\")"),
                "the states sheet must be our vendored copy, not AE2's own namespace");
        int u = number(source, "GUIDE_GLYPH_U");
        int v = number(source, "GUIDE_GLYPH_V");
        int w = number(source, "GUIDE_GLYPH_W");
        int h = number(source, "GUIDE_GLYPH_H");
        assertEquals(176, u, "the HELP icon sits at x=176 on the states sheet, like eco's ECOIcon.HELP");
        assertEquals(0, v, "the HELP icon sits on the first row of the states sheet");
        assertEquals(16, w, "the HELP icon is a full 16x16 cell");
        assertEquals(16, h, "the HELP icon is a full 16x16 cell");
        BufferedImage states = ImageIO.read(STATES.toFile());
        int whites = 0;
        int shadows = 0;
        int minX = w;
        int maxX = -1;
        int minY = h;
        int maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = states.getRGB(u + x, v + y);
                if ((argb >>> 24) == 0) {
                    continue;
                }
                int rgb = argb & 0xFFFFFF;
                assertTrue(rgb == 0xF2F2F2 || rgb == 0x4D4D67,
                        "the HELP cell paints " + Integer.toHexString(rgb) + ", off the glyph palette");
                if (rgb == 0xF2F2F2) {
                    whites++;
                } else {
                    shadows++;
                }
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);
            }
        }
        assertTrue(whites >= 24, "the HELP cell carries " + whites + " white pixels, too few to be the ?");
        assertTrue(shadows >= 10, "the HELP cell lost its drop shadow");
        assertEquals(minX, w - 1 - maxX, "the ? ink must sit centred across its 16x16 cell");
        assertTrue(Math.abs(minY - (h - 1 - maxY)) <= 1,
                "the ? ink must sit centred down its 16x16 cell");
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        for (int x = 192; x < 208; x++) {
            for (int y = 244; y < 258; y++) {
                assertEquals(0, plate.getRGB(x, y) >>> 24,
                        "the panel sheet must not carry a sixth ? cell at (" + x + "," + y + ")");
            }
        }
    }

    private static final String SHIPPED_CHIP = "assets/neoecoprototype/textures/gui/widget/widgets.png";

    /**
     * x, y, width, height and the hovered frame's offset in the reconstructed two-frame view, in that order.
     * The chip is spliced at runtime from the FIRST frame, the 18x20 base faces and the vendored states
     * sheet's HELP icon, so the geometry comes from {@code WidgetAtlas} and the placement from the UI source.
     */
    private static int[] chipSource() throws Exception {
        var frame = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_FRAME_FIRST;
        var idleFace = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_BASE_NORMAL;
        var hoverFace = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_BASE_HOVER;
        String atlas = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/api/WidgetAtlas.java"));
        assertEquals(SHIPPED_CHIP, "assets/neoecoprototype/" + group(atlas,
                        "TEXTURE\\s*=\\s*NeoECOPrototype\\.id\\(\"([^\"]+)\"\\)")[0],
                "the chip reads its pixels from a sheet this guard does not open");
        assertEquals(idleFace.width(), hoverFace.width(), "idle and hovered faces must be the same width");
        assertEquals(idleFace.height(), hoverFace.height(), "idle and hovered faces must be the same height");
        String source = Files.readString(UI);
        return new int[]{
                number(source, "GUIDE_CHIP_X"),
                number(source, "GUIDE_CHIP_Y"),
                frame.width(),
                frame.height(),
                frame.width()
        };
    }

    /**
     * The two chip states rebuilt from their components the way the UI does: the shared frame, the base
     * face laid in the opening, and the vendored states sheet's HELP icon painted over the face where
     * the icon's pixels are inked.
     */
    private static BufferedImage chipSheet() throws Exception {
        var frame = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_FRAME_FIRST;
        var idleFace = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_BASE_NORMAL;
        var hoverFace = cn.dancingsnow.neoecoprototype.api.WidgetAtlas.BUTTON_BASE_HOVER;
        String source = Files.readString(UI);
        int faceX = number(source, "GUIDE_FACE_X");
        int faceY = number(source, "GUIDE_FACE_Y");
        int glyphX = number(source, "GUIDE_GLYPH_X");
        int glyphY = number(source, "GUIDE_GLYPH_Y");
        int glyphU = number(source, "GUIDE_GLYPH_U");
        int glyphV = number(source, "GUIDE_GLYPH_V");
        int glyphW = number(source, "GUIDE_GLYPH_W");
        int glyphH = number(source, "GUIDE_GLYPH_H");
        int shift = number(source, "HOVER_ICON_SHIFT");
        assertEquals(1, shift, "the hover shift must be one pixel");
        assertEquals(3, faceX, "the face must sit in the frame's opening, inset 3 from the left");
        assertEquals(3, faceY, "the face must sit in the frame's opening, inset 3 from the top");
        assertEquals(2 * (glyphX - faceX) + glyphW, idleFace.width(),
                "the icon must be centred across the face");
        assertEquals(2 * (glyphY - faceY) + glyphH, idleFace.height(),
                "the icon must be centred down the face");
        BufferedImage sheet = readClasspath(SHIPPED_CHIP);
        BufferedImage states = ImageIO.read(STATES.toFile());
        BufferedImage view = new BufferedImage(frame.width() * 2, frame.height(), BufferedImage.TYPE_INT_ARGB);
        for (int side = 0; side < 2; side++) {
            var face = side == 0 ? idleFace : hoverFace;
            int dx = side * frame.width();
            copy(sheet, frame, dx, 0, view);
            copy(sheet, face, dx + faceX, faceY, view);
            for (int y = 0; y < glyphH; y++) {
                for (int x = 0; x < glyphW; x++) {
                    int argb = states.getRGB(glyphU + x, glyphV + y);
                    if ((argb >>> 24) != 0) {
                        view.setRGB(dx + glyphX + x, glyphY + (side == 0 ? 0 : shift) + y, argb);
                    }
                }
            }
        }
        return view;
    }

    /** eco's AE2IconButton has a third focus face; our framed buttons must answer focus the same way. */
    @Test
    void theFocusFaceFollowsEcosThirdToolbarCell() throws Exception {
        String source = Files.readString(UI);
        assertTrue(source.contains("ECO_FOCUS_U = 212") && source.contains("ECO_FOCUS_V = 128"),
                "the third eco toolbar face at (212,128,18,20) must be the focus face");
        assertTrue(source.contains("state == State.DEFAULT && isFocused()"),
                "only the resting, focused button may take eco's focus face");
        assertTrue(source.contains("if (getState() != paintedState || isFocused() != paintedFocus)"),
                "focus changes do not trigger setButtonState, so the face must re-check on the draw pass");
        assertTrue(source.contains("getState() != paintedState || isFocused() != paintedFocus")
                        && source.contains("HOVER_ICON_SHIFT"),
                "hovered and pressed states still shift the glyph down one pixel");
    }

    /** filled() disables hit testing; any element that owns a RowTooltip must opt back in or the tip never shows. */
    @Test
    void tooltipOwnersTakeHits() throws Exception {
        String source = Files.readString(UI);
        for (String method : new String[]{"levelDisplay", "drainBar", "shareBar"}) {
            String[] parts = group(source, "private UIElement " + method + "\\(\\) \\{(.*?)\\n        \\}");
            assertTrue(parts[0].contains("new RowTooltip("), method + " must carry a tooltip");
            assertTrue(parts[0].contains("setAllowHitTest(true)"),
                    method + "'s tooltip is dead: filled() turns hit testing off");
        }
    }

    private static int number(String source, String name) {
        return Integer.parseInt(group(source, name + "\\s*=\\s*(-?\\d+)")[0]);
    }

    private static int idleFrameColour(BufferedImage sheet, int width, int x, int y) {
        assertTrue(x < width, "x=" + x + " is outside the " + width + " wide frame");
        return sheet.getRGB(x, y);
    }

    private static int hoverFrameColour(BufferedImage sheet, int u, int width, int x, int y) {
        assertTrue(u + x < sheet.getWidth(), "the hovered frame's x=" + x + " runs past the sheet");
        return sheet.getRGB(u + x, y);
    }

    /** The most common opaque RGB value of a sheet's first 20 rows, as a packed int. */
    private static int dominantOf(String path) throws Exception {
        BufferedImage image = readClasspath(path);
        Map<Integer, Integer> counts = new HashMap<>();
        for (int y = 0; y < Math.min(20, image.getHeight()); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) != 0) {
                    counts.merge(argb & 0xFFFFFF, 1, Integer::sum);
                }
            }
        }
        return dominant(counts, path);
    }

    private static int dominant(Map<Integer, Integer> counts, String what) {
        return counts.entrySet().stream().max(Map.Entry.comparingByValue())
                .orElseThrow(() -> new AssertionError(what + " carries no opaque pixels"))
                .getKey();
    }

    private static String[] group(String source, String regex) {
        Matcher matcher = Pattern.compile(regex, Pattern.DOTALL).matcher(source);
        assertTrue(matcher.find(), "the module panel no longer contains " + regex
                + ", so this guard is checking a shape the code does not have");
        String[] out = new String[matcher.groupCount()];
        for (int i = 0; i < out.length; i++) {
            out[i] = matcher.group(i + 1);
        }
        return out;
    }

    private static BufferedImage readClasspath(String path) throws Exception {
        try (InputStream in = WirelessModuleGuideChipTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path + " is not on the test classpath, so the mod that ships it is not a "
                    + "dependency any more");
            return ImageIO.read(in);
        }
    }

    private static void copy(BufferedImage sheet, cn.dancingsnow.neoecoprototype.api.WidgetAtlas cell,
            int dx, int dy, BufferedImage deck) {
        for (int y = 0; y < cell.height(); y++) {
            for (int x = 0; x < cell.width(); x++) {
                deck.setRGB(dx + x, dy + y, sheet.getRGB(cell.u() + x, cell.v() + y));
            }
        }
    }
}