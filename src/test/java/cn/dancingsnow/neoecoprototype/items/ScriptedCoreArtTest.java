package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

/**
 * Script cores reuse the real computation-core art. KubeJS's default asset generation would give a script
 * block its own cube model with no texture - the purple-black box players report. The builder now overrides
 * generateAssets to point at the models eco and our L1 core already ship. Two ways that can silently break:
 * the tier/kind switch stops naming a tier that has art, or an upstream jar renames a model file. This checks
 * the source contract and that every named model is a real entry in the jars on this project's classpath.
 */
final class ScriptedCoreArtTest {

    private static final Path BUILDER = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/integration/kubejs/ComputationCoreBuilder.java");
    private static final Path ECO_JAR = Path.of("neoecobeta/neoecoae-21.3.1-beta4.jar");
    private static final String OUR_ASSETS = "src/main/resources/assets/neoecoprototype/";
    private static final List<String> TIERS = List.of("l1", "l4", "l6", "l9");

    @Test
    void builderOverridesAssetGeneration() throws IOException {
        String source = Files.readString(BUILDER);
        assertTrue(source.contains("generateAssets(KubeAssetGenerator generator)"),
                "the script-core builder lost its generateAssets override - KubeJS will emit a blank cube");
        assertTrue(source.contains("generator.blockState(id"),
                "the builder no longer writes a blockstate for the script block");
        assertTrue(source.contains("generator.itemModel("),
                "the builder no longer writes an item model for the script block");
    }

    @Test
    void everyTierAndKindNamesArtThatShips() throws IOException {
        try (ZipFile eco = new ZipFile(ECO_JAR.toFile())) {
            for (String tier : TIERS) {
                boolean ours = tier.equals("l1");
                String ns = ours ? "neoecoprototype" : "neoecoae";
                // threading + parallel share the computation_core folder; the controller has its own.
                for (String base : List.of("threading_core_", "parallel_core_")) {
                    String model = ns + ":models/block/computation_core/" + base + tier;
                    assertExists(ours, eco, model, tier + " " + base);
                    assertExists(ours, eco, model + "_formed", tier + " " + base + " formed");
                }
                String controller = ns + ":models/block/computation_cooling_controller/controller_" + tier;
                assertExists(ours, eco, controller + "_off", tier + " controller off");
                assertExists(ours, eco, controller + "_formed", tier + " controller formed");
                assertExists(ours, eco, controller + "_formed_mirrored", tier + " controller mirrored");
            }
            // eco's threading core also has a working model, which our generated blockstate names.
            for (String tier : List.of("l4", "l6", "l9")) {
                assertExists(false, eco, "neoecoae:models/block/computation_core/threading_core_"
                        + tier + "_working", tier + " threading working");
            }
        }
    }

    private static void assertExists(boolean ours, ZipFile eco, String namespacedPath, String what) {
        String path = namespacedPath.substring(namespacedPath.indexOf(':') + 1) + ".json";
        boolean present = ours ? Files.exists(Path.of(OUR_ASSETS, path))
                : eco.getEntry("assets/neoecoae/" + path) != null;
        assertTrue(present, what + " has no model at " + path);
    }
}
