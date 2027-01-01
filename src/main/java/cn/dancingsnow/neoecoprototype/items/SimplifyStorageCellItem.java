package cn.dancingsnow.neoecoprototype.items;

import appeng.api.stacks.AEKeyType;
import cn.dancingsnow.neoecoae.api.storage.ECOCellType;
import cn.dancingsnow.neoecoae.items.ECOStorageCellItem;
import cn.dancingsnow.neoecoprototype.api.EcoCellTypes;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/**
 * L1 storage matrix cells (1 KiB / 16 KiB / 64 KiB / 1 MiB / 4 MiB).
 *
 * <p>Extends eco's {@link ECOStorageCellItem} so that eco's registered
 * {@code IECOCellHandler} already recognises it ({@code instanceof} check) and
 * routes all cell-engine work (persistence, partition list, upgrades, tooltips)
 * to eco's {@code ECOStorageCell} implementation - we never re-implement the
 * cell itself. The byte / per-type / type-count values are overridden so the L1
 * cells have their own lower capacity regardless of how the base class derives
 * them from the tier.
 *
 * <p>Capacity ladder uses 256 storage types with a bytes-per-type ratio of 1/256:
 * 1 KiB = 1 &lt;&lt; 10, 16 KiB = 1 &lt;&lt; 14, 64 KiB = 1 &lt;&lt; 16,
 * 1 MiB = 1 &lt;&lt; 20, 4 MiB = 1 &lt;&lt; 22.
 */
public class SimplifyStorageCellItem extends ECOStorageCellItem {

    /**
     * The three small rungs carry a 25% surcharge over the power-of-two name: AE2's own 1K cell holds 1024
     * bytes and ours holds 1280, so a pair side by side in one drive stores different amounts under the same
     * "1K" label. The ids, models, lang and recipes still say 1k / 16k / 64k on purpose - those strings are
     * the save keys, and renaming one would strand every cell already placed in a world for a label nobody
     * reads off the ground.
     */
    /** 1 KiB + 25% = 1280 bytes. */
    public static final long BYTES_1K = (1L << 10) * 5 / 4;
    /** 16 KiB + 25% = 20480 bytes. */
    public static final long BYTES_16K = (1L << 14) * 5 / 4;
    /** 64 KiB + 25% = 81920 bytes. */
    public static final long BYTES_64K = (1L << 16) * 5 / 4;
    /** 1 MiB */
    public static final long BYTES_1M = 1L << 20;
    /** 4 MiB */
    public static final long BYTES_4M = 1L << 22;

    /**
     * 2.5 KiB - the deliberately small capacity of the pigmee matrix.
     * 2560 = 2.5 x 1024, so the cell reads as "2.5k" next to eco's k/M/MiB ladder.
     */
    public static final long BYTES_2K5 = 2560L;

    /** The type cap every L1 matrix is written with; {@link #typeFee} prices against it. */
    public static final int MATRIX_TYPES = 256;

    /**
     * The one rule for what a type costs: filling the whole type cap spends a fifth of the cell.
     *
     * <p>eco bills a type by reserving {@code bytesPerType} for it for the life of the cell
     * ({@code usedBytes = ceil(amount / 8) + types x bytesPerType}, measured on 21.2.17), so this number is
     * not a per-item price - it is the price of the type existing at all. Our rungs were written as
     * {@code bytes / totalTypes}, which reserves the entire cell and leaves a fully typed 1M matrix unable
     * to hold one single item; eco's own ladder lands at 15.4% of an L4 cell and 3.85% of an L9 one at its
     * 315 item types. A fifth is the same shape as eco's bottom rung and is what a player asked for on
     * 2026-11-15. The floor of one byte keeps a small cell from letting types cost nothing.</p>
     */
    public static int typeFee(long bytes, int totalTypes) {
        return (int) Math.max(1L, bytes / (5L * Math.max(1, totalTypes)));
    }

