package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoprototype.items.MigrationManager;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
 * Version lock: NeoForge 21.1.251, eco 21.3.0. Both targets declare updateState(boolean) and write their
 * own appearance after calling NEBlockEntity.updateState - a casing shows itself when its cluster is null,
 * a drive writes formedState and tier. Their superclass injection in MigrationHostStateMixin cannot cover
 * that tail, so this HEAD cancel has to live on each target. Keep the two targets together: their bodies
 * are identical, and the single mixin is what pins "a deliberately detached part keeps its old look".
 * Remove it when eco preserves casing visibility and drive appearance while a multiblock is detached for
 * a staged replacement, or when that reset moves behind a guard the migration can set.
 */
@Mixin(targets = {
        "cn.dancingsnow.neoecoae.blocks.entity.ECOMachineCasingBlockEntity",
        "cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity"
})
public abstract class MigrationPartAppearanceMixin {
    @Inject(method = "updateState", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$keepMigratingPartAppearance(boolean updateExposed, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            ci.cancel();
        }
    }
}
