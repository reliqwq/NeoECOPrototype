package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoae.multiblock.placement.MultiBlockBuildController;
import cn.dancingsnow.neoecoprototype.items.MigrationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
 * Version lock: NeoForge 21.1.251, eco 21.3.0. All four targets declare tick(Level, BlockPos, BlockState)
 * and updateState(boolean). Remove this mixin when a delayed migration no longer pauses processing or when
 * eco keeps every host appearance property stable until the final cluster rebuild.
 */
@Mixin(targets = {
        "cn.dancingsnow.neoecoae.blocks.entity.storage.ECOStorageSystemBlockEntity",
        "cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationSystemBlockEntity",
        "cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingSystemBlockEntity",
        "cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyCraftingSystemBlockEntity"
})
public abstract class MigrationHostTickMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$pauseDuringMigration(Level level, BlockPos pos, BlockState state,
                                                       CallbackInfo ci) {
        if (MigrationManager.isMigrating(level, pos)) {
            if (this instanceof MultiBlockBuildController.Host host) {
                host.setBuildInProgress(true);
            }
            ci.cancel();
        }
    }

    @Inject(method = "updateState", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$freezeAppearanceDuringMigration(boolean updateExposed, CallbackInfo ci) {
        var entity = (net.minecraft.world.level.block.entity.BlockEntity) (Object) this;
        if (MigrationManager.isMigrating(entity.getLevel(), entity.getBlockPos())) {
            ci.cancel();
        }
    }
}
