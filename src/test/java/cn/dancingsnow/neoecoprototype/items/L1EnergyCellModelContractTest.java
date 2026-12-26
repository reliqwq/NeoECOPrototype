package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

final class L1EnergyCellModelContractTest {

    private static final Path ASSETS = Path.of("src/main/resources/assets/neoecoprototype");
    private static final Path TEXTURES = ASSETS.resolve("textures/block/storage_recolor");

    @Test
    void fourSidesShareReadoutAndGlowAndCapsUseCasing() throws Exception {
        JsonObject blockstate = read(ASSETS.resolve("blockstates/l1_energy_cell.json"));
        JsonObject variants = blockstate.getAsJsonObject("variants");
        assertEquals(5, variants.size(), "l1_energy_cell blockstate must map exactly level=0..4");

        JsonObject base = read(ASSETS.resolve("models/block/l1_energy_cell/cell_base.json"));
        var cubeFaces = base.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
        for (String side : new String[] {"north", "east", "south", "west"}) {
            assertEquals("#north", cubeFaces.getAsJsonObject(side).get("texture").getAsString(),
                    "four side faces must all use #north");
        }
        JsonObject baseTextures = base.getAsJsonObject("textures");
        assertEquals("#top", cubeFaces.getAsJsonObject("up").get("texture").getAsString());
        assertEquals("#bottom", cubeFaces.getAsJsonObject("down").get("texture").getAsString());
        assertEquals("neoecoprototype:block/l1_energy_cell/top",
                baseTextures.get("top").getAsString());
        assertEquals("neoecoprototype:block/storage_recolor/casing_back",
                baseTextures.get("bottom").getAsString());

        boolean[] litSides = new boolean[4];
        String[] dirs = {"north", "east", "south", "west"};
        var elements = base.getAsJsonArray("elements");
        for (int i = 1; i < elements.size(); i++) {
            JsonObject el = elements.get(i).getAsJsonObject();
            assertFalse(el.get("shade").getAsBoolean(), "light plane must be shade:false");
            JsonObject face = el.getAsJsonObject("faces");
            assertEquals(1, face.size());
            for (int d = 0; d < 4; d++) {
                if (face.has(dirs[d])) {
                    assertEquals("#light", face.getAsJsonObject(dirs[d]).get("texture").getAsString());
                    litSides[d] = true;
                }
            }
        }
        for (int d = 0; d < 4; d++) {
            assertTrue(litSides[d], "missing glow plane for " + dirs[d]);
        }

        for (int level = 0; level < 5; level++) {
            JsonObject model = read(ASSETS.resolve("models/block/l1_energy_cell/cell_" + level + ".json"));
            JsonObject tex = model.getAsJsonObject("textures");
            assertEquals("neoecoprototype:block/storage_recolor/energy_cell/cell_north_" + level,
                    tex.get("north").getAsString());
            assertEquals("neoecoprototype:block/storage_recolor/energy_cell/cell_north_light_" + level,
                    tex.get("light").getAsString());
            assertTrue(Files.exists(TEXTURES.resolve("energy_cell/cell_north_" + level + ".png")));
            assertTrue(Files.exists(TEXTURES.resolve("energy_cell/cell_north_light_" + level + ".png")));
        }
        assertTrue(Files.exists(ASSETS.resolve("textures/block/l1_energy_cell/top.png")));
        assertTrue(Files.exists(TEXTURES.resolve("casing_back.png")));
    }

    @Test
    void recipesUseChargedCrystalAndCasingShapes() throws Exception {
        Path dir = Path.of("src/main/resources/data/neoecoprototype/recipe");
        assertFalse(Files.exists(dir.resolve("simplify_energy_cell_from_l1.json")));

        JsonObject own = read(dir.resolve("l1_energy_cell.json"));
        assertEquals("ABA", own.getAsJsonArray("pattern").get(0).getAsString());
        assertEquals("BCB", own.getAsJsonArray("pattern").get(1).getAsString());
        assertEquals("ABA", own.getAsJsonArray("pattern").get(2).getAsString());
        assertEquals("ae2:certus_quartz_crystal",
                own.getAsJsonObject("key").getAsJsonObject("A").get("item").getAsString());
        assertEquals("ae2:quartz_glass",
                own.getAsJsonObject("key").getAsJsonObject("B").get("item").getAsString());
        assertEquals("neoecoprototype:simplify_storage_casing",
                own.getAsJsonObject("key").getAsJsonObject("C").get("item").getAsString());
        assertEquals("neoecoprototype:l1_energy_cell",
                own.getAsJsonObject("result").get("id").getAsString());

        JsonObject upgrade = read(dir.resolve("simplify_energy_cell.json"));
        assertEquals("DED", upgrade.getAsJsonArray("pattern").get(0).getAsString());
        assertEquals("BRB", upgrade.getAsJsonArray("pattern").get(1).getAsString());
        assertEquals("DED", upgrade.getAsJsonArray("pattern").get(2).getAsString());
        assertEquals("ae2:charged_certus_quartz_crystal",
                upgrade.getAsJsonObject("key").getAsJsonObject("D").get("item").getAsString());
        assertEquals("neoecoprototype:l1_energy_cell",
                upgrade.getAsJsonObject("key").getAsJsonObject("E").get("item").getAsString());
        assertEquals("ae2:quartz_glass",
                upgrade.getAsJsonObject("key").getAsJsonObject("B").get("item").getAsString());
        assertEquals("minecraft:redstone_block",
                upgrade.getAsJsonObject("key").getAsJsonObject("R").get("item").getAsString());
        assertEquals("neoecoprototype:simplify_energy_cell",
                upgrade.getAsJsonObject("result").get("id").getAsString());
    }

    private static JsonObject read(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
