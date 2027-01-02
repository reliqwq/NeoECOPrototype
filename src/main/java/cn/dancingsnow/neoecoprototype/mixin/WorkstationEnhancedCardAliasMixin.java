package cn.dancingsnow.neoecoprototype.mixin;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoae.api.workstation.ECOWorkstationModules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Both the L1 assembler workstation upgrade card and its enhanced upgrade resolve to the same eco
 * workstation module when ExtendedAE is present. eco 21.3.3's {@code ECOWorkstationModules.unlocks}
 * compares custom modules by exact id and {@code LargeWorkstationRecipeSources.direct} binds each
 * recipe variant to one module, so two custom modules cannot share the L1 assembler family; this alias
 * keeps the base card working in existing setups while letting the enhanced card unlock the extra
 * ExtendedAE families and show its own title in the panel.
 *
 * <p>Compiled against eco 21.3.3. Remove when {@code customFromCard} is renamed/removed, or when eco
 * allows one card to resolve to multiple modules or two custom modules to share a source type
 * (verifiable with {@code javap -c -p ECOWorkstationModules ECOWorkstationRecipeSources}).</p>
 */
@Mixin(ECOWorkstationModules.class)
public abstract class WorkstationEnhancedCardAliasMixin {
    @Inject(method = "customFromCard", at = @At("HEAD"), cancellable = true, require = 1)
    private static void neoecoprototype$aliasEnhancedWorkstationCard(ItemStack stack,
                                                                     CallbackInfoReturnable<ECOWorkstationModules.Module> cir) {
        if (!ModList.get().isLoaded("extendedae") || stack.isEmpty()) {
            return;
        }
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if ("neoecoprototype".equals(id.getNamespace())
                && ("enhanced_workstation_card".equals(id.getPath())
                || "processor_assembly_workstation_card".equals(id.getPath()))) {
            cir.setReturnValue(ECOWorkstationModules.find(
                    NeoECOPrototype.id("processor_assembly")));
        }
    }
}
