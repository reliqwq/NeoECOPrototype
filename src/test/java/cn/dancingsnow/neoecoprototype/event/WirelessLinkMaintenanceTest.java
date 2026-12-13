package cn.dancingsnow.neoecoprototype.event;

import appeng.api.networking.IGridConnection;
import appeng.api.networking.IGridNode;
import appeng.me.helpers.IGridConnectedBlockEntity;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

final class WirelessLinkMaintenanceTest {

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
    @SuppressWarnings("unchecked")
    void oneRebuildReadsEachEndpointOnce() {
        ResourceKey<net.minecraft.world.level.Level> dimension = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.withDefaultNamespace("overworld"));
        GlobalPos a = GlobalPos.of(dimension, new BlockPos(1, 64, 1));
        GlobalPos b = GlobalPos.of(dimension, new BlockPos(100, 64, 100));
        WirelessLinks.Link link = WirelessLinks.linkOf(a, b);
        WirelessLinks.Data data = new WirelessLinks.Data();
        data.record(link, "");

        ServerLevel level = mock(ServerLevel.class);
        ServerChunkCache chunks = mock(ServerChunkCache.class);
        when(level.dimension()).thenReturn(dimension);
        when(level.getChunkSource()).thenReturn(chunks);
        when(chunks.getChunkNow(anyInt(), anyInt())).thenReturn(mock(LevelChunk.class));

        IGridNode nodeA = mock(IGridNode.class);
        IGridNode nodeB = mock(IGridNode.class);
        BlockEntity entityA = mock(BlockEntity.class,
                withSettings().extraInterfaces(IGridConnectedBlockEntity.class));
        BlockEntity entityB = mock(BlockEntity.class,
                withSettings().extraInterfaces(IGridConnectedBlockEntity.class));
        when(((IGridConnectedBlockEntity) entityA).getGridNode()).thenReturn(nodeA);
        when(((IGridConnectedBlockEntity) entityB).getGridNode()).thenReturn(nodeB);
        when(level.getBlockEntity(a.pos())).thenReturn(entityA);
        when(level.getBlockEntity(b.pos())).thenReturn(entityB);

        IGridConnection edge = mock(IGridConnection.class);
        when(edge.a()).thenReturn(nodeA);
        when(edge.b()).thenReturn(nodeB);
        data.edges.put(link, edge);

        AttachmentType<WirelessLinks.Data> type = mock(AttachmentType.class);
        when(level.hasData(type)).thenReturn(true);
        when(level.getData(type)).thenReturn(data);

        WirelessLinks.rebuildNow(level, () -> type);

        verify(level, times(1)).getBlockEntity(a.pos());
        verify(level, times(1)).getBlockEntity(b.pos());
        verify(chunks, times(1)).getChunkNow(0, 0);
        verify(chunks, times(1)).getChunkNow(6, 6);
        assertEquals(1, data.links().size());
        assertSame(edge, data.edges.get(link));
    }

    /**
     * A player on 1.5.2 broke one end of a link and the integrated server died inside tendWakes with a
     * ConcurrentModificationException: rebuildLink drops a pair whose endpoint is gone, and Data.drop also
     * removes that pair from urgentUntil - the very map the wake pass was walking. Two dead pairs in one
     * burst are enough to make the old live iterator throw on its next remove; walking a snapshot keeps the
     * pass alive and clears both records. Reverting tendWakes to entrySet().iterator() makes this test red.
     */
    @Test
    @SuppressWarnings("unchecked")
    void wakeBurstCanDropDeadEndpointsWithoutModifyingTheMapItWalks() {
        ResourceKey<net.minecraft.world.level.Level> dimension = ResourceKey.create(Registries.DIMENSION,
                ResourceLocation.withDefaultNamespace("overworld"));
        GlobalPos deadA = GlobalPos.of(dimension, new BlockPos(1, 64, 1));
        GlobalPos farA = GlobalPos.of(dimension, new BlockPos(100, 64, 100));
        GlobalPos deadB = GlobalPos.of(dimension, new BlockPos(2, 64, 2));
        GlobalPos farB = GlobalPos.of(dimension, new BlockPos(101, 64, 101));
        WirelessLinks.Link first = WirelessLinks.linkOf(deadA, farA);
        WirelessLinks.Link second = WirelessLinks.linkOf(deadB, farB);
        WirelessLinks.Data data = new WirelessLinks.Data();
        data.record(first, "");
        data.record(second, "");
        data.urgentUntil.put(first, 21L);
        data.urgentUntil.put(second, 21L);

        ServerLevel level = mock(ServerLevel.class);
        ServerChunkCache chunks = mock(ServerChunkCache.class);
        when(level.dimension()).thenReturn(dimension);
        when(level.getChunkSource()).thenReturn(chunks);
        when(level.getGameTime()).thenReturn(1L);
        when(chunks.getChunkNow(anyInt(), anyInt())).thenAnswer(call -> {
            int x = call.getArgument(0);
            int z = call.getArgument(1);
            return (x == (deadA.pos().getX() >> 4) && z == (deadA.pos().getZ() >> 4))
                    || (x == (deadB.pos().getX() >> 4) && z == (deadB.pos().getZ() >> 4))
                    ? mock(LevelChunk.class) : null;
        });
        when(level.getBlockState(deadA.pos())).thenReturn(Blocks.AIR.defaultBlockState());
        when(level.getBlockState(deadB.pos())).thenReturn(Blocks.AIR.defaultBlockState());

        AttachmentType<WirelessLinks.Data> type = mock(AttachmentType.class);
        when(level.hasData(type)).thenReturn(true);
        when(level.getData(type)).thenReturn(data);

        assertDoesNotThrow(() -> WirelessLinks.sweep(level, () -> type));
        assertTrue(data.links().isEmpty(), "both dead pairs must be dropped, not just the first one");
        assertTrue(data.urgentUntil.isEmpty(), "a dropped pair must not leave a wake entry behind");
    }
}
