package cn.dancingsnow.neoecoprototype.items;

import appeng.api.config.Actionable;
import appeng.api.ids.AEComponents;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import cn.dancingsnow.neoecoae.api.storage.IECOCellHandler;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Cell engine for {@link LongStorageCellItem}: a real reservoir, not an endless source.
 *
 * <p>The ledger lives on the stack in AE2's {@code STORAGE_CELL_INV} component. Each mutation
 * copies the component list, writes it back in simulation-safe form, and leaves the caller's
 * stack alone until {@link Actionable#MODULATE} is asked for. Saturation is at
 * {@code Long.MAX_VALUE} per key and never wraps - a full cell stops accepting instead of
 * turning negative.
 */
public final class LongStorageCellHandler implements IECOCellHandler {

    private static final LongStorageCellHandler INSTANCE = new LongStorageCellHandler();

    public static void register() {
        ECOStorageCells.register(INSTANCE);
    }

    @Override
    public boolean isCell(ItemStack stack) {
        return stack.getItem() instanceof LongStorageCellItem;
    }

    @Override
    @Nullable
    public IECOStorageCell getCellInventory(ItemStack stack, @Nullable ISaveProvider saveProvider) {
        return isCell(stack) ? new Cell((LongStorageCellItem) stack.getItem(), stack, saveProvider) : null;
    }

    private static final class Cell implements IECOStorageCell {
        private final LongStorageCellItem item;
        private final ItemStack stack;
        @Nullable
        private final ISaveProvider saveProvider;

        private Cell(LongStorageCellItem item, ItemStack stack, @Nullable ISaveProvider saveProvider) {
            this.item = item;
            this.stack = stack;
            this.saveProvider = saveProvider;
        }

        private boolean matches(AEKey what) {
            return item.getRecord().equals(what);
        }

        private long stored() {
            for (GenericStack entry : LongStorageCellItem.contents(stack)) {
                if (entry.what() != null && entry.what().equals(item.getRecord())) {
                    return entry.amount();
                }
            }
            return 0L;
        }

        private void write(long amount) {
            List<GenericStack> next = new ArrayList<>();
            if (amount > 0L) {
                next.add(new GenericStack(item.getRecord(), amount));
            }
            if (next.isEmpty()) {
                stack.remove(AEComponents.STORAGE_CELL_INV);
            } else {
                stack.set(AEComponents.STORAGE_CELL_INV, next);
            }
            // The drive hands us its own stack and only persists when told. Without this a deposit
            // changes our copy but never reaches the drive's inventory - the GameTest path passes a
            // null provider and reads the stack directly, which is why it stayed green.
            if (saveProvider != null) {
                saveProvider.saveChanges();
            }
        }

        @Override
        public CellState getStatus() {
            return stored() > 0L ? CellState.NOT_EMPTY : CellState.EMPTY;
        }

        @Override
        public double getIdleDrain() {
            return LongStorageCellItem.IDLE_DRAIN;
        }

        @Override
        public boolean canFitInsideCell() {
            // Its own stock must not be swallowed by another storage cell.
            return false;
        }

        @Override
        public void persist() {
            // The ledger is already on the stack via AE2's persistent component.
        }

        @Override
        public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
            return matches(what);
        }

        @Override
        public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (!matches(what) || amount <= 0L) {
                return 0L;
            }
            long room = Long.MAX_VALUE - stored();
            long taken = Math.min(amount, room);
            if (mode == Actionable.MODULATE && taken > 0L) {
                write(stored() + taken);
            }
            return taken;
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            if (!matches(what) || amount <= 0L) {
                return 0L;
            }
            long gave = Math.min(amount, stored());
            if (mode == Actionable.MODULATE && gave > 0L) {
                write(stored() - gave);
            }
            return gave;
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            long amount = stored();
            if (amount > 0L) {
                out.add(item.getRecord(), amount);
            }
        }

        @Override
        public Component getDescription() {
            return item.getDescription();
        }

        @Override
        public SimplifyTier getTier() {
            return SimplifyTier.L1;
        }

        @Override
        public ECOCellType getCellType() {
            return item.getCellType();
        }

        @Override
        public long getStoredItemTypes() {
            return stored() > 0L ? 1L : 0L;
        }

        @Override
        public long getTotalItemTypes() {
            return LongStorageCellItem.TOTAL_TYPES;
        }

        @Override
        public long getUsedBytes() {
            return 0L;
        }

        @Override
        public long getTotalBytes() {
            return LongStorageCellItem.REPORTED_BYTES;
        }

        @Override
        public boolean hasInfiniteTypeCapacity() {
            return true;
        }

        @Override
        public boolean isInfiniteStorageEligible() {
            return false;
        }
    }
}
