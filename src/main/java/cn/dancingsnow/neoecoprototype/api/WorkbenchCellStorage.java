package cn.dancingsnow.neoecoprototype.api;

import appeng.api.inventories.InternalInventory;

/**
 * Marks a paged-cell-config host whose cell physically sits in an editable slot - the energized cell
 * workbench, as opposed to a drive or chest where the cell stays mounted. The menu binds a real slot
 * to {@link #getCellStorage()} instead of showing the read-only preview, so the cell can be swapped
 * while the screen is open; the menu's cell-swap rebind (copy mode) then drives the follow-up.
 */
public interface WorkbenchCellStorage {

    /** The one-slot cell inventory of the workbench. */
    InternalInventory getCellStorage();
}
