package cn.dancingsnow.neoecoprototype.integration.jei;

import appeng.api.stacks.GenericStack;
import gripe._90.arseng.me.key.SourceKey;
import mezz.jei.api.ingredients.IIngredientType;
import tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverter;

/**
 * Teaches ae2jeiintegration's generic-stack bridge about Ars Énergistique's source, the same way
 * {@link MusicDataIngredientConverter} does for music data and Applied Mekanistics does for chemicals.
 * Without it, the AE2 terminal cannot turn a source stack into a clickable JEI ingredient, and
 * ae2jeiintegration's own categories fall back to an iconless wrapped stack for source.
 *
 * <p>Lives in its own file so {@code IngredientConverter} is never resolved when ae2jeiintegration is
 * missing; {@link NeoECOPrototypeJeiPlugin#registerIngredients} names it only behind both mod gates.
 */
public final class ArsSourceIngredientConverter implements IngredientConverter<SourceKey> {

    @Override
    public IIngredientType<SourceKey> getIngredientType() {
        return ArsSourceIngredient.TYPE;
    }

    @Override
    public SourceKey getIngredientFromStack(GenericStack stack) {
        return stack != null && stack.what() instanceof SourceKey key ? key : null;
    }

    @Override
    public GenericStack getStackFromIngredient(SourceKey ingredient) {
        return new GenericStack(SourceKey.KEY, 1);
    }
}
