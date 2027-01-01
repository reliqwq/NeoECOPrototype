package cn.dancingsnow.neoecoprototype.mixin;

import appeng.api.stacks.GenericStack;
import appeng.blockentity.misc.CellWorkbenchBlockEntity;
import appeng.helpers.externalstorage.GenericStackInv;
import cn.dancingsnow.neoecoprototype.items.PagedCellConfigs;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Version lock: AE2 19.2.17, {@code CellWorkbenchBlockEntity.copy(GenericStackInv, GenericStackInv)}.
 * Undo condition: {@code javap -c copy} no longer shows a trailing clear-to-null loop as the method's
 * second {@code GenericStackInv.setStack} invocation, or AE2 grows native partition paging - either way
 * this class is dropped.
 *
 * <p>What this protects: {@code copy} moves marks between the standalone AE2 cell workbench and the
 * cell, and after copying {@code min(a, b)} slots it clears every remaining slot of the larger side.
 * With a paged cell ({@code PagedCellConfigs}, n x 63 slots) the workbench still edits 63 slots at a
 * time, so {@code copy(workbench -> cell)} would null out slots 64..n x 63 - silently erasing every
 * mark the 63-slot view cannot see. This guard skips that clear when the target is a paged inventory:
 * the first 63 slots stay editable exactly as before, and everything past them is left alone.</p>
 *
 * <p>The other direction ({@code cell -> workbench}) never reaches the tail loop, because a paged cell
 * is strictly larger than the workbench view; small cells (small-bulk, chemical) keep the stock clear
 * behaviour, which is what wipes stale marks when a smaller cell replaces a bigger one in the
 * workbench.</p>
 */
@Mixin(CellWorkbenchBlockEntity.class)
public abstract class WorkbenchPagedTailGuardMixin {

    /**
     * ordinal = 1 is the tail loop's {@code setStack(i, null)}; ordinal 0 is the main copy loop. The
     * {@code stack == null} check is redundant by construction - the tail loop only ever passes null -
     * and keeps the guard honest if the method ever grows a third call site ahead of this one.
     */
    @WrapOperation(method = "copy", at = @At(value = "INVOKE", target =
            "Lappeng/helpers/externalstorage/GenericStackInv;setStack(ILappeng/api/stacks/GenericStack;)V",
            ordinal = 1))
    private static void neoecoprototype$keepPagedTail(GenericStackInv target, int slot, GenericStack stack,
                                                      Operation<Void> original) {
        if (stack == null && target.size() > PagedCellConfigs.PAGE_SIZE) {
            return;
        }
        original.call(target, slot, stack);
    }
}
