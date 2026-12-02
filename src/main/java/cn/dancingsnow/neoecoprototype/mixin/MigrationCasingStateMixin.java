package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoae.blocks.entity.ECOMachineCasingBlockEntity;
import cn.dancingsnow.neoecoprototype.items.MigrationManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
 * Version lock: NeoForge 21.1.251, eco 21.3.0. ECOMachineCasingBlockEntity declares updateState(boolean)
 * and makes casings visible when their cluster is null. Remove this mixin when eco preserves casing visibility
 * while a multiblock is deliberately detached for a staged replacement.
 */
@Mixin(ECOMachineCasingBlockEntity.class)
public abstract class MigrationCasingStateMixin {
    @Inject(method = "updateState", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$keepMigratingCasingVisibility(boolean updateExposed, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            ci.cancel();
        }
    }
}
