package cn.dancingsnow.neoecoprototype.multiblock.trinity;

import cn.dancingsnow.neoecoprototype.blockentity.trinity.SimplifyTrinityCraftingModuleBlockEntity;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

final class TrinityPreflightSnapshotTest {

    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        try (var loading = mockStatic(LoadingModList.class)) {
            var mods = mock(LoadingModList.class);
            when(mods.getModFiles()).thenReturn(List.of());
            loading.when(LoadingModList::get).thenReturn(mods);
            Bootstrap.bootStrap();
        }
    }

    @Test
    void preflightScansPatternsOnceAndSharesTheResult() {
        SimplifyTrinityCluster cluster = spy(new SimplifyTrinityCluster(BlockPos.ZERO, BlockPos.ZERO));
        doNothing().when(cluster).refreshServices();
        TrinityTaskRequest request = TrinityTaskRequest.fullTask(
                ResourceLocation.withDefaultNamespace("iron_ingot"), 1);
        TrinityPatternCheck pattern = mock(TrinityPatternCheck.class);
        when(cluster.getPatternCheck(request)).thenReturn(pattern);

        TrinityPreflightSnapshot snapshot = cluster.preflight(request);

        verify(cluster, times(1)).refreshServices();
        verify(cluster, times(1)).getPatternCheck(request);
        assertSame(pattern, snapshot.pattern());
        assertFalse(snapshot.resource().available(), "the empty fixture has no reachable storage");
        assertEquals(TrinityTaskReadiness.ready(), snapshot.readiness());
    }

    @Test
    void workStatusReusesThePreflightPatternCount() {
        SimplifyTrinityCluster cluster = mock(SimplifyTrinityCluster.class);
        SimplifyTrinityCraftingModuleBlockEntity crafting = mock(SimplifyTrinityCraftingModuleBlockEntity.class);
        when(cluster.getCraftingModule()).thenReturn(crafting);
        when(cluster.getEnergySnapshot()).thenReturn(new TrinityEnergySnapshot(0, 0, 0, true, false));

        TrinityWorkSnapshot snapshot = TrinityWorkSnapshot.capture(cluster, true, 3);

        assertEquals(3, snapshot.patternCount());
        verify(crafting, never()).getAvailablePatterns();
    }
}
