package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity;
import cn.dancingsnow.neoecoprototype.items.MigrationManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
 * Version lock: NeoForge 21.1.251, eco 21.3.0. ECOComputationDriveBlockEntity.updateState(boolean)
 * writes formedState and tier after its superclass call. Remove this mixin when eco keeps migrating drives
 * logically detached without resetting those appearance fields, or when that reset moves behind a guard.
 */
@Mixin(ECOComputationDriveBlockEntity.class)
public abstract class MigrationDriveStateMixin {
    @Inject(method = "updateState", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$keepMigratingDriveAppearance(boolean updateExposed, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            ci.cancel();
        }
    }
}
