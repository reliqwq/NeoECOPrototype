package cn.dancingsnow.neoecoprototype.menu;

import appeng.api.config.CopyMode;
import appeng.api.config.FuzzyMode;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.api.inventories.InternalInventory;
import appeng.api.upgrades.UpgradeInventories;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.slot.CellPartitionSlot;
import appeng.menu.slot.IOptionalSlotHost;
import appeng.menu.slot.IPartitionSlotHost;
import appeng.menu.slot.OptionalRestrictedInputSlot;
import appeng.menu.slot.RestrictedInputSlot;
import appeng.util.ConfigInventory;
import org.jetbrains.annotations.Nullable;
import appeng.util.ConfigMenuInventory;
import cn.dancingsnow.neoecoae.api.storage.IECOCellWorkbenchDrive;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.items.PagedCellConfigs;
import cn.dancingsnow.neoecoprototype.items.SimplifyStorageCellItem;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The paged cell configuration menu our machines open instead of eco's
 * {@code StorageCellWorkbench}: same 63 editing slots as AE2's cell workbench, but the window slides
 * over an enlarged {@code n x 63} partition inventory ({@link PagedCellConfigs}), so a 256-type L1
 * matrix can be marked in five pages instead of being capped at 63.
 *
 * <p>The editing page is a plain 63-slot {@code GenericStackInv} buffer; every buffer mutation writes
 * straight through into the big inventory at {@code page x 63}, and the big inventory's own change
 * listener persists to {@code STORAGE_CELL_CONFIG_INV} on the drive's live cell stack - the same
 * component the old regime used, which is why marks from before this menu exist land in page 0
 * untouched. The cell engine keeps its stale partition until {@code reloadCellConfiguration()} is
 * driven on page switches, explicit actions and menu close, mirroring how eco's own workbench only
 * flushes on {@code flushConfiguration}.</p>
 *
 * <p>The menu host is the drive block entity, not a virtual workbench, and it is opened through a
 * vanilla {@link MenuType} with extra data rather than AE2's {@code MenuTypeBuilder} - the builder
 * keys on one host class, while both {@code SimplifyDriveBlockEntity} and the energized ME chest serve
 * as hosts here. AE2's standalone cell workbench keeps its 63-slot view and stays safe to use on these
 * cells thanks to {@code WorkbenchPagedTailGuardMixin}.</p>
 */
public class PagedCellConfigMenu extends AEBaseMenu implements IPartitionSlotHost, IOptionalSlotHost {
    public static final String ACTION_PARTITION = "partition";
    public static final String ACTION_CLEAR = "clear";
    public static final String ACTION_SET_FUZZY_MODE = "setFuzzyMode";
    public static final String ACTION_NEXT_PAGE = "nextPage";
    public static final String ACTION_PREV_PAGE = "prevPage";
    public static final String ACTION_NEXT_COPY_MODE = "nextCopyMode";

    /** eco's own cells carry four upgrade card slots ({@code UpgradeInventories.forItem(stack, 4)}). */
    private static final int UPGRADE_SLOTS = 4;

    @GuiSync(2)
    private int currentPage = 0;
    @GuiSync(3)
    private int pageCount = 1;
    @GuiSync(4)
    private int fuzzyOrdinal = -1;
    @GuiSync(5)
    private int copyModeOrdinal = CopyMode.CLEAR_ON_REMOVE.ordinal();

