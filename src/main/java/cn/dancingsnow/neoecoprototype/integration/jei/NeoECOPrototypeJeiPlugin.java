package cn.dancingsnow.neoecoprototype.integration.jei;

import cn.dancingsnow.neoecoae.integration.jei.NeoECOAEJeiPlugin;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.integration.dataenergistics.MusicKey;
import cn.dancingsnow.neoecoprototype.integration.lightning.LightningSelfSupplyJei;
import cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/** Adds the processor assembler page; the L1 structures ride on eco's multiblock category. */
@JeiPlugin
public final class NeoECOPrototypeJeiPlugin implements IModPlugin {
    /**
     * Trinity is deliberately not offered to players yet: it stays out of JEI until its release
     * design is finished, and its items carry the red "not implemented" line from
     * {@link cn.dancingsnow.neoecoprototype.tooltip.SimplifyTooltipHandler}. Both halves are
     * intentional markers, not leftovers — flip this to true when Trinity ships, and keep the
     * registrations alive for worlds and GameTests meanwhile.
     */
    private static final boolean TRINITY_VISIBLE_IN_JEI = false;

    /**
     * The music family is withheld while its Data Energistics half is unfinished: no tab entry, no recipe,
     * and the red "not implemented" line on all three items. Both JEI halves go with it - the ingredient
     * would be a searchable row nothing can produce, and the info page tells the player to build a recorder
     * they cannot craft. Flip this to true when the family ships; the terminal icon is registered separately
     * in {@code NeoECOPrototypeClient} and stays, so music already stored in a world still draws its face.
     */
    private static final boolean MUSIC_VISIBLE_IN_JEI = false;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ProcessorAssemblerCategory(guiHelper, false),
                new ProcessorAssemblerCategory(guiHelper, true));
        registration.addRecipeCategories(new CellUpgradeCategory(guiHelper),
                new SelfGrowYieldCategory(guiHelper));
    }

    /**
     * Music data only exists while Data Energistics does: our key type is published through its registry,
     * and every recipe that names the key is its own. Registering the ingredient without it would only put
     * an unobtainable entry in JEI's search list - which is also why {@link #MUSIC_VISIBLE_IN_JEI} gates it
     * while the machines that produce the key are withheld.
     *
     * <p>Ars Énergistique's source is registered while arseng is loaded: unlike music data it is a live
     * content of the self-growing source cell, and Ars Énergistique ships no JEI plugin of its own, so
     * {@link ArsSourceIngredient} supplies the ingredient and draws with arseng's own terminal sprite.
     * AE2LT is the opposite — its {@code LightningIngredientPlugin} already registers the lightning
     * ingredient and its ae2jeiintegration converter, so {@link LightningYieldSupport} only borrows
     * that type in the yield slot. Registering a second type for {@code LightningKey} would make JEI's
     * {@code RegisteredIngredients} throw a duplicate-key exception on the recipes-update packet.
     *
     * <p>The converter half teaches ae2jeiintegration's generic-stack bridge about our keys, which is
     * also what makes AE2 terminals and ae2jeiintegration's categories draw their icons instead of an
     * iconless wrapped stack. Every half names optional mods and is therefore only touched behind its
     * {@code ModList} check.
     */
    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        if (ModList.get().isLoaded("arseng")) {
            ArsSourceIngredient.register(registration);
            if (ModList.get().isLoaded("ae2jeiintegration")) {
                tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters.register(
                        new ArsSourceIngredientConverter());
            }
        }
        if (!MUSIC_VISIBLE_IN_JEI || !ModList.get().isLoaded("data_energistics")) {
            return;
        }
        MusicDataIngredient.register(registration);
        if (ModList.get().isLoaded("ae2jeiintegration")) {
            tamaized.ae2jeiintegration.api.integrations.jei.IngredientConverters.register(
                    new MusicDataIngredientConverter());
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // Our three L1 structures, into eco's own category, by category object rather than by name:
        // asking JEI for the category by uid made this method depend on plugin order and it threw with
        // EMI installed. eco fills the same page from NEMultiBlocks.DEFINITIONS, but joining that list
        // runs eco's class initialiser before its server config loads and leaves its own L4-L9
        // definitions with a build range of 1 .. -4, so we hand the definitions over directly instead.
        registration.addRecipes(NeoECOAEJeiPlugin.MULTIBLOCK_TYPE, List.of(
                new cn.dancingsnow.neoecoae.integration.common.xei.multiblock.MultiBlockInfoWrapper(
                        cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyStorageDefinition.L1),
                new cn.dancingsnow.neoecoae.integration.common.xei.multiblock.MultiBlockInfoWrapper(
                        cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyComputationDefinition.L1),
                new cn.dancingsnow.neoecoae.integration.common.xei.multiblock.MultiBlockInfoWrapper(
                        cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyCraftingDefinition.L1)));
        // Self-growing cells have no inputs and no machine GUI, so their yield goes on its own page. Walking
        // the item registry picks up the three registered members, the optional source cell and every cell a
        // KubeJS script built with grows(...), without a second list to keep in sync.
        registration.addRecipes(SelfGrowYieldCategory.TYPE, selfGrowYields());
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (MUSIC_VISIBLE_IN_JEI && ModList.get().isLoaded("data_energistics")) {
            registration.addIngredientInfo(MusicKey.INSTANCE, MusicDataIngredient.TYPE,
                    Component.translatable("jei.neoecoprototype.music_data.info"));
        }
        if (level == null) {
            return;
        }
        List<RecipeHolder<ProcessorAssemblerRecipe>> recipes = level.getRecipeManager()
                .getAllRecipesFor(ModRegistration.PROCESSOR_ASSEMBLER_RECIPE_TYPE.get())
                .stream().filter(holder -> !holder.value().hasItemOutput()
                        || !NeoECOPrototypeServerConfig.isProcessorRecipeDisabled(holder.value().result().getItem()))
                .toList();
        registration.addRecipes(ProcessorAssemblerCategory.TYPE,
                recipes.stream().filter(holder -> cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipes
                        .isL1Recipe(holder.id())).map(RecipeHolder::value).toList());
        registration.addRecipes(ProcessorAssemblerCategory.EC9_TYPE,
                recipes.stream().map(RecipeHolder::value).toList());
        // AE2's cell upgrades sit in the crafting map but answer isSpecial(), so JEI's own Crafting page skips
        // them and no other plugin in this pack draws them - see CellUpgradeCategory. Read through the recipe
        // class rather than a RecipeType handle so this does not depend on which type AE2 files them under.
        List<appeng.recipes.game.StorageCellUpgradeRecipe> cellUpgrades = level.getRecipeManager()
                .getRecipes().stream()
                .map(RecipeHolder::value)
                .filter(appeng.recipes.game.StorageCellUpgradeRecipe.class::isInstance)
                .map(appeng.recipes.game.StorageCellUpgradeRecipe.class::cast)
                .toList();
        registration.addRecipes(CellUpgradeCategory.TYPE, cellUpgrades);
        registration.addIngredientInfo(ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get(),
                Component.translatable("jei.neoecoprototype.processor_assembler.encode_hint"));
        // The L1 structures are not added here on purpose. eco's own plugin fills its multiblock page by
        // walking NEMultiBlocks.DEFINITIONS, and a definition joins that list inside Builder.create(), so
        // adding them again would duplicate them - and asking for eco's category by name made this whole
        // method depend on plugin order (with EMI installed it threw here and took the assembler page down
        // with it, measured 2026-10-06). NeoECOPrototype#commonSetup touches the definitions instead.
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
                ModRegistration.SIMPLIFY_STORAGE_CONTROLLER_BLOCK.get(),
                NeoECOAEJeiPlugin.MULTIBLOCK_TYPE);
        registration.addRecipeCatalyst(
                ModRegistration.SIMPLIFY_COMPUTATION_SYSTEM_BLOCK.get(),
                NeoECOAEJeiPlugin.MULTIBLOCK_TYPE);
        registration.addRecipeCatalyst(
                ModRegistration.SIMPLIFY_CRAFTING_SYSTEM_BLOCK.get(),
                NeoECOAEJeiPlugin.MULTIBLOCK_TYPE);
        registration.addRecipeCatalyst(
                ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK.get(),
                ProcessorAssemblerCategory.TYPE);
        registration.addRecipeCatalyst(
                ModRegistration.EC9_ASSEMBLER_BLOCK.get(),
                ProcessorAssemblerCategory.EC9_TYPE);
        // The pigmee machine answers the same recipe family as the L1 one, so it joins the L1
        // category as a catalyst; gated because the whole crossover family registers only with
        // pigmeecraft present.
        if (ModRegistration.pigmeeCompatLoaded()) {
            registration.addRecipeCatalyst(
                    ModRegistration.PIGMEE_ASSEMBLER_BLOCK.get(),
                    ProcessorAssemblerCategory.TYPE);
        }
        // No matrix catalysts: the yield category has no machine GUI, and the matrices already sit in
        // its INPUT slots. Registering every registered and scripted matrix as a catalyst would stack
        // a column of identical icons on the category's left rail with no extra lookup power.
        if (TRINITY_VISIBLE_IN_JEI) {
            registration.addRecipeCatalyst(
                    ModRegistration.SIMPLIFY_TRINITY_CONTROLLER_BLOCK.get(),
                    NeoECOAEJeiPlugin.MULTIBLOCK_TYPE);
        }
    }

    /**
     * Our own encode handler, registered per category so it wins over ae2jeiintegration's universal one --
     * that handler collects inputs into a set keyed by item, which collapses two identical ingredients into
     * one slot and produces a pattern the assembler rightly refuses.
     */
    @Override
    public void registerRecipeTransferHandlers(mezz.jei.api.registration.IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(
                new ProcessorAssemblerTransferHandler(registration.getTransferHelper(), ProcessorAssemblerCategory.TYPE),
                ProcessorAssemblerCategory.TYPE);
        registration.addRecipeTransferHandler(
                new ProcessorAssemblerTransferHandler(registration.getTransferHelper(), ProcessorAssemblerCategory.EC9_TYPE),
                ProcessorAssemblerCategory.EC9_TYPE);
    }

    /** Every registered or scripted matrix that grows its own content, plus the optional lightning one. */
    private static List<Item> selfGrowMatrices() {
        List<Item> matrices = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof SimplifySingularityCellItem) {
                matrices.add(item);
            }
        }
        if (ModList.get().isLoaded("ae2lt") && ModRegistration.LIGHTNING_SELF_SUPPLY_MATRIX != null) {
            matrices.add(ModRegistration.LIGHTNING_SELF_SUPPLY_MATRIX.get());
        }
        return matrices;
    }

    private static List<SelfGrowYield> selfGrowYields() {
        List<SelfGrowYield> yields = new ArrayList<>();
        for (Item matrix : selfGrowMatrices()) {
            try {
                if (matrix instanceof SimplifySingularityCellItem cell) {
                    yields.add(SelfGrowYield.of(cell));
                } else if (ModList.get().isLoaded("ae2lt")) {
                    yields.add(LightningSelfSupplyJei.yield());
                }
            } catch (RuntimeException e) {
                // One scripted cell whose content supplier cannot resolve must not take down every other
                // JEI recipe on reload; the warning names the item so the pack author can fix the script.
                NeoECOPrototype.LOGGER.warn("Skipping JEI yield row for {} because its content could not be resolved",
                        BuiltInRegistries.ITEM.getKey(matrix), e);
            }
        }
        return yields;
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        var manager = runtime.getRecipeManager();
        manager.createRecipeCategoryLookup().includeHidden().get()
                .forEach(category -> HiddenJeiRecipes.hide(manager, category.getRecipeType()));
        if (TRINITY_VISIBLE_IN_JEI) {
            return;
        }
        runtime.getIngredientManager().removeIngredientsAtRuntime(
                mezz.jei.api.constants.VanillaTypes.ITEM_STACK,
                List.of(
                        new ItemStack(ModRegistration.SIMPLIFY_TRINITY_CONTROLLER_ITEM.get()),
                        new ItemStack(ModRegistration.SIMPLIFY_TRINITY_STORAGE_MODULE_ITEM.get()),
                        new ItemStack(ModRegistration.SIMPLIFY_TRINITY_COMPUTATION_MODULE_ITEM.get()),
                        new ItemStack(ModRegistration.SIMPLIFY_TRINITY_CRAFTING_MODULE_ITEM.get())));
    }
}
