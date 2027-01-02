package cn.dancingsnow.neoecoprototype.mixin;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AE2 Lightning Tech routes crafting patterns encoded by the Tianshu pattern encoding terminal only
 * to {@code PatternContainerGroup}s whose icon id is in a hard-coded ten-entry set in
 * {@code TianshuPatternUploadRouting.CRAFTING_UPLOAD_GROUP_IDS}. That set already admits eco's
 * {@code neoecoae:crafting_system_l4/l6/l9} controllers, but our L1 crafting host reports
 * {@code neoecoprototype:simplify_crafting_system} through
 * {@code SimplifyCraftingPatternBusBlockEntity.getTerminalGroup()}, so encoded crafting patterns
 * silently skipped it on auto-upload.
 *
 * <p>Eco's large integrated working station is a second gap: when our processor-assembly workstation
 * card is installed, {@code ECOLargeIntegratedWorkingStationInterfaceBlockEntity.getTerminalIcon()}
 * reports {@code Module.upgradeCard()} instead of a built-in module item, i.e.
 * {@code neoecoprototype:processor_assembly_workstation_card}. Its recipes are crafting patterns too
 * ({@code supportsPushInputsToExternalInventory()} defaults to false), so the same whitelist silently
 * skipped the large station as an upload target.
 *
 * <p>Adding our ids here keeps the routing on ae2lt's own side: the menu still discovers targets,
 * checks free slots and calls {@code uploadToProvider} itself. {@code @Pseudo} is deliberate -
 * lightning is optional and the target class is absent in packs without it.
 *
 * <p>Compiled against ae2lt 2.2.0-alpha and eco 21.3.3. Remove when {@code isCraftingUploadGroupId}
 * is renamed or removed, when {@code CRAFTING_UPLOAD_GROUP_IDS} already contains both our L1 controller
 * id and our workstation card id, or when eco stops using the upgrade card as the terminal icon for
 * custom workstation modules (verifiable with {@code javap -c -p}).
 */
@Pseudo
@Mixin(targets = "com.moakiee.ae2lt.logic.tianshu.terminal.TianshuPatternUploadRouting", remap = false)
public abstract class TianshuPatternUploadRoutingMixin {
    @Inject(method = "isCraftingUploadGroupId", at = @At("HEAD"), cancellable = true, require = 1,
            remap = false)
    private static void neoecoprototype$acceptL1CraftingSystem(ResourceLocation id,
                                                               CallbackInfoReturnable<Boolean> cir) {
        if (id != null && "neoecoprototype".equals(id.getNamespace())
                && ("simplify_crafting_system".equals(id.getPath())
                || "processor_assembly_workstation_card".equals(id.getPath())
                || "enhanced_workstation_card".equals(id.getPath()))) {
            cir.setReturnValue(true);
        }
    }
}
