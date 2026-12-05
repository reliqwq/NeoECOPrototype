package cn.dancingsnow.neoecoprototype.mixin;

/*
 * Version lock: NeoForge 21.1.251, AE2 19.2.17. Checked against that jar on 2026-12-04:
 * AbstractCraftingUnitBlock.useItemOn(ItemStack,BlockState,Level,BlockPos,Player,InteractionHand,
 * BlockHitResult) forwards to upgrade(...) and falls back to AEBaseEntityBlock on false. This inject
 * binds to that HEAD and cancels when the held item is our 4M component and the block is a plain unit.
 * Remove this mixin when AE2 exposes a public hook for installing a custom unit type into a plain unit.
 */

import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Let a 4M storage component turn a plain crafting unit into our 4M crafting storage, and reverse it.
 *
 * <p>AE2's own installations go through the {@code crafting_unit_transform} recipe and only target AE2's
 * own block definitions. Our unit type needs custom blocks, so this hook handles just that one item on
 * either a plain AE2 unit or our own L1 unit, and turns the storage back into our own unit on shift-click.
 * The whole cycle stays in our namespace once the player starts from our block.</p>
 */
@Mixin(appeng.block.crafting.AbstractCraftingUnitBlock.class)
public abstract class CraftingUnit4MInstallMixin {
    @Inject(method = "useItemOn(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/block/state/"
            + "BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;"
            + "Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/ItemInteractionResult;",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$install4MStorage(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                  Player player, InteractionHand hand, BlockHitResult hit,
                                                  CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (level.isClientSide) {
            return;
        }
        if (stack.isEmpty()) {
            // Shift + empty hand on our storage: return the component and put the plain unit back. Doing
            // this here as well as in the block's useWithoutItem covers both MC entry points - a direct
            // useItemOn(EMPTY) call and the normal no-item path - without depending on which one fires.
            if (player.isShiftKeyDown()
                    && state.getBlock() == ModRegistration.CRAFTING_STORAGE_4M_BLOCK.get()) {
                level.setBlock(pos, ModRegistration.CRAFTING_UNIT_BLOCK.get().defaultBlockState(), 3);
                player.getInventory().placeItemBackInInventory(
                        new ItemStack(ModRegistration.SIMPLIFY_STORAGE_COMPONENT_4M.get()));
                cir.setReturnValue(ItemInteractionResult.SUCCESS);
            }
            return;
        }
        if (!stack.is(ModRegistration.SIMPLIFY_STORAGE_COMPONENT_4M.get())) {
            return;
        }
        if (state.getBlock() != ModRegistration.CRAFTING_UNIT_BLOCK.get()
                && state.getBlock() != appeng.core.definitions.AEBlocks.CRAFTING_UNIT.block()) {
            return;
        }
        stack.shrink(1);
        level.setBlock(pos, ModRegistration.CRAFTING_STORAGE_4M_BLOCK.get().defaultBlockState(), 3);
        cir.setReturnValue(ItemInteractionResult.SUCCESS);
    }
}
