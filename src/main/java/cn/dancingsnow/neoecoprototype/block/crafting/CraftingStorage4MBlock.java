package cn.dancingsnow.neoecoprototype.block.crafting;

import appeng.block.crafting.AbstractCraftingUnitBlock;
import appeng.blockentity.crafting.CraftingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A 4M crafting storage made from our L1 4M storage component.
 *
 * <p>The shape is AE2's own - an {@link AbstractCraftingUnitBlock} over AE2's {@link CraftingBlockEntity},
 * so the CPU calculator accepts it as a member and the cluster sums {@link CraftingStorage4MType#BYTES_4M}.
 * The component is handled here rather than through AE2's {@code crafting_unit_transform} recipe: that
 * recipe's reverse path is gated to the vanilla UNIT type and its target block has to be one of AE2's own
 * definitions, neither of which a custom unit type can satisfy. Right-click with the component turns a
 * plain AE2 crafting unit into this block; shift-right-click with an empty hand turns it back and puts the
 * component in the player's hand.</p>
 */
public final class CraftingStorage4MBlock extends AbstractCraftingUnitBlock<CraftingBlockEntity> {
    public CraftingStorage4MBlock(BlockBehaviour.Properties properties, CraftingStorage4MType type) {
        super(properties, type);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && !stack.isEmpty()
                && stack.is(cn.dancingsnow.neoecoprototype.registration.ModRegistration
                        .SIMPLIFY_STORAGE_COMPONENT_4M.get())) {
            var plainUnit = appeng.core.definitions.AEBlocks.CRAFTING_UNIT.block();
            if (state.getBlock() == plainUnit) {
                if (!stack.isDamageableItem()) {
                    stack.shrink(1);
                }
                level.setBlock(pos, defaultBlockState(), 3);
                return ItemInteractionResult.SUCCESS;
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }


}
