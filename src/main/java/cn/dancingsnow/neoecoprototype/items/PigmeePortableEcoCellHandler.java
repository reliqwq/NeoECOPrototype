package cn.dancingsnow.neoecoprototype.items;

import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import cn.dancingsnow.neoecoae.api.storage.IECOCellHandler;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoae.grid.storage.cell.ECOStorageCell;
import appeng.api.storage.cells.ISaveProvider;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * eco-side cell handler for the pigmee portable storage matrix, so an eco drive can mount the same
 * stack that AE2's portable-cell menu opens.
 *
 * <p>{@code ECOStorageCellItem.getCellInventory} only answers stacks whose item extends eco's own
 * item class, which the portable matrix does not - it extends AE2's {@code PortableCellItem}. The
 * {@code ECOStorageCell} constructor itself only needs the stack's item to implement
 * {@code IBasicECOCellItem}, which the portable matrix does, so building one here is enough for eco
 * drives to treat the stack as a 1K item matrix. The ISaveProvider passed in is the drive slot, so
 * writes go back through eco's own save path; the handler creates a fresh cell per call rather than
 * caching by provider, matching {@code PigmeeNativeDriveCellHandler}'s shape.</p>
 *
 * <p>Registration is in {@code NeoECOPrototype#commonSetup} alongside the other cell handlers.</p>
 */
public final class PigmeePortableEcoCellHandler implements IECOCellHandler {

    private static final PigmeePortableEcoCellHandler INSTANCE = new PigmeePortableEcoCellHandler();

    private PigmeePortableEcoCellHandler() {
    }

    public static void register() {
        ECOStorageCells.register(INSTANCE);
    }

    @Override
    public boolean isCell(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof PigmeePortableStorageCellItem;
    }

    @Override
    @Nullable
    public IECOStorageCell getCellInventory(ItemStack stack, @Nullable ISaveProvider saveProvider) {
        return isCell(stack) ? new ECOStorageCell(stack, saveProvider) : null;
    }
}
