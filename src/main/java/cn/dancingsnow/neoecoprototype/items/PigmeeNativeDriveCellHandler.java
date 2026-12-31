package cn.dancingsnow.neoecoprototype.items;

import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.ICellHandler;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.storage.cells.StorageCell;
import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * AE2-side cell handler for the single pigmee matrix, so a native ME drive can mount it.
 *
 * <p>eco's cells live in {@code ECOStorageCells}, not AE2's {@code StorageCells}. AE2's
 * {@code DriveBlockEntity$CellValidInventoryFilter} requires {@code StorageCells.isCellHandled} and
 * {@code DriveBlockEntity#updateStateForSlot} builds a {@code DriveWatcher} from
 * {@code StorageCells.getCellInventory(stack, this::saveChanges)}. Both are satisfied by delegating
 * to eco's handler, which returns an {@code ECOStorageCell} implementing AE2's {@link StorageCell}.
 * The ISaveProvider passed in is the AE2 drive itself, so writes go back to the slot NBT through
 * AE2's own save path; no extra lifecycle hook is needed because eco's handler creates a fresh cell
 * object per call rather than caching by provider.
 *
 * <p>Registration is in {@code NeoECOPrototype#commonSetup} alongside the other cell handlers.
 */
public final class PigmeeNativeDriveCellHandler implements ICellHandler {

    private static final PigmeeNativeDriveCellHandler INSTANCE = new PigmeeNativeDriveCellHandler();

    private PigmeeNativeDriveCellHandler() {
    }

    public static void register() {
        StorageCells.addCellHandler(INSTANCE);
    }

    @Override
    public boolean isCell(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof PigmeeStorageCellItem;
    }

    @Override
    @Nullable
    public StorageCell getCellInventory(ItemStack stack, @Nullable ISaveProvider saveProvider) {
        return isCell(stack) ? ECOStorageCells.getCellInventory(stack, saveProvider) : null;
    }
}
