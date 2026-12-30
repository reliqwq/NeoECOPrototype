package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

final class GretteBuildingArtworkTest {
    private static final String ROOT = "assets/" + NeoECOPrototype.MOD_ID + "/";
    private static final String BLOCK = NeoECOPrototype.MOD_ID + ":block/";
    private static final String TILES = ROOT + "textures/block/";
    private static final String SIDE = "grette_chiseled_crystal_block_side";

    private static ZipFile release() throws IOException {
        return new ZipFile(System.getProperty("neoecoprototype.test.jar"));
    }

    private static byte[] read(ZipFile jar, String name) throws IOException {
        var entry = jar.getEntry(name);
        assertNotNull(entry, name);
        try (var input = jar.getInputStream(entry)) {
            return input.readAllBytes();
        }
    }

    private static BufferedImage tile(ZipFile jar, String name, int height) throws IOException {
        try (var input = new java.io.ByteArrayInputStream(read(jar, TILES + name + ".png"))) {
            var image = ImageIO.read(input);
            assertNotNull(image, name);
            assertEquals(16, image.getWidth(), name);
            assertEquals(height, image.getHeight(), name);
            return image;
        }
    }

    @Test
    void cutAndCarvedFacesKeepTheFrostedField() throws IOException {
        try (var jar = release()) {
            var smooth = tile(jar, "grette_smooth_crystal_block", 16);
            var cut = tile(jar, "grette_cut_crystal_block", 16);
            var side = tile(jar, SIDE, 16);
            var pulse = tile(jar, SIDE + "_pulse", 32);
            int changed = 0;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int ground = smooth.getRGB(x, y);
                    // Smooth alone tones its 8 highlight cells down to #68CEDE; cut and carved
                    // still carry the untoned #AFF0EE field underneath bevels and grooves.
                    int field = ground == 0xFF68CEDE ? 0xFFAFF0EE : ground;
                    String at = " at " + x + "," + y;
                    if (x == 0 || x == 15 || y == 0 || y == 15) {
                        assertNotEquals(ground, cut.getRGB(x, y), "missing bevel" + at);
                    } else {
                        assertEquals(field, cut.getRGB(x, y), "cut interior" + at);
                    }
                    assertEquals(pulse.getRGB(x, y), side.getRGB(x, y), "static side is not frame zero" + at);
                    if (x < 3 || x > 13) {
                        assertEquals(field, side.getRGB(x, y), "carved margin" + at);
                    }
                    if (pulse.getRGB(x, y) != pulse.getRGB(x, y + 16)) {
                        changed++;
                    }
                }
            }
            assertEquals(78, changed, "the six-pixel trial omits the changing grooves");
            assertNull(jar.getEntry(TILES + SIDE + ".png.mcmeta"));
            var metadata = read(jar, TILES + SIDE + "_pulse.png.mcmeta");
            var animation = JsonParser.parseString(new String(metadata, java.nio.charset.StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonObject("animation");
            assertEquals(32, animation.get("frametime").getAsInt());
            assertTrue(animation.get("interpolate").getAsBoolean());
            assertEquals(JsonParser.parseString("[0, 1]"), animation.get("frames"));
        }
    }

    @Test
    void slabAndStairCapsCarryTheCarvedPatternAndWallsStayStatic() throws IOException {
        try (var jar = release()) {
            String prefix = ROOT + "models/";
            var whole = JsonParser.parseString(new String(
                    read(jar, prefix + "block/grette_chiseled_crystal_block.json"), java.nio.charset.StandardCharsets.UTF_8));
            assertEquals(BLOCK + SIDE + "_pulse",
                    whole.getAsJsonObject().getAsJsonObject("textures").get("end").getAsString(),
                    "chiseled block end pulses with its side");
            var models = jar.stream().map(entry -> entry.getName())
                    .filter(path -> path.startsWith(prefix) && path.contains("/grette_chiseled_crystal_")
                            && path.endsWith(".json") && !path.endsWith("_block.json"))
                    .toList();
            assertEquals(12, models.size(), "slab, stair and wall block and inventory models");
            for (String name : models) {
                var model = JsonParser.parseString(new String(read(jar, name), java.nio.charset.StandardCharsets.UTF_8));
                var textures = model.getAsJsonObject().getAsJsonObject("textures");
                assertNotNull(textures, name);
                boolean wall = name.contains("_wall");
                String expectedSide = BLOCK + SIDE;
                assertEquals(expectedSide, textures.get(wall ? "wall" : "side").getAsString(), name);
                if (!wall) {
                    for (String face : List.of("top", "bottom")) {
                        assertEquals(expectedSide, textures.get(face).getAsString(), name);
                    }
                }
            }
            for (String face : List.of("top", "bottom")) {
                assertNull(jar.getEntry(TILES + "grette_chiseled_crystal_block_" + face + ".png"));
            }
        }
    }

