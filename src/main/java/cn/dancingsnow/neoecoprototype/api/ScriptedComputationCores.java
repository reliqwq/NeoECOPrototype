package cn.dancingsnow.neoecoprototype.api;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The computation cores a KubeJS startup script created, keyed by the script item id.
 *
 * <p>eco's calculator accepts a core by its block class, but the addon's L1 calculator and the upgrade
 * card both name the built-in block instances. A script-made core is a new block instance of the same
 * class, so those two sites ask here whether the block is one of ours. The registry lives in {@code api/}
 * and the KubeJS builder only writes into it - no calculator or upgrade-card code needs a KubeJS class.</p>
 *
 * <p>Keys are resource locations, never world or level objects, so the table survives across hooks and a
 * startup reload that re-registers the same id gets the same answer.</p>
 */
public final class ScriptedComputationCores {
    public enum Kind {
        THREADING, PARALLEL, COOLING
    }

    private record Entry(ResourceLocation id, Kind kind, Block block) { }

    private static final Map<ResourceLocation, Entry> BY_ID = new LinkedHashMap<>();

    private ScriptedComputationCores() {
    }

    public static void register(ResourceLocation id, Kind kind, Block block) {
        Entry previous = BY_ID.put(id, new Entry(id, kind, block));
        if (previous != null && previous.block() != block) {
            throw new IllegalStateException("Script core " + id + " was registered twice with different blocks");
        }
    }

    public static @Nullable Kind kindOf(Block block) {
        for (Entry entry : BY_ID.values()) {
            if (entry.block() == block) {
                return entry.kind();
            }
        }
        return null;
    }

    public static boolean is(Block block, Kind kind) {
        return kindOf(block) == kind;
    }

    /** Every script-made block of one kind, for the upgrade card's off-table acceptance set. */
    public static Set<Block> blocksOf(Kind kind) {
        Set<Block> blocks = new java.util.LinkedHashSet<>();
        for (Entry entry : BY_ID.values()) {
            if (entry.kind() == kind) {
                blocks.add(entry.block());
            }
        }
        return Collections.unmodifiableSet(blocks);
    }

    public static boolean any() {
        return !BY_ID.isEmpty();
    }
}
