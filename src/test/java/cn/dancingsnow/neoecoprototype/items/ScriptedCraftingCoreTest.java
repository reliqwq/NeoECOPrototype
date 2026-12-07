package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingCores;
import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingTier;
import cn.dancingsnow.neoecoprototype.api.SimplifyCraftingTier;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Script crafting cores are eco block classes with a script tier, registered in a table our L1 calculator
 * reads so a script-made worker or parallel core stands in a CPU. Three ways this can silently break: the
 * tier stops carrying the two parallel numbers the cluster actually sums, the calculator stops asking the
 * registry, or the builder loses the asset override and the block turns purple-black.
 */
final class ScriptedCraftingCoreTest {

    private static final String BUILDER =
            "src/main/java/cn/dancingsnow/neoecoprototype/integration/kubejs/CraftingCoreBuilder.java";
    private static final String CALCULATOR =
            "src/main/java/cn/dancingsnow/neoecoprototype/multiblock/calculator/"
                    + "SimplifyCraftingClusterCalculator.java";

    @Test
    void tierCarriesTheTwoNumbersTheClusterSums() {
        var tier = new ScriptedCraftingTier(
                cn.dancingsnow.neoecoprototype.NeoECOPrototype.id("probe"),
                SimplifyCraftingTier.L1, 40, 88, 3.5);
        assertEquals(40, tier.getCrafterParallel());
        assertEquals(88, tier.getOverclockedCrafterParallel());
        assertEquals(3.5, tier.getComponentIdlePower());
        assertEquals(SimplifyCraftingTier.L1.getTier(), tier.getTier());
        // Everything else is the anchor so the core still reads as L1 in the panel.
        assertEquals(SimplifyCraftingTier.L1.getCPUThreads(), tier.getCPUThreads());
    }

    @Test
    void registrySeparatesWorkersFromParallelCores() {
        // No script blocks in a JUnit run, so both questions must answer false rather than guess.
        assertFalse(ScriptedCraftingCores.is(null, ScriptedCraftingCores.Kind.WORKER));
        assertFalse(ScriptedCraftingCores.is(null, ScriptedCraftingCores.Kind.PARALLEL));
    }

    @Test
    void calculatorAsksTheRegistryForBothCoreKinds() throws IOException {
        String calc = Files.readString(Path.of(CALCULATOR));
        assertTrue(calc.contains("ScriptedCraftingCores.is"),
                "the L1 calculator stopped recognising script-made crafting cores");
        assertTrue(calc.contains("Kind.WORKER"), "the worker predicate lost its script branch");
        assertTrue(calc.contains("Kind.PARALLEL"), "the parallel-core predicate lost its script branch");
        String builder = Files.readString(Path.of(BUILDER));
        assertTrue(builder.contains("generateAssets(KubeAssetGenerator generator)"),
                "script crafting cores would render as purple boxes without the asset override");
        assertTrue(builder.contains("ScriptedCraftingCores.register"),
                "the builder stopped registering its blocks for the calculator");
    }
}
