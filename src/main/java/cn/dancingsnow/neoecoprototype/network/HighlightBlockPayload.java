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
 * <p>Sent by the expansion card when a click is refused over a foreign block, and by the wireless
 * module when a device row opens that device's own GUI. The outline itself is client state in
 * {@code LinkOutline}, so this payload carries the square and its duration in ticks and each client
 * starts its own deadline when the packet arrives. Sending a packet rather than riding the module's
 * UI sync matters for the open-menu case: the menu switches away before the old UI's next sync tick.</p>
 */
public record HighlightBlockPayload(ResourceKey<Level> dimension, BlockPos position, int ticks)
        implements CustomPacketPayload {

    /** Six seconds at the normal 20 ticks per second, for the expansion card's blocked-square hint. */
    public static final int DEFAULT_TICKS = 120;
    /** Ten seconds, so the player can still tell which block they opened after closing its GUI. */
    public static final int OPEN_MENU_TICKS = 200;

    public HighlightBlockPayload(ResourceKey<Level> dimension, BlockPos position) {
        this(dimension, position, DEFAULT_TICKS);
    }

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
            ByteBufCodecs.VAR_INT, HighlightBlockPayload::ticks,
            (dimension, position, ticks) -> new HighlightBlockPayload(
                    ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimension)),
                    position, ticks));
}
