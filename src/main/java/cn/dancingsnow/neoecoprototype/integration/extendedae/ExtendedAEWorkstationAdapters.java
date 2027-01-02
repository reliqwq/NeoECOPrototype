package cn.dancingsnow.neoecoprototype.integration.extendedae;

import cn.dancingsnow.neoecoprototype.registration.EnhancedWorkstationSupport;
import cn.dancingsnow.neoecoae.recipe.IntegratedWorkingStationRecipe;
import cn.dancingsnow.neoecoae.recipe.LargeWorkstationRecipe;
import com.glodblock.github.extendedae.recipe.CircuitCutterRecipe;
import com.glodblock.github.extendedae.recipe.CrystalFixerRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.List;

/**
 * ExtendedAE's two non-compat recipe families as large integrated working station contracts.
 * This class is only touched when ExtendedAE is loaded, from
 * {@link EnhancedWorkstationSupport#adapt(ResourceLocation, RecipeHolder)}.
 */
public final class ExtendedAEWorkstationAdapters {
    /** ExtendedAE's circuit cutter runs 10 AE/t for 200 ticks; eco uses the same 2000 AE for crystal assembly. */
    public static final int CUTTER_ENERGY = 2000;
    public static final int PROCESSING_TICKS = 200;
    /** One crystal-fixer attempt costs roughly 5000 AE on the standalone machine; 2000 AE is eco's scale. */
    public static final int FIXER_ENERGY_PER_ATTEMPT = 2000;

    private ExtendedAEWorkstationAdapters() {
    }

    /** One cutter recipe: a single sized ingredient in, a single item stack out. */
    public static LargeWorkstationRecipe cutter(RecipeHolder<?> holder, ResourceLocation sourceType) {
        if (!(holder.value() instanceof CircuitCutterRecipe recipe)) {
            return null;
        }
        var input = recipe.getInput();
        var display = new IntegratedWorkingStationRecipe(
                List.of(new SizedIngredient(input.getIngredient(), input.getAmount())),
                new SizedFluidIngredient(FluidIngredient.empty(), 1),
                recipe.output.copy(), FluidStack.EMPTY, CUTTER_ENERGY, PROCESSING_TICKS);
        return new LargeWorkstationRecipe(holder.id(), display, CUTTER_ENERGY, List.of(), sourceType)
                .processing(PROCESSING_TICKS, 0, false);
    }

    /**
     * Crystal fixing is probabilistic upstream ({@code chance / 10000}), which a pattern-driven
     * workstation cannot roll. Scale attempts, fuel and output together so the deterministic batch
     * has exactly the same expected output per input as the original recipe.
     */
    public static LargeWorkstationRecipe fixer(RecipeHolder<?> holder, ResourceLocation sourceType) {
        if (!(holder.value() instanceof CrystalFixerRecipe recipe)) {
            return null;
        }
        int chance = (int) Math.round(recipe.getChance() * CrystalFixerRecipe.FULL_CHANCE);
        var expectation = EnhancedWorkstationSupport.expectation(chance, CrystalFixerRecipe.FULL_CHANCE);
        int runs = expectation.runs();
        var fuel = recipe.getFuel();
        var display = new IntegratedWorkingStationRecipe(
                List.of(new SizedIngredient(Ingredient.of(new ItemStack(recipe.getInput())), runs),
                        new SizedIngredient(fuel.getIngredient(), Math.multiplyExact(runs, fuel.getAmount()))),
                new SizedFluidIngredient(FluidIngredient.empty(), 1),
                new ItemStack(recipe.getOutput(), expectation.outputs()), FluidStack.EMPTY,
                FIXER_ENERGY_PER_ATTEMPT * runs, PROCESSING_TICKS);
        long energy = (long) FIXER_ENERGY_PER_ATTEMPT * runs;
        return new LargeWorkstationRecipe(holder.id(), display, energy, List.of(), sourceType)
                .processing(PROCESSING_TICKS, 0, false);
    }
}
