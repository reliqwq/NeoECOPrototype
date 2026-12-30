package cn.dancingsnow.neoecoprototype.items;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import cn.dancingsnow.neoecoae.api.IECOTier;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.api.storage.IECOCellHandler;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

/**
 * The cell engine behind {@link SimplifySingularityCellItem}: it grows its own content on the world clock,
 * hands it out on request, and refuses everything pushed into it. The registered cell grows AE2's
 * singularity; a scripted sibling of the same class grows whatever its item was built with.
 *
 * <p>No accumulator thread and no ticker - the bank is computed from the two numbers on the stack each time
 * it is asked, so nothing has to run while the cell sits idle.
 */
public final class SingularityCellHandler implements IECOCellHandler {

    private static final SingularityCellHandler INSTANCE = new SingularityCellHandler();
    /**
     * Mounted cells this JVM has handed out, weak so a cell leaves on its own once its drive drops it.
     * Drives do not tick and AE2 does not poll idle cells, so the server clock needs this set to notice
     * when a growing cell crosses EMPTY/NOT_EMPTY and refresh its LED. The same weak-set shape as
     * {@link LightningSelfSupplyCells} carries no per-world or per-level key (AGENTS §6).
     */
    private static final java.util.Set<Cell> ACTIVE =
            java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    private static long tick;

    public static void register() {
        cn.dancingsnow.neoecoae.api.storage.ECOStorageCells.register(INSTANCE);
    }

    /** Called from the server tick event; checks the state of mounted cells once a second. */
    public static void onServerTick() {
        if (++tick % 20L != 0L) {
            return;
        }
        java.util.List<Cell> snapshot;
        synchronized (ACTIVE) {
            snapshot = java.util.List.copyOf(ACTIVE);
        }
        for (Cell cell : snapshot) {
            cell.getStatus();
        }
    }

    /** Deterministic gate for GameTests that advance the clock without waiting twenty ticks. */
    public static void checkStatesForTest() {
        java.util.List<Cell> snapshot;
        synchronized (ACTIVE) {
            snapshot = java.util.List.copyOf(ACTIVE);
        }
        for (Cell cell : snapshot) {
            cell.getStatus();
        }
    }

