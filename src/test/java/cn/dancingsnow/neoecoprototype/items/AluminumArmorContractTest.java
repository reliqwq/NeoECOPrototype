package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/**
 * The aluminum armour set is crafted from {@code c:ingots/aluminum}; the aluminum alloy set upgrades
 * those four pieces on the smithing table with eco's {@code aluminum_alloy_upgrade_smithing_template}
 * and {@code c:ingots/aluminum_alloy}, matching how eco upgrades its aluminum tools. Each set shares
 * one material. Their sprites are vanilla iron armour geometry recoloured with tones measured from
 * eco's ingot and tool artwork; the wear layers smooth the vanilla 1px dither and interpolate
 * continuously between those same tones. The generator and palette preview live under
 * {@code 贴图工作区/铝盔甲_2026-12-30/}.
 */
final class AluminumArmorContractTest {

    private static final Path ROOT = Path.of("src/main/resources");
    private static final Path ASSETS = ROOT.resolve("assets/neoecoprototype");
    private static final Path RECIPES = ROOT.resolve("data/neoecoprototype/recipe");
    private static final String MOD = "neoecoprototype";

    private static final Map<String, Map<String, Integer>> DEFENSE = new LinkedHashMap<>();
    private static final Map<String, Integer> INGOTS = new LinkedHashMap<>();

    static {
        DEFENSE.put("aluminum", Map.of("helmet", 2, "chestplate", 6, "leggings", 5, "boots", 2));
        DEFENSE.put("aluminum_alloy", Map.of("helmet", 3, "chestplate", 7, "leggings", 6, "boots", 3));
        INGOTS.put("helmet", 5);
        INGOTS.put("chestplate", 8);
        INGOTS.put("leggings", 7);
        INGOTS.put("boots", 4);
    }

    private record SetSpec(String prefix, Set<String> tones, int[][] ramp, String tagConstant,
                           int durabilityMultiplier, double layerLow, double layerHigh) {
    }

    /** Tones measured from eco's aluminum_ingot.png / aluminum_sword.png (#3E3D4C .. #FFFFFF). */
    private static final Set<String> ALUMINUM_TONES = Set.of(
            "#3E3D4C", "#535366", "#7A7D8F", "#959BA9", "#A6AAB8",
            "#B7B9C6", "#D1D1D7", "#E2E2E5", "#F3F3F3", "#FFFFFF");
    private static final int[][] ALUMINUM_RAMP = {
            {62, 61, 76}, {83, 83, 102}, {122, 125, 143}, {149, 155, 169}, {166, 170, 184},
            {183, 185, 198}, {209, 209, 215}, {226, 226, 229}, {243, 243, 243}, {255, 255, 255}};

    /** Tones measured from eco's aluminum_alloy_ingot.png (#413F54 .. #F2F2F2). */
    private static final Set<String> ALLOY_TONES = Set.of(
            "#413F54", "#4D4D67", "#696D88", "#878FA5", "#9A9FB4",
            "#ADB0C4", "#CBCCD4", "#DEDFE3", "#F2F2F2");
    private static final int[][] ALLOY_RAMP = {
            {65, 63, 84}, {77, 77, 103}, {105, 109, 136}, {135, 143, 165}, {154, 159, 180},
            {173, 176, 196}, {203, 204, 212}, {222, 223, 227}, {242, 242, 242}};

    private static final List<SetSpec> SETS = List.of(
            new SetSpec("aluminum", ALUMINUM_TONES, ALUMINUM_RAMP,
                    "ALUMINUM_INGOTS", 15, 140.0, 250.0),
            new SetSpec("aluminum_alloy", ALLOY_TONES, ALLOY_RAMP,
                    "ALUMINUM_ALLOY_INGOTS", 30, 130.0, 242.0));

    @Test
    void spritesRecolourVanillaIronGeometryWithOnlyEcoPalettes() throws Exception {
        for (SetSpec spec : SETS) {
            for (String piece : DEFENSE.get(spec.prefix()).keySet()) {
                BufferedImage image = ImageIO.read(
                        ASSETS.resolve("textures/item/" + spec.prefix() + "_" + piece + ".png").toFile());
                assertSprite(image, 16, 16, "item/" + spec.prefix() + "_" + piece, spec.tones());
            }
            // Alpha silhouettes stay byte-for-byte the vanilla iron armour layout.
            BufferedImage outer = ImageIO.read(
                    ASSETS.resolve("textures/models/armor/" + spec.prefix() + "_layer_1.png").toFile());
            assertLayerSprite(outer, 64, 32, "models/armor/" + spec.prefix() + "_layer_1", spec);
            assertEquals(648, opaquePixels(outer),
                    spec.prefix() + " outer layer must keep the iron chest/helm/boot silhouette");
            BufferedImage inner = ImageIO.read(
                    ASSETS.resolve("textures/models/armor/" + spec.prefix() + "_layer_2.png").toFile());
            assertLayerSprite(inner, 64, 32, "models/armor/" + spec.prefix() + "_layer_2", spec);
            assertEquals(280, opaquePixels(inner),
                    spec.prefix() + " inner layer must keep the iron legging silhouette");
        }
    }

