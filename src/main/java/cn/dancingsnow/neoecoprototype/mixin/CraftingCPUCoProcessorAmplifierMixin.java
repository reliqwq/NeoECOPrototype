package cn.dancingsnow.neoecoprototype.mixin;

/*
 * Version lock: NeoForge 21.1.251, AE2 19.2.17. Checked against that jar on 2026-12-05:
 * CraftingCPUCluster.getCoProcessors() is two bytecodes - getfield accelerator; ireturn - and the
 * 16-thread cap lives only in addBlockEntity(), which throws when a single block reports more than 16.
 * This hook reads the assembled cluster at each getCoProcessors() call and adds an extra allowance only
 * for the yang咪 plushie, so it reaches 120 on top of the twelve it declares. Our plain unit and 4M
 * storage stay at the sixteen AE2 already counts - no virtual threads on those any more.
 * Remove this mixin when AE2 exposes a public hook for a unit type to declare virtual co-processors.
 */

import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import cn.dancingsnow.neoecoprototype.block.crafting.CraftingCPUAmplifier;
import cn.dancingsnow.neoecoprototype.block.crafting.DollCraftingUnitBlock;
import java.util.Iterator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Top the yang咪 plushie up to one hundred and twenty co-processors; leave every other block alone.
 *
 * <p>AE2 caps a single unit block at sixteen accelerator threads and throws during formation if a type
 * reports more. The plushie declares twelve and passes that gate; this hook adds the remaining one hundred
 * and eight when the cluster is asked for its co-processor count. Our plain unit and 4M storage also
 * declare sixteen but get no virtual threads - they are ordinary AE2 members at sixteen each, so a plain
 * unit plus a 4M storage reads as thirty-two and a vanilla AE2 cluster keeps the number AE2 gave it.</p>
 *
 * <p>Reading the member list on each call rather than editing the accelerator field keeps the result
 * idempotent: formation may revisit a cluster, but the number reported here depends only on which blocks
 * are in it now. Nothing is written to NBT - AE2 rebuilds the count from its members on reload anyway.</p>
 */
@Mixin(CraftingCPUCluster.class)
public abstract class CraftingCPUCoProcessorAmplifierMixin {
    @Shadow
    public abstract Iterator<CraftingBlockEntity> getBlockEntities();

    @Inject(method = "getCoProcessors", at = @At("RETURN"), cancellable = true, require = 1)
    private void neoecoprototype$amplifyOurCoProcessors(CallbackInfoReturnable<Integer> cir) {
        int extra = 0;
        var members = this.getBlockEntities();
        while (members.hasNext()) {
            var member = members.next();
            if (member != null) {
                var block = member.getBlockState().getBlock();
                if (block instanceof DollCraftingUnitBlock) {
                    extra += CraftingCPUAmplifier.VIRTUAL_THREADS_PER_YANG_DOLL;
                }
            }
        }
        if (extra > 0) {
            cir.setReturnValue(cir.getReturnValue() + extra);
        }
    }
}
