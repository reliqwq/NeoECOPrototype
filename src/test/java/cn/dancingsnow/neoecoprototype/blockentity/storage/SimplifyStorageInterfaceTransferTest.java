package cn.dancingsnow.neoecoprototype.blockentity.storage;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.multiblock.cluster.SimplifyStorageCluster;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SimplifyStorageInterfaceTransferTest {

    private static AEItemKey stone;

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        try (var loading = mockStatic(LoadingModList.class)) {
            var mods = mock(LoadingModList.class);
            when(mods.getModFiles()).thenReturn(List.of());
            loading.when(LoadingModList::get).thenReturn(mods);
            Bootstrap.bootStrap();
        }
        stone = AEItemKey.of(Items.STONE);
    }

    @Test
    void acceptedCellsAreScannedOnceUntilInvalidated() throws Exception {
        Fixture fixture = new Fixture();
        IECOStorageCell cell = mock(IECOStorageCell.class);
        when(fixture.drive.getAcceptedCellInventory()).thenReturn(cell);

        MEStorage first = fixture.storage();
        MEStorage second = fixture.storage();

        assertSame(first, second);
        verify(fixture.cluster, times(1)).getDrives();
        verify(fixture.drive, times(1)).getAcceptedCellInventory();

        fixture.transfer.invalidate();
        assertNotSame(first, fixture.storage());
        verify(fixture.cluster, times(2)).getDrives();
    }

    @Test
    void anEmptyAcceptedSetIsAlsoCached() throws Exception {
        Fixture fixture = new Fixture();

        assertNull(fixture.storage());
        assertNull(fixture.storage());

        verify(fixture.cluster, times(1)).getDrives();
    }

    @Test
    void additionalCellConfigChangesRebuildTheAcceptedSet() throws Exception {
        try (var config = mockStatic(NeoECOPrototypeServerConfig.class)) {
            config.when(() -> NeoECOPrototypeServerConfig.current(
                    NeoECOPrototypeServerConfig.L1_ADDITIONAL_STORAGE_CELLS))
                    .thenReturn(List.of(), List.of("neoecoae:test_cell"));
            Fixture fixture = new Fixture();

            assertNull(fixture.storage());
            assertNull(fixture.storage());

            verify(fixture.cluster, times(2)).getDrives();
        }
    }

    @Test
    void insertionOrderIsStableAndComputedOnce() throws Exception {
        Fixture fixture = new Fixture();
        IECOStorageCell low = cell(0, false);
        IECOStorageCell marked = cell(0, true);
        IECOStorageCell high = cell(9, false);
        fixture.accepts(low, marked, high);
        MEStorage storage = fixture.storage();
        List<MEStorage> calls = new ArrayList<>();
        clearInvocations(low, marked, high);

        for (IECOStorageCell cell : List.of(low, marked, high)) {
            when(cell.insert(eq(stone), anyLong(), eq(Actionable.MODULATE), any())).thenAnswer(invocation -> {
                calls.add(cell);
                long remaining = invocation.getArgument(1);
                long accepted = Math.min(remaining, cell == low ? 5L : cell == marked ? 2L : 3L);
                return accepted;
            });
        }

        assertEquals(10L, storage.insert(stone, 10L, Actionable.MODULATE, null));
        assertEquals(2L, storage.insert(stone, 2L, Actionable.MODULATE, null));

        assertEquals(List.of(high, marked, low, high), calls);
        verify(low, never()).getStoragePriority();
        verify(marked, never()).getStoragePriority();
        verify(high, never()).getStoragePriority();
    }

    @Test
    void equalPrioritiesKeepDriveOrder() throws Exception {
        Fixture fixture = new Fixture();
        IECOStorageCell first = cell(4, false);
        IECOStorageCell second = cell(4, false);
        fixture.accepts(first, second);
        MEStorage storage = fixture.storage();
        List<MEStorage> calls = new ArrayList<>();
        for (IECOStorageCell cell : List.of(first, second)) {
            when(cell.insert(eq(stone), anyLong(), eq(Actionable.MODULATE), any())).thenAnswer(invocation -> {
                calls.add(cell);
                return 1L;
            });
        }

        assertEquals(2L, storage.insert(stone, 2L, Actionable.MODULATE, null));
        assertEquals(List.of(first, second), calls);
    }

    @Test
    void listingReusesOneScratchCounterAndSaturates() throws Exception {
        Fixture fixture = new Fixture();
        IECOStorageCell first = listingCell();
        IECOStorageCell second = listingCell();
        Set<KeyCounter> buffers = Collections.newSetFromMap(new IdentityHashMap<>());
        for (IECOStorageCell cell : List.of(first, second)) {
            doAnswer(invocation -> {
                KeyCounter buffer = invocation.getArgument(0);
                buffers.add(buffer);
                buffer.add(stone, Long.MAX_VALUE);
                return null;
            }).when(cell).getAvailableStacks(any());
        }
        fixture.accepts(first, second);
        MEStorage storage = fixture.storage();

        for (int i = 0; i < 2; i++) {
            KeyCounter out = new KeyCounter();
            storage.getAvailableStacks(out);
            assertEquals(Long.MAX_VALUE, out.get(stone));
        }

        assertEquals(1, buffers.size(), "each cell listing should reuse the same scratch counter");
    }

    private static IECOStorageCell cell(int priority, boolean marked) {
        IECOStorageCell cell = mock(IECOStorageCell.class);
        when(cell.getStoragePriority()).thenReturn(priority);
        when(cell.prioritizesMarkedInserts()).thenReturn(marked);
        return cell;
    }

    private static IECOStorageCell listingCell() {
        return mock(IECOStorageCell.class);
    }

    private static final class Fixture {
        private final SimplifyStorageInterfaceTransfer transfer;
        private final SimplifyStorageHostBlockEntity host = mock(SimplifyStorageHostBlockEntity.class);
        private final SimplifyStorageCluster cluster = mock(SimplifyStorageCluster.class);
        private final SimplifyDriveBlockEntity drive = mock(SimplifyDriveBlockEntity.class);

        private Fixture() {
            when(host.getCluster()).thenReturn(cluster);
            when(host.getBlockState()).thenReturn(Blocks.STONE.defaultBlockState());
            when(cluster.getDrives()).thenReturn(List.of(drive));
            transfer = new SimplifyStorageInterfaceTransfer(host);
        }

        @SuppressWarnings("unchecked")
        private MEStorage storage() throws Exception {
            Method method = SimplifyStorageInterfaceTransfer.class.getDeclaredMethod("hostStorage");
            method.setAccessible(true);
            return (MEStorage) method.invoke(transfer);
        }

        private void accepts(IECOStorageCell... cells) {
            List<SimplifyDriveBlockEntity> drives = new ArrayList<>();
            for (IECOStorageCell cell : cells) {
                SimplifyDriveBlockEntity drive = mock(SimplifyDriveBlockEntity.class);
                when(drive.getAcceptedCellInventory()).thenReturn(cell);
                drives.add(drive);
            }
            when(cluster.getDrives()).thenReturn(drives);
        }
    }
}
