package cn.dancingsnow.neoecoprototype.mixin;

import appeng.items.contents.CellConfig;
import appeng.util.ConfigInventory;
import cn.dancingsnow.neoecoprototype.items.PagedCellConfigs;
import com.wintercogs.ae2omnicells.common.me.IAEUniversalCell;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import cn.dancingsnow.neoecoae.integration.ae2omnicells.item.ECOUniversalStorageCellItem;

/**
 * Version lock: eco 21.3.3-0920014d + OmniCells 1.1.6 + AE2 19.2.17. eco's
 * {@code ECOUniversalStorageCellItem} declares no {@code getConfigInventory} of its own - it inherits
 * OmniCells' {@code AEUniversalCellItem} implementation, a one-liner routing to AE2's single-arg
 * {@code CellConfig.create(ItemStack)} with its hard-wired 63 slots. eco's own omni matrices (全能 /
 * 复合全能 / quantum_omni / 乏核废料) therefore cap at 63 marks no matter how many types they advertise.
 * Undo condition: {@code javap -p} shows {@code getConfigInventory} declared on
 * {@code ECOUniversalStorageCellItem} itself (or its superclass sizing the inventory from the type
 * count) - then this mixin collides with the real declaration and must be dropped.
 *
 * <p>Because the method does not exist on the target class, this is not an {@code @Inject} but a
 * {@code @Unique} override - the same pattern {@code PigmeePortableCellEcoInterfaceMixin} uses to attach
 * interface implementations to a foreign class. Merged into the target it becomes the class's own
 * override of the inherited implementation, so every caller - our paged menu, AE2's own workbench, and
 * the engine - dispatches here. The storage backend is eco's own {@code ECOStorageCell} reading the
 * partition from {@code getConfigInventory().keySet()}, so the widening reaches the engine with no
 * engine-side work.</p>
 *
 * <p>Gating mirrors {@code EcoCellConfigPagingMixin}: above 63 types the enlarged inventory serves (the
 * five-page cap lives in {@code pagesFor}), and at or below 63 the stock {@code CellConfig.create} runs
 * unchanged - its {@code Holder.load()} round-trip is safe there because the stored component is at most
 * 63 entries, so the wholesale write-back cannot truncate anything. Above 63 the short-circuit matters:
 * the stock path would load-and-save the 63-slot holder over a bigger component (same trap the eco
 * mixin's HEAD placement guards against). Our own omni items ({@code SimplifyUniversalStorageCellItem}
 * and friends) override this method in Java, so they never dispatch into this merged body; the waste
 * cell (1 type) passes the gate and keeps the stock shape.</p>
 */
@Mixin(value = ECOUniversalStorageCellItem.class, remap = false)
public abstract class EcoUniversalCellConfigPagingMixin implements appeng.api.storage.cells.ICellWorkbenchItem {

    /**
     * Body copied verbatim from {@code AEUniversalCellItem.getConfigInventory} for the stock path - the
     * mixin class cannot call {@code super} into the target's superclass, and the inherited
     * implementation is exactly this one-liner. Implementing {@code ICellWorkbenchItem} on the mixin
     * (abstract, so the interface's other methods stay unimplemented) is what makes the {@code @Override}
     * legal pre-merge; the target already implements the interface through its superclass, so the merge
     * adds no new interface - only this override of the inherited method.
     */
    @Unique
    @Override
    public ConfigInventory getConfigInventory(ItemStack stack) {
        if (stack.getItem() instanceof IAEUniversalCell cell
                && cell.getTotalTypes() > PagedCellConfigs.PAGE_SIZE) {
            return PagedCellConfigs.pagedInventory(stack, null, cell.getTotalTypes());
        }
        return CellConfig.create(stack);
    }
}
