package cn.dancingsnow.neoecoprototype.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.util.TriState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class SimplifyCoolingControllerBakedModelTest {

    private final BlockState state = Blocks.STONE.defaultBlockState();
    private final BakedQuad quad = mock(BakedQuad.class);
    private final BakedModel original = mock(BakedModel.class);
    private final SimplifyCoolingControllerBakedModel model = new SimplifyCoolingControllerBakedModel(original);

    @BeforeAll
    static void bootstrapRegistries() {
        net.minecraft.SharedConstants.tryDetectVersion();
        try (var loading = Mockito.mockStatic(net.neoforged.fml.loading.LoadingModList.class)) {
            var mods = Mockito.mock(net.neoforged.fml.loading.LoadingModList.class);
            when(mods.getModFiles()).thenReturn(List.of());
            loading.when(net.neoforged.fml.loading.LoadingModList::get).thenReturn(mods);
            net.minecraft.server.Bootstrap.bootStrap();
        }
    }

    SimplifyCoolingControllerBakedModelTest() {
        when(original.getQuads(any(), nullable(Direction.class), any(), any(), nullable(RenderType.class)))
                .thenReturn(List.of(quad));
        when(original.getModelData(any(), any(), any(), any()))
                .thenAnswer(inv -> inv.getArgument(3));
        when(original.useAmbientOcclusion(any(), any(), any())).thenReturn(TriState.TRUE);
        when(original.getRenderTypes(any(), any(), any()))
                .thenReturn(ChunkRenderTypeSet.of(RenderType.solid()));
    }

    private static Level levelOf(ResourceKey<Level> key) {
        Level level = mock(Level.class);
        when(level.dimension()).thenReturn(key);
        return level;
    }

    private static ResourceKey<Level> dimensionKey(String namespace, String path) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }

    @Test
    void guidebookDimensionDrawsTerrainQuadsWithAoOff() {
        Level guidebook = levelOf(dimensionKey("guideme", "guidebook"));
        ModelData previewData = model.getModelData(guidebook, BlockPos.ZERO, state, ModelData.EMPTY);
        assertTrue(previewData.has(SimplifyCoolingControllerBakedModel.GUIDEBOOK_PREVIEW),
                "guideme:guidebook dimension must mark GUIDEBOOK_PREVIEW");
        assertEquals(List.of(quad),
                model.getQuads(state, Direction.NORTH, RandomSource.create(1L), previewData, RenderType.solid()),
                "guidebook preview must hand solid quads to terrain layer");
        assertEquals(TriState.FALSE, model.useAmbientOcclusion(state, previewData, RenderType.solid()),
                "guidebook preview must disable AO so faces are not shaded twice");
    }

    @Test
    void overworldKeepsTerrainLayerEmptyAndFixedPassIntact() {
        Level overworld = levelOf(Level.OVERWORLD);
        ModelData worldData = model.getModelData(overworld, BlockPos.ZERO, state, ModelData.EMPTY);
        assertFalse(worldData.has(SimplifyCoolingControllerBakedModel.GUIDEBOOK_PREVIEW),
                "overworld must not mark GUIDEBOOK_PREVIEW");
        assertTrue(model.getQuads(state, Direction.NORTH, RandomSource.create(1L), worldData, RenderType.solid())
                .isEmpty(), "overworld terrain layer must stay empty so fixed pass does not double draw");
        assertEquals(List.of(quad),
                model.getQuads(state, Direction.NORTH, RandomSource.create(1L), worldData, null));
        assertEquals(TriState.TRUE, model.useAmbientOcclusion(state, worldData, RenderType.solid()));

        PoseStack pose = new PoseStack();
        MultiBufferSource buffers = mock(MultiBufferSource.class);
        when(buffers.getBuffer(any())).thenReturn(mock(com.mojang.blaze3d.vertex.VertexConsumer.class));
        model.renderFixed(state, pose, buffers, 15728880, 0);
    }
}
