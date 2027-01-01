package cn.dancingsnow.neoecoprototype.blockentity.storage;

import appeng.api.inventories.InternalInventory;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.blockentity.AEBaseInvBlockEntity;
import appeng.util.inv.AppEngInternalInventory;
import appeng.util.inv.filter.IAEItemFilter;
import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import cn.dancingsnow.neoecoae.api.storage.IECOCellWorkbenchDrive;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.api.WorkbenchCellStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * The energized cell workbench: a standalone bench whose one cell slot feeds the paged cell config
 * menu ({@code PagedCellConfigMenu}). Unlike a drive or the energized ME chest, the cell sits in an
 * editable slot here - it can be inserted and removed while the screen is open, and the menu's
 * copy-mode rebind decides what happens to the visible marks when it leaves.
 *
 * <p>Implements {@link IECOCellWorkbenchDrive} with stub geometry: there is no grid node, no cell
 * engine and no power behind this bench, so {@link #reloadCellConfiguration()} is a no-op (the menu
 * calls it for the drive-shaped hosts where a cached engine must rebuild; a bench has nothing to
 * rebuild) and {@link #getCellInventory()} fabricates a fresh cell view on demand purely so the
 * partition-from-contents action can read what the cell holds. Inventory persistence is handled by
 * AE2's {@link AEBaseInvBlockEntity} through {@link #getInternalInventory()}.</p>
 */
public class SimplifyCellWorkbenchBlockEntity extends AEBaseInvBlockEntity
        implements IECOCellWorkbenchDrive, WorkbenchCellStorage, appeng.api.storage.cells.ISaveProvider {

    /** Cells are big stacks but never stack; a 64 limit keeps any single-cell item placeable. */
    private static final int SLOT_LIMIT = 64;

    private final AppEngInternalInventory cellStorage = new AppEngInternalInventory(this, 1, SLOT_LIMIT,
            new IAEItemFilter() {
                @Override
                public boolean allowInsert(InternalInventory inventory, int slot, ItemStack stack) {
                    return isItemValid(stack);
                }
            });

    /**
     * Not client-synced on purpose - the paged menu's client factory locates the host by block pos
     * only (eco's own workbench host passes {@code isValidFor} on the client for the same reason);
     * staleness checks against this id run server side inside {@code PagedCellConfigMenu}.
     */
    private final java.util.UUID interactionId = java.util.UUID.randomUUID();

    public SimplifyCellWorkbenchBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.neoecoprototype.energized_cell_workbench");
    }

    // ------------------------------------------------------------- AEBaseInvBlockEntity

    @Override
    public InternalInventory getInternalInventory() {
        return cellStorage;
    }

    // ------------------------------------------------------------- WorkbenchCellStorage

    @Override
    public InternalInventory getCellStorage() {
        return cellStorage;
    }

    // ------------------------------------------------------------- IECOCellWorkbenchDrive

    @Override
    public ItemStack getCellStack() {
        return cellStorage.getStackInSlot(0);
    }

    @Override
    public void setCellStack(ItemStack stack) {
        cellStorage.setItemDirect(0, stack);
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ICellWorkbenchItem;
    }

    @Override
    public boolean canExtractCell() {
        return true;
    }

    @Override
    public java.util.UUID getCellInteractionId() {
        return interactionId;
    }

    @Override
    public int getConfiguredCellPriority() {
        return 0;
    }

    @Override
    public void setConfiguredCellPriority(int priority) {
        // A bench drives no engine; priorities have no meaning here.
    }

    @Override
    public void reloadCellConfiguration() {
        // No cell engine behind a bench - nothing to rebuild. The menu drives this on every page
        // switch for the drive-shaped hosts; a no-op here is the correct bench behaviour.
    }

    @Nullable
    @Override
    public IECOStorageCell getCellInventory() {
        var stack = getCellStack();
        return stack.isEmpty() ? null : ECOStorageCells.getCellInventory(stack, this);
    }
}
