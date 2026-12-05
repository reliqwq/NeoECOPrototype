package cn.dancingsnow.neoecoprototype.mixin;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AE2 Lightning Tech upgrades a pattern provider by checking a hard-coded block-id whitelist in
 * {@code OverloadedPatternProviderUpgradeItem.supportsSource(ResourceLocation)}. Our L1 provider is a
 * subclass of AE2's provider and already passes the {@code PatternContainer} half of the check, but its
 * id is not in that four-entry whitelist, so the card silently does nothing on it.
 *
 * <p>Adding the id here keeps the upgrade on ae2lt's own side: the item still replaces the block with
 * {@code OverloadedPatternProviderBlockEntity} and migrates NBT through ae2lt's own
 * {@code replaceBlockEntity}. {@code @Pseudo} is deliberate - lightning is optional and is absent from
 * many packs, in which case this mixin target simply does not exist and nothing is applied.
 */
@Pseudo
@Mixin(targets = "com.moakiee.ae2lt.item.OverloadedPatternProviderUpgradeItem", remap = false)
public abstract class LightningPatternProviderUpgradeMixin {
    @Inject(method = "supportsSource", at = @At("RETURN"), cancellable = true, remap = false)
    private static void neoecoprototype$acceptL1PatternProvider(ResourceLocation id,
                                                                CallbackInfoReturnable<Boolean> cir) {
        if ("neoecoprototype".equals(id.getNamespace())
                && "simplify_pattern_provider".equals(id.getPath())) {
            cir.setReturnValue(true);
        }
    }
}