    private final IECOCellWorkbenchDrive drive;
    /** Non-null when the host owns an editable cell slot ({@link cn.dancingsnow.neoecoprototype.api.WorkbenchCellStorage}), e.g. the energized cell workbench. */
    @Nullable
    private final cn.dancingsnow.neoecoprototype.api.WorkbenchCellStorage cellStorage;
    /** The editable cell slot bound to {@link #cellStorage}, or {@code null} for mounted-cell hosts. */
    @Nullable
    private final AppEngSlot cellSlot;
    /**
     * The drive's live cell stack - every write lands on it, nothing here works on a detached copy.
     * Not final: if the drive swaps cells while the menu is open, {@link #broadcastChanges} rebinds
     * every derived handle to the new stack.
     */
    private ItemStack cellStack;
    /** The enlarged partition inventory; {@code null} when no workbench-editable cell is mounted. */
    @Nullable
    private ConfigInventory cellConfig;
    /** Upgrade cards installed on the cell, component-backed on the live stack. */
    @Nullable
    private IUpgradeInventory upgrades;
    /** The slots above bind to this delegate, so a cell swap can rebind {@link #upgrades} freely. */
    private final InternalInventory upgradeDelegate = new DelegateUpgradeInventory();
    /** The 63 editing slots - the current page's window into {@link #cellConfig}. */
    private final appeng.helpers.externalstorage.GenericStackInv pageBuffer;
    /** Guard so loading a page into the buffer does not loop back through the write-through listener. */
    private boolean loadingPage;