    /**
     * The world tick the network is running on, or -1 where there is no server to ask: a multiplayer client
     * cannot reach this JVM's server field. A display on that side should use {@link #clockFor(Level)},
     * which reads the same tick off the level the client was handed; the cell reports nothing rather than
     * guessing when neither is available.
     */
    public static long serverGameTime() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return -1L;
        }
        Level level = server.getLevel(Level.OVERWORLD);
        return level == null ? -1L : level.getGameTime();
    }

    /**
     * The tick a display should compute the bank from, given whatever level it was handed.
     *
     * <p>Both sides of that number are the same clock, which is what makes a client tooltip able to show it
     * at all: the server sends its game time to every client once a second and the client stores it on the
     * level it was given, and a dimension that is not the overworld reads that clock through the overworld's
     * level data and cannot write it, so hovering the cell in the Nether is not a different timeline.
     */
    public static long clockFor(@Nullable Level level) {
        return level != null ? level.getGameTime() : serverGameTime();
    }

    @Override
    public boolean isCell(ItemStack stack) {
        return stack.getItem() instanceof SimplifySingularityCellItem;
    }

    @Override
    @Nullable
    public IECOStorageCell getCellInventory(ItemStack stack, @Nullable ISaveProvider saveProvider) {
        return isCell(stack) ? new Cell(stack, saveProvider) : null;
    }

    /** Bound to the stack it was handed, because the only state worth keeping lives on the stack. */
    private static final class Cell implements IECOStorageCell {
        private final ItemStack stack;
        @Nullable
        private final ISaveProvider saveProvider;
        @Nullable
        private CellState notifiedState;

        private Cell(ItemStack stack, @Nullable ISaveProvider saveProvider) {
            this.stack = stack;
            this.saveProvider = saveProvider;
            // Only a mounted server cell can have a LED to refresh; tooltip and other display cells
            // have no save provider and must not be kept alive by the tick scan.
            if (saveProvider != null) {
                synchronized (ACTIVE) {
                    ACTIVE.add(this);
                }
            }
        }

        /**
         * Only a reader that lives in a server-side world may start the cell growing. Tooltips, item lists
         * and other display paths either hand us no save provider or a client one, and a start tick written
         * into their copy of the stack is a stock the server never granted.
         */
        private boolean mayStamp() {
            return saveProvider instanceof net.minecraft.world.level.block.entity.BlockEntity blockEntity
                    && blockEntity.getLevel() != null
                    && !blockEntity.getLevel().isClientSide;
        }

        /** The cell's own content and speed, which is the whole difference between ours and a scripted one. */
        @Nullable
        private SimplifySingularityCellItem cellItem() {
            return stack.getItem() instanceof SimplifySingularityCellItem item ? item : null;
        }

        private long ready() {
            SimplifySingularityCellItem item = cellItem();
            long now = serverGameTime();
            if (item == null || now < 0L) {
                return 0L;
            }
            var bank = SimplifySingularityCellItem.stampIfNeeded(stack, now, mayStamp());
            return bank == null ? 0L : item.readyAt(bank, now);
        }

        /** Ready stock of one bound key; the key's own pace decides, not the first key's. */
        private long readyFor(AEKey what) {
            SimplifySingularityCellItem item = cellItem();
            long now = serverGameTime();
            if (item == null || now < 0L) {
                return 0L;
            }
            var bank = SimplifySingularityCellItem.stampIfNeeded(stack, now, mayStamp());
            return bank == null ? 0L : item.growth().readyAt(bank, what, now);
        }

        @Override
        public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
            // It grows its own stock; anything pushed at it is refused outright.
            return 0L;
        }

        @Override
        public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
            SimplifySingularityCellItem item = cellItem();
            if (item == null || !item.growth().pays(what)) {
                return 0L;
            }
            long ready = readyFor(what);
            long taken = Math.min(amount, ready);
            if (taken <= 0L) {
                return 0L;
            }
            if (mode == Actionable.MODULATE) {
                var bank = stack.get(SimplifySingularityCellItem.bankComponent());
                if (bank != null) {
                    AEKey legacyKey = item.content();
                    long drawn = bank.drawnFor(what, legacyKey) + taken;
                    stack.set(SimplifySingularityCellItem.bankComponent(),
                            bank.withDrawn(what, drawn, legacyKey));
                }
                // Both our drive and eco's LD drive refresh their LED and persist the stack in
                // saveChanges(); without this a cell taken down to zero keeps its blue light.
                notifyStateIfChanged(getStatus());
            }
            return taken;
        }

        @Override
        public void getAvailableStacks(KeyCounter out) {
            SimplifySingularityCellItem item = cellItem();
            long now = serverGameTime();
            if (item == null || now < 0L) {
                return;
            }
            var bank = SimplifySingularityCellItem.stampIfNeeded(stack, now, mayStamp());
            if (bank == null) {
                return;
            }
            AEKey legacyKey = item.content();
            for (SimplifySingularityCellItem.Entry entry : item.growth().entries()) {
                long ready = entry.readyAt(bank, now, legacyKey);
                if (ready > 0L) {
                    out.add(entry.content(), ready);
                }
            }
        }

        @Override
        public CellState getStatus() {
            CellState next = ready() > 0L ? CellState.NOT_EMPTY : CellState.EMPTY;
            notifyStateIfChanged(next);
            return next;
        }

        /**
         * The first read establishes a baseline; every later change is pushed to the mounted drive.
         * saveChanges() re-enters getStatus() from updateCellState(), and the unchanged baseline stops
         * that from recursing.
         */
        private void notifyStateIfChanged(CellState next) {
            CellState previous = notifiedState;
            notifiedState = next;
            if (previous != null && previous != next && saveProvider != null) {
                saveProvider.saveChanges();
            }
        }

        @Override
        public double getIdleDrain() {
            return SimplifySingularityCellItem.IDLE_DRAIN;
        }

        @Override
        public boolean canFitInsideCell() {
            // Its own stock must not be swallowed by another storage cell.
            return false;
        }

        @Override
        public void persist() {
            // The bank lives on the stack itself, so there is nothing separate to write.
        }

        @Override
        public boolean isPreferredStorageFor(AEKey what, IActionSource source) {
            // It takes nothing in, so routing anything here would only lose it.
            return false;
        }

        @Override
        public Component getDescription() {
            return stack.getHoverName();
        }

        @Override
        public IECOTier getTier() {
            return SimplifyTier.L1;
        }

        @Override
        public ECOCellType getCellType() {
            return cellItem().cellType();
        }

        @Override
        public long getStoredItemTypes() {
            SimplifySingularityCellItem item = cellItem();
            if (item == null) {
                return 0L;
            }
            long count = 0L;
            for (SimplifySingularityCellItem.Entry entry : item.growth().entries()) {
                if (readyFor(entry.content()) > 0L) {
                    count++;
                }
            }
            return count;
        }

        @Override
        public long getTotalItemTypes() {
            SimplifySingularityCellItem item = cellItem();
            return item == null ? 0L : item.growth().entries().size();
        }

        @Override
        public long getUsedBytes() {
            return 0L;
        }

        @Override
        public long getTotalBytes() {
            return SimplifySingularityCellItem.REPORTED_BYTES;
        }

        @Override
        public boolean hasInfiniteTypeCapacity() {
            return false;
        }

        @Override
        public boolean isInfiniteStorageEligible() {
            // Not a candidate for eco's infinite-storage migration: its stock is generated, not migrated.
            return false;
        }
    }
}
