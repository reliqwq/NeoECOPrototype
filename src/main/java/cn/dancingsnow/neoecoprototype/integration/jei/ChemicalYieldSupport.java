package cn.dancingsnow.neoecoprototype.integration.jei;

import appeng.api.stacks.AEKey;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.IMekanismAccess;
import mekanism.client.recipe_viewer.jei.ChemicalStackRenderer;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;

/**
 * Draws an Applied Mekanistics chemical key through Mekanism's own JEI ingredient type, so the slot has
 * the chemical's icon and search entry instead of an iconless wrapped stack. The type comes from
 * {@code IMekanismAccess#jeiHelper}, the same public API Applied Mekanistics uses in its converter.
 *
 * <p>Mekanism's default {@code ChemicalStackRenderer} assumes a 1000 mB tank, so a one-mB batch would
 * be drawn as a single pixel high. A per-slot renderer with capacity set to the batch amount fills the
 * whole 16x16 icon while its {@code SHOW_AMOUNT} tooltip still names the real number of mB.
 *
 * <p>Everything naming a Mekanism or Applied Mekanistics class stays here, reached only behind the
 * ModList checks in {@link SelfGrowYieldCategory}.
 */
public final class ChemicalYieldSupport {

    private ChemicalYieldSupport() {
    }

    public static void addToSlot(IRecipeSlotBuilder slot, AEKey key, long amount) {
        if (key instanceof MekanismKey chemical && !chemical.getStack().isEmpty()) {
            var type = IMekanismAccess.INSTANCE.jeiHelper().getChemicalStackHelper().getIngredientType();
            slot.setCustomRenderer(type, new ChemicalStackRenderer(Math.max(1L, amount), 16, 16));
            slot.addIngredient(type, chemical.getStack().copyWithAmount(amount));
        }
    }
}
