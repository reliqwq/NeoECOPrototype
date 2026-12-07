package cn.dancingsnow.neoecoprototype.items;

import java.util.Collections;
import java.util.List;
import java.util.WeakHashMap;

/** Server-wide refill clock for the lightning matrix's finite budgets. Carries no optional mod types. */
public final class LightningSelfSupplyCells {
    public static final int REFILL_TICKS = 600;
    public static final int AMOUNT_PER_REFILL = 30;

    private static final java.util.Set<Refillable> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static long tick;

    private LightningSelfSupplyCells() {
    }

    public interface Refillable {
        void refill(long amount);
    }

    /** Called from the cell constructor; a WeakHashMap entry disappears with an unmounted cell. */
    public static void register(Refillable cell) {
        ACTIVE.add(cell);
    }

    public static void onServerTick() {
        if (++tick % REFILL_TICKS != 0) {
            return;
        }
        for (Refillable cell : List.copyOf(ACTIVE)) {
            cell.refill(AMOUNT_PER_REFILL);
        }
    }

    /** Deterministic gate for the optional-dependency GameTest; no waiting 600 ticks in a test. */
    public static void refillAllForTest() {
        for (Refillable cell : List.copyOf(ACTIVE)) {
            cell.refill(AMOUNT_PER_REFILL);
        }
    }
}
