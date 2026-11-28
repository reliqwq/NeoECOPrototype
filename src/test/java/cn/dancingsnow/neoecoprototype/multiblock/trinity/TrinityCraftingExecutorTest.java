package cn.dancingsnow.neoecoprototype.multiblock.trinity;

import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import appeng.api.networking.storage.IStorageService;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class TrinityCraftingExecutorTest {
    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        try (var loading = mockStatic(LoadingModList.class)) {
            var mods = mock(LoadingModList.class);
            when(mods.getModFiles()).thenReturn(java.util.List.of());
            loading.when(LoadingModList::get).thenReturn(mods);
            Bootstrap.bootStrap();
        }
    }

    @Test
    void waitingOutputScansAtMostOnceEveryFiveTicks() throws Exception {
        Fixture fixture = new Fixture(0, 10);

        for (int i = 0; i < 20; i++) {
            fixture.executor.tick(fixture.grid, fixture.source);
        }

        assertEquals(4, fixture.scans.get(), "a 20-tick wait should not scan the whole network every tick");
        assertEquals(TrinityCraftingExecutor.Phase.WAITING_OUTPUT, fixture.executor.phase());
    }

    @Test
    void completionUsesTheBaselineAndWaitsForTheNextPoll() throws Exception {
        Fixture fixture = new Fixture(7, 3);

        fixture.executor.tick(fixture.grid, fixture.source);
        assertEquals(0, fixture.executor.produced(), "pre-existing stock must not count as produced output");
        fixture.available.set(10);
        for (int i = 0; i < 4; i++) {
            fixture.executor.tick(fixture.grid, fixture.source);
        }
        assertEquals(TrinityCraftingExecutor.Phase.WAITING_OUTPUT, fixture.executor.phase(),
                "completion must not be reported before the scheduled inventory check");
        fixture.executor.tick(fixture.grid, fixture.source);

        assertEquals(TrinityCraftingExecutor.Phase.COMPLETED, fixture.executor.phase());
        assertEquals(3, fixture.executor.produced());
        assertEquals(2, fixture.scans.get());
    }

    @Test
    void timeoutBoundaryChecksLateOutputBeforeFailing() throws Exception {
        Fixture fixture = new Fixture(0, 4);

        for (int i = 0; i < 200; i++) {
            fixture.executor.tick(fixture.grid, fixture.source);
        }
        fixture.available.set(4);
        fixture.executor.tick(fixture.grid, fixture.source);

        assertEquals(TrinityCraftingExecutor.Phase.COMPLETED, fixture.executor.phase(),
                "output arriving on the timeout boundary must be checked before failure");
        assertEquals(4, fixture.executor.produced());
    }

    @Test
    void missingOutputStillTimesOut() throws Exception {
        Fixture fixture = new Fixture(0, 4);

        for (int i = 0; i < 202; i++) {
            fixture.executor.tick(fixture.grid, fixture.source);
        }

        assertEquals(TrinityCraftingExecutor.Phase.FAILED, fixture.executor.phase());
        assertEquals(0, fixture.executor.produced());
        assertEquals(42, fixture.scans.get(), "the timeout boundary must force an inventory check");
    }

    private static final class Fixture {
        private final TrinityCraftingExecutor executor = new TrinityCraftingExecutor(mock(ICraftingRequester.class));
        private final IGrid grid = mock(IGrid.class);
        private final IActionSource source = mock(IActionSource.class);
        private final AtomicInteger scans = new AtomicInteger();
        private final AtomicLong available;

        private Fixture(long baseline, long requested) throws Exception {
            available = new AtomicLong(baseline);
            IStorageService storageService = mock(IStorageService.class);
            MEStorage inventory = mock(MEStorage.class);
            AEItemKey target = AEItemKey.of(Items.OAK_PLANKS);
            KeyCounter counter = new KeyCounter();
            when(inventory.getAvailableStacks()).thenAnswer(invocation -> {
                scans.incrementAndGet();
                counter.reset();
                counter.add(target, available.get());
                return counter;
            });
            when(storageService.getInventory()).thenReturn(inventory);
            when(grid.getStorageService()).thenReturn(storageService);
            set("phase", TrinityCraftingExecutor.Phase.WAITING_OUTPUT);
            set("target", target);
            set("baseline", baseline);
            set("requested", requested);
        }

        private void set(String name, Object value) throws Exception {
            Field field = TrinityCraftingExecutor.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(executor, value);
        }
    }
}
