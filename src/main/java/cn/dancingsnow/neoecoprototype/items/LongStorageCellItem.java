package cn.dancingsnow.neoecoprototype.items;

import appeng.api.config.FuzzyMode;
import appeng.api.ids.AEComponents;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.core.AEConfig;
import appeng.items.storage.StorageCellTooltipComponent;
import appeng.util.ConfigInventory;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.api.storage.IBasicECOCellItem;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * A storage matrix that really banks what is put into it, up to {@code Long.MAX_VALUE} per key.
 *
 * <p>Unlike the infinite families, deposits are counted and withdrawals are limited to what is
 * stored - this is a reservoir, not a source. The ledger lives in AE2's own
 * {@link AEComponents#STORAGE_CELL_INV} component, which is persistent and network-synchronised
 * already, so no custom data component is needed. Cell arithmetic lives in
 * {@link LongStorageCellHandler}.
 */
public final class LongStorageCellItem extends Item implements IBasicECOCellItem {

    public static final double IDLE_DRAIN = 8.0D;
    /** The cell reports no byte ceiling: the only limit is the long on each key. */
    public static final long REPORTED_BYTES = Long.MAX_VALUE;
    /** One bound key, resolved lazily by the builder. */
    public static final int TOTAL_TYPES = 1;

    public static final ECOCellType CELL_TYPE = new ECOCellType(
            Component.translatable("eco_cell_type.neoecoprototype.long_storage"), TOTAL_TYPES, false);

    private final Supplier<AEKey> record;
    private final Supplier<ECOCellType> cellType;
    @Nullable
    private final ResourceLocation driveModel;

    public LongStorageCellItem(Properties properties, Supplier<AEKey> record,
                               @Nullable ResourceLocation driveModel) {
        super(properties.stacksTo(1));
        this.record = record;
        this.cellType = () -> CELL_TYPE;
        this.driveModel = driveModel;
    }

    /** The bound key; may throw on first read with a readable message when the id is missing. */
    public AEKey getRecord() {
        return record.get();
    }

    @Nullable
    public ResourceLocation getDriveModel() {
        return driveModel;
    }

    @Override
    public AEKeyType getKeyType() {
        return getRecord().getType();
    }

    @Override
    public long getBytes() {
        return REPORTED_BYTES;
    }

    @Override
    public int getBytesPerType() {
        return 1;
    }

    @Override
    public int getTotalTypes() {
        return TOTAL_TYPES;
    }

    @Override
    public double getIdleDrain() {
        return IDLE_DRAIN;
    }

    @Override
    public ECOCellType getCellType() {
        return cellType.get();
    }

    @Override
    public SimplifyTier getTier() {
        return SimplifyTier.L1;
    }

    /** Bound to one key, so there is no partition list to configure. */
    @Override
    public boolean isEditable(ItemStack stack) {
        return false;
    }

    @Override
    public ConfigInventory getConfigInventory(ItemStack stack) {
        return null;
    }

    @Override
    public FuzzyMode getFuzzyMode(ItemStack stack) {
        return FuzzyMode.IGNORE_ALL;
    }

    @Override
    public void setFuzzyMode(ItemStack stack, FuzzyMode mode) {
        // unsupported: one bound key
    }

    /** Hover preview shows the amount actually banked, not a fixed number. */
    @Override
    public Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (!AEConfig.instance().isTooltipShowCellContent()) {
            return Optional.empty();
        }
        return Optional.of(new StorageCellTooltipComponent(List.of(), contents(stack), false, false));
    }

    /** The NBT-backed ledger, as AE2's own component defines it. */
    static List<GenericStack> contents(ItemStack stack) {
        List<GenericStack> stored = stack.get(AEComponents.STORAGE_CELL_INV);
        return stored == null ? List.of() : stored;
    }
}
