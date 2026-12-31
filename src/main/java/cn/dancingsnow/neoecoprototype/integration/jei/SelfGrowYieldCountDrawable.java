package cn.dancingsnow.neoecoprototype.integration.jei;

import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Draws a product's batch amount in the bottom-right corner of its 16x16 slot, matching the position
 * and white-with-shadow style vanilla uses for item stack counts.
 *
 * <p>JEI's own count decoration only comes from the item stack renderer, and only when count > 1.
 * Fluids, Ars source, AE2LT lightning and Mekanism chemicals have none, so the badge is drawn here
 * for every product instead; the item slot holds a single stack so the two never overlap.
 */
record SelfGrowYieldCountDrawable(String text) implements IDrawable {
    @Override
    public int getWidth() {
        return 16;
    }

    @Override
    public int getHeight() {
        return 16;
    }

    @Override
    public void draw(GuiGraphics guiGraphics, int x, int y) {
        var font = Minecraft.getInstance().font;
        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);
        // Vanilla GuiGraphics.renderItemDecorations: x + 19 - 2 - width, y + 6 + 3.
        guiGraphics.drawString(font, text, x + 17 - font.width(text), y + 9, 0xFFFFFF, true);
        pose.popPose();
    }
}
