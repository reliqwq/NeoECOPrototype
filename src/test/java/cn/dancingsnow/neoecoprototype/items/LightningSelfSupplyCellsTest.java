package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

final class LightningSelfSupplyCellsTest {
    // The register/fillAll race was measured with the synchronized blocks removed: this test went red.
    @Test
    void refillSnapshotSurvivesConcurrentRegistrations() throws Exception {
        int writers = 4;
        int perWriter = 250;
        int readers = 3;
        int passes = 40;
        List<Fake> registered = Collections.synchronizedList(new ArrayList<>());
        AtomicReference<Throwable> failure = new AtomicReference<>();
        ExecutorService pool = Executors.newFixedThreadPool(writers + readers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int w = 0; w < writers; w++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < perWriter; i++) {
                        Fake cell = new Fake();
                        registered.add(cell);
                        LightningSelfSupplyCells.register(cell);
                    }
                    return null;
                }));
            }
            for (int r = 0; r < readers; r++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    for (int i = 0; i < passes; i++) {
                        LightningSelfSupplyCells.refillAllForTest();
                        Thread.yield();
                    }
                    return null;
                }));
            }
            start.countDown();
            for (Future<?> future : futures) {
                try {
                    future.get(30, TimeUnit.SECONDS);
                } catch (Throwable thrown) {
                    failure.compareAndSet(null, thrown);
                }
            }
        } finally {
            pool.shutdownNow();
        }

        assertNull(failure.get(), "a register/refill race escaped: " + failure.get());
        assertFalse(registered.isEmpty(), "the fixture registered nothing");
        LightningSelfSupplyCells.refillAllForTest();
        assertTrue(registered.stream().allMatch(cell -> cell.refills.get() > 0),
                "a concurrently registered cell was lost from the refill snapshot");
    }

    private static final class Fake implements LightningSelfSupplyCells.Refillable {
        private final AtomicInteger refills = new AtomicInteger();

        @Override
        public void refill(long high, long extreme) {
            refills.incrementAndGet();
        }
    }
}
