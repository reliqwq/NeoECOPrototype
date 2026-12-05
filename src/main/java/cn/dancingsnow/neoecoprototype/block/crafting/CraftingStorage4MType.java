package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/**
 * What our 4M crafting storage contributes to a CPU: the bytes, sixteen AE2 co-processor threads, and the
 * item AE2 returns when the block is asked what it is. Same shape as {@link DollCraftingUnitType} - the item
 * resolves late because the block is registered before the item is.
 *
 * <p>The byte count is {@code 1L << 22}, the same arithmetic the 4M storage matrices use. A CPU may hold
 * several of these; AE2 sums the bytes and threads of every member block entity at formation time. The
 * thread count sits at AE2's per-block hard limit of 16; the paired plain unit supplies the other half of a
 * 32 co-processor two-block CPU.</p>
 */
public record CraftingStorage4MType(Supplier<Item> item) implements ICraftingUnitType {
    public static final long BYTES_4M = 1L << 22;

    @Override
    public long getStorageBytes() {
        return BYTES_4M;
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