    @Test
    void aluminumRecipesSpendTheCommonIngotTag() throws Exception {
        for (var entry : INGOTS.entrySet()) {
            String piece = entry.getKey();
            var recipe = JsonParser.parseString(
                    Files.readString(RECIPES.resolve("aluminum_" + piece + ".json")))
                    .getAsJsonObject();
            assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString(), piece);
            assertEquals("equipment", recipe.get("category").getAsString(), piece);
            assertEquals("c:ingots/aluminum", recipe.getAsJsonObject("key")
                    .getAsJsonObject("X").get("tag").getAsString(), piece);
            var pattern = recipe.getAsJsonArray("pattern");
            int count = 0;
            for (var row : pattern) {
                for (char c : row.getAsString().toCharArray()) {
                    assertTrue(c == 'X' || c == ' ', piece + " has an unexpected pattern character " + c);
                    if (c == 'X') count++;
                }
            }
            assertEquals(entry.getValue(), count, piece + " spends the wrong number of ingots");
            var result = recipe.getAsJsonObject("result");
            assertEquals(MOD + ":aluminum_" + piece, result.get("id").getAsString(), piece);
            assertEquals(1, result.get("count").getAsInt(), piece);
        }
    }

    @Test
    void aluminumAlloyRecipesUpgradeAluminumPiecesOnTheSmithingTable() throws Exception {
        for (String piece : DEFENSE.get("aluminum_alloy").keySet()) {
            var recipe = JsonParser.parseString(
                    Files.readString(RECIPES.resolve("aluminum_alloy_" + piece + ".json")))
                    .getAsJsonObject();
            assertEquals("minecraft:smithing_transform", recipe.get("type").getAsString(), piece);
            assertEquals("neoecoae:aluminum_alloy_upgrade_smithing_template",
                    recipe.getAsJsonObject("template").get("item").getAsString(), piece);
            assertEquals(MOD + ":aluminum_" + piece,
                    recipe.getAsJsonObject("base").get("item").getAsString(), piece);
            assertEquals("c:ingots/aluminum_alloy",
                    recipe.getAsJsonObject("addition").get("tag").getAsString(), piece);
            var result = recipe.getAsJsonObject("result");
            assertEquals(MOD + ":aluminum_alloy_" + piece, result.get("id").getAsString(), piece);
            assertEquals(1, result.get("count").getAsInt(), piece);
        }
    }

    /** Vanilla's slot tags are static datapack lists, so third-party armour must append itself. */
    @Test
    void vanillaSlotTagsIncludeAllEightPieces() throws Exception {
        String[] slots = {"head", "chest", "leg", "foot"};
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < slots.length; i++) {
            var tag = JsonParser.parseString(Files.readString(Path.of(
                    "src/main/resources/data/minecraft/tags/item/" + slots[i] + "_armor.json")))
                    .getAsJsonObject();
            assertFalse(tag.has("replace") && tag.get("replace").getAsBoolean(),
                    slots[i] + "_armor must append to vanilla instead of replacing it");
            var values = new HashSet<String>();
            for (var value : tag.getAsJsonArray("values")) {
                values.add(value.getAsString());
            }
            for (SetSpec spec : SETS) {
                assertTrue(values.contains(MOD + ":" + spec.prefix() + "_" + pieces[i]),
                        slots[i] + "_armor is missing " + spec.prefix() + "_" + pieces[i]);
            }
        }
    }

    @Test
    void modelsAndLangCoverAllEightPiecesInBothLocales() throws Exception {
        for (SetSpec spec : SETS) {
            for (String piece : DEFENSE.get(spec.prefix()).keySet()) {
                String name = spec.prefix() + "_" + piece;
                String modelText = Files.readString(ASSETS.resolve("models/item/" + name + ".json"));
                assertFalse(modelText.contains("neoecoae:"), "models must stay in our own namespace");
                var textures = JsonParser.parseString(modelText).getAsJsonObject().getAsJsonObject("textures");
                assertEquals(MOD + ":item/" + name, textures.get("layer0").getAsString(), name);
                assertTrue(Files.exists(ASSETS.resolve("textures/item/" + name + ".png")), name);
            }
        }
        for (String locale : new String[]{"zh_cn", "en_us"}) {
            var lang = JsonParser.parseString(Files.readString(
                    ASSETS.resolve("lang/" + locale + ".json"))).getAsJsonObject();
            for (SetSpec spec : SETS) {
                for (String piece : DEFENSE.get(spec.prefix()).keySet()) {
                    String key = "item." + MOD + "." + spec.prefix() + "_" + piece;
                    assertTrue(lang.has(key), locale + " is missing " + key);
                    assertFalse(lang.get(key).getAsString().isBlank(),
                            locale + " " + key + " needs a display name");
                }
            }
        }
    }

    @Test
    void registrationBindsTwoMaterialsAndEightPiecesToTheCreativeTab() throws Exception {
        String registration = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/registration/ModRegistration.java"));
        String mod = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/NeoECOPrototype.java"));
        assertTrue(registration.contains("DeferredRegister<net.minecraft.world.item.ArmorMaterial> ARMOR_MATERIALS"),
                "armor materials need their own deferred register");
        assertTrue(mod.contains("ModRegistration.ARMOR_MATERIALS.register(modBus);"),
                "the material register must be bound to the mod bus before items");
        for (SetSpec spec : SETS) {
            String upper = spec.prefix().toUpperCase();
            assertTrue(registration.contains(upper + "_ARMOR_MATERIAL = ARMOR_MATERIALS.register(\""
                            + spec.prefix() + "\""),
                    spec.prefix() + " needs its own material");
            for (String piece : DEFENSE.get(spec.prefix()).keySet()) {
                String name = upper + "_" + piece.toUpperCase();
                assertTrue(registration.contains(name + " = ITEMS.register("),
                        spec.prefix() + " " + piece + " must register as an item");
                assertTrue(registration.contains("output.accept(" + name + ".get());"),
                        spec.prefix() + " " + piece + " must appear in the creative tab");
            }
        }
        String armor = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/items/AluminumArmor.java"));
        assertTrue(armor.contains("public static final int ENCHANTMENT_VALUE = 14;"),
                "enchantment value must match NEToolTier.ALUMINUM and ALUMINUM_ALLOY");
        assertTrue(armor.contains("Ingredient.of(spec.ingots())"),
                "repair must take each set's ingot through the common tag");
        for (SetSpec spec : SETS) {
            assertTrue(armor.contains("new SetSpec(\"" + spec.prefix() + "\", " + spec.tagConstant()
                            + ", " + spec.durabilityMultiplier() + ","),
                    spec.prefix() + " must bind its tag and durability multiplier");
        }
        assertTrue(armor.contains("spec.defense().getOrDefault(type, 0)"),
                "material must read defence from each set's own table");
        String[] sections = armor.split("private static final Map<ArmorItem.Type, Integer> ALUMINUM_ALLOY_DEFENSE");
        assertEquals(2, sections.length, "each set needs its own defence table");
        for (var entry : DEFENSE.get("aluminum").entrySet()) {
            assertTrue(sections[0].contains("ArmorItem.Type." + entry.getKey().toUpperCase()
                            + ", " + entry.getValue() + ","),
                    "aluminum " + entry.getKey() + " must have defense " + entry.getValue());
        }
        for (var entry : DEFENSE.get("aluminum_alloy").entrySet()) {
            assertTrue(sections[1].contains("ArmorItem.Type." + entry.getKey().toUpperCase()
                            + ", " + entry.getValue() + ","),
                    "aluminum alloy " + entry.getKey() + " must have defense " + entry.getValue());
        }
    }

    private static void assertSprite(BufferedImage image, int width, int height,
                                     String label, Set<String> tones) {
        assertEquals(width, image.getWidth(), label);
        assertEquals(height, image.getHeight(), label);
        assertTrue(opaquePixels(image) > 0, label + " is empty");
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                String hex = String.format("#%06X", argb & 0xFFFFFF);
                assertTrue(tones.contains(hex), label + " uses a colour outside its eco palette: " + hex);
            }
        }
    }

    /**
     * The wear layers get one alpha-aware Gaussian pass and a continuous ramp interpolation so vanilla's
     * 1px dither reads as metal instead of blotches. Plain aluminum maps the measured range softly; the
     * alloy upgrade stretches that range and lifts the bright tail so its top eco tone shows up as a
     * distinct highlight. No new hue family: every colour still lies on a line segment between two
     * neighbouring tones of that set's eco palette.
     */
    private static void assertLayerSprite(BufferedImage image, int width, int height,
                                          String label, SetSpec spec) {
        assertEquals(width, image.getWidth(), label);
        assertEquals(height, image.getHeight(), label);
        assertTrue(opaquePixels(image) > 0, label + " is empty");
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) == 0) continue;
                int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
                assertTrue(onEcoRamp(r, g, b, spec), label + " uses a colour off its eco ramp: "
                        + String.format("#%02X%02X%02X", r, g, b));
            }
        }
    }

    private static boolean onEcoRamp(int r, int g, int b, SetSpec spec) {
        double lum = 0.299 * r + 0.587 * g + 0.114 * b;
        if (lum < spec.layerLow() - 1.0 || lum > spec.layerHigh() + 1.0) {
            return false;
        }
        int[] previous = null;
        double previousLum = 0.0;
        for (int[] tone : spec.ramp()) {
            double toneLum = luminance(tone);
            if (previous != null && previousLum <= lum && lum <= toneLum) {
                double t = (lum - previousLum) / (toneLum - previousLum);
                return Math.abs(r - interpolated(previous[0], tone[0], t)) <= 1
                        && Math.abs(g - interpolated(previous[1], tone[1], t)) <= 1
                        && Math.abs(b - interpolated(previous[2], tone[2], t)) <= 1;
            }
            previous = tone;
            previousLum = toneLum;
        }
        return false;
    }

    private static int interpolated(int a, int b, double t) {
        return (int) Math.round(a + (b - a) * t);
    }

    private static double luminance(int[] rgb) {
        return 0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2];
    }

    private static int opaquePixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) != 0) count++;
            }
        }
        return count;
    }
}
