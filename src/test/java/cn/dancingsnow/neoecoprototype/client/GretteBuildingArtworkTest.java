package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
                assertEquals(BLOCK + SIDE, textures.get(wall ? "wall" : "side").getAsString(), name);
                if (!wall) {
                    for (String face : List.of("top", "bottom")) {
                        assertEquals(BLOCK + "grette_cut_crystal_block", textures.get(face).getAsString(), name);
                    }
                }
            }
            for (String face : List.of("top", "bottom")) {
                assertNull(jar.getEntry(TILES + "grette_chiseled_crystal_block_" + face + ".png"));
            }
        }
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
