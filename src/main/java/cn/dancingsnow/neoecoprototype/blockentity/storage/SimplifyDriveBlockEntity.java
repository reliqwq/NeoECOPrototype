package cn.dancingsnow.neoecoprototype.blockentity.storage;

import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.api.SimplifyPowerProfile;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.items.SimplifySmallBulkStorageCellItem;
import cn.dancingsnow.neoecoprototype.integration.ae2.SimplifyGridFacade;
import cn.dancingsnow.neoecoae.util.ICellHost;
import cn.dancingsnow.neoecoae.util.ServerTaskUtil;
import cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyDriveBlock;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCellItem;
import cn.dancingsnow.neoecoprototype.multiblock.calculator.SimplifyStorageClusterCalculator;
import cn.dancingsnow.neoecoprototype.multiblock.cluster.SimplifyStorageCluster;
import appeng.api.networking.IGridNodeListener;
import appeng.api.storage.IStorageMounts;
import appeng.api.storage.IStorageProvider;
import appeng.api.storage.cells.CellState;
import appeng.api.storage.cells.ISaveProvider;
import com.lowdragmc.lowdraglib2.syncdata.annotation.DescSynced;
import com.lowdragmc.lowdraglib2.syncdata.annotation.Persisted;
import com.lowdragmc.lowdraglib2.syncdata.annotation.RequireRerender;
import com.lowdragmc.lowdraglib2.syncdata.holder.blockentity.ISyncPersistRPCBlockEntity;
import com.lowdragmc.lowdraglib2.syncdata.storage.FieldManagedStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.fml.ModList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * L1 drive: hosts exactly one ECO-compatible storage cell (any cell accepted by
 * eco's {@link ECOStorageCells}, which includes this addon's L1 cells).
 * <p>
 * The drive follows eco's current storage contract: it is an
 * {@link IStorageProvider} and mounts its own cell through its multiblock grid
 * node once the cluster is formed.
 */
