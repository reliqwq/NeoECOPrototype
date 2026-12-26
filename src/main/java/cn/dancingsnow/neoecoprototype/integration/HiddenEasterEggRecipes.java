package cn.dancingsnow.neoecoprototype.integration;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Filters the viewer only; the server keeps the real machine recipe. */
public final class HiddenEasterEggRecipes {
    public static final ResourceLocation INFINITE_SAND = ResourceLocation.fromNamespaceAndPath(
        "neoecoprototype", "compat/useless_stretcher/infinite_sand_cell");
    /**
     * Crushing mother rock in the inscriber is a discovery, not a step the guide walks you through:
     * the recipe ships and the server runs it, only the viewers never list it.
     */
    public static final ResourceLocation GRETTE_MOTHER_ROCK_DUST = ResourceLocation.fromNamespaceAndPath(
        "neoecoprototype", "inscriber/grette_mother_rock_dust");

    private static final java.util.List<ResourceLocation> HIDDEN = java.util.List.of(
        INFINITE_SAND, GRETTE_MOTHER_ROCK_DUST);

    private HiddenEasterEggRecipes() {}

    public static boolean isHidden(ResourceLocation id) {
        if (id == null) {
            return false;
        }
        for (var hidden : HIDDEN) {
            if (hidden.equals(id)
                    || id.getNamespace().equals("jei")
                    && id.getPath().equals("/" + hidden.getNamespace() + "/" + hidden.getPath())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isHiddenRecipe(Object recipe) {
        return recipe instanceof RecipeHolder<?> holder && isHidden(holder.id());
    }
}