    public PagedCellConfigMenu(int id, Inventory playerInventory, IECOCellWorkbenchDrive drive) {
        super(type(), id, playerInventory, drive);
        this.drive = drive;
        this.cellStorage = drive instanceof cn.dancingsnow.neoecoprototype.api.WorkbenchCellStorage storage
                ? storage : null;
        this.cellStack = drive.getCellStack();
        var workbenchItem = cellStack == null ? null
                : cellStack.getItem() instanceof ICellWorkbenchItem item ? item : null;
        this.cellConfig = workbenchItem == null ? null : workbenchItem.getConfigInventory(cellStack);
        this.upgrades = cellStack == null ? null
                : UpgradeInventories.forItem(cellStack, UPGRADE_SLOTS, this::onUpgradesChanged);
        this.pageCount = cellConfig == null ? 1
                : Math.max(1, cellConfig.size() / PagedCellConfigs.PAGE_SIZE);

        registerClientAction(ACTION_PARTITION, this::partitionFromCellContents);
        registerClientAction(ACTION_CLEAR, this::clearAllPages);
        registerClientAction(ACTION_SET_FUZZY_MODE, FuzzyMode.class, this::setFuzzyMode);
        registerClientAction(ACTION_NEXT_PAGE, () -> switchPage(1));
        registerClientAction(ACTION_PREV_PAGE, () -> switchPage(-1));
        registerClientAction(ACTION_NEXT_COPY_MODE, this::nextCopyMode);

        this.pageBuffer = new appeng.helpers.externalstorage.GenericStackInv(
                this::writePageThrough, appeng.helpers.externalstorage.GenericStackInv.Mode.CONFIG_TYPES,
                PagedCellConfigs.PAGE_SIZE);
        ConfigMenuInventory bufferWrapper = pageBuffer.createMenuWrapper();
        for (int i = 0; i < PagedCellConfigs.PAGE_SIZE; i++) {
            addSlot(new CellPartitionSlot(bufferWrapper, this, i), SlotSemantics.CONFIG);
        }
        if (cellStorage != null) {
            this.cellSlot = new AppEngSlot(cellStorage.getCellStorage(), 0) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return cellStorage != null && cellStorage.getCellStorage().isItemValid(0, stack);
                }
            };
            addSlot(cellSlot, SlotSemantics.STORAGE_CELL);
        } else {
            this.cellSlot = null;
        }
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            addSlot(new OptionalRestrictedInputSlot(RestrictedInputSlot.PlacableItemType.UPGRADES,
                    upgradeDelegate, this, i, i, playerInventory), SlotSemantics.UPGRADE);
        }
        createPlayerInventorySlots(playerInventory);
        loadPage(0);
    }

    public static MenuType<PagedCellConfigMenu> type() {
        return ModRegistration.PAGED_CELL_CONFIG_MENU.get();
    }

    /**
     * Reads the drive position written by {@link #open}. Position only: our installation ids are not
     * client-synced (the chest and drive each hold a server-side random UUID), so comparing them here
     * would fail every time and the screen factory would hand NeoForge a null menu, which crashes the
     * connection. Stale-open staleness is handled server side - {@link #open} and the two host
     * overrides re-check position and installation against the live ids, and every page write goes
     * back through a server action that touches the drive again. This matches eco's own workbench
     * host, whose {@code isValidFor} returns true immediately on the client.
     */
    public static IECOCellWorkbenchDrive readClientDrive(Inventory playerInventory, int id,
                                                         net.minecraft.network.RegistryFriendlyByteBuf data) {
        var pos = data.readBlockPos();
        data.readUUID();
        if (playerInventory.player.level().getBlockEntity(pos)
                instanceof IECOCellWorkbenchDrive drive) {
            return drive;
        }
        return null;
    }

    /** Opens the menu for {@code drive}; validates server side, writes the locator data. */
    public static void open(Player player, IECOCellWorkbenchDrive drive) {
        open(player, drive, false);
    }

    /**
     * Opens the menu for {@code drive}. With {@code allowEmpty} the drive's cell slot may be empty -
     * the energized cell workbench opens this way and the cell is inserted through the editable slot
     * while the screen is up.
     */
    public static void open(Player player, IECOCellWorkbenchDrive drive, boolean allowEmpty) {
        if (player.level().isClientSide || drive.isRemoved() || drive.getBlockPos() == null
                || !player.containerMenu.getCarried().isEmpty()) {
            return;
        }
        var cellStack = drive.getCellStack();
        if (!allowEmpty || cellStack != null && !cellStack.isEmpty()) {
            if (cellStack == null || cellStack.isEmpty()
                    || !(cellStack.getItem() instanceof ICellWorkbenchItem item) || !item.isEditable(cellStack)
                    || item.getConfigInventory(cellStack) == null) {
                return;
            }
        }
        var installation = drive.getCellInteractionId();
        player.openMenu(new net.minecraft.world.MenuProvider() {
            @Override
            public Component getDisplayName() {
                return Component.translatable("gui.neoecoprototype.paged_cell_config");
            }

            @Override
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int id,
                    Inventory inventory, Player opener) {
                return new PagedCellConfigMenu(id, inventory, drive);
            }
        }, data -> {
            data.writeBlockPos(drive.getBlockPos());
            data.writeUUID(installation);
        });
    }

    /** The client-side factory: locate the drive BE and rebuild the menu. */
    public static PagedCellConfigMenu clientFactory(int id, Inventory playerInventory,
                                                    net.minecraft.network.RegistryFriendlyByteBuf data) {
        var drive = readClientDrive(playerInventory, id, data);
        return drive == null ? null : new PagedCellConfigMenu(id, playerInventory, drive);
    }

    // ---------------------------------------------------------------- page state

    public int getCurrentPage() {
        return currentPage;
    }

    public int getPageCount() {
        return pageCount;
    }

    /** The drive's live cell stack, for the client-side display slot. */
    public ItemStack getCellStack() {
        return cellStack;
    }

    /**
     * The editable cell slot bound to the host's storage, or {@code null} when the cell stays mounted
     * in a drive/chest (the screen then shows its own read-only preview instead).
     */
    @Nullable
    public AppEngSlot getCellSlot() {
        return cellSlot;
    }

    public FuzzyMode getFuzzyMode() {
        if (cellStack != null && cellStack.getItem() instanceof ICellWorkbenchItem item) {
            return item.getFuzzyMode(cellStack);
        }
        return FuzzyMode.IGNORE_ALL;
    }

    /**
     * The cell's upgrade card inventory, component-backed on the live stack with a reload callback so
     * installing a fuzzy card reaches the mounted cell engine. Four slots, the same shape eco's own
     * cells expose at {@code ECOStorageCellItem.getUpgrades}.
     */
    public IUpgradeInventory getUpgrades() {
        return upgrades;
    }

    public CopyMode getCopyMode() {
        CopyMode[] modes = CopyMode.values();
        return copyModeOrdinal >= 0 && copyModeOrdinal < modes.length
                ? modes[copyModeOrdinal] : CopyMode.CLEAR_ON_REMOVE;
    }

    public void sendNextCopyMode() {
        sendClientAction(ACTION_NEXT_COPY_MODE);
    }

    private void nextCopyMode() {
        if (isClientSide()) {
            return;
        }
        copyModeOrdinal = (copyModeOrdinal + 1) % CopyMode.values().length;
    }

    /**
     * Server side of the star button: writes the JEI bookmark keys into the partition inventory in
     * order, capped at the cell's type capacity. Runs through the same reload path as the explicit
     * actions.
     */
    public void importKeys(List<AEKey> keys) {
        if (isClientSide() || cellConfig == null) {
            return;
        }
        int capacity = typeCapacity();
        cellConfig.beginBatch();
        try {
            int limit = Math.min(keys.size(), capacity > 0 ? capacity : cellConfig.size());
            for (int i = 0; i < cellConfig.size(); i++) {
                cellConfig.setStack(i, i < limit ? new GenericStack(keys.get(i), 0) : null);
            }
        } finally {
            cellConfig.endBatch();
        }
        loadPage(0);
        drive.reloadCellConfiguration();
    }

    public void sendNextPage() {
        sendClientAction(ACTION_NEXT_PAGE);
    }

    public void sendPrevPage() {
        sendClientAction(ACTION_PREV_PAGE);
    }

    public void sendPartition() {
        sendClientAction(ACTION_PARTITION);
    }

    public void sendClear() {
        sendClientAction(ACTION_CLEAR);
    }

    public void sendSetFuzzyMode(FuzzyMode mode) {
        sendClientAction(ACTION_SET_FUZZY_MODE, mode);
    }

    /**
     * Server-side page switch: clamps into range, reloads the editing buffer from the big inventory and
     * drives {@code reloadCellConfiguration()} so the mounted cell sees the flushed marks. Public so the
     * suite can drive the same path the page buttons use.
     */
    public void switchPage(int delta) {
        if (isClientSide()) {
            return;
        }
        int next = Math.max(0, Math.min(pageCount - 1, currentPage + delta));
        if (next == currentPage) {
            return;
        }
        loadPage(next);
        if (cellConfig != null) {
            drive.reloadCellConfiguration();
        }
    }

    /** Copies the big inventory's {@code page x 63 .. +63} window into the editing buffer. */
    private void loadPage(int page) {
        loadingPage = true;
        try {
            pageBuffer.beginBatch();
            try {
                int base = page * PagedCellConfigs.PAGE_SIZE;
                if (cellConfig == null) {
                    // Empty bench: keep the buffer clear, clamp the page, let the finally blocks run.
                    currentPage = Math.min(page, pageCount - 1);
                    return;
                }
                for (int i = 0; i < PagedCellConfigs.PAGE_SIZE; i++) {
                    pageBuffer.setStack(i, base + i < cellConfig.size() ? cellConfig.getStack(base + i) : null);
                }
            } finally {
                pageBuffer.endBatchSuppressed();
            }
        } finally {
            loadingPage = false;
        }
        currentPage = page;
    }

    /**
     * The buffer's change listener: pushes the 63 edited slots back into the big inventory, whose own
     * listener persists the component onto the live cell stack.
     */
    private void writePageThrough() {
        if (loadingPage || isClientSide() || cellConfig == null) {
            return;
        }
        int base = currentPage * PagedCellConfigs.PAGE_SIZE;
        cellConfig.beginBatch();
        try {
            for (int i = 0; i < PagedCellConfigs.PAGE_SIZE && base + i < cellConfig.size(); i++) {
                cellConfig.setStack(base + i, pageBuffer.getStack(i));
            }
        } finally {
            cellConfig.endBatch();
        }
    }

    /**
     * Writes one editing slot exactly the way a {@code CellPartitionSlot} interaction would: through the
     * page buffer's change listener, so the write-through into the big inventory and the component save
     * both run. Public because the suite drives this handle rather than poking the private buffer.
     */
    public void setEditingSlot(int index, GenericStack stack) {
        pageBuffer.setStack(index, stack);
    }

    // ---------------------------------------------------------------- actions

    /** AE2's partition semantics over all pages: the cell's contents become the marks. */
    private void partitionFromCellContents() {
        if (isClientSide()) {
            return;
        }
        if (cellConfig == null) {
            return;
        }
        IECOStorageCell cell = drive.getCellInventory();
        List<AEKey> keys = new ArrayList<>();
        if (cell != null) {
            for (var entry : cell.getAvailableStacks()) {
                keys.add(entry.getKey());
            }
        }
        cellConfig.beginBatch();
        try {
            for (int i = 0; i < cellConfig.size(); i++) {
                cellConfig.setStack(i, i < keys.size() ? new GenericStack(keys.get(i), 0) : null);
            }
        } finally {
            cellConfig.endBatch();
        }
        loadPage(currentPage);
        drive.reloadCellConfiguration();
    }

    private void clearAllPages() {
        if (isClientSide() || cellConfig == null) {
            return;
        }
        cellConfig.beginBatch();
        try {
            for (int i = 0; i < cellConfig.size(); i++) {
                cellConfig.setStack(i, null);
            }
        } finally {
            cellConfig.endBatch();
        }
        loadPage(currentPage);
        drive.reloadCellConfiguration();
    }

    private void setFuzzyMode(FuzzyMode mode) {
        if (isClientSide() || cellStack == null
                || !(cellStack.getItem() instanceof ICellWorkbenchItem item)) {
            return;
        }
        item.setFuzzyMode(cellStack, mode);
        fuzzyOrdinal = mode.ordinal();
        drive.reloadCellConfiguration();
    }

    /**
     * AE2's workbench semantics, read off {@code CellWorkbenchMenu.isPartitionSlotEnabled}: with a
     * cell mounted the grid is gated by capacity, without one the KEEP_ON_REMOVE grid stays live so
     * the view survives the removal, while CLEAR_ON_REMOVE leaves the slots disabled - and
     * {@code CellPartitionSlot.getItem()} auto-clears every disabled slot during broadcast, which is
     * how AE2 itself implements "clear on remove". Replicating that here keeps both modes honest.
     */
    @Override
    public boolean isPartitionSlotEnabled(int slot) {
        if (cellConfig == null) {
            return getCopyMode() == CopyMode.KEEP_ON_REMOVE;
        }
        int capacity = typeCapacity();
        return capacity > 0 && currentPage * PagedCellConfigs.PAGE_SIZE + slot < capacity;
    }

    /**
     * The cell's type capacity; drives the tail-page slot gating. L1-family cells gate at their
     * declared type count (256 marks, so the fifth page shows its overflow squares as background).
     * Any other workbench-editable cell - the 3/10 small-bulk family, eco cells - gates at its own
     * config inventory size, AE2's workbench baseline. Returning the inventory size (not 0) for them
     * is load-bearing: with a 0 the whole grid reads as disabled and {@code CellPartitionSlot}'s
     * auto-clear wipes every mark the moment the menu broadcasts.
     */
    public int typeCapacity() {
        if (cellConfig == null) {
            return 0;
        }
        if (cellStack != null && cellStack.getItem() instanceof SimplifyStorageCellItem item) {
            return Math.min(item.getTotalTypes(), cellConfig.size());
        }
        return cellConfig.size();
    }

    @Override
    public boolean isSlotEnabled(int slot) {
        return upgrades != null && slot < upgrades.size();
    }

    private void onUpgradesChanged(ItemStack stack, IUpgradeInventory inventory) {
        if (!isClientSide()) {
            // A freshly installed fuzzy card changes partition matching; the cached cell engine must
            // rebuild before the next insert is gated by the new card.
            drive.reloadCellConfiguration();
        }
    }

    @Override
    public boolean stillValid(Player player) {
        // A vanilla MenuType path never runs AE2's menu-valid handshake, so AEBaseMenu's
        // isValidMenu() check would close this instantly; the drive is the only thing that matters.
        return !drive.isRemoved() && drive.getBlockPos() != null
                && player.distanceToSqr(drive.getBlockPos().getX() + 0.5D, drive.getBlockPos().getY() + 0.5D,
                        drive.getBlockPos().getZ() + 0.5D) < 64.0D;
    }

    @Override
    public void removed(Player player) {
        if (!isClientSide()) {
            drive.reloadCellConfiguration();
        }
        super.removed(player);
    }

    @Override
    public void broadcastChanges() {
        if (cellStack != null && cellStack.getItem() instanceof ICellWorkbenchItem item) {
            fuzzyOrdinal = item.getFuzzyMode(cellStack).ordinal();
        }
        rebindIfCellSwapped();
        super.broadcastChanges();
    }

    /**
     * The drive can swap or lose its cell while the menu is open; every derived handle then points at
     * a dead stack. Rebind on identity change. CLEAR vs KEEP needs no code here: the copy mode rides
     * {@link #isPartitionSlotEnabled}, whose disabled-slot auto-clear in {@code CellPartitionSlot}
     * wipes the editing view under CLEAR_ON_REMOVE and preserves it under KEEP_ON_REMOVE. Reloading
     * the page from the (new) cell's config fully overwrites the 63-slot buffer either way.
     */
    private void rebindIfCellSwapped() {
        if (isClientSide() || drive.getCellStack() == cellStack) {
            return;
        }
        cellStack = drive.getCellStack();
        var workbenchItem = cellStack == null ? null
                : cellStack.getItem() instanceof ICellWorkbenchItem item ? item : null;
        cellConfig = workbenchItem == null ? null : workbenchItem.getConfigInventory(cellStack);
        upgrades = cellStack == null ? null
                : UpgradeInventories.forItem(cellStack, UPGRADE_SLOTS, this::onUpgradesChanged);
        pageCount = cellConfig == null
                ? (getCopyMode() == CopyMode.KEEP_ON_REMOVE ? pageCount : 1)
                : Math.max(1, cellConfig.size() / PagedCellConfigs.PAGE_SIZE);
        if (cellConfig == null) {
            // KEEP keeps page and count so the caption still matches the surviving view; CLEAR's
            // view is being wiped by the disabled slots, so the caption resets to a single page.
            if (getCopyMode() != CopyMode.KEEP_ON_REMOVE) {
                currentPage = 0;
            }
            return;
        }
        loadPage(Math.min(currentPage, pageCount - 1));
    }

    /**
     * How many slots of the live view currently hold a mark. With a cell mounted that is the big
     * inventory across all pages; with the cell removed under KEEP_ON_REMOVE the editing buffer
     * still holds the visible marks, so read that instead of reporting an empty view.
     */
    public int markedCount() {
        var inventory = cellConfig != null ? cellConfig : pageBuffer;
        int marked = 0;
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i) != null) {
                marked++;
            }
        }
        return marked;
    }

    /**
     * Forwards to whichever {@link #upgrades} the rebind currently points at. The upgrade slots are
     * built once at menu construction; on hosts with an editable cell slot (the energized cell
     * workbench) the cell - and with it the component-backed upgrade inventory - can swap mid-session,
     * so the slots must keep addressing the live inventory through this indirection.
     */
    private final class DelegateUpgradeInventory implements InternalInventory {
        @Override
        public int size() {
            return upgrades == null ? 0 : upgrades.size();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return upgrades == null ? ItemStack.EMPTY : upgrades.getStackInSlot(slot);
        }

        @Override
        public void setItemDirect(int slot, ItemStack stack) {
            if (upgrades != null) {
                upgrades.setItemDirect(slot, stack);
            }
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return upgrades != null && upgrades.isItemValid(slot, stack);
        }
    }
}
