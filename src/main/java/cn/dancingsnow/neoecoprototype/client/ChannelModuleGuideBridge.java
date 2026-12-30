package cn.dancingsnow.neoecoprototype.client;

import guideme.GuidesCommon;
import guideme.PageAnchor;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * The guide chip's client half, isolated from the panel that opens it.
 *
 * <p>LDLib2 constructs the panel on the server as well as on the client: the server creates the binding
 * object and sends the counter, and each client answers the counter by opening its own guidebook. Putting
 * {@code Minecraft.getInstance().player} inside the shared panel made the dedicated server resolve
 * {@code Minecraft.player : LocalPlayer} while verifying {@code GuidePulse} at {@code new GuidePulse()},
 * taking the whole server down before anyone clicked the chip. This class lives under {@code client/} and
 * is reached only behind an {@code FMLEnvironment.dist == Dist.CLIENT} branch, so the shared panel has no
 * client-only field descriptor in its constant pool at all.
 *
 * <p>Only shared types appear in the method signature, so a stray call from common code cannot drag a
 * client class into a method or field type either.
 */
public final class ChannelModuleGuideBridge {

    private ChannelModuleGuideBridge() {
    }

    public static void openGuide(ResourceLocation guideId, ResourceLocation page) {
        Player viewer = Minecraft.getInstance().player;
        if (viewer != null) {
            GuidesCommon.openGuide(viewer, guideId, PageAnchor.page(page));
        }
    }
}
