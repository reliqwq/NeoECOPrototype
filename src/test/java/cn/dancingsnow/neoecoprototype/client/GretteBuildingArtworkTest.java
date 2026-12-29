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
                    String at = " at " + x + "," + y;
                    if (x == 0 || x == 15 || y == 0 || y == 15) {
                        assertNotEquals(ground, cut.getRGB(x, y), "missing bevel" + at);
                    } else {
                        assertEquals(ground, cut.getRGB(x, y), "cut interior" + at);
                    }
                    assertEquals(pulse.getRGB(x, y), side.getRGB(x, y), "static side is not frame zero" + at);
                    if (x < 3 || x > 13) {
                        assertEquals(ground, side.getRGB(x, y), "carved margin" + at);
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
    void slabAndStairCapsUseCutFacesAndWallsStayStatic() throws IOException {
        try (var jar = release()) {
            String prefix = ROOT + "models/";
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
                boolean slab = name.contains("_slab");
                String expectedSide = BLOCK + SIDE + (slab ? "" : "_tiled");
                assertEquals(expectedSide, textures.get(wall ? "wall" : "side").getAsString(), name);
                if (!wall) {
                    String expectedCap = BLOCK + "grette_cut_crystal_block" + (slab ? "" : "_tiled");
                    for (String face : List.of("top", "bottom")) {
                        assertEquals(expectedCap, textures.get(face).getAsString(), name);
                    }
                }
            }
            for (String face : List.of("top", "bottom")) {
                assertNull(jar.getEntry(TILES + "grette_chiseled_crystal_block_" + face + ".png"));
            }
        }
    }

    @Test
    void stairAndWallPhasesArePureShiftsOfTheApprovedArtwork() throws IOException {
        try (var jar = release()) {
            var sources = List.of(
                    "grette_crystal_block", "grette_cut_crystal_block", "grette_pillar_side",
                    "grette_crystal_bricks", SIDE, "grette_smooth_crystal_block");
            for (String stem : sources) {
                var original = tile(jar, stem, 16);
                var shifted = tile(jar, stem + "_tiled", 16);
                int[] offset = cyclicShift(original, shifted);
                assertNotNull(offset, stem + " tiled phase is not a cyclic shift of the approved art");
                assertTrue(seamLevels(shifted) <= seamLevels(original),
                        stem + " tiled phase made the border worse");
            }
            assertTrue(seamLevels(tile(jar, "grette_crystal_bricks_tiled", 16)) <= 10,
                    "brick courses still break across blocks");
            assertTrue(seamLevels(tile(jar, "grette_cut_crystal_block_tiled", 16)) <= 25,
                    "cut bevels still break across blocks");
            assertTrue(seamLevels(tile(jar, "grette_smooth_crystal_block_tiled", 16)) <= 12,
                    "smooth light bands still break across blocks");
            int checked = 0;
            String prefix = ROOT + "models/";
            for (var entry : jar.stream().toList()) {
                String path = entry.getName();
                if (!path.startsWith(prefix) || !path.endsWith(".json")
                        || (!path.contains("_stairs") && !path.contains("_wall"))) {
                    continue;
                }
                var model = JsonParser.parseString(new String(read(jar, path), java.nio.charset.StandardCharsets.UTF_8));
                var textures = model.getAsJsonObject().getAsJsonObject("textures");
                assertNotNull(textures, path);
                for (var key : List.of("wall", "top", "bottom", "side")) {
                    if (textures.has(key)) {
                        var value = textures.get(key).getAsString();
                        assertTrue(value.startsWith(BLOCK) && value.endsWith("_tiled"),
                                path + " " + key + " still points at " + value);
                        assertNotNull(jar.getEntry(TILES + value.substring(BLOCK.length()) + ".png"), value);
                    }
                }
                checked++;
            }
            assertEquals(48, checked, "stair and wall block / inventory models");
        }
    }

    @Test
    void midTonesStayAlignedWithTheCrystalFace() throws IOException {
        try (var jar = release()) {
            for (String name : List.of("grette_smooth_crystal_block", "grette_cut_crystal_block",
                    "grette_crystal_bricks", "grette_pillar_side")) {
                var image = tile(jar, name, 16);
                long sum = 0;
                for (int y = 0; y < 16; y++) {
                    for (int x = 0; x < 16; x++) {
                        int rgb = image.getRGB(x, y) & 0xFFFFFF;
                        sum += Math.round(0.2126 * ((rgb >> 16) & 255)
                                + 0.7152 * ((rgb >> 8) & 255) + 0.0722 * (rgb & 255));
                    }
                }
                double mean = sum / 256.0;
                assertTrue(mean >= 135 && mean <= 175, name + " mean luminance " + mean);
            }
            var smooth = tile(jar, "grette_smooth_crystal_block", 16);
            assertTrue(hasColour(smooth, 0x2297BE), "smooth mid tone lost its lift");
            assertTrue(hasColour(smooth, 0x2DA5CB), "smooth base tone lost its lift");
            assertFalse(hasColour(smooth, 0x1C8CB3), "smooth reverted to the dark remap");
        }
    }

    private static boolean hasColour(BufferedImage image, int rgb) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                if ((image.getRGB(x, y) & 0xFFFFFF) == rgb) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int[] cyclicShift(BufferedImage original, BufferedImage shifted) {
        for (int dy = 0; dy < 16; dy++) {
            for (int dx = 0; dx < 16; dx++) {
                boolean match = true;
                for (int y = 0; y < 16 && match; y++) {
                    for (int x = 0; x < 16; x++) {
                        if (original.getRGB((x + dx) % 16, (y + dy) % 16) != shifted.getRGB(x, y)) {
                            match = false;
                            break;
                        }
                    }
                }
                if (match) {
                    return new int[]{dx, dy};
                }
            }
        }
        return null;
    }

    private static int seamLevels(BufferedImage image) {
        var colours = new java.util.TreeSet<Integer>();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                colours.add(image.getRGB(x, y));
            }
        }
        var order = new java.util.HashMap<Integer, Integer>();
        int i = 0;
        for (int colour : colours) {
            order.put(colour, i++);
        }
        int total = 0;
        for (int k = 0; k < 16; k++) {
            total += Math.abs(order.get(image.getRGB(15, k)) - order.get(image.getRGB(0, k)));
            total += Math.abs(order.get(image.getRGB(k, 15)) - order.get(image.getRGB(k, 0)));
        }
        return total;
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
