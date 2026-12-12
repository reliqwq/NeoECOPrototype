package cn.dancingsnow.neoecoprototype.client;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageControllerBlock.ExpiredHostUI;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

@EventBusSubscriber(modid = NeoECOPrototype.MOD_ID, value = Dist.CLIENT)
public final class ExpiredHostMenuHandler {
    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        if (event.getScreen() instanceof MenuAccess<?> screen
                && screen.getMenu() instanceof ModularUIContainerMenu menu
                && menu.modularUI instanceof ExpiredHostUI) {
            var player = Minecraft.getInstance().player;
            if (player != null && player.containerMenu == menu) {
                // Restore the inventory menu before the next container content packet is handled.
                event.setCanceled(true);
                player.closeContainer();
            }
        }
    }
}
