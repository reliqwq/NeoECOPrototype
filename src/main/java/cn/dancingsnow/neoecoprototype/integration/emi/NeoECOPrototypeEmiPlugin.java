package cn.dancingsnow.neoecoprototype.integration.emi;

import cn.dancingsnow.neoecoae.integration.emi.NeoECOAEEmiPlugin;
import cn.dancingsnow.neoecoae.integration.emi.recipe.MultiblockEmiRecipe;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

import java.util.List;

/**
 * Puts our three L1 structures into eco's multiblock page in EMI, and names the blocks that perform
 * them. eco's own plugin fills that page by walking {@code NEMultiBlocks.DEFINITIONS} and registers its
 * nine controllers as workstations by name; we hand over our definitions and our three hosts instead of
 * joining that list, because reading it runs eco's class initialiser before its server config has
 * loaded. Trinity stays out, same as in {@link
 * cn.dancingsnow.neoecoprototype.integration.jei.NeoECOPrototypeJeiPlugin}.
 *
 * <p>The L1 assembler gets its own page here as well, which is what makes the two viewers agree: that
 * page only existed in JEI until this file registered it.
 */
@EmiEntrypoint
public final class NeoECOPrototypeEmiPlugin implements EmiPlugin {
    /** Our own page: the L1 assembler's shapeless processor recipes. */
    public static final EmiRecipeCategory PROCESSOR_ASSEMBLER = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID, "processor_assembler"),
            EmiStack.of(ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get()));
    public static final EmiRecipeCategory EC9_PROCESSOR_ASSEMBLER = new EmiRecipeCategory(
            ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID, "ec9_processor_assembler"),
            EmiStack.of(ModRegistration.EC9_ASSEMBLER_ITEM.get())) {
        @Override
        public Component getName() {
            return ModRegistration.EC9_ASSEMBLER_BLOCK.get().getName();
        }
    };

    @Override
    public void register(EmiRegistry registry) {
        registry.removeRecipes(recipe -> {
            if (cn.dancingsnow.neoecoprototype.integration.HiddenEasterEggRecipes.isHidden(recipe.getId())) return true;
            return cn.dancingsnow.neoecoprototype.integration.HiddenEasterEggRecipes.isHiddenRecipe(recipe.getBackingRecipe());
        });
        // eco's own page loop walks NEMultiBlocks.DEFINITIONS, which we must not join this early - see
        // NeoECOPrototype#commonSetup. So we build its recipe wrapper for our three structures here.
        registry.addRecipe(new MultiblockEmiRecipe(
                cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyStorageDefinition.L1));
        registry.addRecipe(new MultiblockEmiRecipe(
                cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyComputationDefinition.L1));
        registry.addRecipe(new MultiblockEmiRecipe(
                cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyCraftingDefinition.L1));
        registry.addWorkstation(NeoECOAEEmiPlugin.MULTIBLOCK,
                EmiStack.of(ModRegistration.SIMPLIFY_STORAGE_CONTROLLER_BLOCK.get()));
        registry.addWorkstation(NeoECOAEEmiPlugin.MULTIBLOCK,
                EmiStack.of(ModRegistration.SIMPLIFY_COMPUTATION_SYSTEM_BLOCK.get()));
        registry.addWorkstation(NeoECOAEEmiPlugin.MULTIBLOCK,
                EmiStack.of(ModRegistration.SIMPLIFY_CRAFTING_SYSTEM_BLOCK.get()));
        registerAssembler(registry);
    }

    /**
     * The same list JEI shows, and it has to be built the same way: half of it may not exist in the
     * recipe manager at all, because the config can copy the processor recipes off AE2's inscriber
     * instead, and a pack can switch individual outputs off. Anything the two viewers disagree about
     * here reads as a missing recipe in whichever one the player happens to have open.
     */
    private static void registerAssembler(EmiRegistry registry) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        registry.addCategory(PROCESSOR_ASSEMBLER);
        registry.addCategory(EC9_PROCESSOR_ASSEMBLER);
        registry.addWorkstation(PROCESSOR_ASSEMBLER,
                EmiStack.of(ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK.get()));
        registry.addWorkstation(EC9_PROCESSOR_ASSEMBLER,
                EmiStack.of(ModRegistration.EC9_ASSEMBLER_BLOCK.get()));
        // The pigmee machine shares the L1 recipe family, so it sits in the L1 category as a
        // workstation; gated on the crossover family's registration.
        if (ModRegistration.pigmeeCompatLoaded()) {
            registry.addWorkstation(PROCESSOR_ASSEMBLER,
                    EmiStack.of(ModRegistration.PIGMEE_ASSEMBLER_BLOCK.get()));
        }
        List<RecipeHolder<ProcessorAssemblerRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(ModRegistration.PROCESSOR_ASSEMBLER_RECIPE_TYPE.get());
        for (var holder : recipes) {
            if (!isShown(holder.value())) {
                continue;
            }
            if (cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipes.isL1Recipe(holder.id())) {
                registry.addRecipe(new ProcessorAssemblerEmiRecipe(PROCESSOR_ASSEMBLER, holder.id(),
                        holder.value(), holder));
            }
            var ec9Id = ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID,
                    "/ec9_processor_assembler/" + holder.id().getNamespace() + "/" + holder.id().getPath());
            registry.addRecipe(new ProcessorAssemblerEmiRecipe(EC9_PROCESSOR_ASSEMBLER, ec9Id,
                    holder.value(), holder));
        }
    }

    private static boolean isShown(ProcessorAssemblerRecipe recipe) {
        return !recipe.hasItemOutput()
                || !NeoECOPrototypeServerConfig.isProcessorRecipeDisabled(recipe.result().getItem());
    }
}

