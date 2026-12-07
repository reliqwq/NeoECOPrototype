package cn.dancingsnow.neoecoprototype.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells the client to draw an outline around one square for a while.
 *
 * <p>Only the expansion card sends this: when a click is refused over a foreign block the server names
 * the coordinate in chat, and without a box the player still has to hunt for it. The outline itself is
 * client state in {@code LinkOutline}, so this payload carries just the identity of the square and never
 * a deadline - each client starts its own timer when the packet arrives.</p>
 */
public record HighlightBlockPayload(ResourceKey<Level> dimension, BlockPos position)
        implements CustomPacketPayload {

    public static final Type<HighlightBlockPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("neoecoprototype", "highlight_block"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * The handler lives on the shared payload class but the outline is client-only. The client class is
     * reached through a reflection-free runtime branch: naming it directly from the mod constructor made a
     * dedicated server load BakedModel while registering this packet and fail at startup.
     */
    public static void handle(HighlightBlockPayload payload, IPayloadContext context) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            cn.dancingsnow.neoecoprototype.client.NeoECOPrototypeClient.handleHighlightBlock(payload, context);
        }
    }

    public static final StreamCodec<ByteBuf, HighlightBlockPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, payload -> payload.dimension().location().toString(),
            BlockPos.STREAM_CODEC, HighlightBlockPayload::position,
            (dimension, position) -> new HighlightBlockPayload(
                    ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimension)), position));
}
