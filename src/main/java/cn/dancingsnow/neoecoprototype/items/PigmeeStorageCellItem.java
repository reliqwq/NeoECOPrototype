package cn.dancingsnow.neoecoprototype.items;

import appeng.api.stacks.AEKeyType;
import cn.dancingsnow.neoecoae.api.storage.INativeMEStorageRestrictedItem;
import cn.dancingsnow.neoecoprototype.tooltip.PigmeePink;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The pigmee matrix is the one L1 cell allowed into AE2's native ME drive and ME chest.
 *
 * <p>{@code ECOStorageCellItem} implements {@link INativeMEStorageRestrictedItem} with a default
 * {@code true}, which eco's {@code NativeMEStorageCellFilterMixin} uses to reject every ECO cell in
 * {@code DriveBlockEntity$CellValidInventoryFilter} and {@code MEChestBlockEntity$CellInventoryFilter}.
 * Overriding just this item's answer leaves every other ECO and L1 matrix under eco's original
 * restriction. The cell engine itself is still eco's: {@link PigmeeNativeDriveCellHandler} is the
 * AE2-side bridge that hands {@code ECOStorageCells.getCellInventory} to AE2's drive watcher.
 */
public final class PigmeeStorageCellItem extends SimplifyStorageCellItem
        implements INativeMEStorageRestrictedItem {

    public PigmeeStorageCellItem(Item.Properties properties) {
        super(properties, AEKeyType.items(), SimplifyStorageCellItem::getItemCellType, BYTES_2K5);
    }

    @Override
    public boolean isNativeMEStorageRestricted(ItemStack stack) {
        return false;
    }

    /** The pigmee matrix stands out in an inventory by painting its whole label pink. */
    @Override
    public Component getName(ItemStack stack) {
        return Component.literal(super.getName(stack).getString()).withStyle(PigmeePink.COLOR);
    }
}
