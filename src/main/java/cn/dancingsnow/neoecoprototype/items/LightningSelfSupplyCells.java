package cn.dancingsnow.neoecoprototype.items;

import java.util.Collections;
import java.util.List;
import java.util.WeakHashMap;

/** Server-wide refill clock for the lightning matrix's finite budgets. Carries no optional mod types. */
public final class LightningSelfSupplyCells {
    public static final int REFILL_TICKS = 600;

    private static final java.util.Set<Refillable> ACTIVE =
            Collections.newSetFromMap(new WeakHashMap<>());
    private static long tick;

    private LightningSelfSupplyCells() {
    }

    public interface Refillable {
        void refill(long high, long extreme);
    }

    /** Live-read on every tick so a config edit applies without a restart (AGENTS §7). */
    public static long highVoltageBatch() {
        return cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig
                .lightningHighVoltagePerBatch();
    }

    public static long extremeHighVoltageBatch() {
        return cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig
                .lightningExtremeHighVoltagePerBatch();
    }

    /** Called from the cell constructor; a WeakHashMap entry disappears with an unmounted cell. */
    public static void register(Refillable cell) {
        ACTIVE.add(cell);
    }

    public static void onServerTick() {
        if (++tick % REFILL_TICKS != 0) {
            return;
        }
        fillAll();
    }

    /** Deterministic gate for the optional-dependency GameTest; no waiting 600 ticks in a test. */
    public static void refillAllForTest() {
        fillAll();
    }

    private static void fillAll() {
        long high = highVoltageBatch();
        long extreme = extremeHighVoltageBatch();
        for (Refillable cell : List.copyOf(ACTIVE)) {
            cell.refill(high, extreme);
        }
    }
}
