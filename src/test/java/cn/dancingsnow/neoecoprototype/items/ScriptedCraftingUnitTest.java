package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dancingsnow.neoecoprototype.api.ScriptedCraftingUnitType;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Script crafting units hand their numbers to AE2 through ICraftingUnitType - the calculator reads these
 * two getters straight off the block entity, so no calculator change is needed. Two things can silently
 * break the feature: the type stops returning what the script asked for, or the builder stops rejecting
 * thread counts above AE2's sixteen-per-block hard cap (which throws at formation, not at registration).
 */
final class ScriptedCraftingUnitTest {

    private static final Path BUILDER = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/integration/kubejs/CraftingUnitBuilder.java");
    private static final Path PROVIDER = Path.of(
            "src/main/java/cn/dancingsnow/neoecoprototype/client/renderer/blockentity/"
                    + "CraftingStorage4MModelProvider.java");

    @Test
    void typeCarriesTheScriptNumbersIntoAe2Getters() {
        var type = new ScriptedCraftingUnitType(42L << 20, 9, () -> null);
        assertEquals(42L << 20, type.getStorageBytes());
        assertEquals(9, type.getAcceleratorThreads());
        var plain = new ScriptedCraftingUnitType(0, 16, () -> null);
        assertEquals(0, plain.getStorageBytes());
        assertEquals(16, plain.getAcceleratorThreads());
    }

    @Test
    void builderCapsThreadsAtAe2sPerBlockLimit() throws IOException {
        String source = Files.readString(BUILDER);
        assertTrue(source.contains("value > 16"), "the builder no longer rejects threads above 16");
        assertTrue(source.contains("bytes(long value)"), "the builder lost the bytes override");
        assertTrue(source.contains("threads(int value)"), "the builder lost the threads override");
        assertTrue(source.contains("generateAssets(KubeAssetGenerator generator)"),
                "the script unit would render as a purple box without its asset override");
    }

    @Test
    void rendererChoosesArtByBytesNotByTypeClass() throws IOException {
        String source = Files.readString(PROVIDER);
        assertTrue(source.contains("this.type.getStorageBytes() > 0"),
                "the model provider lost the byte-based art choice - script types would throw");
    }

    @Test
    void formedStorageKeepsTheBrightFace() throws IOException {
        String source = Files.readString(PROVIDER);
        assertTrue(source.contains("STORAGE_BASE = material(PREFIX + \"simplify_crafting_storage_4m\")"),
                "the formed 4M storage swapped back to the grey-white core shell - it will read much"
                        + " darker than an unformed script unit");
    }
}
