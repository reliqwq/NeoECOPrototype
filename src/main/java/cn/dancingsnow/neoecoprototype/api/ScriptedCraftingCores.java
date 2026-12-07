package cn.dancingsnow.neoecoprototype.api;

import cn.dancingsnow.neoecoae.api.IECOTier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The crafting-subsystem cores a KubeJS startup script created, keyed by the script block id.
 *
 * <p>Our L1 crafting calculator names the two built-in block instances directly (worker and parallel core).
 * A script-made core is a new block instance of the same family, so those two sites ask here whether the
 * standing block is one of ours. The registry lives in {@code api/} and the KubeJS builder only writes into
 * it - the calculator needs no KubeJS class.</p>
 */
public final class ScriptedCraftingCores {
    public enum Kind {
        WORKER, PARALLEL
    }

    private record Entry(ResourceLocation id, Kind kind, Block block) { }

    private static final Map<ResourceLocation, Entry> BY_ID = new LinkedHashMap<>();

    private ScriptedCraftingCores() {
    }

    public static void register(ResourceLocation id, Kind kind, Block block) {
        Entry previous = BY_ID.put(id, new Entry(id, kind, block));
        if (previous != null && previous.block() != block) {
            throw new IllegalStateException("Script crafting core " + id
                    + " was registered twice with different blocks");
        }
    }

    public static boolean is(Block block, Kind kind) {
        for (Entry entry : BY_ID.values()) {
            if (entry.block() == block && entry.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    public static @Nullable IECOTier tierOf(Block block) {
        // The caller only asks this for parallel cores, whose block carries its tier.
        for (Entry entry : BY_ID.values()) {
            if (entry.block() == block && entry.kind() == Kind.PARALLEL
                    && block instanceof cn.dancingsnow.neoecoae.blocks.crafting.ECOCraftingParallelCore core) {
                return core.getTier();
            }
        }
        return null;
    }
}
