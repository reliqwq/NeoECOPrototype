package cn.dancingsnow.neoecoprototype.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Flips the link card's connect/disconnect mode on the server.
 *
 * <p>Shift+scroll is a client input, but the mode decides what a placed block auto-connects to on the
 * server, so a client-only CustomData edit would be forgotten by the next placement. Sending the hand
 * rather than the new mode keeps the server the single authority over the value: the handler flips
 * whatever the stack currently holds, and prints the resulting mode in the player's own language.
 */
public record WirelessCardModePayload(InteractionHand hand) implements CustomPacketPayload {

    public static final Type<WirelessCardModePayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("neoecoprototype", "wireless_card_mode"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final StreamCodec<ByteBuf, WirelessCardModePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(
                    id -> new WirelessCardModePayload(id == 0 ? InteractionHand.MAIN_HAND
                            : InteractionHand.OFF_HAND),
                    payload -> payload.hand() == InteractionHand.MAIN_HAND ? 0 : 1);

    public static void handle(WirelessCardModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (player != null) {
                cn.dancingsnow.neoecoprototype.items.WirelessLinkCardItem
                        .toggleMode(player, payload.hand());
            }
        });
    }
}
