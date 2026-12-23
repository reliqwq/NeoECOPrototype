package cn.dancingsnow.neoecoprototype.items;

import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationSystemBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingSystemBlockEntity;
import cn.dancingsnow.neoecoae.multiblock.cluster.NEComputationCluster;
import cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster;
import cn.dancingsnow.neoecoae.multiblock.placement.MultiBlockBuildController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Guards the "host has a batch executing" test that stops the expansion card and migration drive from
 * upgrading or expanding a crafting host mid-craft. eco tears the cluster down on a swap and the AE2 CPU
 * that submitted the batch then waits forever for its result; the in-flight items are left in the world
 * as a pile of dropped stacks.
 *
 * <p>The trap covered here is the source of the count. The host's {@code getRunningThreadCount()} reads a
 * capability snapshot that is cached until eco invalidates it, so it can still say zero right after a job
 * starts. The guard must read {@code NECraftingCluster.getRunningBatchCount()}, which is live. A second
 * trap was using {@code getThreadCount()}, which is FT parallelism capacity, not a job count.</p>
 */
class UpgradeBusyGuardTest {
    @Test
    void liveClusterRunningBatchMeansBusy() {
        var cluster = mock(NECraftingCluster.class);
        when(cluster.getRunningBatchCount()).thenReturn(1);
        var host = mock(ECOCraftingSystemBlockEntity.class);
        when(host.getCluster()).thenReturn(cluster);
        // The stale snapshot must not be able to hide a live batch.
        when(host.getRunningThreadCount()).thenReturn(0);
        assertTrue(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }

    @Test
    void noClusterFallsBackToLocalCount() {
        var host = mock(ECOCraftingSystemBlockEntity.class);
        when(host.getCluster()).thenReturn(null);
        when(host.getLocalRunningThreadCount()).thenReturn(1);
        assertTrue(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }

    @Test
    void parallelCapacityAloneIsNotBusy() {
        // A formed, idle host carries thread capacity. Upgrading it must stay allowed - this is the
        // exact case the four expansion/migration GameTests exercise.
        var cluster = mock(NECraftingCluster.class);
        when(cluster.getRunningBatchCount()).thenReturn(0);
        var host = mock(ECOCraftingSystemBlockEntity.class);
        when(host.getCluster()).thenReturn(cluster);
        when(host.getThreadCount()).thenReturn(64);
        assertFalse(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }

    @Test
    void idleCraftingHostIsNotBusy() {
        var cluster = mock(NECraftingCluster.class);
        when(cluster.getRunningBatchCount()).thenReturn(0);
        var host = mock(ECOCraftingSystemBlockEntity.class);
        when(host.getCluster()).thenReturn(cluster);
        when(host.getLocalRunningThreadCount()).thenReturn(0);
        assertFalse(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }

    @Test
    void nonWorkHostIsNeverBusy() {
        // A storage host holds no in-flight job; it can be upgraded even when formed and idle.
        var host = mock(MultiBlockBuildController.Host.class);
        assertFalse(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }

    @Test
    void computationHostWithActiveCpuIsBusy() {
        // The 2026-12-21 OOM: a networked computation host was migrated mid-job because the guard only
        // knew crafting hosts. An active CPU holds in-flight items that a cluster teardown dumps into the
        // world. getActiveCPUCount() sums every member in a network, so it catches this host's job.
        var cluster = mock(NEComputationCluster.class);
        when(cluster.getActiveCPUCount()).thenReturn(1);
        var host = mock(ECOComputationSystemBlockEntity.class);
        when(host.getCluster()).thenReturn(cluster);
        assertTrue(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }

    @Test
    void idleComputationHostIsNotBusy() {
        var cluster = mock(NEComputationCluster.class);
        when(cluster.getActiveCPUCount()).thenReturn(0);
        var host = mock(ECOComputationSystemBlockEntity.class);
        when(host.getCluster()).thenReturn(cluster);
        assertFalse(SimplifyStructureExpansionCardItem.hasCraftingWork(host));
    }
}
