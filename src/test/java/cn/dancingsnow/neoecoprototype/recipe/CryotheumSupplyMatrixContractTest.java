package cn.dancingsnow.neoecoprototype.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The comet-heart supply matrix is a Java-registered twin of eco's infinite resource cell, locked to
 * cryotheum solution and crafted on the large integrated working station. Its recipe spends the full
 * 1024000 mB capacity of one non-smart-cooling input hatch
 * ({@code ECOLargeIntegratedWorkingStationInputHatchBlockEntity.CAPACITY}), spends 3 meteorite cores,
 * 256 cryotheum crystals and 1024 grette crystal blocks, and its icon and drive chip housing are cyan
 * remaps of eco's infinite-resource sprites under the artist's permission.
 */
final class CryotheumSupplyMatrixContractTest {

    private static final Path ROOT = Path.of("src/main/resources");
    private static final Path ASSETS = ROOT.resolve("assets/neoecoprototype");
    private static final Path RECIPE = ROOT.resolve(
            "data/neoecoprototype/recipe/large_integrated_working_station/eco_infinite_cryotheum_solution_cell.json");

    @Test
    void recipeSpendsFullHatchCapacityForTheMatrix() throws Exception {
        var recipe = JsonParser.parseString(Files.readString(RECIPE)).getAsJsonObject();
        assertEquals("neoecoae:large_integrated_working_station", recipe.get("type").getAsString());
        var items = recipe.getAsJsonArray("inputItems");
        assertEquals(5, items.size(), "five item ingredients expected");
        assertEquals("neoecoprototype:meteorite_core", items.get(0).getAsJsonObject().get("item").getAsString());
        assertEquals(3, items.get(0).getAsJsonObject().get("count").getAsInt());
        assertEquals("neoecoae:cryotheum_crystal", items.get(1).getAsJsonObject().get("item").getAsString());
        assertEquals(256, items.get(1).getAsJsonObject().get("count").getAsInt());
        assertEquals("neoecoae:eco_infinite_item_cell", items.get(2).getAsJsonObject().get("item").getAsString());
        assertEquals(1, items.get(2).getAsJsonObject().get("count").getAsInt());
        assertEquals("neoecoae:eco_infinite_cell_component", items.get(3).getAsJsonObject().get("item").getAsString());
        assertEquals(16, items.get(3).getAsJsonObject().get("count").getAsInt());
        assertEquals("neoecoprototype:grette_crystal_block", items.get(4).getAsJsonObject().get("item").getAsString());
        assertEquals(1024, items.get(4).getAsJsonObject().get("count").getAsInt());
        var fluid = recipe.getAsJsonObject("inputFluid");
        assertEquals("neoecoae:cryotheum_solution", fluid.get("fluid").getAsString());
        assertEquals(1024000, fluid.get("amount").getAsInt(),
                "one full input hatch is 1024000 mB, not eco's half-hatch smart-cooling example");
        assertEquals("neoecoprototype:eco_infinite_cryotheum_solution_cell",
                recipe.getAsJsonObject("itemOutput").get("id").getAsString());
        assertEquals(1, recipe.getAsJsonObject("itemOutput").get("count").getAsInt());
        assertEquals(16384000, recipe.get("energy").getAsInt());
    }

