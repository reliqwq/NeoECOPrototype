package cn.dancingsnow.neoecoprototype.network;

import appeng.api.stacks.AEKey;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.menu.PagedCellConfigMenu;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/**
 * The star button's payload: the client gathered its JEI bookmarks (via eco's reusable
 * {@code JeiBookmarkAccess.bookmarkedKeys()}) and the server writes them into the open paged cell
 * config menu's partition inventory, capped at the cell's type capacity. Mirrors eco's own
 * {@code ECOImportJeiBookmarksC2SPacket}, which cannot be reused directly because its handler
 * requires the open menu to be AE2's {@code CellWorkbenchMenu}.
 */
public record ImportJeiBookmarksPayload(int containerId, List<AEKey> keys)
        implements CustomPacketPayload {

    private static final int MAX_KEYS = 256;

    public static final Type<ImportJeiBookmarksPayload> TYPE = new Type<>(
            NeoECOPrototype.id("import_jei_bookmarks"));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, ImportJeiBookmarksPayload> STREAM_CODEC =
            StreamCodec.of(ImportJeiBookmarksPayload::write, ImportJeiBookmarksPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, ImportJeiBookmarksPayload payload) {
        buf.writeVarInt(payload.containerId());
        int limit = Math.min(payload.keys().size(), MAX_KEYS);
        buf.writeVarInt(limit);
        for (int i = 0; i < limit; i++) {
            AEKey.writeKey(buf, payload.keys().get(i));
        }
    }

    private static ImportJeiBookmarksPayload read(RegistryFriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int count = Math.min(buf.readVarInt(), MAX_KEYS);
        List<AEKey> keys = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            keys.add(AEKey.readKey(buf));
        }
        return new ImportJeiBookmarksPayload(containerId, keys);
    }

    public static void handle(ImportJeiBookmarksPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if (!(player instanceof ServerPlayer serverPlayer)) {
                return;
            }
            if (serverPlayer.containerMenu instanceof PagedCellConfigMenu menu
                    && menu.containerId == payload.containerId()
                    && menu.stillValid(serverPlayer)) {
                menu.importKeys(payload.keys());
            }
        });
    }
}
