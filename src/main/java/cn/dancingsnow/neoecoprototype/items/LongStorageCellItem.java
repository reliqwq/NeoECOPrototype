package cn.dancingsnow.neoecoprototype.items;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A storage matrix that banks what is put into it, with a byte ceiling so high no real network reaches it.
 *
 * <p>It deliberately extends {@link ECOStorageCellItem} rather than carrying its own ledger. eco's
 * {@code ECOStorageCell} is the only cell implementation wired into the L9 drive's listing-change chain:
 * on every deposit it calls {@code DeferredCellPersistence.neoecoae$onCellContentsChanged}, which tells the
 * combined storage to re-poll its mounts. A third-party {@code IECOStorageCell} can bank items but never
 * appears in the terminal - which is why the first version of this cell could not be used in an eco host.
 *
 * <p>Capacity is {@code Long.MAX_VALUE / 2} bytes with one type costing one byte. eco bills
 * {@code ceil(stored / amountPerByte) + types x bytesPerType}, so an item cell (8 items per byte) tops out
 * around 1.15e18 items - far beyond anything a survival network can move, and safe from the saturating
 * arithmetic {@code ECOStorageCell} uses for used bytes. Idle drain is pinned to 8 AE/t: the base class's
 * usual {@code bytes / 1 MiB} derivation would be astronomical at this capacity.
 */
public final class LongStorageCellItem extends ECOStorageCellItem {

    public static final long TOTAL_BYTES = Long.MAX_VALUE / 2L;
    public static final int BYTES_PER_TYPE = 1;
    public static final int TOTAL_TYPES = 1;
    public static final double IDLE_DRAIN = 8.0D;

    public static final ECOCellType CELL_TYPE = new ECOCellType(
            Component.translatable("eco_cell_type.neoecoprototype.long_storage"), TOTAL_TYPES, false);

    private final Supplier<AEKey> record;

    public LongStorageCellItem(Properties properties, Supplier<AEKey> record,
                               @Nullable ResourceLocation driveModel) {
        super(properties.stacksTo(1), SimplifyTier.L1, recordKeyType(record),
                () -> CELL_TYPE, TOTAL_BYTES, BYTES_PER_TYPE, IDLE_DRAIN);
        this.record = record;
    }

    /** The bound key decides the medium; it resolves after the registry is ready, not at construction. */
    private static Supplier<AEKeyType> recordKeyType(Supplier<AEKey> record) {
        return () -> record.get().getType();
    }

    public AEKey getRecord() {
        return record.get();
    }
}
