package cn.dancingsnow.neoecoprototype.mixin;

import appeng.util.ConfigInventory;
import cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.PagedCellConfigs;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Version lock: eco 21.3.3-0920014d, {@code ECOStorageCellItem.getConfigInventory(ItemStack)} builds a
 * 63-slot inventory via {@code CellConfig.create} no matter how many types the cell advertises. Undo
 * condition: {@code javap -c} shows eco sizing that inventory from {@code getTotalTypes()} (any shape
 * above 63 slots) - then this injection can be dropped and eco's own inventory served instead.
 *
 * <p>What this protects: the energized ME chest accepts eco's own 16M/64M/256M cells (tier ≤ 2), and
 * those advertise far more than 63 types while their partition inventory stays pinned at 63 slots - a
 * 256M cell could only ever be marked with 63 of them. The swap lifts the cap for every consumer at
 * once: the cell engine rebuilds its partition from {@code getConfigInventory().keySet()}, our paged
 * menu and AE2's own workbench both edit this same handle, and {@code WorkbenchPagedTailGuardMixin}
 * already guards the 63-slot workbench view against clearing the enlarged tail. The component
 * ({@code STORAGE_CELL_CONFIG_INV}) and its format are unchanged, so marks written under the 63-slot
 * regime land in page 0 untouched.</p>
 *
 * <p>The injection point is HEAD, not a return-value wrap, and that placement is load-bearing:
 * {@code CellConfig.create}'s {@code Holder.load()} reads the stored component back through unbatched
 * {@code setStack} calls, and AE2's {@code GenericStackInv.onChange} then fires {@code Holder.save()}
 * per slot - each save writes the 63-slot inventory's current contents wholesale. A wrapped call let
 * eco's original body run first, so every engine rebuild (each page flip drives
 * {@code reloadCellConfiguration}) truncated the component back to 63 entries and erased every mark
 * past slot 62 the player had just written on page 2. Short-circuiting at HEAD means the 63-slot
 * holder is never built, never loaded, and never saves.</p>
 *
 * <p>Gating: cells at or below 63 types keep eco's stock path untouched (nothing to page, no reason
 * to widen the component), and subclasses that override {@code getConfigInventory} (our L1 family,
 * the small-bulk family) never reach this injector at all - it only fires for eco's stock body.</p>
 */
@Mixin(value = ECOStorageCellItem.class, remap = false)
public abstract class EcoCellConfigPagingMixin {

    @Inject(method = "getConfigInventory", at = @At("HEAD"), cancellable = true, remap = false)
    private void neoecoprototype$pageEcoCellConfig(ItemStack stack,
                                                   CallbackInfoReturnable<ConfigInventory> cir) {
        if (stack.getItem() instanceof IBasicECOCellItem cell) {
            int totalTypes = cell.getTotalTypes();
            if (totalTypes > PagedCellConfigs.PAGE_SIZE) {
                cir.setReturnValue(
                        PagedCellConfigs.pagedInventory(stack, cell.getKeyTypes(), totalTypes));
            }
        }
    }
}
