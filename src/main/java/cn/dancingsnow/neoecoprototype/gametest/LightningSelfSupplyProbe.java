package cn.dancingsnow.neoecoprototype.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.KeyCounter;
import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCells;
import com.moakiee.ae2lt.me.key.LightningKey;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Optional-dependency probe: every AE2LT class reference stays out of the main GameTest file. */
public final class LightningSelfSupplyProbe {
    private LightningSelfSupplyProbe() {
    }

    public static void check(GameTestHelper helper, Supplier<Item> item) {
        var stack = new ItemStack(item.get());
        var cell = ECOStorageCells.getCellInventory(stack, null);
        if (cell == null) {
            helper.fail("eco did not hand back a cell inventory for the lightning self-supply matrix");
            return;
        }
        var high = LightningKey.HIGH_VOLTAGE;
        var extreme = LightningKey.EXTREME_HIGH_VOLTAGE;
        var source = IActionSource.empty();

        var before = new KeyCounter();
        cell.getAvailableStacks(before);
        if (before.get(high) != 0L || before.get(extreme) != 0L) {
            helper.fail("a fresh lightning matrix already has a budget: high=" + before.get(high)
                    + " extreme=" + before.get(extreme));
            return;
        }
        if (cell.insert(high, 10L, Actionable.MODULATE, source) != 0L) {
            helper.fail("the lightning matrix accepted a deposit");
            return;
        }
        if (cell.extract(high, 10L, Actionable.SIMULATE, source) != 0L) {
            helper.fail("the lightning matrix offered lightning before its first refill");
            return;
        }
        if (cell.getStatus() != appeng.api.storage.cells.CellState.EMPTY) {
            helper.fail("an empty lightning matrix must show the green EMPTY light, got " + cell.getStatus());
            return;
        }

        // Two independently configured batches, live-read from the server config. The shipped defaults are
        // 60 high-voltage and 2 extreme-high-voltage; the guard reads them rather than pinning the numbers,
        // so a pack that tunes either still gets a meaningful check.
        long highBatch = LightningSelfSupplyCells.highVoltageBatch();
        long extremeBatch = LightningSelfSupplyCells.extremeHighVoltageBatch();
        LightningSelfSupplyCells.refillAllForTest();
        var after = new KeyCounter();
        cell.getAvailableStacks(after);
        if (after.get(high) != highBatch || after.get(extreme) != extremeBatch) {
            helper.fail("refill did not give each tier its own configured budget: high=" + after.get(high)
                    + " (want " + highBatch + ") extreme=" + after.get(extreme)
                    + " (want " + extremeBatch + ")");
            return;
        }
        if (cell.getStatus() != appeng.api.storage.cells.CellState.NOT_EMPTY) {
            helper.fail("a stocked lightning matrix must show the blue NOT_EMPTY light, never red FULL, got "
                    + cell.getStatus());
            return;
        }
        if (cell.extract(high, highBatch + 10L, Actionable.MODULATE, source) != highBatch) {
            helper.fail("the matrix handed out more than its high-voltage budget");
            return;
        }
        if (cell.extract(high, 1L, Actionable.MODULATE, source) != 0L) {
            helper.fail("the matrix handed out high voltage after its budget was spent");
            return;
        }
        long extremeTake = Math.min(1L, extremeBatch);
        if (cell.extract(extreme, extremeTake, Actionable.MODULATE, source) != extremeTake) {
            helper.fail("spending high voltage also spent the extreme-high-voltage budget");
            return;
        }
        var finalStacks = new KeyCounter();
        cell.getAvailableStacks(finalStacks);
        if (finalStacks.get(high) != 0L || finalStacks.get(extreme) != extremeBatch - extremeTake) {
            helper.fail("budget bookkeeping is wrong: high=" + finalStacks.get(high)
                    + " extreme=" + finalStacks.get(extreme));
            return;
        }
        if (cell.extract(extreme, extremeBatch - extremeTake, Actionable.MODULATE, source)
                != extremeBatch - extremeTake) {
            helper.fail("could not drain the last of the extreme-high-voltage budget");
            return;
        }
        if (cell.getStatus() != appeng.api.storage.cells.CellState.EMPTY) {
            helper.fail("a drained lightning matrix must go back to the green EMPTY light, got "
                    + cell.getStatus());
            return;
        }
        helper.succeed();
    }
}
