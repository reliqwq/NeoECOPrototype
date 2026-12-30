package cn.dancingsnow.neoecoprototype.integration.jei;

import appeng.api.stacks.AEKey;
import gripe._90.arseng.client.SourceRenderer;
import gripe._90.arseng.me.key.SourceKey;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IModIngredientRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Makes Ars Énergistique's source a first-class JEI ingredient, drawn with the same 16x16 sprite the
 * AE2 terminal uses. Ars Énergistique ships no JEI plugin, so without this a self-growing source cell
 * could only name its product in text. Everything naming an arseng class stays in this file, reached
 * only behind ModList.isLoaded("arseng") from {@link NeoECOPrototypeJeiPlugin#registerIngredients}.
 */
public final class ArsSourceIngredient {

    public static final IIngredientType<SourceKey> TYPE = new IIngredientType<>() {
        @Override
        public Class<? extends SourceKey> getIngredientClass() {
            return SourceKey.class;
        }

        @Override
        public String getUid() {
            return "neoecoprototype:ars_source";
        }
    };

    private ArsSourceIngredient() {
    }

    public static void register(IModIngredientRegistration registration) {
        registration.register(TYPE, List.of(SourceKey.KEY), new Helper(), new Renderer());
    }

    /** Signature uses only shared types so callers never resolve an arseng class on a missing-install path. */
    public static void addToSlot(IRecipeSlotBuilder slot, AEKey key) {
        if (key instanceof SourceKey source) {
            slot.addIngredient(TYPE, source);
        }
    }

    private static final class Helper implements IIngredientHelper<SourceKey> {
        @Override
        public IIngredientType<SourceKey> getIngredientType() {
            return TYPE;
        }

        @Override
        public String getDisplayName(SourceKey key) {
            return key.getDisplayName().getString();
        }

        @Override
        public String getUniqueId(SourceKey key, UidContext context) {
            return key.getId().toString();
        }

        @Override
        public ResourceLocation getResourceLocation(SourceKey key) {
            return key.getId();
        }

        @Override
        public SourceKey copyIngredient(SourceKey key) {
            return key;
        }

        @Override
        public String getErrorInfo(SourceKey key) {
            return key.toString();
        }
    }

    /** Uses arseng's own AEKeyRenderHandler so the icon matches the terminal, drive and ME jars. */
    private static final class Renderer implements IIngredientRenderer<SourceKey> {
        @Override
        public void render(GuiGraphics graphics, SourceKey key) {
            SourceRenderer.INSTANCE.drawInGui(Minecraft.getInstance(), graphics, 0, 0, key);
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip, SourceKey key, TooltipFlag flag) {
            tooltip.add(key.getDisplayName());
        }

        @Override
        public List<Component> getTooltip(SourceKey key, TooltipFlag flag) {
            return List.of(key.getDisplayName());
        }
    }
}