    @Test
    void stairAndWallFacesBindTheMainBlockArtworkLikeAE2() throws IOException {
        // AE2 binds every quartz stair and wall face directly to its main-block (or dedicated
        // pillar / chiseled) sprite; minecraft:block/stairs supplies the face UVs. Phase-shifting
        // a centred frame moves its bright band onto the tread edge and cuts a false L corner.
        var bindings = java.util.Map.of(
                "grette_crystal_", List.of("grette_crystal_block", "grette_crystal_block", "grette_crystal_block"),
                "grette_cut_crystal_", List.of("grette_cut_crystal_block", "grette_cut_crystal_block",
                        "grette_cut_crystal_block"),
                "grette_pillar_", List.of("grette_pillar_side", "grette_pillar_top", "grette_pillar_side"),
                "grette_crystal_brick_", List.of("grette_crystal_bricks", "grette_crystal_bricks",
                        "grette_crystal_bricks"),
                "grette_chiseled_crystal_", List.of(SIDE, SIDE, SIDE),
                "grette_smooth_crystal_", List.of("grette_smooth_crystal_block", "grette_smooth_crystal_block",
                        "grette_smooth_crystal_block"));
        try (var jar = release()) {
            int checked = 0;
            String prefix = ROOT + "models/";
            for (var entry : jar.stream().toList()) {
                String path = entry.getName();
                if (!path.startsWith(prefix) || !path.endsWith(".json")
                        || (!path.contains("_stairs") && !path.contains("_wall"))) {
                    continue;
                }
                var family = bindings.entrySet().stream()
                        .filter(e -> path.contains("/" + e.getKey()))
                        .max(java.util.Comparator.comparingInt(e -> e.getKey().length()))
                        .orElse(null);
                assertNotNull(family, path);
                var model = JsonParser.parseString(new String(read(jar, path), java.nio.charset.StandardCharsets.UTF_8));
                var textures = model.getAsJsonObject().getAsJsonObject("textures");
                assertNotNull(textures, path);
                boolean wall = path.contains("_wall");
                String expected = BLOCK + family.getValue().get(wall ? 2 : 0);
                String cap = BLOCK + family.getValue().get(1);
                for (var key : List.of("wall", "top", "bottom", "side")) {
                    if (textures.has(key)) {
                        String want = (key.equals("top") || key.equals("bottom")) ? cap : expected;
                        assertEquals(want, textures.get(key).getAsString(), path + " " + key);
                        assertNotNull(jar.getEntry(TILES + want.substring(BLOCK.length()) + ".png"), want);
                    }
                }
                checked++;
            }
            assertEquals(48, checked, "stair and wall block / inventory models");
            for (var entry : jar.stream().toList()) {
                assertFalse(entry.getName().endsWith("_tiled.png"), "stale phase sprite " + entry.getName());
            }
        }
    }

