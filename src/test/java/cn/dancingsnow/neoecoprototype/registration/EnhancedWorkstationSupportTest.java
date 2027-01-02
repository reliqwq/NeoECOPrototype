package cn.dancingsnow.neoecoprototype.registration;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the enhanced workstation card's contract: the crystal-fixer expectation maths, the source-type
 * split that lets the base and enhanced cards coexist, and the gated upgrade recipe.
 */
final class EnhancedWorkstationSupportTest {
    private static final Path RESOURCES = Path.of("src/main/resources");

    @Test
    void fixerChanceBecomesAnExactIntegerBatch() {
        assertEquals(new EnhancedWorkstationSupport.Expectation(20, 1),
                EnhancedWorkstationSupport.expectation(500, 10000));
        assertEquals(new EnhancedWorkstationSupport.Expectation(5, 4),
                EnhancedWorkstationSupport.expectation(8000, 10000));
        assertEquals(new EnhancedWorkstationSupport.Expectation(10, 7),
                EnhancedWorkstationSupport.expectation(7000, 10000));
        assertEquals(new EnhancedWorkstationSupport.Expectation(1, 1),
                EnhancedWorkstationSupport.expectation(10000, 10000));
        assertEquals(new EnhancedWorkstationSupport.Expectation(1, 0),
                EnhancedWorkstationSupport.expectation(0, 10000));
    }

    @Test
    void awkwardChancesAreCappedInsteadOfExploding() {
        var capped = EnhancedWorkstationSupport.expectation(3333, 10000);
        assertEquals(EnhancedWorkstationSupport.MAX_EXPECTATION_RUNS, capped.runs());
        assertEquals(33, capped.outputs());
        assertEquals(100, EnhancedWorkstationSupport.expectation(9999, 10000).runs());
        assertEquals(100, EnhancedWorkstationSupport.expectation(9999, 10000).outputs());
    }

    @Test
    void enhancedAdaptersOwnOnlyExtendedAeFamilies() {
        assertEquals(Set.of(
                EnhancedWorkstationSupport.CIRCUIT_CUTTER,
                EnhancedWorkstationSupport.CRYSTAL_FIXER,
                EnhancedWorkstationSupport.CIRCUIT_CUTTER_PLUS),
                EnhancedWorkstationSupport.ADAPTER_SOURCE_TYPES);
        assertFalse(EnhancedWorkstationSupport.ADAPTER_SOURCE_TYPES.stream()
                .anyMatch(type -> "neoecoprototype".equals(type.getNamespace())),
                "the L1 assembler family stays on ProcessorAssemblyWorkstationSupport's adapter");
    }

    @Test
    void upgradeRecipeIsGatedAndConsumesTheBaseCard() throws Exception {
        Path recipe = RESOURCES.resolve("data/neoecoprototype/recipe/large_integrated_working_station/"
                + "enhanced_workstation_card.json");
        var json = JsonParser.parseString(Files.readString(recipe, StandardCharsets.UTF_8)).getAsJsonObject();
        assertEquals("neoecoae:large_integrated_working_station", json.get("type").getAsString());
        assertEquals("extendedae", json.getAsJsonArray("neoforge:conditions").get(0)
                .getAsJsonObject().get("modid").getAsString());
        assertEquals("neoecoprototype:enhanced_workstation_card",
                json.getAsJsonObject("itemOutput").get("id").getAsString());
        assertTrue(json.getAsJsonArray("inputItems").toString()
                .contains("neoecoprototype:processor_assembly_workstation_card"));
        assertTrue(json.getAsJsonArray("inputItems").toString().contains("extendedae:circuit_cutter"));
        assertTrue(json.getAsJsonArray("inputItems").toString().contains("extendedae:crystal_fixer"));
    }

