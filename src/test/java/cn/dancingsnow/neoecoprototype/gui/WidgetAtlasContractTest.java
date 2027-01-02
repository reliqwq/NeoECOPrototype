package cn.dancingsnow.neoecoprototype.gui;

import cn.dancingsnow.neoecoprototype.api.WidgetAtlas;
import cn.dancingsnow.neoecoprototype.api.PanelSpriteAtlas;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shared widget sheet is the single home for every custom widget our own screens and LDLib2 panels draw.
 * Cells must stay inside the sheet, never overlap, and carry real art; the render sites must read the sheet
 * through {@link WidgetAtlas} instead of reopening one-off button textures.
 */
class WidgetAtlasContractTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/neoecoprototype");
    private static final Path SHEET = ASSETS.resolve("textures/gui/widget/widgets.png");
    private static final String EXPECTED_SHA256 =
            "dc4097d4b1406a3b1d1a91cd62b9fd39545f296ba6e10ab1387f7f3e0c169302";

    @Test
    void theSheetIsOnePowerOfTwoImageWithInkedNonOverlappingCells() throws Exception {
        assertTrue(Files.exists(SHEET), "the shared widget sheet is missing");
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        assertEquals(EXPECTED_SHA256, HexFormat.of().formatHex(sha256.digest(Files.readAllBytes(SHEET))),
                "the widget sheet changed; update EXPECTED_SHA256 only after reviewing the new art");
        BufferedImage image = ImageIO.read(SHEET.toFile());
        assertNotNull(image, "the widget sheet did not decode");
        assertEquals(WidgetAtlas.SIZE, image.getWidth(), "the sheet width must match WidgetAtlas.SIZE");
        assertEquals(WidgetAtlas.SIZE, image.getHeight(), "the sheet height must match WidgetAtlas.SIZE");

        record Rect(String name, int u, int v, int width, int height) {}
        var cells = new java.util.ArrayList<Rect>();
        for (var cell : WidgetAtlas.values()) {
            cells.add(new Rect(cell.name(), cell.u(), cell.v(), cell.width(), cell.height()));
        }
        for (var cell : PanelSpriteAtlas.values()) {
            cells.add(new Rect(cell.name(), cell.u(), cell.v(), cell.width(), cell.height()));
        }
        for (var cell : cells) {
            assertTrue(cell.u() >= 0 && cell.v() >= 0
                            && cell.u() + cell.width() <= WidgetAtlas.SIZE
                            && cell.v() + cell.height() <= WidgetAtlas.SIZE,
                    cell + " runs outside the " + WidgetAtlas.SIZE + "x" + WidgetAtlas.SIZE + " sheet");
            int inked = 0;
            for (int y = cell.v(); y < cell.v() + cell.height(); y++) {
                for (int x = cell.u(); x < cell.u() + cell.width(); x++) {
                    if ((image.getRGB(x, y) >>> 24) != 0) {
                        inked++;
                    }
                }
            }
            assertTrue(inked > 0, cell + " points at an empty rect");
            for (var other : cells) {
                if (other == cell) {
                    continue;
                }
                boolean overlap = cell.u() < other.u() + other.width()
                        && other.u() < cell.u() + cell.width()
                        && cell.v() < other.v() + other.height()
                        && other.v() < cell.v() + cell.height();
                assertFalse(overlap, cell + " overlaps " + other + " on the shared widget sheet");
            }
        }
        // An earlier draft left three marker patterns in an unregistered column at x=224; they were invisible
        // to the game but confusing in an image editor and easy to mistake for live art.
        boolean[][] covered = new boolean[WidgetAtlas.SIZE][WidgetAtlas.SIZE];
        for (var cell : cells) {
            for (int y = cell.v(); y < cell.v() + cell.height(); y++) {
                for (int x = cell.u(); x < cell.u() + cell.width(); x++) {
                    covered[x][y] = true;
                }
            }
        }
        for (int y = 0; y < WidgetAtlas.SIZE; y++) {
            for (int x = 0; x < WidgetAtlas.SIZE; x++) {
                assertFalse(!covered[x][y] && (image.getRGB(x, y) >>> 24) != 0,
                        "inked pixel at (" + x + "," + y + ") belongs to no registered WidgetAtlas or PanelSpriteAtlas cell");
            }
        }
    }

    @Test
    void everyCustomWidgetRendererReadsTheSharedSheet() throws Exception {
        for (String path : new String[]{
                "src/main/java/cn/dancingsnow/neoecoprototype/client/EnergizedMEChestScreen.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/client/PagedCellConfigScreen.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/blockentity/music/MusicRecorderUI.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/blockentity/dissociation/MeteoriteDissociatorUI.java"}) {
            String source = Files.readString(Path.of(path));
            assertTrue(source.contains("WidgetAtlas.TEXTURE"),
                    path + " does not draw its widgets from the shared sheet");
        }
        // eco's gui/ tree is a reference library outside the resource tree; our runtime buttons all come
        // from the shared sheet, so none of these one-off sprites may be shipped beside it.
        for (String obsolete : new String[]{
                "textures/gui/widget/upload.png",
                "textures/gui/music_recorder_buttons.png",
                "textures/gui/wireless_channel_guide_button.png",
                "textures/gui/meteorite_dissociator_face_states.png",
                "textures/gui/wireless_channel_boosters.png"}) {
            assertFalse(Files.exists(ASSETS.resolve(obsolete)),
                    obsolete + " is still shipped beside the shared widget sheet");
        }
        for (var cell : PanelSpriteAtlas.values()) {
            assertFalse(Files.exists(ASSETS.resolve("textures/gui/panel/" + cell.key() + ".png")),
                    cell.key() + " is still shipped as a standalone panel texture");
            assertFalse(Files.exists(ASSETS.resolve("textures/gui/panel_atlas/" + cell.key() + ".png")),
                    cell.key() + " has a physical alias file; aliases must resolve to the shared sheet");
        }
    }

    /** eco cuts every host-panel icon at (0,0); the alias mixin is what turns that into a cell rect. */
    @Test
    void panelIconsResolveToTheSharedSheetThroughLogicalAliases() throws Exception {
        String mixins = Files.readString(Path.of("src/main/resources/neoecoprototype.mixins.json"));
        assertTrue(mixins.contains("\"SpriteTexturePanelAtlasMixin\""),
                "the client mixin that offsets eco's hardcoded panel UVs is not registered");
        String mixinSource = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/mixin/SpriteTexturePanelAtlasMixin.java"));
        assertTrue(mixinSource.contains("PanelSpriteAtlas.fromAlias(location)"),
                "the mixin does not route logical aliases through PanelSpriteAtlas");
        String spriteSource = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/client/PanelAtlasSpriteTexture.java"));
        assertTrue(spriteSource.contains("WidgetAtlas.TEXTURE"),
                "the alias sprite does not draw from the shared sheet");
        assertTrue(spriteSource.contains("cell.u() + x, cell.v() + y"),
                "the alias sprite does not offset eco's (0,0) UV by the cell origin");

        for (String path : new String[]{
                "src/main/java/cn/dancingsnow/neoecoprototype/block/computation/SimplifyComputationSystemBlock.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/block/computation/SimplifyComputationParallelCoreBlock.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/block/computation/SimplifyComputationThreadingCoreBlock.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/block/crafting/SimplifyCraftingSystemBlock.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/block/storage/SimplifyStorageControllerBlock.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/api/SimplifyTier.java",
                "src/main/java/cn/dancingsnow/neoecoprototype/api/SimplifyCraftingTier.java"}) {
            String source = Files.readString(Path.of(path));
            assertTrue(source.contains("PanelSpriteAtlas."),
                    path + " still returns a standalone panel texture");
            assertFalse(source.contains("textures/gui/panel/"),
                    path + " still carries a hardcoded panel texture path");
        }
    }

    /** eco gives each host type its own marker pattern; all four cells must not collapse into one bracket. */
    @Test
    void hostMarkersCarryTheThreeEcoMachinePatterns() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        Path atlas = ASSETS.resolve("textures/guis/panel/atlas");
        record Expect(PanelSpriteAtlas cell, String file, int x, int idleY, int hoverY) {}
        var expectations = new Expect[]{
                new Expect(PanelSpriteAtlas.COMPUTATION_MARKER, "cpu_widget.png", 17, 19, 43),
                new Expect(PanelSpriteAtlas.CRAFTING_MARKER, "crafting_widgets.png", 17, 19, 43),
                new Expect(PanelSpriteAtlas.HOST_MARKER, "storage_widget.png", 18, 19, 43),
                new Expect(PanelSpriteAtlas.STORAGE_MARKER, "storage_widget.png", 18, 19, 43)
        };
        for (var e : expectations) {
            BufferedImage src = ImageIO.read(atlas.resolve(e.file()).toFile());
            for (int row = 0; row < 2; row++) {
                int sy = row == 0 ? e.idleY() : e.hoverY();
                for (int y = 0; y < 8; y++) {
                    for (int x = 0; x < 13; x++) {
                        assertEquals(src.getRGB(e.x() + x, sy + y),
                                sheet.getRGB(e.cell().u() + x, e.cell().v() + row * 8 + y),
                                e.cell() + " row " + row + " drifted from eco's " + e.file());
                    }
                }
            }
        }
        assertFalse(sameCell(sheet, PanelSpriteAtlas.COMPUTATION_MARKER, PanelSpriteAtlas.CRAFTING_MARKER),
                "computation and crafting host markers collapsed into one pattern");
        assertFalse(sameCell(sheet, PanelSpriteAtlas.CRAFTING_MARKER, PanelSpriteAtlas.STORAGE_MARKER),
                "crafting and storage host markers collapsed into one pattern");
    }

    private static boolean sameCell(BufferedImage sheet, PanelSpriteAtlas a, PanelSpriteAtlas b) {
        for (int y = 0; y < a.height(); y++) {
            for (int x = 0; x < a.width(); x++) {
                if (sheet.getRGB(a.u() + x, a.v() + y) != sheet.getRGB(b.u() + x, b.v() + y)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Like eco, gui/ holds UV-cut sprites in subdirectories while guis/ holds full-sheet backgrounds and atlases. */
    @Test
    void guiAndGuisFollowTheEcoSplit() throws Exception {
        Path gui = ASSETS.resolve("textures/gui");
        Path guis = ASSETS.resolve("textures/guis");
        try (var entries = Files.list(gui)) {
            for (Path entry : entries.toList()) {
                assertTrue(Files.isDirectory(entry),
                        "UV-cut sprite " + entry.getFileName() + " belongs in a gui/ subdirectory, not gui/ root");
            }
        }
        for (String sheet : new String[]{
                "energized_me_chest.png", "pigmee_assembler.png", "simplify_assembler.png",
                "meteorite_dissociator.png", "meteorite_dissociator_faces.png",
                "music_recorder.png", "wireless_channel_module.png"}) {
            assertTrue(Files.isRegularFile(guis.resolve(sheet)),
                    sheet + " is a full-sheet GUI background and belongs in guis/");
        }
        try (var atlas = Files.list(guis.resolve("panel/atlas"))) {
            assertEquals(cn.dancingsnow.neoecoprototype.api.PanelAtlas.values().length, atlas.toList().size(),
                    "the host panel atlases belong under guis/panel/atlas/");
        }
    }

    /** Like eco's vendor/ae2 copies, our screen styles carry their own AE2 component art. */
    @Test
    void screenStylesShipTheirOwnCopiesOfAe2ComponentArt() throws Exception {
        Path ae2Jar = Path.of("libs/ae2-19.2.17.jar");
        assertTrue(Files.exists(ae2Jar), "AE2's build jar is needed to verify the vendored copies");
        try (ZipFile jar = new ZipFile(ae2Jar.toFile())) {
            for (String name : new String[]{"cellworkbench.png", "extra_panels.png", "states.png"}) {
                Path copy = ASSETS.resolve("textures/gui/vendor/ae2/" + name);
                assertTrue(Files.exists(copy), name + " is not vendored under our own namespace");
                var entry = jar.getEntry("assets/ae2/textures/guis/" + name);
                assertNotNull(entry, "AE2 no longer ships " + name);
                try (var in = jar.getInputStream(entry)) {
                    assertArrayEquals(in.readAllBytes(), Files.readAllBytes(copy),
                            name + " drifted from the AE2 original it was copied from");
                }
            }
        }
        try (var styles = Files.list(ASSETS.resolve("screens"))) {
            for (Path style : styles.toList()) {
                String json = Files.readString(style);
                assertFalse(json.contains("ae2:textures"),
                        style + " still asks AE2 for its component art instead of using the vendored copy");
            }
        }
    }

    /**
     * The generic button library is layered: a base face, a standalone glyph that shifts down one pixel on
     * the light-blue hover face, and composed cells assembled from those components. Guarding the composition
     * keeps future buttons on the same component grammar instead of drifting back to whole hand-drawn cells.
     */
    @Test
    void buttonComponentsFollowTheGenericClassification() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        var normalBase = WidgetAtlas.BUTTON_BASE_NORMAL;
        var hoverBase = WidgetAtlas.BUTTON_BASE_HOVER;
        var normalSample = WidgetAtlas.BUTTON_SAMPLE_NORMAL;
        var hoverSample = WidgetAtlas.BUTTON_SAMPLE_HOVER;
        assertEquals(normalBase.width(), hoverBase.width(), "normal and hover bases must share a width");
        assertEquals(normalBase.height(), hoverBase.height(), "normal and hover bases must share a height");
        assertEquals(normalBase.width(), normalSample.width(), "sample and base faces must share a width");
        assertEquals(normalBase.height(), normalSample.height(), "sample and base faces must share a height");

        // The ? glyph is the only difference between sample and base, and it drops one row on hover.
        int glyphPixels = 0;
        for (int y = 0; y < normalBase.height(); y++) {
            for (int x = 0; x < normalBase.width(); x++) {
                int idle = sheet.getRGB(normalSample.u() + x, normalSample.v() + y);
                int plain = sheet.getRGB(normalBase.u() + x, normalBase.v() + y);
                if (idle != plain) {
                    glyphPixels++;
                    assertTrue(y + 1 < hoverBase.height(), "the shifted glyph would run off the hover base");
                    assertEquals(idle, sheet.getRGB(hoverSample.u() + x, hoverSample.v() + y + 1),
                            "the hover glyph at (" + x + "," + y + ") did not shift down one pixel");
                }
            }
        }
        assertTrue(glyphPixels > 10, "the sample button carries no ? glyph over its base");
        for (int x = 0; x < normalBase.width(); x++) {
            assertEquals(sheet.getRGB(normalBase.u() + x, normalBase.v() + normalBase.height() - 1),
                    sheet.getRGB(hoverBase.u() + x, hoverBase.v() + hoverBase.height() - 1),
                    "the bottom shadow band must stay put between normal and hover");
        }

        // Every composed button cell must be exactly base (+ optionally one glyph) on the same 18x20 frame.
        record Compose(WidgetAtlas cell, WidgetAtlas base, WidgetAtlas glyph, int ox, int oy) {}
        var composed = new Compose[]{
                new Compose(WidgetAtlas.CHEST_HELP_NORMAL, normalSample, null, 0, 0),
                new Compose(WidgetAtlas.CHEST_HELP_HOVER, hoverSample, null, 0, 0),
                new Compose(WidgetAtlas.CHEST_GEAR_NORMAL, normalBase, WidgetAtlas.ICON_GEAR, 3, 3),
                new Compose(WidgetAtlas.CHEST_GEAR_HOVER, hoverBase, WidgetAtlas.ICON_GEAR, 3, 4),
                new Compose(WidgetAtlas.WIRELESS_GUIDE_IDLE, normalSample, null, 0, 0),
                new Compose(WidgetAtlas.WIRELESS_GUIDE_HOVER, hoverSample, null, 0, 0),
                new Compose(WidgetAtlas.DISSOCIATOR_FACES_NORMAL, normalBase, WidgetAtlas.ICON_GRID, 5, 4),
                new Compose(WidgetAtlas.DISSOCIATOR_FACES_HOVER, hoverBase, WidgetAtlas.ICON_GRID, 5, 5),
                new Compose(WidgetAtlas.DISSOCIATOR_RESET_NORMAL, normalBase, WidgetAtlas.ICON_RESET, 5, 4),
                new Compose(WidgetAtlas.DISSOCIATOR_RESET_HOVER, hoverBase, WidgetAtlas.ICON_RESET, 5, 5),
                new Compose(WidgetAtlas.DISSOCIATOR_CLOSE_NORMAL, normalBase, WidgetAtlas.ICON_TRASH, 4, 4),
                new Compose(WidgetAtlas.DISSOCIATOR_CLOSE_HOVER, hoverBase, WidgetAtlas.ICON_TRASH, 4, 5)
        };
        for (var c : composed) {
            assertEquals(normalBase.width(), c.cell().width(), c.cell() + " width drifted from the base face");
            assertEquals(normalBase.height(), c.cell().height(), c.cell() + " height drifted from the base face");
            for (int y = 0; y < c.cell().height(); y++) {
                for (int x = 0; x < c.cell().width(); x++) {
                    int expected = sheet.getRGB(c.base().u() + x, c.base().v() + y);
                    if (c.glyph() != null
                            && x >= c.ox() && y >= c.oy()
                            && x < c.ox() + c.glyph().width() && y < c.oy() + c.glyph().height()) {
                        int gx = c.glyph().u() + x - c.ox();
                        int gy = c.glyph().v() + y - c.oy();
                        if ((sheet.getRGB(gx, gy) >>> 24) != 0) {
                            expected = sheet.getRGB(gx, gy);
                        }
                    }
                    assertEquals(expected, sheet.getRGB(c.cell().u() + x, c.cell().v() + y),
                            c.cell() + " at (" + x + "," + y + ") no longer matches its components");
                }
            }
        }
    }

    @Test
    void leftButtonFramesExposeAnInsetWindowForThe18x20ButtonCells() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        assertNotNull(sheet, "the widget sheet did not decode");
        record Frame(WidgetAtlas cell, int insetY) {}
        var frames = new Frame[]{
                new Frame(WidgetAtlas.BUTTON_FRAME_SINGLE, 3),
                new Frame(WidgetAtlas.BUTTON_FRAME_FIRST, 3),
                new Frame(WidgetAtlas.BUTTON_FRAME_MIDDLE, 1),
                new Frame(WidgetAtlas.BUTTON_FRAME_LAST, 1)
        };
        for (var frame : frames) {
            WidgetAtlas cell = frame.cell();
            for (int y = frame.insetY(); y < frame.insetY() + 20; y++) {
                assertEquals(255, sheet.getRGB(cell.u() + 2, cell.v() + y) >>> 24,
                        cell + " left border missing at row " + y);
                assertEquals(255, sheet.getRGB(cell.u() + 21, cell.v() + y) >>> 24,
                        cell + " right border missing at row " + y);
                for (int x = 3; x < 21; x++) {
                    assertEquals(0, sheet.getRGB(cell.u() + x, cell.v() + y) >>> 24,
                            cell + " button window is not transparent at (" + x + "," + y + ")");
                }
            }
        }
        int divider = sheet.getRGB(WidgetAtlas.BUTTON_FRAME_MIDDLE.u() + 5,
                WidgetAtlas.BUTTON_FRAME_MIDDLE.v());
        assertEquals(divider, sheet.getRGB(WidgetAtlas.BUTTON_FRAME_FIRST.u() + 5,
                WidgetAtlas.BUTTON_FRAME_FIRST.v() + WidgetAtlas.BUTTON_FRAME_FIRST.height() - 1),
                "the first frame's bottom divider must match the middle frame's top divider");
        assertEquals(divider, sheet.getRGB(WidgetAtlas.BUTTON_FRAME_LAST.u() + 5,
                WidgetAtlas.BUTTON_FRAME_LAST.v()),
                "the last frame's top divider must match the middle frame's top divider");
    }

    /**
     * The framed guide cells still on the sheet are the single white frame with the 18x20 sample button
     * inset at (3,3); the booster card icon is the shipped L1 booster item art; and the right-side mirror
     * frames give each cell its own white top and bottom edge with two-pixel grey gaps between them, so
     * FIRST + MIDDLE + MIDDLE + LAST stack without a second white ring around the whole column.
     */
    @Test
    void framedGuideButtonAndBoosterColumnFollowTheComponentGrammar() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        var frame = WidgetAtlas.BUTTON_FRAME_SINGLE;
        record Framed(WidgetAtlas cell, WidgetAtlas button) {}
        for (var entry : new Framed[]{
                new Framed(WidgetAtlas.WIRELESS_GUIDE_FRAMED_IDLE, WidgetAtlas.BUTTON_SAMPLE_NORMAL),
                new Framed(WidgetAtlas.WIRELESS_GUIDE_FRAMED_HOVER, WidgetAtlas.BUTTON_SAMPLE_HOVER)}) {
            assertEquals(frame.width(), entry.cell().width(), entry.cell() + " width drifted from its frame");
            assertEquals(frame.height(), entry.cell().height(), entry.cell() + " height drifted from its frame");
            for (int y = 0; y < frame.height(); y++) {
                for (int x = 0; x < frame.width(); x++) {
                    int expected = sheet.getRGB(frame.u() + x, frame.v() + y);
                    if (x >= 3 && y >= 3 && x < 3 + entry.button().width() && y < 3 + entry.button().height()) {
                        expected = sheet.getRGB(entry.button().u() + x - 3, entry.button().v() + y - 3);
                    }
                    assertEquals(expected, sheet.getRGB(entry.cell().u() + x, entry.cell().v() + y),
                            entry.cell() + " at (" + x + "," + y + ") no longer matches frame + button");
                }
            }
        }

        BufferedImage universal = ImageIO.read(Path.of("贴图工作区/最新内容/通用.png").toFile());
        WidgetAtlas icon = WidgetAtlas.BOOSTER_CARD_ICON;
        assertEquals(16, icon.width(), "the booster placeholder drifted from the card item width");
        assertEquals(16, icon.height(), "the booster placeholder drifted from the card item height");
        for (int y = 0; y < icon.height(); y++) {
            for (int x = 0; x < icon.width(); x++) {
                assertEquals(universal.getRGB(128 + x, 16 + y), sheet.getRGB(icon.u() + x, icon.v() + y),
                        "the empty-slot placeholder no longer matches 通用.png (128,16) at (" + x + "," + y + ")");
            }
        }

        var single = WidgetAtlas.BUTTON_FRAME_MIRROR_SINGLE;
        var first = WidgetAtlas.BUTTON_FRAME_MIRROR_FIRST;
        var middle = WidgetAtlas.BUTTON_FRAME_MIRROR_MIDDLE;
        var last = WidgetAtlas.BUTTON_FRAME_MIRROR_LAST;
        int opaqueWhite = 0xFFF2F2F2;
        int opaqueInk = 0xFF413F54;
        assertArrayEquals(universal.getRGB(96, 0, 24, 128, null, 0, 24),
                sheet.getRGB(96, 0, 24, 128, null, 0, 24),
                "the four mirrored booster frames must match 通用.png (96,0,24,128) verbatim");
        for (var cell : new WidgetAtlas[]{single, first, middle, last}) {
            assertEquals(24, cell.width(), cell + " is no longer 24 pixels wide");
            assertEquals(32, cell.height(), cell + " is no longer one 32-pixel booster cell");
        }
        assertEquals(0, single.v(), "the first booster frame must start at y=0");
        assertEquals(32, first.v(), "the second booster frame must start at y=32");
        assertEquals(64, middle.v(), "the third booster frame must start at y=64");
        assertEquals(96, last.v(), "the fourth booster frame must start at y=96");
        assertEquals(opaqueInk, sheet.getRGB(single.u() + 5, single.v()),
                "the single frame lost its dark top cap");
        assertEquals(opaqueWhite, sheet.getRGB(single.u() + 5, single.v() + 1),
                "the single frame lost its white top edge");
        assertEquals(opaqueInk, sheet.getRGB(first.u() + 5, first.v()),
                "the first frame lost its dark top cap");
        assertEquals(opaqueWhite, sheet.getRGB(last.u() + 5, last.v() + 17),
                "the last frame lost its white bottom edge");
    }

    /**
     * 通用.png (128,0,16,32) shows both empty-slot placeholder forms: the accel card on top and the
     * wireless booster below. The wireless module's empty slots use the latter placeholder at
     * BOOSTER_CARD_ICON, while the real card item comes verbatim from 贴图工作区/最新内容/无线升级卡.png -
     * an empty slot must never look like a filled one.
     */
    @Test
    void theTwoUpgradeCardFormsComeVerbatimFromTheComponentSheet() throws Exception {
        BufferedImage sheet = ImageIO.read(SHEET.toFile());
        BufferedImage universal = ImageIO.read(Path.of("贴图工作区/最新内容/通用.png").toFile());
        BufferedImage card = ImageIO.read(Path.of("贴图工作区/最新内容/无线升级卡.png").toFile());
        assertArrayEquals(universal.getRGB(128, 0, 16, 32, null, 0, 16),
                sheet.getRGB(128, 0, 16, 32, null, 0, 16),
                "the two placeholder card forms on the shared sheet must match 通用.png (128,0,16,32) verbatim");
        assertArrayEquals(universal.getRGB(128, 16, 16, 16, null, 0, 16),
                sheet.getRGB(WidgetAtlas.BOOSTER_CARD_ICON.u(), WidgetAtlas.BOOSTER_CARD_ICON.v(), 16, 16, null, 0, 16),
                "the wireless module's empty-slot placeholder must be 通用.png's lower grey booster form");
        BufferedImage item = ImageIO.read(ASSETS.resolve("textures/item/l1_signal_booster_card.png").toFile());
        assertArrayEquals(card.getRGB(0, 0, 16, 16, null, 0, 16),
                item.getRGB(0, 0, 16, 16, null, 0, 16),
                "the L1 signal booster card item must be 无线升级卡.png verbatim");
        assertFalse(java.util.Arrays.equals(
                universal.getRGB(128, 16, 16, 16, null, 0, 16),
                item.getRGB(0, 0, 16, 16, null, 0, 16)),
                "the empty-slot placeholder must stay visually distinct from the real card item");
        assertFalse(java.util.Arrays.equals(
                universal.getRGB(128, 0, 16, 16, null, 0, 16),
                universal.getRGB(128, 16, 16, 16, null, 0, 16)),
                "the two placeholder card forms must stay distinct");
    }
}