public class SimplifyDriveBlockEntity extends NEBlockEntity<SimplifyStorageCluster, SimplifyDriveBlockEntity>
        implements ISyncPersistRPCBlockEntity, ISaveProvider, IStorageProvider, ICellHost,
        // eco widened this into IECOCellWorkbenchDrive in their fc7b9bd7 (#156): the same six members, plus
        // reloadCellConfiguration(). The workbench's locator now accepts any host/drive pair answering those
        // interfaces, which is what lets our panel open AE2's cell workbench on an installed L1 cell.
        cn.dancingsnow.neoecoae.api.storage.IECOCellWorkbenchDrive {

    private final FieldManagedStorage syncStorage = new FieldManagedStorage(this);

    @DescSynced
    @Persisted
    @RequireRerender
    private ItemStack cellStack = ItemStack.EMPTY;
    /**
     * eco's shared priority API ({@code ECOStorageCellPriorities#resolve}) matches a click against this id,
     * and asks for it to change whenever the cell is replaced or the installation is reloaded - so a request
     * aimed at the cell that used to be here cannot reach the one that is. It is not persisted: loading the
     * drive mints a fresh one, which is also what makes a stale client window lose.
     */
    private java.util.UUID panelInteractionId = java.util.UUID.randomUUID();
    @Nullable
    private String lastMountDiagnostic;
    @Nullable
    private ItemStack cachedCellStack;
    @Nullable
    private IECOStorageCell cachedCellInventory;

    @DescSynced
    private boolean online;
    @DescSynced
    private boolean mounted;
    @DescSynced
    private CellState cellState = CellState.ABSENT;

    public SimplifyDriveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState, SimplifyStorageClusterCalculator::new);
    }

    @Override
    public FieldManagedStorage getSyncStorage() {
        return syncStorage;
    }

    /** Mark whether the cluster's storage interface currently mounts our cell. */
    public void setMounted(boolean mounted) {
        if (this.mounted != mounted) {
            this.mounted = mounted;
            setChanged();
            markForUpdate();
        }
    }

    public boolean isMounted() {
        return mounted;
    }

    public boolean isOnline() {
        return online;
    }

    public CellState getCellState() {
        return cellState;
    }

    public boolean isItemValid(ItemStack stack) {
        return ECOStorageCells.isCellHandled(stack);
    }

    @Nullable
    public ItemStack getCellStack() {
        return cellStack.isEmpty() ? null : cellStack;
    }

    public boolean hasCell() {
        return !cellStack.isEmpty();
    }

    /** The handle this drive's row in eco's storage panel is clicked through. */
    public java.util.UUID panelInteractionId() {
        return panelInteractionId;
    }

    // ==== eco's shared per-cell priority API (their answer to our issue #154) ======================
    //
    // This drive hosts exactly one cell, so the "installation" the interface talks about is this object and
    // not a slot index - the same shape eco's own ECODriveBlockEntity has.

    @Override
    public BlockPos getBlockPos() {
        return worldPosition.immutable();
    }

    @Override
    public java.util.UUID getCellInteractionId() {
        return panelInteractionId;
    }

    /**
     * Nothing here locks a cell in place. eco's own lock is its infinite-storage migration, which an L1 host
     * never runs (our panel answers the three infinite flags as false), so the one state that must refuse is
     * the server going down - removing a cell then would drop what it holds.
     */
    @Override
    public boolean canExtractCell() {
        return !isServerStopping();
    }

    @Override
    public int getConfiguredCellPriority() {
        return cellStack.isEmpty() ? 0 : cn.dancingsnow.neoecoae.grid.storage.cell.ECOStorageCellSettings.priority(cellStack);
    }

    /**
     * Whether eco still ships the bulk cell class our priority branch reaches for.
     *
     * <p>Loaded with {@code initialize = false} and remembered once, because this is not an optional-mod
     * question - eco is a hard dependency and {@code ModList.isLoaded("neoecoae")} is always true - it is a
     * question about the next eco release. {@code cn.dancingsnow.neoecoae.grid.storage.bulk.ECOBulkStorageCell} is
     * the implementation class, not an api interface, and no interface of eco's declares the setter, so the
     * only way to ask a bulk cell for its priority is to name it. Naming it on a path that runs would be a
     * {@code NoClassDefFoundError} the first time anyone set a priority on a foreign bulk cell, which is why
     * the name sits behind this flag: §4.2's own measurement is that a branch the JVM never reaches does not
     * resolve the class it mentions.</p>
     */
    private static final boolean ECO_BULK_CELL_PRESENT = ecoBulkCellPresent();

    private static boolean ecoBulkCellPresent() {
        try {
            Class.forName("cn.dancingsnow.neoecoae.grid.storage.bulk.ECOBulkStorageCell", false,
                    SimplifyDriveBlockEntity.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException gone) {
            NeoECOPrototype.LOGGER.warn("eco no longer ships its bulk cell class, so a priority set on an"
                    + " eco bulk cell in one of our drives is written to the stack like any other cell and"
                    + " eco will ignore it; our own cells are unaffected");
            return false;
        }
    }

    /**
     * Writes the offset onto the cell itself, which is where eco keeps it: a cell moved to another drive or
     * left in a chest carries its own priority, and nothing here has to be keyed by position or dimension
     * (§6). The bulk branch is eco's own, copied because our drive accepts foreign cells - an eco bulk cell
     * stores the figure in the cell object, not on the stack.
     */
    @Override
    public void setConfiguredCellPriority(int priority) {
        if (cellStack.isEmpty()
                || !cn.dancingsnow.neoecoae.grid.storage.cell.ECOStorageCellSettings.canConfigure(cellStack)) {
            return;
        }
        if (ECO_BULK_CELL_PRESENT && getCellInventory() instanceof cn.dancingsnow.neoecoae.grid.storage.bulk.ECOBulkStorageCell bulk) {
            bulk.setConfiguredStoragePriority(priority);
        } else {
            cn.dancingsnow.neoecoae.grid.storage.cell.ECOStorageCellSettings.setPriority(cellStack, priority);
        }
        // This is the one place cellStack is mutated in place rather than replaced, which is exactly the
        // case getCellInventory()'s comment asks a writer to handle: drop the cache, then remount.
        invalidateCellInventoryCache();
        notifyClusterStorageChanged();
        setChanged();
        markForUpdate();
    }

    /**
     * eco's cell workbench entry point ({@code IECOCellWorkbenchDrive}, their #156): it is called after the
     * workbench has written a filter, fuzzy mode or upgrade straight onto the installed stack, so the stack
     * object and its UUID stay the same and nothing else tells this drive anything changed. Without the
     * release the AE2 storage mount keeps judging the cell by the config it was opened with - a card put in
     * through the panel would show up in the tooltip and do nothing.
     *
     * <p>Shape copied from eco's own {@code ECODriveBlockEntity.reloadCellConfiguration}, minus the pending
     * write flush and the explicit persist: our drive does not implement {@code DeferredCellPersistence},
     * so eco's cell writes land immediately and there is nothing to flush.</p>
     */
    @Override
    public void reloadCellConfiguration() {
        if (level == null || level.isClientSide || cellStack.isEmpty()) {
            return;
        }
        ECOStorageCells.releaseCellInventory(cellStack, this);
        invalidateCellInventoryCache();
        notifyClusterStorageChanged();
        setChanged();
        markForUpdate();
    }

    /** @return true when the cell was inserted. */
    public boolean insertCell(ItemStack stack) {
        if (!cellStack.isEmpty() || !isItemValid(stack)) {
            return false;
        }
        invalidateCellInventoryCache();
        // HostDiskMenu confirms insertion by reference identity before it consumes the cursor stack.
        this.cellStack = stack.getCount() == 1 ? stack : stack.copyWithCount(1);
        panelInteractionId = java.util.UUID.randomUUID();
        updateCellState();
        syncCellBlockState();
        updateIdlePower();
        notifyClusterStorageChanged();
        setChanged();
        markForUpdate();
        return true;
    }

    /** @return the removed cell, or {@link ItemStack#EMPTY} when empty / locked. */
    public ItemStack removeCell() {
        if (cellStack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ECOStorageCells.releaseCellInventory(cellStack, this);
        ItemStack removed = cellStack;
        this.cellStack = ItemStack.EMPTY;
        panelInteractionId = java.util.UUID.randomUUID();
        invalidateCellInventoryCache();
        updateCellState();
        syncCellBlockState();
        updateIdlePower();
        notifyClusterStorageChanged();
        setChanged();
        markForUpdate();
        return removed;
    }

    /**
     * eco's {@link ICellHost} entry point. {@code null} clears the slot; a valid single cell
     * replaces whatever is already mounted, and the replaced cell is released and lost exactly as
     * eco's own drive loses it - a caller that must keep it removes the cell first. Everything else
     * is refused, and {@link ItemStack#EMPTY} is everything else: eco documents clearing as
     * {@code null}-only, and its own drive rejects an empty stack here too.
     */
    @Override
    public void setCellStack(@Nullable ItemStack stack) {
        if (stack == null) {
            removeCell();
        } else if (cellStack.isEmpty()) {
            insertCell(stack);
        } else if (isItemValid(stack)) {
            // Checked before the old cell is torn down: an invalid replacement must not cost the
            // player the cell that is already mounted.
            removeCell();
            insertCell(stack);
        }
    }

    /** Ask this drive's provider node to remount its cell. */
    private void notifyClusterStorageChanged() {
        if (level != null && !level.isClientSide && !isServerStopping()) {
            requestProviderUpdate();
            SimplifyStorageCluster cluster = getCluster();
            if (cluster != null) {
                SimplifyStorageHostBlockEntity controller = cluster.getController();
                if (controller != null) {
                    controller.invalidateStorageInterfaceTransferCache();
                }
                if (cluster.getTheInterface() != null) {
                    SimplifyGridFacade.requestStorageUpdate(cluster.getTheInterface().getMainNode());
                }
            }
        }
    }

    private void requestProviderUpdate() {
        SimplifyGridFacade.requestStorageUpdate(getMainNode());
    }

    @Nullable
    public IECOStorageCell getCellInventory() {
        if (cellStack.isEmpty()) {
            invalidateCellInventoryCache();
            return null;
        }
        // Reference-identity check on purpose: cellStack is only ever replaced
        // wholesale (insertCell/removeCell/loadTag), never mutated in place, so an
        // unchanged reference means unchanged cell contents. This is also the
        // safety net if a future path forgets to call invalidateCellInventoryCache();
        // any code that starts mutating cellStack in place must invalidate here too.
        if (cachedCellStack != cellStack) {
            cachedCellStack = cellStack;
            cachedCellInventory = ECOStorageCells.getCellInventory(cellStack, this);
        }
        return cachedCellInventory;
    }

    private void invalidateCellInventoryCache() {
        cachedCellStack = null;
        cachedCellInventory = null;
    }

    @Override
    public void onChunkUnloaded() {
        ECOStorageCells.releaseCellInventory(cellStack, this);
        super.onChunkUnloaded();
    }

    @Override
    public void setRemoved() {
        ECOStorageCells.releaseCellInventory(cellStack, this);
        super.setRemoved();
    }

    private void syncCellBlockState() {
        if (level == null || level.isClientSide || isServerStopping()) {
            return;
        }
        BlockState state = getBlockState();
        SimplifyDriveBlock.CellKind kind = getCellKind();
        BlockState newState = state.setValue(SimplifyDriveBlock.HAS_CELL, hasCell())
                .setValue(SimplifyDriveBlock.CELL_KIND, kind);
        if (newState != state) {
            level.setBlock(worldPosition, newState, Block.UPDATE_CLIENTS);
        }
    }

    private SimplifyDriveBlock.CellKind getCellKind() {
        if (cellStack.isEmpty() || !(cellStack.getItem() instanceof IECOStorageCellItem cellItem)) {
            return SimplifyDriveBlock.CellKind.ITEM;
        }
        if (cellItem.getKeyTypes().contains(appeng.api.stacks.AEKeyType.fluids())) {
            return SimplifyDriveBlock.CellKind.FLUID;
        }
        if (cellItem.getKeyTypes().stream().anyMatch(type -> "chemical".equals(type.getId().getPath()))) {
            return SimplifyDriveBlock.CellKind.CHEMICAL;
        }
        return SimplifyDriveBlock.CellKind.ITEM;
    }

    @Override
    public void mountInventories(IStorageMounts storageMounts) {
        SimplifyStorageCluster cluster = getCluster();
        SimplifyStorageHostBlockEntity controller = cluster == null ? null : cluster.getController();
        IECOStorageCell cell = getCellInventory();
        boolean transferMode = controller != null && controller.isStorageInterfaceTransferMode();
        boolean accepted = cell != null && isAcceptedByL1Host();
        boolean shouldMount = controller != null && !transferMode && cell != null && accepted;
        logMountDiagnostic(controller, cell, transferMode, accepted, shouldMount);
        // Same gate as eco's own drive: while the interface is in INPUT / OUTPUT mode the cells are the
        // transfer's source, so they must leave this grid - otherwise OUTPUT would insert back into them.
        if (shouldMount) {
            // The host's number is the baseline and the cell carries its own offset; eco's helper adds them
            // with integer saturation, which is also where the "marked bulk sits one above" rule lives.
            storageMounts.mount(cell, cn.dancingsnow.neoecoae.gui.storage.StoragePriority.mountPriority(
                    controller.getStoragePriority(), getConfiguredCellPriority()));
            setMounted(true);
            updateCellState();
            return;
        }
        setMounted(false);
        updateCellState();
    }

    private void logMountDiagnostic(@Nullable SimplifyStorageHostBlockEntity controller, @Nullable IECOStorageCell cell,
            boolean transferMode, boolean accepted, boolean shouldMount) {
        if (level == null || level.isClientSide) return;
        boolean ecoCellItem = !cellStack.isEmpty() && cellStack.getItem() instanceof IECOStorageCellItem;
        boolean basicCellItem = !cellStack.isEmpty()
                && cellStack.getItem() instanceof cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
        String itemId = cellStack.isEmpty() ? "<empty>"
                : BuiltInRegistries.ITEM.getKey(cellStack.getItem()).toString();
        String cellClass = cell == null ? "<null>" : cell.getClass().getName();
        String snapshot = "item=" + itemId + " ecoCellItem=" + ecoCellItem + " basicCellItem=" + basicCellItem
                + " factory=" + (cell != null) + " cellClass=" + cellClass + " host=" + (controller != null)
                + " transfer=" + transferMode + " accepted=" + accepted + " willMount=" + shouldMount
                + " mounted=" + mounted + " online=" + online;
        if (snapshot.equals(lastMountDiagnostic)) return;
        lastMountDiagnostic = snapshot;
        if (shouldMount) {
            NeoECOPrototype.LOGGER.info("drive mount candidate at {}: {} (mounted means submitted to AE2, not online)",
                    worldPosition, snapshot);
        } else {
            NeoECOPrototype.LOGGER.warn("drive not mounted at {}: {}", worldPosition, snapshot);
        }
    }

    /**
     * The cell this drive contributes to the host, or {@code null} when the host would refuse it. Used by the
     * interface transfer, which must see exactly the cells the mount path would see.
     */
    @Nullable
    public IECOStorageCell getAcceptedCellInventory() {
        IECOStorageCell cell = getCellInventory();
        return cell != null && isAcceptedByL1Host() ? cell : null;
    }

    /** L1-native cells, the L1 small-bulk cells, and explicit server whitelist entries may mount. */
    private boolean isAcceptedByL1Host() {
        if (cellStack.getItem() instanceof SimplifySmallBulkStorageCellItem) {
            return true;
        }
        IECOStorageCell cell = getCellInventory();
        SimplifyStorageCluster cluster = getCluster();
        SimplifyStorageHostBlockEntity controller = cluster == null ? null : cluster.getController();
        if (cell == null || controller == null) {
            return false;
        }
        if (controller.getTier().compareTo(cell.getTier()) >= 0) {
            return true;
        }
        String itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(cellStack.getItem()).toString();
        if (isOmniCellsItem(itemId)) {
            return true;
        }
        return NeoECOPrototypeServerConfig.current(NeoECOPrototypeServerConfig.L1_ADDITIONAL_STORAGE_CELLS).contains(itemId);
    }

    /** OmniCells is optional; use only its stable item namespace and never load its classes here. */
    private static boolean isOmniCellsItem(String itemId) {
        return ModList.get().isLoaded("ae2omnicells") && itemId.startsWith("ae2omnicells:");
    }

    @Override
    public void onReady() {
        getMainNode().addService(IStorageProvider.class, this);
        super.onReady();
        online = getMainNode().isOnline();
        updateCellState();
        updateIdlePower();
        requestProviderUpdate();
    }

    @Override
    public void onMainNodeStateChanged(IGridNodeListener.State reason) {
        if (isServerStopping()) {
            return;
        }
        super.onMainNodeStateChanged(reason);
        boolean nextOnline = getMainNode().isOnline();
        if (online != nextOnline) {
            online = nextOnline;
            setChanged();
            markForUpdate();
        }
        updateCellState();
        updateIdlePower();
        requestProviderUpdate();
        SimplifyStorageCluster cluster = getCluster();
        if (cluster != null && cluster.getTheInterface() != null) {
            SimplifyGridFacade.requestStorageUpdate(cluster.getTheInterface().getMainNode());
        }
    }

    private void updateIdlePower() {
        SimplifyPowerProfile profile = SimplifyPowerProfile.L1;
        double power = profile.storageDriveIdlePower();
        if (isFormed() && getCluster() != null && getCluster().getController() != null) {
            IECOStorageCell cell = getCellInventory();
            if (cell != null
                    && getCluster().getController().getTier().compareTo(cell.getTier()) >= 0) {
                power += profile.scale(cell.getIdleDrain());
            }
        }
        getMainNode().setIdlePowerUsage(power);
    }

    /**
     * Spill the inserted cell when the drive is broken / removed, exactly like
     * eco's own drive ({@code ECODriveBlockEntity#addAdditionalDrops}). AE2's
     * base block invokes this hook on removal and pops the returned stacks, so
     * the cell (whose data lives on the ItemStack itself) survives intact.
     * <p>NOTE: do NOT touch the level / block state in here - the block is
     * mid-removal; placing a block state (e.g. clearing HAS_CELL) would
     * resurrect the drive at this position and break its own loot drop.
     */
    @Override
    public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        super.addAdditionalDrops(level, pos, drops);
        if (!cellStack.isEmpty()) {
            ECOStorageCells.releaseCellInventory(cellStack, this);
            drops.add(cellStack);
            // Clear so a second invocation of this hook cannot drop it twice.
            cellStack = ItemStack.EMPTY;
            invalidateCellInventoryCache();
            invalidateStorageInterfaceTransferCache();
        }
    }

    private void invalidateStorageInterfaceTransferCache() {
        if (level == null || level.isClientSide) {
            return;
        }
        SimplifyStorageCluster cluster = getCluster();
        SimplifyStorageHostBlockEntity controller = cluster == null ? null : cluster.getController();
        if (controller != null) {
            controller.invalidateStorageInterfaceTransferCache();
        }
    }

    private void updateCellState() {
        if (level == null || level.isClientSide) {
            return;
        }
        IECOStorageCell cellInventory = getCellInventory();
        CellState nextState = cellInventory == null ? CellState.ABSENT : cellInventory.getStatus();
        if (cellState != nextState) {
            cellState = nextState;
            markForUpdate();
        }
    }

    @Override
    public void saveChanges() {
        if (cachedCellInventory != null) {
            cachedCellInventory.persist();
        }
        notifyPersistence();
    }

    public void notifyPersistence() {
        if (level instanceof ServerLevel serverLevel) {
            ServerTaskUtil.executeIfServerRunning(serverLevel, () -> {
                updateCellState();
                setChanged();
                markForUpdate();
            });
        }
    }

    @Override
    public void saveAdditional(CompoundTag data, HolderLookup.Provider registries) {
        super.saveAdditional(data, registries);
        data.put("cell", cellStack.saveOptional(registries));
    }

    @Override
    public void loadTag(CompoundTag data, HolderLookup.Provider registries) {
        super.loadTag(data, registries);
        invalidateCellInventoryCache();
        panelInteractionId = java.util.UUID.randomUUID();
        if (data.contains("cell")) {
            CompoundTag cellTag = data.getCompound("cell");
            cellStack = cellTag.isEmpty()
                    ? ItemStack.EMPTY
                    : ItemStack.parseOptional(registries, cellTag);
            // parseOptional answers EMPTY for a tag it cannot read, so a cell whose item or components
            // come from a mod that is gone would otherwise vanish from the drive without a word.
            if (!cellTag.isEmpty() && cellStack.isEmpty()) {
                NeoECOPrototype.LOGGER.warn("drive at {} dropped its stored cell on load because the tag"
                        + " no longer parses: {}", worldPosition, cellTag);
            }
        }
        invalidateStorageInterfaceTransferCache();
        updateCellState();
    }
}
