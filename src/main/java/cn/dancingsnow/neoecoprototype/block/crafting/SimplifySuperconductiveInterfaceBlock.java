package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.misc.InterfaceBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.List;

/** Energized superconductive interface with an 8192 stock amount cap. */
public class SimplifySuperconductiveInterfaceBlock extends InterfaceBlock {
    public SimplifySuperconductiveInterfaceBlock() {
        super();
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return InterfacePreserveDrop.attachState(state, builder, super.getDrops(state, builder), this);
    }
}
