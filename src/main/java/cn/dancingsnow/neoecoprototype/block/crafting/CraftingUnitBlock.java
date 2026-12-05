package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Our plain crafting unit - the L1 block a CPU is built from before any storage component is installed.
 *
 * <p>Like {@link CraftingStorage4MBlock} this is an {@link AbstractCraftingUnitBlock} over AE2's
 * {@link CraftingBlockEntity}, so the CPU calculator accepts it as a member. It contributes zero bytes
 * and sixteen co-processor threads; installing a 4M component (handled by {@code CraftingUnit4MInstallMixin})
 * turns it into the 4M storage, and shift-right-click on that storage turns it back into this block.</p>
 */
public final class CraftingUnitBlock extends AbstractCraftingUnitBlock<CraftingBlockEntity> {
    public CraftingUnitBlock(BlockBehaviour.Properties properties, CraftingUnitType type) {
        super(properties, type);
    }
}
