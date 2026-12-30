package cn.dancingsnow.neoecoprototype.integration.jei;

import appeng.api.stacks.AEKey;
import com.moakiee.ae2lt.integration.jei.LightningJeiIngredients;
import com.moakiee.ae2lt.me.key.LightningKey;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;

/**
 * Draws an AE2LT lightning key in a recipe slot using AE2LT's own JEI ingredient type and renderer.
 * AE2LT already registers both through its {@code LightningIngredientPlugin} and registers the
 * ae2jeiintegration converter itself, so registering another type for {@link LightningKey} here would
 * crash JEI's {@code RegisteredIngredients} with a duplicate key on the ingredient class.
 *
 * <p>Everything naming an ae2lt class stays in this file, reached only behind the
 * {@code ModList.isLoaded("ae2lt")} check in {@link SelfGrowYieldCategory#lightningType}.
 */
public final class LightningYieldSupport {

    private LightningYieldSupport() {
    }

    /** Signature uses only shared types so callers never resolve an ae2lt class on a missing-install path. */
    public static void addToSlot(IRecipeSlotBuilder slot, AEKey key) {
        if (key instanceof LightningKey lightning) {
            slot.addIngredient(LightningJeiIngredients.TYPE, lightning);
        }
    }
}
