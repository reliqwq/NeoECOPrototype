package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.misc.InterfaceBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.List;

/** L1 powered ME interface with the normal AE2 interface GUI and logic. */
public class SimplifyPoweredMEInterfaceBlock extends InterfaceBlock {
    public SimplifyPoweredMEInterfaceBlock() {
        super();
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return InterfacePreserveDrop.attachState(state, builder, super.getDrops(state, builder), this);
    }
}
