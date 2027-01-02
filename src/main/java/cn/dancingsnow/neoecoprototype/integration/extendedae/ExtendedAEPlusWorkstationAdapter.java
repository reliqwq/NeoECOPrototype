package cn.dancingsnow.neoecoprototype.integration.extendedae;

import cn.dancingsnow.neoecoae.recipe.IntegratedWorkingStationRecipe;
import cn.dancingsnow.neoecoae.recipe.LargeWorkstationRecipe;
import com.extendedae_plus.recipe.SuperCircuitCutterRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;

/**
 * EAEP's 1:1 runtime view of ExtendedAE's cutter recipes. Separated from
 * {@link ExtendedAEWorkstationAdapters} so packs without Extended AE Plus never resolve its classes.
 */
public final class ExtendedAEPlusWorkstationAdapter {
    private ExtendedAEPlusWorkstationAdapter() {
    }

    public static LargeWorkstationRecipe cutter(RecipeHolder<?> holder, ResourceLocation sourceType) {
        if (!(holder.value() instanceof SuperCircuitCutterRecipe recipe)) {
            return null;
        }
        var input = recipe.input();
        var display = new IntegratedWorkingStationRecipe(
                List.of(new SizedIngredient(input.getIngredient(), input.getAmount())),
                new SizedFluidIngredient(FluidIngredient.empty(), 1),
                recipe.output().copy(), FluidStack.EMPTY,
                ExtendedAEWorkstationAdapters.CUTTER_ENERGY,
                ExtendedAEWorkstationAdapters.PROCESSING_TICKS);
        return new LargeWorkstationRecipe(holder.id(), display,
                ExtendedAEWorkstationAdapters.CUTTER_ENERGY, List.of(), sourceType)
                .processing(ExtendedAEWorkstationAdapters.PROCESSING_TICKS, 0, false);
    }
}
