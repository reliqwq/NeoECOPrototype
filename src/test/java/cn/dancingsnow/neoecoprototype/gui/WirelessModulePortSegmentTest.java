package cn.dancingsnow.neoecoprototype.gui;

import org.junit.jupiter.api.Test;

import com.google.gson.JsonParser;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The panel's port paint: the node cards wear 4x4 hollow colour rings cut from their own port card in the
 * shipped sheet, the two metered bars are filled as eighteen port-coloured segments the server bounds, and the
 * network-status frame sits on the plate's baked chip left of the title. A ring that filled its centre or
 * overflowed the baked circle, a bar whose children were laid out in plate coordinates, or a status frame that
 * turned red outside a fault would each read as broken panel art, so every value here is measured out of the
 * shipped image and the UI source rather than restated.
 */
class WirelessModulePortSegmentTest {

    private static final Path UI = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java");
    private static final Path PLATE = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/guis/wireless_channel_module.png");
    private static final Path WIDGETS = Path.of(
            "src/main/resources/assets/neoecoprototype/textures/gui/widget/widgets.png");
    private static final Path ATLAS = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/api/WidgetAtlas.java");

    @Test
    void theNodeCardsWearHollowRingsCutFromTheirOwnPortCards() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        String source = Files.readString(UI);
        int size = Integer.parseInt(group(source, "RING_SIZE\\s*=\\s*(\\d+)")[0]);
        int chipX = Integer.parseInt(group(source, "PORT_CHIP_X\\s*=\\s*(\\d+)")[0]);
        int chipY = Integer.parseInt(group(source, "PORT_CHIP_DY\\s*=\\s*(\\d+)")[0]);
        int portX = Integer.parseInt(group(source, "PORT_X\\s*=\\s*(\\d+)")[0]);
        int portY = Integer.parseInt(group(source, "PORT_Y\\s*=\\s*(\\d+)")[0]);
        assertEquals(4, size, "the ring must match the plate's 4x4 baked circle");
        assertEquals(11, portX + chipX, "the ring must sit on the card's baked circle column");
        assertEquals(43, portY + chipY, "the ring must sit on the card's baked circle row");
        assertTrue(!source.contains("PORT_CHIP_X - PORT_X")
                        && !source.contains("PORT_BAR_X - PORT_X"),
                "Taffy children are parent-relative, so subtracting PORT_X pushes the ring and bar off the card");
        assertTrue(source.contains("card.addChild(new RingMark(slot, PORT_CHIP_X, PORT_CHIP_DY))"),
                "each card must wear its own hollow ring cut off that port's colour card");
        int markStart = source.indexOf("private static final class RingMark");
        assertTrue(markStart > 0, "the panel no longer paints hollow rings");
        String mark = source.substring(markStart, source.indexOf("private static IGuiTexture statusTexture", markStart));
        assertTrue(mark.contains("int u = cardU(port) + 2;") && mark.contains("int v = cardV(port) + 3;"),
                "the ring paint must come off the port's own card upper band");
        assertTrue(mark.contains("SpriteTexture.of(TEXTURE).setSprite(u, v, 2, 1)")
                        && mark.contains("SpriteTexture.of(TEXTURE).setSprite(u, v, 1, 1)"),
                "the ring must cut its paint from the shipped sheet, not a hard-coded colour");
        assertTrue(!mark.contains("ColorRectTexture"), "the ring no longer needs a hand-picked paint");
        assertTrue(mark.contains("context.drawTexture(bar, x + 1, y, 2, 1)"), "the ring needs its top midbar");
        assertTrue(mark.contains("context.drawTexture(bar, x + 1, y + 3, 2, 1)"), "the ring needs its bottom midbar");
        assertTrue(mark.contains("context.drawTexture(dot, x, y + 1, 1, 2)"), "the ring needs its left midbar");
        assertTrue(mark.contains("context.drawTexture(dot, x + 3, y + 1, 1, 2)"), "the ring needs its right midbar");
        assertTrue(!source.contains("RING_U"), "the erased sheet ring strip must no longer be referenced");
        for (int i = 0; i < 18; i++) {
            int u = (i < 12 ? 192 + i * 8 : 192 + (i - 12) * 8) + 2;
            int v = (i < 12 ? 96 : 104) + 3;
            assertEquals(plate.getRGB(u, v) & 0xFFFFFF, plate.getRGB(u + 1, v) & 0xFFFFFF,
                    "port " + i + "'s card upper band must supply two bright pixels for the ring's midbar");
            assertEquals(plate.getRGB(u, v + 2) & 0xFFFFFF, plate.getRGB(u, v) & 0xFFFFFF,
                    "port " + i + "'s card lower band must carry the same bright tone");
        }
    }

    /** Each card's used reading sits in the free space right of its ring, in that node's ring colour. */
    @Test
    void theNodeCardsShowTheirOwnUsedMaxReadingInTheirRingColour() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        String source = Files.readString(UI);
        int chipX = Integer.parseInt(group(source, "PORT_CHIP_X\\s*=\\s*(\\d+)")[0]);
        int chipY = Integer.parseInt(group(source, "PORT_CHIP_DY\\s*=\\s*(\\d+)")[0]);
        int portW = Integer.parseInt(group(source, "PORT_WIDTH\\s*=\\s*(\\d+)")[0]);
        Matcher matcher = Pattern.compile("RING_BRIGHT\\s*=\\s*\\{([^}]+)}").matcher(source);
        assertTrue(matcher.find(), "the UI source no longer names the bright ring tones");
        List<Integer> bright = new ArrayList<>();
        for (String token : matcher.group(1).split(",")) {
            bright.add((int) Long.parseLong(token.trim().replace("0x", "").replace("_", ""), 16));
        }
        assertEquals(18, bright.size(), "each of the eighteen rings needs its bright tone");
        for (int i = 0; i < bright.size(); i++) {
            int u = (i < 12 ? 192 + i * 8 : 192 + (i - 12) * 8) + 2;
            int v = (i < 12 ? 96 : 104) + 3;
            assertEquals(plate.getRGB(u, v) & 0xFFFFFF, bright.get(i) & 0xFFFFFF,
                    "the reading of port " + i + " must match its card's bright band in the shipped sheet");
        }
        assertTrue(source.contains("coloured(displayNumber(used), RING_BRIGHT[index] & 0xFFFFFF)"),
                "the card's own reading must print just the used number, with no denominator");
        assertTrue(source.contains("RING_BRIGHT[index] & 0xFFFFFF"),
                "the card's reading must take its colour from that node's ring");
        assertTrue(source.contains("PORT_CHIP_X + RING_SIZE, PORT_CHIP_DY"),
                "the reading must start right of the ring");
        int cardStart = source.indexOf("private UIElement portCard(int slot)");
        int cardEnd = source.indexOf("private UIElement treeRow(int slot)", cardStart);
        assertTrue(cardStart > 0 && cardEnd > cardStart, "the panel no longer builds node cards");
        assertTrue(source.substring(cardStart, cardEnd).contains("portReadings[index], Horizontal.RIGHT"),
                "the card's reading must sit right-aligned in its free space so the six numbers line up");
        assertTrue(chipX + 4 < portW, "the reading must fit inside the card beside the ring");
        assertEquals(4, chipY, "the reading shares the ring's top row");
    }

    /** The ring colours and the port bases are the same eighteen values, in card order. */
    @Test
    void thePortColoursAreTheSheetsColourCardBases() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        int[] colours = portColours(Files.readString(UI));
        for (int i = 0; i < colours.length; i++) {
            int u = 192 + (i < 12 ? i : i - 12) * 8;
            int v = i < 12 ? 96 : 104;
            assertEquals(colours[i] & 0xFFFFFF, dominantOfCard(plate, u, v),
                    "port colour " + i + " no longer matches colour card " + i + "'s own base");
        }
    }

    /**
     * The node cards' blue bars paint the sheet's 15x3 bar cell scaled by used / max. Both middle bars
     * share the same eleven 8x7 port-coloured chips: the top bar's fill area is the actual channel share
     * used / total, and the lower bar's fill area is the busy-node share busy / six, so neither bar
     * overstates its percentage.
     */
    @Test
    void theBlueBarsFillByAreaFromTheSheetCellAndTheShareChipsAreTagBound() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        String source = Files.readString(UI);
        int fillU = Integer.parseInt(group(source, "FILL_U\\s*=\\s*(\\d+)")[0]);
        int fillV = Integer.parseInt(group(source, "FILL_V\\s*=\\s*(\\d+)")[0]);
        int fillW = Integer.parseInt(group(source, "FILL_W\\s*=\\s*(\\d+)")[0]);
        int fillH = Integer.parseInt(group(source, "FILL_H\\s*=\\s*(\\d+)")[0]);
        assertEquals(192, fillU, "the blue fill must come off the working sheet");
        assertEquals(118, fillV, "the fill cell is the dark-lipped blue bar");
        assertEquals(15, fillW, "the blue fill cell spans the port bar's recess");
        assertEquals(3, fillH, "the blue fill cell is one dark lip plus two bright rows");
        assertEquals(0x2045A3, plate.getRGB(fillU + 2, fillV) & 0xFFFFFF,
                "the fill's top row must carry the dark-blue lip");
        assertEquals(0x2D69E1, plate.getRGB(fillU + 2, fillV + 1) & 0xFFFFFF,
                "the fill's second row must carry the bright blue");
        assertEquals(0x2D69E1, plate.getRGB(fillU + 2, fillV + 2) & 0xFFFFFF,
                "the fill's third row must carry the bright blue");
        assertTrue(source.contains("BLUE_FILL_TEXTURE"),
                "the node cards' occupancy bars must paint the sheet's blue bar cell, not a flat colour rect");
        assertTrue(source.contains("sharePermille(used, max)"),
                "a port bar's width must follow its used / max share");
        assertTrue(source.contains("sharePermille(used, total)"),
                "the top bar's fill must follow the actual total channel share");
        assertTrue(source.contains("sharePermille(busy, WirelessChannelModuleBlockEntity.MAX_PORTS)"),
                "the lower bar's fill must follow the busy-node ratio");
        assertTrue(source.contains("areaWidth(data[0], SHARE_CHIP_CELLS * SHARE_CHIP_W)"),
                "both middle bars must scale their chip fill by area");
        int barX = Integer.parseInt(group(source, "int BAR_X\\s*=\\s*(\\d+)")[0]);
        int fillX = Integer.parseInt(group(source, "int BAR_FILL_X\\s*=\\s*(\\d+)")[0]);
        assertEquals(77, barX, "the middle bars must start at the plate's white frame");
        assertEquals(barX, fillX, "the chip fill must start on the recess's first inner column, flush left");
        assertEquals(0xF2F2F2, plate.getRGB(barX - 1, 135) & 0xFFFFFF,
                "the middle bar's white frame must sit immediately left of the fill");
        assertEquals(0x9A9FB4, plate.getRGB(barX, 135) & 0xFFFFFF,
                "the fill's first column must land on the recess's grey-blue interior");
        assertEquals(2, source.split("new ShareChips\\(BAR_FILL_X - BAR_X, SHARE_CHIP_DY\\)", -1).length - 1,
                "both middle bars must start their chip fill at the same flush-left column");
        assertEquals(15, Integer.parseInt(group(source, "PORT_BAR_WIDTH\\s*=\\s*(\\d+)")[0]),
                "a node card's blue slot must be fifteen pixels wide");
        assertEquals(3, Integer.parseInt(group(source, "PORT_BAR_HEIGHT\\s*=\\s*(\\d+)")[0]),
                "the blue bar must cover the dark lip and the two trough rows");
        assertTrue(source.contains("DataBindingBuilder.tagS2C(() -> drainBar).build()"),
                "the top bar must bind the actual occupancy chip tag");
        assertTrue(source.contains("DataBindingBuilder.tagS2C(() -> sharePorts).build()"),
                "the lower bar must bind the busy-node chip tag");
        assertTrue(source.contains("shareChipTag("),
                "the server must pack each bar's fill share ahead of its eleven port indices");
        assertTrue(source.contains("SHARE_CHIP_CELLS = 11"),
                "both middle bars must show eleven share chips across their recess");
        assertFalse(source.contains("DrainFill"),
                "the top bar must use the same chip fill as the lower bar, not a plain blue bar");

        assertTrue(source.contains("cardU(index), cardV(index) + 1, Math.max(1, Math.min(SHARE_CHIP_W, width)), SHARE_CHIP_H"),
                "the share chips must come off the sheet's surviving port-coloured cards and crop to the visible width");
        int[] bases = portColours(source);
        int[] lights = {0x3BE557, 0x5ECCFF, 0xFFC472, 0xFFFFFF, 0xFF8492, 0xFFEAF2};
        for (int i = 0; i < 18; i++) {
            int u = 192 + (i < 12 ? i : i - 12) * 8;
            int cardV = i < 12 ? 96 : 104;
            int base = plate.getRGB(u, cardV + 1) & 0xFFFFFF;
            int bright = plate.getRGB(u + 2, cardV + 3) & 0xFFFFFF;
            assertEquals(bases[i] & 0xFFFFFF, base,
                    "share chip " + i + " must carry its port's base colour");
            if (i < 6) {
                assertEquals(lights[i], bright,
                        "share chip " + i + " must carry its port's bright band tone");
            }
            // Both bright bands run continuously from the left inner column to the right inner column:
            // one pixel of base border on each side, no notch like the old single-pixel teeth.
            for (int band : new int[]{2, 6}) {
                assertEquals(base, plate.getRGB(u, cardV + band) & 0xFFFFFF,
                        "share chip " + i + " must keep a one-pixel base border at its left edge");
                assertEquals(base, plate.getRGB(u + 7, cardV + band) & 0xFFFFFF,
                        "share chip " + i + " must keep a one-pixel base border at its right edge");
                for (int dx = 1; dx <= 6; dx++) {
                    assertEquals(bright, plate.getRGB(u + dx, cardV + band) & 0xFFFFFF,
                            "share chip " + i + "'s bright band must start at the left (" + dx + ", " + band + ")");
                }
            }
        }
    }

    /**
     * The network-status icon sits in the plate's baked 12x12 chip at (13, 21), repainting only its 8x8
     * grey broken-corner centre. A healthy link shows the green ring (192, 0); the red ring (192, 8) is
     * used only for an extra fault (lost controller or an offline device).
     */
    @Test
    void theNetworkStatusCoversThePlatesBakedChipAndOnlyFaultIsRed() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        String source = Files.readString(UI);
        int faceX = Integer.parseInt(group(source, "STATUS_X\\s*=\\s*(\\d+)")[0]);
        int faceY = Integer.parseInt(group(source, "STATUS_Y\\s*=\\s*(\\d+)")[0]);
        int faceW = Integer.parseInt(group(source, "STATUS_WIDTH\\s*=\\s*(\\d+)")[0]);
        int faceH = Integer.parseInt(group(source, "STATUS_HEIGHT\\s*=\\s*(\\d+)")[0]);
        int iconX = Integer.parseInt(group(source, "STATUS_ICON_X\\s*=\\s*(\\d+)")[0]);
        int iconY = Integer.parseInt(group(source, "STATUS_ICON_Y\\s*=\\s*(\\d+)")[0]);
        int size = Integer.parseInt(group(source, "FRAME_SIZE\\s*=\\s*(\\d+)")[0]);
        int okU = Integer.parseInt(group(source, "FRAME_OK_U\\s*=\\s*(\\d+)")[0]);
        int okV = Integer.parseInt(group(source, "FRAME_OK_V\\s*=\\s*(\\d+)")[0]);
        int expandedU = Integer.parseInt(group(source, "FRAME_EXPANDED_U\\s*=\\s*(\\d+)")[0]);
        int unlimitedU = Integer.parseInt(group(source, "FRAME_UNLIMITED_U\\s*=\\s*(\\d+)")[0]);
        int faultU = Integer.parseInt(group(source, "FRAME_FAULT_U\\s*=\\s*(\\d+)")[0]);
        int faultV = Integer.parseInt(group(source, "FRAME_FAULT_V\\s*=\\s*(\\d+)")[0]);

        assertEquals(13, faceX, "the status face must start on the chip's first column");
        assertEquals(21, faceY, "the status face must start on the chip's first row");
        assertEquals(12, faceW, "the status face must span the chip's 12 columns");
        assertEquals(12, faceH, "the status face must span the chip's 12 rows");
        assertEquals(2, iconX, "the 8x8 frame lands centred inside the 12x12 chip");
        assertEquals(2, iconY, "the 8x8 frame lands centred inside the 12x12 chip");
        assertEquals(8, size, "the status frame is 8x8");
        assertEquals(0x787E97, plate.getRGB(faceX, faceY) & 0xFFFFFF,
                "the chip's dark outline must remain visible around the status face");
        assertEquals(0x696D88, plate.getRGB(faceX + iconX, faceY + iconY) & 0xFFFFFF,
                "the plate must bake the grey placeholder under the status frame");
        assertTrue(source.contains("STATUS_FACE = SpriteTexture.of(TEXTURE)")
                        && source.contains(".setSprite(STATUS_X, STATUS_Y, STATUS_WIDTH, STATUS_HEIGHT)"),
                "the status face must keep the chip's outer ring from the plate instead of painting it flat");
        assertTrue(source.contains("statusTexture(status)"),
                "the frame must follow the packed status code");
        assertTrue(source.contains("networkStatus = switchStates[0] == 0 || switchStates[2] == 0 ? 3 : rangeLevel;"),
                "only a lost controller or an offline device counts as an extra fault");
        assertTrue(source.contains("rangeLevel = range == 0 ? 2 : boosters == 0 ? 0 : 1;"),
                "base is green, expanded range is blue, unlimited distance is orange");
        assertEquals(192, okU, "the base ring comes off the working sheet");
        assertEquals(0, okV, "the base ring is the first icon in its strip");
        assertEquals(200, expandedU, "the expanded-range ring is the blue second icon");
        assertEquals(208, unlimitedU, "the unlimited-distance ring is the orange third icon");
        assertEquals(192, faultU, "the fault ring comes off the working sheet");
        assertEquals(8, faultV, "the fault ring is the second row's first icon");
        var healthy = palette(plate, okU, okV, size);
        var expanded = palette(plate, expandedU, okV, size);
        var unlimited = palette(plate, unlimitedU, okV, size);
        var fault = palette(plate, faultU, faultV, size);
        assertTrue(healthy.containsAll(List.of(0xCBCCD4, 0x61D389, 0xACF26F)),
                "the base status icon must carry the grey frame and both green ring tones");
        assertTrue(expanded.containsAll(List.of(0x80AEFF, 0x80E1FF)),
                "the expanded-range status icon must carry both blue ring tones");
        assertTrue(unlimited.containsAll(List.of(0xF2A73D, 0xD95B25)),
                "the unlimited-distance status icon must carry both orange ring tones");
        assertTrue(!healthy.contains(0x812B37) && !healthy.contains(0xC1424B),
                "the base status icon must not carry the fault red");
        assertTrue(fault.containsAll(List.of(0x812B37, 0xC1424B)),
                "the fault status ring must carry the red tones and its shadow");
    }

    /** The tree rows and the scrollbar thumb sit inside the plate's white frame, never across it. */
    @Test
    void theTreeRowsAlignWithThePlatesWhiteFrame() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        int white = 0xF2F2F2;
        assertEquals(white, plate.getRGB(36, 60) & 0xFFFFFF, "the display box's left white line");
        assertEquals(white, plate.getRGB(157, 60) & 0xFFFFFF, "the display box's right white line");
        assertEquals(white, plate.getRGB(60, 38) & 0xFFFFFF, "the display box's top white line");
        assertEquals(white, plate.getRGB(60, 121) & 0xFFFFFF, "the display box's bottom white line");
        assertEquals(white, plate.getRGB(161, 60) & 0xFFFFFF, "the scroll track's outer white line");

        String source = Files.readString(UI);
        int treeX = Integer.parseInt(group(source, "TREE_X\\s*=\\s*(\\d+)")[0]);
        int treeY = Integer.parseInt(group(source, "TREE_Y\\s*=\\s*(\\d+)")[0]);
        int treeW = Integer.parseInt(group(source, "TREE_WIDTH\\s*=\\s*(\\d+)")[0]);
        int rowH = Integer.parseInt(group(source, "TREE_ROW_HEIGHT\\s*=\\s*(\\d+)")[0]);
        int rows = Integer.parseInt(group(source, "TREE_ROWS\\s*=\\s*(\\d+)")[0]);
        int thumbX = Integer.parseInt(group(source, "SCROLL_THUMB_X\\s*=\\s*(\\d+)")[0]);
        assertEquals(37, treeX, "the rows start one pixel inside the left white line");
        assertEquals(39, treeY, "the rows start one pixel inside the top white line");
        assertEquals(120, treeW, "the rows end one pixel before the right white line");
        assertTrue(treeY + rows * rowH <= 120, "the four rows must stop above the bottom white line");
        String atlas = Files.readString(ATLAS);
        String[] cell = group(atlas, "SCROLL_THUMB\\((\\d+),\\s*(\\d+),\\s*(\\d+),\\s*(\\d+)\\)");
        int thumbU = Integer.parseInt(cell[0]);
        int thumbV = Integer.parseInt(cell[1]);
        int thumbW = Integer.parseInt(cell[2]);
        assertEquals(162, thumbX, "the thumb rides on the plate's baked 5-pixel scrollbar column");
        assertEquals(5, thumbW, "the thumb's five pixels match the baked bar between the white lines");
        assertEquals(148, thumbU, "the framed thumb sits in its own free cell on the shared widget sheet");
        assertEquals(104, thumbV, "the framed thumb sits in its own free cell on the shared widget sheet");
        assertEquals(5, Integer.parseInt(cell[2]), "the thumb is five pixels wide");
        assertEquals(15, Integer.parseInt(cell[3]), "the thumb uses its native 5x15 cell");
        BufferedImage sheet = ImageIO.read(WIDGETS.toFile());
        assertEquals(0x413F54, sheet.getRGB(thumbU, thumbV) & 0xFFFFFF,
                "the thumb must carry AE2's navy frame");
        assertEquals(0xADB0C4, sheet.getRGB(thumbU + 1, thumbV + 5) & 0xFFFFFF,
                "the thumb must carry its light-blue inner border");
        assertEquals(0x9A9FB4, sheet.getRGB(thumbU + 2, thumbV + 5) & 0xFFFFFF,
                "the thumb must carry its slate centre");
        assertEquals(0x696D88, sheet.getRGB(thumbU + 2, thumbV + 13) & 0xFFFFFF,
                "the thumb must carry its dark-blue foot");
        assertEquals(white, plate.getRGB(161, 44) & 0xFFFFFF,
                "the scrollbar's left white border stays visible");
        assertEquals(white, plate.getRGB(167, 44) & 0xFFFFFF,
                "the scrollbar's right white border stays visible");
    }

    /**
     * The plate bakes its scrollbar column in the exact slate the framed thumb centres on, so a thumb drawn
     * over its untouched track cannot be seen. The panel flattens the column with the plate's darker cap row
     * and caps the thumb at half the track; both colours are read out of the shipped images.
     */
    @Test
    void theThumbTravelsOnAGrooveDarkerThanItsOwnCentre() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        BufferedImage sheet = ImageIO.read(WIDGETS.toFile());
        String[] cell = group(Files.readString(ATLAS),
                "SCROLL_THUMB\\((\\d+),\\s*(\\d+),\\s*(\\d+),\\s*(\\d+)\\)");
        int centre = sheet.getRGB(Integer.parseInt(cell[0]) + 2, Integer.parseInt(cell[1]) + 5) & 0xFFFFFF;
        var bakedTrack = new java.util.HashSet<Integer>();
        for (int y = 41; y < 121; y++) {
            bakedTrack.add(plate.getRGB(164, y) & 0xFFFFFF);
        }
        var cap = new java.util.HashSet<Integer>();
        for (int y = 39; y < 41; y++) {
            cap.add(plate.getRGB(164, y) & 0xFFFFFF);
        }
        assertEquals(1, bakedTrack.size(), "the plate's baked track must be one flat colour");
        assertEquals(1, cap.size(), "the cap row must be one flat colour, or stretching it bands the groove");
        assertEquals(centre, bakedTrack.iterator().next().intValue(),
                "the plate's baked track is the thumb's own centre colour, which is why it must be flattened");
        assertEquals(0x696D88, cap.iterator().next().intValue(),
                "the groove is stretched from the plate's dark cap row");
        assertNotEquals(centre, 0x696D88, "the groove must not match the thumb it carries");
    }

    /**
     * The one meter reading sits in the plate's gap above the lower recess, like the storage host's byte
     * label; the upper bar keeps its numbers in the tooltip instead, so nothing is painted in the gap between
     * the display box and the meter frame.
     */
    @Test
    void theMeterReadingsSitInTheGapsAboveEachRecess() throws Exception {
        BufferedImage plate = ImageIO.read(PLATE.toFile());
        int white = 0xF2F2F2;
        assertEquals(white, plate.getRGB(100, 121) & 0xFFFFFF, "the display box's bottom white line");
        assertEquals(0x878FA5, plate.getRGB(100, 128) & 0xFFFFFF, "the meter frame's top border");
        assertEquals(white, plate.getRGB(100, 132) & 0xFFFFFF, "the first recess's top white line");
        assertEquals(white, plate.getRGB(100, 141) & 0xFFFFFF, "the first recess's bottom white line");
        assertEquals(white, plate.getRGB(100, 149) & 0xFFFFFF, "the second recess's top white line");

        String source = Files.readString(UI);
        int y = Integer.parseInt(group(source, "BAR_READING_Y\\s*=\\s*(\\d+)")[0]);
        int h = Integer.parseInt(group(source, "BAR_READING_HEIGHT\\s*=\\s*(\\d+)")[0]);
        assertEquals(142, y, "the reading starts one pixel below the first recess");
        assertTrue(y + h <= 149, "the reading must stop above the second recess's white line");
        assertFalse(source.contains("BAR1_READING_Y") || source.contains("barReadings"),
                "the drain bar must not keep a second on-plate percentage");
        assertTrue(source.contains("wireless_module.bar_ports"),
                "the ports reading must come from a translation key");
        assertTrue(source.contains("portReading = Component.translatable("
                        + "\"gui.neoecoprototype.wireless_module.bar_ports\",\n                    nodePct + \"%\")"),
                "the reading must be percent-only like eco's meters, with no channel count or n/6");
        assertTrue(source.contains("barTips[0] = Component.translatable(\"gui.neoecoprototype.wireless_module.tip_bar_channels\",\n"
                        + "                    displayNumber(used), displayNumber(total));"),
                "the raw channel count belongs in the tooltip");
        assertEquals(1, source.split("bound\\(\\(\\) -> panel\\.portReading, Horizontal\\.RIGHT,\\n"
                        + "                BAR_X, BAR_READING_Y, BAR_WIDTH, BAR_READING_HEIGHT", -1).length - 1,
                "the single bar percentage must be right-aligned to the bar's right edge");
        var zh = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/zh_cn.json"))).getAsJsonObject();
        var en = JsonParser.parseString(Files.readString(
                Path.of("src/main/resources/assets/neoecoprototype/lang/en_us.json"))).getAsJsonObject();
        assertFalse(zh.has("gui.neoecoprototype.wireless_module.bar_channels"),
                "the removed drain percentage must not linger in the Chinese file");
        assertFalse(en.has("gui.neoecoprototype.wireless_module.bar_channels"),
                "the removed drain percentage must not linger in the English file");
        assertEquals("%1$s", en.get("gui.neoecoprototype.wireless_module.bar_ports").getAsString());
    }

    /** The eighteen port bases out of the UI source, in card order. */
    private static int[] portColours(String source) throws Exception {
        Matcher matcher = Pattern.compile("PORT_COLOURS\\s*=\\s*\\{([^}]+)}").matcher(source);
        assertTrue(matcher.find(), "the UI source no longer lists the port colour bases");
        List<Integer> out = new ArrayList<>();
        for (String token : matcher.group(1).split(",")) {
            String hex = token.trim().replace("_", "");
            assertTrue(hex.startsWith("0xFF"), "unexpected port colour literal: " + token);
            out.add((int) Long.parseLong(hex.substring(2), 16));
        }
        assertEquals(18, out.size(), "the sheet must name one colour per port");
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    /** The opaque colour palette inside one sprite cell, ignoring full transparency. */
    private static java.util.Set<Integer> palette(BufferedImage plate, int u, int v, int size) {
        var out = new java.util.HashSet<Integer>();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int argb = plate.getRGB(u + x, v + y);
                if ((argb >>> 24) != 0) {
                    out.add(argb & 0xFFFFFF);
                }
            }
        }
        return out;
    }

    /** The most common opaque colour inside one 8x8 colour card. */
    private static int dominantOfCard(BufferedImage plate, int u, int v) {
        var counts = new java.util.HashMap<Integer, Integer>();
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int argb = plate.getRGB(u + x, v + y);
                if ((argb >>> 24) != 0) {
                    counts.merge(argb & 0xFFFFFF, 1, Integer::sum);
                }
            }
        }
        return counts.entrySet().stream().max(java.util.Map.Entry.comparingByValue())
                .orElseThrow(() -> new AssertionError("colour card " + u + "," + v + " is empty"))
                .getKey();
    }

    private static String[] group(String source, String regex) {
        Matcher matcher = Pattern.compile(regex, Pattern.DOTALL).matcher(source);
        assertTrue(matcher.find(), "the module panel no longer contains " + regex
                + ", so this guard is checking a shape the code does not have");
        String[] out = new String[matcher.groupCount()];
        for (int i = 0; i < matcher.groupCount(); i++) {
            out[i] = matcher.group(i + 1);
        }
        return out;
    }
}