    @Test
    void midTonesStayAlignedWithTheCrystalFace() throws IOException {
        try (var jar = release()) {
            // The author's hand-drawn crystal block and the processed building faces share one
            // clean cyan ramp: grey-blue #3C6580/#3D6681/#3E87AC/#0F7EA6 were retired to
            // #1A789E/#1E9CC2/#168BB4 (sync_crystal_block.py), and the smooth field alone
            // tones its highlight down to #68CEDE. The hand-drawn 大大专 brick face tones its
            // two mortar highlight rows down one step (#AFF0EE x22, #68CEDE x20) and drops
            // the harsh #CAF0F5 band. Every silhouette coordinate stays put.
            var crystal = tile(jar, "grette_crystal_block", 16);
            var crystalColours = new java.util.HashSet<Integer>();
            long crystalSum = 0;
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int rgb = crystal.getRGB(x, y) & 0xFFFFFF;
                    crystalColours.add(rgb);
                    crystalSum += Math.round(0.2126 * ((rgb >> 16) & 255)
                            + 0.7152 * ((rgb >> 8) & 255) + 0.0722 * (rgb & 255));
                }
            }
            assertEquals(13, crystalColours.size(), "crystal block palette changed");
            double crystalMean = crystalSum / 256.0;
            assertTrue(crystalMean >= 118 && crystalMean <= 130, "crystal block mean " + crystalMean);
            assertFalse(crystalColours.contains(0x3C6580), "crystal block kept the muddy grey-blue");
            assertFalse(crystalColours.contains(0x3E87AC), "crystal block kept the broad grey-blue");
            assertFalse(crystalColours.contains(0x0F7EA6), "crystal block kept the speckled shadow");
            assertTrue(crystalColours.contains(0x1A789E), "crystal block lost the clean shadow cyan");
            for (String name : List.of("grette_smooth_crystal_block", "grette_cut_crystal_block",
                    "grette_crystal_bricks", "grette_pillar_side", SIDE)) {
                var image = tile(jar, name, 16);
                long sum = 0;
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        int rgb = image.getRGB(x, y) & 0xFFFFFF;
                        assertTrue(crystalColours.contains(rgb),
                                name + " uses an off-crystal colour #" + Integer.toHexString(rgb));
                        sum += Math.round(0.2126 * ((rgb >> 16) & 255)
                                + 0.7152 * ((rgb >> 8) & 255) + 0.0722 * (rgb & 255));
                    }
                }
                double mean = sum / 256.0;
                if (name.equals("grette_crystal_bricks")) {
                    assertTrue(mean >= 135 && mean <= 140, name + " mean luminance " + mean);
                    assertFalse(hasColour(image, 0xCAF0F5), "brick reverted to the harsh white mortar");
                    assertEquals(22, countColour(image, 0xAFF0EE), "brick mortar highlight count");
                    assertEquals(20, countColour(image, 0x68CEDE), "brick toned highlight count");
                } else {
                    assertTrue(mean >= 100 && mean <= 135, name + " mean luminance " + mean);
                }
            }
            var smooth = tile(jar, "grette_smooth_crystal_block", 16);
            assertTrue(hasColour(smooth, 0x168BB4), "smooth lost the softened shadow blue");
            assertTrue(hasColour(smooth, 0x1E9CC2), "smooth lost the clean cyan mid tone");
            assertTrue(hasColour(smooth, 0x2DA5CB), "smooth lost the crystal block's main blue");
            assertTrue(hasColour(smooth, 0x68CEDE), "smooth lost the toned-down highlight");
            assertFalse(hasColour(smooth, 0xAFF0EE), "smooth reverted to the harsh white highlight");
            assertFalse(hasColour(smooth, 0x3E87AC), "smooth reverted to the broad grey-blue");
            assertFalse(hasColour(smooth, 0x3C6580), "smooth reverted to the muddy grey-blue");
            assertFalse(hasColour(smooth, 0x0F7EA6), "smooth reverted to the speckled shadow patches");
            assertFalse(hasColour(smooth, 0x56C6DA), "smooth reverted to the over-bright re-anchor");
            assertFalse(hasColour(smooth, 0xB7F0F0), "smooth reverted to the over-bright re-anchor");
            assertFalse(hasColour(smooth, 0x1C8CB3), "smooth reverted to the dark remap");
            assertFalse(hasColour(smooth, 0x2297BE), "smooth reverted to the conservative lift");
        }
    }

    private static boolean hasColour(BufferedImage image, int rgb) {
        return countColour(image, rgb) > 0;
    }

    private static int countColour(BufferedImage image, int rgb) {
        int count = 0;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if ((image.getRGB(x, y) & 0xFFFFFF) == rgb) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void releaseIncludesTheActualLicensesAndNoHandoffPack() throws IOException {
        try (var jar = release()) {
            for (String name : List.of("LICENSE", "THIRD_PARTY_NOTICES.md")) {
                assertArrayEquals(Files.readAllBytes(Path.of(name)), read(jar, name), name);
            }
            var archives = jar.stream().map(entry -> entry.getName()).filter(name -> name.endsWith(".zip")).toList();
            assertTrue(archives.isEmpty(), "Unexpected bundled archives: " + archives);
        }
    }
}
