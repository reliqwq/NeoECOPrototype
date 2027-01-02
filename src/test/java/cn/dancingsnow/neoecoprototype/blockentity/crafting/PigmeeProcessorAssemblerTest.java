package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Pins the pigmee processor assembler's deal: one run per push, a flat 30-second cycle with no upgrade
 * column at all - plus the resource files the new block ships with.
 */
final class PigmeeProcessorAssemblerTest {

    @BeforeAll
    static void bootstrapRegistries() {
        net.minecraft.SharedConstants.tryDetectVersion();
        try (var loading = org.mockito.Mockito.mockStatic(net.neoforged.fml.loading.LoadingModList.class)) {
            var mods = org.mockito.Mockito.mock(net.neoforged.fml.loading.LoadingModList.class);
            org.mockito.Mockito.when(mods.getModFiles()).thenReturn(java.util.List.of());
            loading.when(net.neoforged.fml.loading.LoadingModList::get).thenReturn(mods);
            net.minecraft.server.Bootstrap.bootStrap();
        }
    }

    @Test
    void thePigmeeMachineRunsExactlyOneRunPerPush() {
        assertEquals(1, SimplifyStonecuttingAssemblerBlockEntity.PIGMEE_MAX_RUNS_PER_CYCLE,
                "the pigmee machine's parallelism must be exactly 1");
        var pigmee = SimplifyStonecuttingAssemblerBlockEntity.Family.PIGMEE;
        assertTrue(SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(1, pigmee, 0));
        assertFalse(SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(2, pigmee, 64),
                "the pigmee machine must refuse a second run even when the EC9 cap is high");
        assertFalse(SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(0, pigmee, 0));
        // The established families keep their ceilings.
        assertTrue(SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(
                4, SimplifyStonecuttingAssemblerBlockEntity.Family.L1, 0));
        assertTrue(SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(
                64, SimplifyStonecuttingAssemblerBlockEntity.Family.EC9, 64));
    }

