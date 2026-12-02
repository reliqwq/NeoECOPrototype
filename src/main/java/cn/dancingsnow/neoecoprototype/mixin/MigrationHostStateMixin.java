package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationTransmitterBlockEntity;
import cn.dancingsnow.neoecoae.multiblock.cluster.NECluster;
import cn.dancingsnow.neoecoprototype.items.MigrationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/*
 * Version lock: NeoForge 21.1.251, eco 21.3.0. NEBlockEntity declares updateMultiBlock(BlockPos),
 * updateCluster(NECluster), setFormed(boolean) and updateState(boolean); updateCluster writes formed directly.
 * Remove this mixin when eco keeps migrating parts logically detached while preserving their displayed formed
 * block state and skips neighbor recalculation until the final rebuild.
 */
@Mixin(NEBlockEntity.class)
public abstract class MigrationHostStateMixin {
    @Shadow
    protected boolean formed;
    @Shadow
    protected NECluster<?> cluster;

    @Inject(method = "updateMultiBlock", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$skipMigratingNeighborRecalculation(BlockPos from, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            ci.cancel();
        }
    }

    @Inject(method = "setFormed", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$keepMigratingHostUnformed(boolean value, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (entity instanceof ECOComputationDriveBlockEntity
                || entity instanceof ECOComputationTransmitterBlockEntity) {
            return;
        }
        if (MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            formed = false;
            ci.cancel();
        }
    }

    @Inject(method = "updateCluster", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$keepMigratingHostDetached(NECluster<?> cluster, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (cluster != null && MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            this.cluster = null;
            formed = false;
            ci.cancel();
        }
    }

    @Inject(method = "updateState", at = @At("HEAD"), cancellable = true, require = 1)
    private void neoecoprototype$freezeMigratingPartAppearance(boolean updateExposed, CallbackInfo ci) {
        var entity = (BlockEntity) (Object) this;
        if (MigrationManager.isMigratingBlock(entity.getLevel(), entity.getBlockPos())) {
            ci.cancel();
        }
    }
}
