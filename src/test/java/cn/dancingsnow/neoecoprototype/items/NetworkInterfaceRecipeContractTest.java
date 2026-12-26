package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

final class NetworkInterfaceRecipeContractTest {

    private static final Path RECIPES = Path.of("src/main/resources/data/neoecoprototype/recipe");
    private static final Path LANG_DIR = Path.of("src/main/resources/assets/neoecoprototype/lang");

    @Test
    void networkInterfacesCostTheirPlainInterfacePoweredInterfaceAndTerminal() throws Exception {
        for (String sys : new String[] {"storage", "computation", "crafting"}) {
            String id = "simplify_" + sys + "_network_interface";
            JsonObject recipe = JsonParser.parseString(
                    Files.readString(RECIPES.resolve(id + ".json"))).getAsJsonObject();
            assertEquals("minecraft:crafting_shapeless", recipe.get("type").getAsString());
            Set<String> inputs = new HashSet<>();
            recipe.getAsJsonArray("ingredients").forEach(e ->
                    inputs.add(e.getAsJsonObject().get("item").getAsString()));
            assertEquals(Set.of("neoecoprototype:simplify_" + sys + "_interface",
                    "ae2:terminal", "neoecoprototype:simplify_powered_me_interface"), inputs, id);
            assertEquals("neoecoprototype:" + id,
                    recipe.getAsJsonObject("result").get("id").getAsString());
        }
    }

    @Test
    void plainInterfacesExplainCommunicationInterfaceCraftOnTooltip() throws Exception {
        String handler = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/tooltip/SimplifyTooltipHandler.java"));
        for (String sys : new String[] {"storage", "computation", "crafting"}) {
            String key = "item.neoecoprototype.simplify_" + sys + "_interface.desc";
            String constName = sys.toUpperCase(java.util.Locale.ROOT) + "_INTERFACE_KEY";
            assertTrue(handler.contains(key), "handler missing key " + key);
            assertTrue(handler.contains("stack.is(ModRegistration.SIMPLIFY_"
                    + sys.toUpperCase(java.util.Locale.ROOT) + "_INTERFACE_ITEM.get())")
                    && handler.contains("return " + constName + ";"), "handler missing branch for " + sys);

            for (String lang : new String[] {"zh_cn", "en_us"}) {
                JsonObject json = JsonParser.parseString(
                        Files.readString(LANG_DIR.resolve(lang + ".json"))).getAsJsonObject();
                assertNotNull(json.get(key), lang + " missing " + key);
                String value = json.get(key).getAsString();
                assertTrue(value.contains(json.get("block.neoecoprototype.simplify_"
                        + sys + "_network_interface").getAsString()), key + " omits target name: " + value);
                assertTrue(value.contains(json.get("block.neoecoprototype.simplify_powered_me_interface")
                        .getAsString()), key + " omits powered interface: " + value);
            }
        }
    }
}