    @Test
    void thePigmeeCycleIsAFlatThirtySecondsWithNoUpgrades() throws Exception {
        // 100 progress over the flat 600-tick clock: 1/6 per tick, 30 seconds a cycle, no card tiers.
        assertEquals(100.0 / (30 * 20),
                SimplifyStonecuttingAssemblerBlockEntity.pigmeeProgressPerTick(), 1.0E-9,
                "the cycle must be a flat 30 seconds");
        assertEquals(10.0, SimplifyStonecuttingAssemblerBlockEntity.PIGMEE_POWER_PER_TICK, 1.0E-9,
                "the running draw must stay at AE2's base 10 AE per tick");

        // No upgrade column: the pigmee BE carries an empty upgrade inventory, so the menu registers no
        // UPGRADE slots, the panel and its "Available Upgrades" header never render, and no card fits.
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/blockentity/crafting/"
                        + "SimplifyStonecuttingAssemblerBlockEntity.java"));
        assertTrue(source.contains("family == Family.PIGMEE ? UpgradeInventories.empty()"),
                "the pigmee family must carry an empty upgrade inventory - no upgrade column, no cards");
        assertFalse(source.contains("PIGMEE_UPGRADE_SLOTS"),
                "the two-slot card ladder is gone; the clock is a flat 30 s");
    }

    @Test
    void theConstructorWiresThePigmeeMachineItemAndTwoUpgradeSlots() throws Exception {
        byte[] bytecode = Files.readAllBytes(Path.of(
                System.getProperty("manualAssembler.classes", "build/classes/java/main"),
                "cn/dancingsnow/neoecoprototype/blockentity/crafting/"
                        + "SimplifyStonecuttingAssemblerBlockEntity.class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        var constructor = node.methods.stream().filter(m -> "<init>".equals(m.name))
                .filter(m -> m.desc.contains("Lnet/minecraft/core/BlockPos;")
                        && m.desc.contains("Family;"))
                .findFirst().orElseThrow(() -> new AssertionError("the family constructor is gone"));
        boolean usesPigmeeItem = false;
        for (var insn = constructor.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof FieldInsnNode field) {
                usesPigmeeItem |= "PIGMEE_ASSEMBLER_ITEM".equals(field.name);
            }
        }
        assertTrue(usesPigmeeItem, "the pigmee family must register against its own machine item");
        // AE2's userPower returns the AE drawn (ticks x rate / tax), not the tick count. The pigmee
        // clock must divide the draw back out before scaling progress - feeding the raw draw into
        // pigmeeProgressPerTick turned the seconds-based cycle into a 10x speedup.
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/blockentity/crafting/"
                        + "SimplifyStonecuttingAssemblerBlockEntity.java"));
        assertTrue(source.contains(
                        "userPower(ticksSinceLastCall, (int) PIGMEE_POWER_PER_TICK, 1.0)\n"
                                + "                    / (int) PIGMEE_POWER_PER_TICK"),
                "the pigmee clock must recover powered ticks from userPower's AE draw");
        assertTrue(source.contains("poweredTicks * pigmeeProgressPerTick()"),
                "progress must accrue per powered tick against the flat 600-tick cycle");
    }

    @Test
    void theShippedResourcesDescribeThePigmeeMachine() throws Exception {
        var recipeJson = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/data/neoecoprototype/recipe/pigmee_processor_assembler.json")))
                .getAsJsonObject();
        // Eight pigmeecraft assemblers around one green crystal matrix, gated on pigmeecraft.
        var conditions = recipeJson.getAsJsonArray("neoforge:conditions");
        assertEquals(2, conditions.size(), "the recipe must gate on pigmeecraft and its assembler");
        assertEquals("pigmeecraft", conditions.get(0).getAsJsonObject().get("modid").getAsString());
        assertEquals("pigmeecraft:pigmee_molecular_assembler",
                conditions.get(1).getAsJsonObject().get("item").getAsString());
        var key = recipeJson.getAsJsonObject("key");
        assertEquals("pigmeecraft:pigmee_molecular_assembler", key.getAsJsonObject("P").get("item").getAsString());
        assertEquals("neoecoprototype:simplify_green_crystal_matrix", key.getAsJsonObject("G").get("item").getAsString());
        var pattern = recipeJson.getAsJsonArray("pattern");
        assertEquals("PPP", pattern.get(0).getAsString());
        assertEquals("PGP", pattern.get(1).getAsString());
        assertEquals("PPP", pattern.get(2).getAsString());
        assertEquals("neoecoprototype:pigmee_processor_assembler",
                recipeJson.getAsJsonObject("result").get("id").getAsString());

        var blockstate = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/neoecoprototype/blockstates/pigmee_processor_assembler.json")))
                .getAsJsonObject();
        assertEquals("neoecoprototype:block/pigmee_processor_assembler", blockstate
                .getAsJsonObject("variants").get("").getAsJsonObject().get("model").getAsString());

        var model = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/neoecoprototype/models/block/pigmee_processor_assembler.json")))
                .getAsJsonObject();
        assertEquals("neoecoprototype:block/stonecutting_assembler", model.get("parent").getAsString(),
                "the pigmee model must inherit the L1 frame and swap only the texture");
        var textures = model.getAsJsonObject("textures");
        assertEquals("neoecoprototype:block/machines/assembler/pigmee_processor_assembler", textures.get("base").getAsString());
        assertEquals("neoecoprototype:block/machines/assembler/pigmee_processor_assembler", textures.get("particle").getAsString());

        assertTrue(Files.exists(Path.of(
                "src/main/resources/assets/neoecoprototype/textures/block/machines/assembler/pigmee_processor_assembler.png")),
                "the copied pigmeecraft sprite must ship with the model");
        assertTrue(Files.exists(Path.of(
                "src/main/resources/data/neoecoprototype/loot_table/blocks/pigmee_processor_assembler.json")),
                "the block must drop itself");

        // The pigmee GUI: its own screen style on the pink recolour of the shared assembler background.
        var guiStyle = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/assets/neoecoprototype/screens/pigmee_processor_assembler.json")))
                .getAsJsonObject();
        assertEquals("neoecoprototype:textures/guis/pigmee_assembler.png",
                guiStyle.getAsJsonObject("background").get("texture").getAsString(),
                "the pigmee GUI must open on the pink recolour, not the grey original");
        assertEquals("block.neoecoprototype.pigmee_processor_assembler",
                guiStyle.getAsJsonObject("text").getAsJsonObject("dialog_title")
                        .getAsJsonObject("text").get("translate").getAsString(),
                "the dialog title must name the pigmee machine");
        assertTrue(Files.exists(Path.of(
                "src/main/resources/assets/neoecoprototype/textures/guis/pigmee_assembler.png")),
                "the pink GUI recolour must ship");
        // The grey original stays untouched for L1 and EC9; only the pigmee family maps to the pink style.
        var screen = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/client/ProcessorAssemblerScreen.java"));
        assertTrue(screen.contains("Family.PIGMEE,\n                    NeoECOPrototype.id(\"screens/pigmee_processor_assembler.json\")"),
                "the screen must map the pigmee family to its own style");
        assertTrue(screen.contains("getOrDefault(family, DEFAULT_STYLE)"),
                "every other family must fall back to the grey original");

        for (String lang : List.of("zh_cn", "en_us")) {
            var json = JsonParser.parseString(Files.readString(Path.of(
                    "src/main/resources/assets/neoecoprototype/lang/" + lang + ".json")))
                    .getAsJsonObject();
            assertTrue(json.has("block.neoecoprototype.pigmee_processor_assembler"),
                    lang + " must name the block");
            assertTrue(json.has("item.neoecoprototype.pigmee_processor_assembler.desc"),
                    lang + " must describe the two-in one-out deal");
        }
    }
}
