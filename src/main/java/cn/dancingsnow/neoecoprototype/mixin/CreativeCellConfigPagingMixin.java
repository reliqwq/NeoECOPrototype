package cn.dancingsnow.neoecoprototype.mixin;

import appeng.items.contents.CellConfig;
import appeng.items.storage.CreativeCellItem;
import appeng.util.ConfigInventory;
import cn.dancingsnow.neoecoprototype.items.PagedCellConfigs;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Version lock: AE2 19.2.17. Two call sites build the creative cell's partition inventory, both through
 * the single-arg {@code CellConfig.create(ItemStack)} with its hard-wired 63 slots: the item's
 * {@code getConfigInventory} (menu, tooltip) and {@code CreativeCellInventory}'s constructor (engine).
 * Undo condition: {@code javap -c} shows either call site sizing the inventory beyond 63 slots, or the
 * creative cell gaining native partition paging - then this injection can be dropped.
 *
 * <p>Why inject on {@code CellConfig.create} instead of {@code CreativeCellItem.getConfigInventory}:
 * the engine constructor calls the static directly, bypassing the item method. A HEAD short-circuit here
 * is the single point both paths share, and it is load-bearing for the same reason as
 * {@code EcoCellConfigPagingMixin}: {@code CellConfig.create}'s {@code Holder.load()} reads the stored
 * component back through unbatched {@code setStack} calls, and AE2's {@code GenericStackInv.onChange}
 * fires {@code Holder.save()} per slot - each save writes the 63-slot inventory's current contents
 * wholesale. Letting the original body run on the engine path truncated the component back to 63
 * entries on every rebuild and erased every mark past slot 62 (caught by the GameTest). Short-circuiting
 * at HEAD means the 63-slot holder is never built, never loaded, and never saves.</p>
 *
 * <p>Scope, decided after surveying every disk the chest can hold: only eco's own big cells
 * ({@code EcoCellConfigPagingMixin}), our matrices (own overrides), and this creative cell advertise
 * more than 63 types. OmniCells' universal cells do too, but injecting into another mod's class tree
 * for a markable range nobody uses was declined - same for the EAEP and lightning infinite disks. The
 * creative cell gets the full five-page cap ({@code MAX_PAGES * 63} advertised "types", which
 * {@code pagesFor} caps at exactly {@value PagedCellConfigs#MAX_PAGES} pages), keyed on every
 * registered key type - the same shape {@code CellConfig.create} builds with, so the markable key
 * space never narrows.</p>
 */
@Mixin(CellConfig.class)
public abstract class CreativeCellConfigPagingMixin {

    @Inject(method = "create(Lnet/minecraft/world/item/ItemStack;)Lappeng/util/ConfigInventory;",
            at = @At("HEAD"), cancellable = true)
    private static void neoecoprototype$pageCreativeCellConfig(ItemStack stack,
                                                               CallbackInfoReturnable<ConfigInventory> cir) {
        if (stack.getItem() instanceof CreativeCellItem) {
            cir.setReturnValue(PagedCellConfigs.pagedInventory(stack, null,
                    PagedCellConfigs.MAX_PAGES * PagedCellConfigs.PAGE_SIZE));
        }
    }
}
