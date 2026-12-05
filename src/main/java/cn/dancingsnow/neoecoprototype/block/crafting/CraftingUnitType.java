package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/**
 * Our plain crafting unit: a legal CPU member with no bytes and sixteen AE2 co-processor threads. It exists
 * so a CPU can be built entirely from our own blocks before any component is installed; a 4M component turns
 * it into a {@link CraftingStorage4MType}. The item resolves late because the block is registered before the
 * item.
 *
 * <p>The thread count is AE2's per-block hard limit of 16. Together with the 4M storage's 16 threads, one
 * plain unit plus one 4M storage forms a 32 co-processor CPU without any custom thread bypass.</p>
 */
public record CraftingUnitType(Supplier<Item> item) implements ICraftingUnitType {
    @Override
    public long getStorageBytes() {
        return 0;
    }

    @Override
    public int getAcceleratorThreads() {
        return 16;
    }

    @Override
    public Item getItemFromType() {
        return item.get();
    }
}
