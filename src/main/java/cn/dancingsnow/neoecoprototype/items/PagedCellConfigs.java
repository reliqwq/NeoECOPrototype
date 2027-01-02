package cn.dancingsnow.neoecoprototype.items;

import appeng.api.ids.AEComponents;
import appeng.api.stacks.AEKeyType;
import appeng.api.stacks.GenericStack;
import appeng.util.ConfigInventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Set;

/**
 * {@code n x 63} partition inventories for our editable storage cells.
 *
 * <p>AE2's {@code CellConfig.create} hard-caps a cell's partition inventory at 63 slots (its
 * precondition rejects anything outside {@code [1, 63]}), so a 256-type L1 matrix could only ever be
 * marked with 63 of them. The cell engine itself is size-agnostic - {@code ECOStorageCell} rebuilds its
 * partition from {@code item.getConfigInventory(stack).keySet()} - so enlarging the inventory on the item
 * is all it takes; the workbench side needs paging and is {@code PagedCellConfigMenu}'s problem.</p>
 *
 * <p>Persistence reuses AE2's own component and format, {@code STORAGE_CELL_CONFIG_INV} as a
 * {@code List<GenericStack>} written with {@code toList()} and read with {@code readFromList()} - the
 * exact pair {@code CellConfig$Holder} uses. That is what makes the migration free: a cell marked under
 * the old 63-slot regime already carries its marks in that component, and reading the same list into the
 * first 63 slots of the enlarged inventory preserves every one of them with no conversion pass.</p>
 */
public final class PagedCellConfigs {

    /** One page of marks - the size AE2's workbench config inventory and its screen grid are written for. */
    public static final int PAGE_SIZE = 63;

    /**
     * Hard cap of {@value #MAX_PAGES} pages ({@value #MAX_PAGES} x 63 = 315 slots) no matter how many
     * types a cell advertises. Beyond the cap the leftover types simply stay unmarkable - a 512-type
     * omni cell gets five pages of 315, the same shape as our 256-type L1 family and eco's 315-type
     * 16M, which is the point: one bounded, predictable grid everywhere instead of a page count that
     * scales with whatever the biggest cell on the market advertises.
     */
    public static final int MAX_PAGES = 5;

    private PagedCellConfigs() {
    }

    /** Smallest page count that fits {@code totalTypes} marks, rounded up to whole 63-slot pages, capped at {@link #MAX_PAGES}. */
    static int pagesFor(int totalTypes) {
        return Math.min(MAX_PAGES, Math.max(1, (totalTypes + PAGE_SIZE - 1) / PAGE_SIZE));
    }

    /**
     * Builds the enlarged partition inventory for {@code stack}, seeded from whatever the component
     * already holds. The change listener writes the whole inventory back on every mutation, so the page
     * buffer flushes in {@code PagedCellConfigMenu} persist immediately rather than on close.
     *
     * <p>The write-back is tail-trimmed ({@link #trimTrailingNulls}): {@code GenericStackInv.toList()}
     * copies all {@code n x 63} slots including nulls, and a cell with two marks would otherwise carry
     * a 315-entry component (AE2's own 63-slot regime shipped the same all-slots shape at 63, so the
     * trim is also what keeps our cells from carrying five times its bloat). Reading fills the front
     * slots and ignores the shorter list, so a trimmed write is invisible to every reader.</p>
     *
     * <p>Public because the paging mixins swap this in for stock big cells whose config inventory is
     * pinned at 63 slots no matter how many types the cell advertises - same component, same format,
     * so the swap is invisible to every reader. {@code EcoCellConfigPagingMixin} passes the cell's own
     * key types; {@code CreativeCellConfigPagingMixin} passes {@code null}, which skips
     * {@code supportedTypes} and lands on the builder default {@code AEKeyTypes.getAll()} - exactly
     * what AE2's stock {@code CellConfig.create} builds with, so the creative cell's markable key
     * space never narrows. Scope note: omni cells and the EAEP/lightning infinite disks also advertise
     * more than 63 types, but injecting into other mods' class trees for a markable range nobody uses
     * was declined - the widening deliberately stops at eco's own cells, our matrices, and the
     * creative cell.</p>
     *
     * @param keyTypes   the supported key types, or {@code null} for "everything registered" (the
     *                   {@code CellConfig.create} default)
     */
    public static ConfigInventory pagedInventory(ItemStack stack, Set<AEKeyType> keyTypes, int totalTypes) {
        int slots = pagesFor(totalTypes) * PAGE_SIZE;
        ConfigInventory[] holder = new ConfigInventory[1];
        var builder = ConfigInventory.configTypes(slots);
        if (keyTypes != null) {
            builder = builder.supportedTypes(keyTypes);
        }
        holder[0] = builder
                .changeListener(() -> stack.set(AEComponents.STORAGE_CELL_CONFIG_INV,
                        trimTrailingNulls(holder[0].toList())))
                .build();
        holder[0].beginBatch();
        try {
            holder[0].readFromList(stack.getOrDefault(AEComponents.STORAGE_CELL_CONFIG_INV, List.of()));
        } finally {
            holder[0].endBatchSuppressed();
        }
        return holder[0];
    }

    /** The same list with trailing null slots dropped - marks never live past the last one. */
    private static List<GenericStack> trimTrailingNulls(List<GenericStack> full) {
        int last = full.size();
        while (last > 0 && full.get(last - 1) == null) {
            last--;
        }
        return full.subList(0, last);
    }
}
