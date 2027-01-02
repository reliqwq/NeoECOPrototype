package cn.dancingsnow.neoecoprototype.integration.omni;

import cn.dancingsnow.neoecoae.integration.ae2omnicells.NEOmniCellTypes;
import cn.dancingsnow.neoecoae.integration.ae2omnicells.item.ECOUniversalStorageCellItem;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import net.minecraft.world.item.Item;

/** L1 quantum matrix using eco's unlimited-type OmniCells backend. */
public final class SimplifyQuantumStorageCellItem extends ECOUniversalStorageCellItem {
    // The surcharged 1K, same as the item / fluid / chemical / FE families as of 1.4.6. The 1M is where this
    // family is on its own: reliqwq asked for the quantum matrix's top rung to be worth more, so it carries
    // +50% (1572864 bytes) while the other three omni families - and appflux's and our own rungs - stay at
    // the raw 1048576. That makes a quantum 1M half again a universal 1M, which is the point of the rung.
    public static final long BYTES_1K = (1L << 10) * 5 / 4;
    public static final long BYTES_1M = (1L << 20) * 3 / 2;
    public static final int UNLIMITED_TYPES = -1;
    public static final double IDLE_DRAIN = 8.0D;

    public static cn.dancingsnow.neoecoae.api.storage.ECOCellType getQuantumCellType() {
        return NEOmniCellTypes.QUANTUM_OMNI.get();
    }

    /**
     * Enlarged partition inventory, same shape as {@code SimplifyStorageCellItem}'s override: the
     * inherited OmniCells implementation pins the marks at AE2's 63 slots. The quantum matrix advertises
     * unlimited types ({@code UNLIMITED_TYPES = -1}), so there is no total to round up from - the
     * override feeds the five-page cap directly, which {@code pagesFor} caps at exactly
     * {@link cn.dancingsnow.neoecoprototype.items.PagedCellConfigs#MAX_PAGES} pages. The storage backend
     * is eco's own {@code neoecoae:quantum_omni} cell type reading the partition from
     * {@code getConfigInventory().keySet()}, so overriding this on our own class is the whole fix -
     * no mixin into OmniCells' class tree.
     */
    @Override
    public appeng.util.ConfigInventory getConfigInventory(net.minecraft.world.item.ItemStack stack) {
        return cn.dancingsnow.neoecoprototype.items.PagedCellConfigs.pagedInventory(stack, getKeyTypes(),
                cn.dancingsnow.neoecoprototype.items.PagedCellConfigs.MAX_PAGES
                        * cn.dancingsnow.neoecoprototype.items.PagedCellConfigs.PAGE_SIZE);
    }

    public SimplifyQuantumStorageCellItem(Item.Properties properties, long bytes) {
        super(properties, SimplifyTier.L1, NEOmniCellTypes.QUANTUM_OMNI::get,
                IDLE_DRAIN, UNLIMITED_TYPES, bytes);
    }
}