    @Test
    void matrixSpritesUseTheCryotheumRampAndLocalModels() throws Exception {
        Set<String> allowed = Set.of(
                "#1C8CB3", "#2DA5CB", "#39ACCD", "#56C6DA", "#68CEDE", "#96E2E9", "#CAF0F5",
                "#1D1E20", "#26292E", "#353940", "#4E535A", "#61666D", "#797E84",
                "#9C9EA3", "#A5A7AC", "#B9BBBF", "#C1C3C7", "#DEDFE2", "#FFFFFF", "#000000");
        for (String rel : new String[]{
                "item/eco_cells/cryotheum_infinite_cell.png",
                "block/storage_recolor/drive/cryotheum_infinite_cell_housing.png",
                "item/eco_cells/cell_status_light.png"}) {
            BufferedImage image = ImageIO.read(ASSETS.resolve("textures/" + rel).toFile());
            assertEquals(16, image.getWidth(), rel);
            assertEquals(16, image.getHeight(), rel);
            for (int y = 0; y < 16; y++) {
                for (int x = 0; x < 16; x++) {
                    int argb = image.getRGB(x, y);
                    if ((argb >>> 24) == 0) continue;
                    String hex = String.format("#%06X", argb & 0xFFFFFF);
                    assertTrue(allowed.contains(hex), rel + " uses an unmapped colour " + hex);
                }
            }
        }
        for (String rel : new String[]{
                "models/item/eco_infinite_cryotheum_solution_cell.json",
                "models/block/cell/storage_cell_l1_cryotheum_infinite.json"}) {
            String json = Files.readString(ASSETS.resolve(rel));
            assertFalse(json.contains("neoecoae:"), rel + " must not point at the upstream namespace");
            var parsed = JsonParser.parseString(json).getAsJsonObject();
            for (var entry : parsed.getAsJsonObject("textures").entrySet()) {
                String value = entry.getValue().getAsString();
                if (!value.startsWith("#")) {
                    String path = value.substring("neoecoprototype:".length());
                    assertTrue(Files.exists(ASSETS.resolve("textures/" + path + ".png")),
                            rel + " references missing texture " + value);
                }
            }
        }
    }

    @Test
    void driveModelReadsTheHousingBandsWithoutCoplanarLevelFace() throws Exception {
        var model = JsonParser.parseString(Files.readString(
                ASSETS.resolve("models/block/cell/storage_cell_l1_cryotheum_infinite.json")))
                .getAsJsonObject();
        assertFalse(model.getAsJsonObject("textures").has("level"),
                "cell_level.png is green, while the infinite housing already carries its cyan band at y=8..10;"
                        + " stacking both on z=0 makes the drive slot flicker with Z-fighting");
        for (var element : model.getAsJsonArray("elements")) {
            var obj = element.getAsJsonObject();
            if (!"level".equals(obj.get("name").getAsString())) continue;
            assertEquals(-0.01F, obj.getAsJsonArray("from").get(2).getAsFloat(), 0.0001F,
                    "the level face must sit 0.01 ahead of the body face on z");
            var north = obj.getAsJsonObject("faces").getAsJsonObject("north");
            assertEquals("#base", north.get("texture").getAsString());
            var uv = north.getAsJsonArray("uv");
            assertEquals(0, uv.get(0).getAsInt());
            assertEquals(8, uv.get(1).getAsInt());
            assertEquals(6, uv.get(2).getAsInt());
            assertEquals(10, uv.get(3).getAsInt());
            return;
        }
        fail("the infinite cell model has no level element reading the housing band");
    }

    @Test
    void shippedJarCarriesTheRecipeModelsAndArtwork() throws Exception {
        var jarPath = Path.of(System.getProperty("neoecoprototype.test.jar"));
        try (var jar = new ZipFile(jarPath.toFile())) {
            for (String name : new String[]{
                    "data/neoecoprototype/recipe/large_integrated_working_station/eco_infinite_cryotheum_solution_cell.json",
                    "assets/neoecoprototype/models/item/eco_infinite_cryotheum_solution_cell.json",
                    "assets/neoecoprototype/models/block/cell/storage_cell_l1_cryotheum_infinite.json",
                    "assets/neoecoprototype/textures/item/eco_cells/cryotheum_infinite_cell.png",
                    "assets/neoecoprototype/textures/item/eco_cells/cell_status_light.png",
                    "assets/neoecoprototype/textures/block/storage_recolor/drive/cryotheum_infinite_cell_housing.png"}) {
                assertNotNullEntry(jar, name);
            }
            for (String lang : new String[]{"en_us", "zh_cn"}) {
                String json = new String(jar.getInputStream(jar.getEntry(
                        "assets/neoecoprototype/lang/" + lang + ".json")).readAllBytes());
                assertTrue(json.contains("\"item.neoecoprototype.eco_infinite_cryotheum_solution_cell\""),
                        lang + " is missing the matrix display name");
            }
        }
    }

    private static void assertNotNullEntry(ZipFile jar, String name) {
        assertTrue(jar.getEntry(name) != null, "jar is missing " + name);
    }
}
