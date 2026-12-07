package cn.dancingsnow.neoecoprototype.api;

import appeng.block.crafting.ICraftingUnitType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/**
 * A script-defined crafting unit type. AE2's calculator reads only these two numbers off the block entity,
 * so a custom type is enough for a script block to stand in a CPU: bytes add storage, threads add
 * co-processors. AE2 caps a single block at sixteen threads and throws if a type reports more, so the
 * builder validates that number before the block is ever created.
 *
 * <p>The item resolves late through a supplier because KubeJS registers the block before its BlockItem,
 * the same order the hand-registered L1 units use.</p>
 */
public record ScriptedCraftingUnitType(long storageBytes, int acceleratorThreads, Supplier<Item> item)
        implements ICraftingUnitType {

    @Override
    public long getStorageBytes() {
        return storageBytes;
    }

    @Override
    public int getAcceleratorThreads() {
        return acceleratorThreads;
    }

    @Override
    public Item getItemFromType() {
        return item.get();
    }
}