    private final long bytes;
    private final int bytesPerType;
    private final int totalTypes;

    /** Resolve after eco's custom registry has finished loading. */
    public static ECOCellType getItemCellType() {
        return EcoCellTypes.require("items");
    }

    /** Resolve after eco's custom registry has finished loading. */
    public static ECOCellType getFluidCellType() {
        return EcoCellTypes.require("fluids");
    }

    /**
     * ECO MEGA item type used by the small-bulk matrix family, or the plain item type if eco stops
     * registering it - see {@code EcoCellTypes.bulkOrPlain} for why the throw was the wrong answer here.
     */
    public static ECOCellType getMegaItemCellType() {
        return EcoCellTypes.bulkOrPlain("mega_item", "items");
    }

    /** 1 MiB cell with the original L1 tuning. */
    public SimplifyStorageCellItem(Item.Properties properties, AEKeyType keyType, Supplier<ECOCellType> cellType) {
        this(properties, keyType, cellType, BYTES_1M, 1 << 12, 256);
    }

    /** Cell with the L1 type layout: 256 types, each costing bytes / 256. */
    public SimplifyStorageCellItem(Item.Properties properties, AEKeyType keyType, Supplier<ECOCellType> cellType,
                                   long bytes) {
        this(properties, keyType, cellType, bytes, typeFee(bytes, MATRIX_TYPES), MATRIX_TYPES);
    }

    public SimplifyStorageCellItem(Item.Properties properties, AEKeyType keyType, Supplier<ECOCellType> cellType,
                                   long bytes, int bytesPerType, int totalTypes) {
        // Idle drain scales with capacity exactly like eco's tier-derived cells
        // (totalBytes / 1 MiB AE per tick) instead of staying at the tier's 1.0.
        super(properties, SimplifyTier.L1, keyType, cellType, bytes, bytesPerType, (double) bytes / (1L << 20));
        this.bytes = bytes;
        this.bytesPerType = bytesPerType;
        this.totalTypes = totalTypes;
    }

    /**
     * The same cell for a medium whose key type lives in an optional mod: eco stores the supplier and only
     * asks it when a stack actually reports its key type, so naming the foreign class inside that supplier
     * does not resolve it at registration time.
     */
    public SimplifyStorageCellItem(Item.Properties properties, Supplier<AEKeyType> keyType,
                                   Supplier<ECOCellType> cellType, long bytes, int bytesPerType, int totalTypes) {
        super(properties, SimplifyTier.L1, keyType, cellType, bytes, bytesPerType, (double) bytes / (1L << 20));
        this.bytes = bytes;
        this.bytesPerType = bytesPerType;
        this.totalTypes = totalTypes;
    }

    @Override
    public long getBytes() {
        return bytes;
    }

    @Override
    public int getBytesPerType() {
        return bytesPerType;
    }

    @Override
    public int getTotalTypes() {
        return totalTypes;
    }

    /**
     * Enlarged partition inventory: AE2's {@code CellConfig} pins a cell's marks at 63 slots, which
     * capped a 256-type matrix at 63 marks. The cell engine reads its partition from
     * {@code getConfigInventory().keySet()}, so serving it {@code n x 63} slots here lifts the cap for
     * every consumer - eco's own workbench flow included. Marks already stored under the old regime live
     * in the same component in the same format, so they land in the first page unchanged
     * ({@link PagedCellConfigs} for the full rationale).
     *
     * <p>One caveat survives: the standalone AE2 cell workbench still edits 63 slots at a time, and its
     * copy helper clears everything past its own size - {@code WorkbenchPagedTailGuardMixin} keeps that
     * clear off this cell so its marks cannot be silently truncated there.</p>
     */
    @Override
    public appeng.util.ConfigInventory getConfigInventory(net.minecraft.world.item.ItemStack stack) {
        return PagedCellConfigs.pagedInventory(stack, getKeyTypes(), totalTypes);
    }
}