    @Test
    void cardAssetsAndBothLanguageFilesAgree() throws Exception {
        assertTrue(Files.exists(RESOURCES.resolve("assets/neoecoprototype/textures/item/"
                + "enhanced_workstation_card.png")));
        assertTrue(Files.exists(RESOURCES.resolve("assets/neoecoprototype/textures/item/"
                + "enhanced_workstation_card.png.mcmeta")),
                "without .mcmeta the strip renders as one stretched static sprite");
        var model = JsonParser.parseString(Files.readString(RESOURCES.resolve(
                "assets/neoecoprototype/models/item/enhanced_workstation_card.json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
        assertEquals("neoecoprototype:item/enhanced_workstation_card",
                model.getAsJsonObject("textures").get("layer0").getAsString());
        for (String lang : new String[] {"zh_cn", "en_us"}) {
            var json = JsonParser.parseString(Files.readString(RESOURCES.resolve(
                    "assets/neoecoprototype/lang/" + lang + ".json"), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            assertTrue(json.has("item.neoecoprototype.enhanced_workstation_card"), lang);
            assertTrue(json.has("gui.neoecoprototype.workstation.module.enhanced_workstation"), lang);
            assertTrue(json.has("gui.neoecoprototype.workstation.module_short.enhanced_workstation"), lang);
        }
    }

    @Test
    void enhancedCardTextureIsAFourFrameHorizontalStrip() throws Exception {
        Path texture = RESOURCES.resolve("assets/neoecoprototype/textures/item/enhanced_workstation_card.png");
        // PNG header, then IHDR width/height (big-endian at offsets 16..23).
        byte[] png = Files.readAllBytes(texture);
        int width = ((png[16] & 255) << 24) | ((png[17] & 255) << 16)
                | ((png[18] & 255) << 8) | (png[19] & 255);
        int height = ((png[20] & 255) << 24) | ((png[21] & 255) << 16)
                | ((png[22] & 255) << 8) | (png[23] & 255);
        assertEquals(64, width, "four 16x16 frames must sit side by side");
        assertEquals(16, height, "each frame must be 16px tall");
        var animation = JsonParser.parseString(Files.readString(
                Path.of(texture + ".mcmeta"), StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("animation");
        assertNotNull(animation, "the strip needs an animation section to split into frames");
        assertEquals(5, animation.get("frametime").getAsInt(),
                "four frames at 5 ticks make a 1s loop, matching the other animated card");
    }

    @Test
    void cardAliasMixinHitsEcoCustomFromCardWithRequireOne() throws Exception {
        var node = new org.objectweb.asm.tree.ClassNode();
        try (var input = getClass().getClassLoader().getResourceAsStream(
                "cn/dancingsnow/neoecoprototype/mixin/WorkstationEnhancedCardAliasMixin.class")) {
            assertNotNull(input);
            new org.objectweb.asm.ClassReader(input).accept(node, org.objectweb.asm.Opcodes.ASM9);
        }
        var mixin = annotations(node).stream()
                .filter(a -> "Lorg/spongepowered/asm/mixin/Mixin;".equals(a.desc))
                .findFirst().orElse(null);
        assertNotNull(mixin, "the card alias bridge must declare @Mixin");
        assertTrue(mixin.values.toString().contains("ECOWorkstationModules"),
                "the bridge must target ECOWorkstationModules, got " + mixin.values);
        var hook = node.methods.stream()
                .filter(m -> "neoecoprototype$aliasEnhancedWorkstationCard".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(hook, "the alias hook is missing");
        var inject = annotations(hook).stream()
                .filter(a -> "Lorg/spongepowered/asm/mixin/injection/Inject;".equals(a.desc))
                .findFirst().orElse(null);
        assertNotNull(inject, "the alias hook must be an @Inject");
        Object methods = inject.values.get(inject.values.indexOf("method") + 1);
        assertTrue(methods instanceof java.util.List<?> list && list.contains("customFromCard"),
                "the hook must inject customFromCard, got " + methods);
        assertTrue(inject.values.contains(1), "missing customFromCard must fail at class transform time");
    }

    private static java.util.List<org.objectweb.asm.tree.AnnotationNode> annotations(
            org.objectweb.asm.tree.ClassNode node) {
        return annotations(node.visibleAnnotations, node.invisibleAnnotations);
    }

    private static java.util.List<org.objectweb.asm.tree.AnnotationNode> annotations(
            org.objectweb.asm.tree.MethodNode method) {
        return annotations(method.visibleAnnotations, method.invisibleAnnotations);
    }

    private static java.util.List<org.objectweb.asm.tree.AnnotationNode> annotations(
            java.util.List<org.objectweb.asm.tree.AnnotationNode> visible,
            java.util.List<org.objectweb.asm.tree.AnnotationNode> invisible) {
        var all = new java.util.ArrayList<org.objectweb.asm.tree.AnnotationNode>();
        if (visible != null) all.addAll(visible);
        if (invisible != null) all.addAll(invisible);
        return all;
    }
}
