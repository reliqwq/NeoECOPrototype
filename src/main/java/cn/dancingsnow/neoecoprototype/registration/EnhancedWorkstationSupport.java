package cn.dancingsnow.neoecoprototype.registration;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoae.api.workstation.ECOWorkstationRecipeAdapters;
import cn.dancingsnow.neoecoae.recipe.LargeWorkstationRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;

import java.util.Set;

/**
 * ExtendedAE recipe support for the L1 assembler workstation card family. Only active when ExtendedAE is
 * installed: the enhanced card item, the extra source types on the workstation module, and these three
 * recipe adapters all share that one gate.
 *
 * <p>There is deliberately only one custom workstation module for both cards. eco's
 * {@code ECOWorkstationModules.unlocks} compares custom modules by exact id, and
 * {@code LargeWorkstationRecipeSources.direct} binds each adapted variant to exactly one module, so two
 * custom modules cannot both own the L1 assembler family. {@link ProcessorAssemblyWorkstationSupport}
 * therefore owns the module (and its source types grow when ExtendedAE is present), while
 * {@code WorkstationEnhancedCardAliasMixin} lets both the base card and the enhanced card resolve to it.</p>
 *
 * <p>All ExtendedAE / Extended AE Plus classes stay behind the adapter classes in
 * {@code integration/extendedae}: this class names only resource locations and shared eco/Minecraft types,
 * so packs without ExtendedAE never resolve a third-party class through the registration path.</p>
 */
public final class EnhancedWorkstationSupport {
    public static final ResourceLocation ADAPTER_ID = NeoECOPrototype.id("enhanced_workstation");
    public static final ResourceLocation CARD_ID = NeoECOPrototype.id("enhanced_workstation_card");

    public static final ResourceLocation CIRCUIT_CUTTER = ResourceLocation.parse("extendedae:circuit_cutter");
    public static final ResourceLocation CRYSTAL_FIXER = ResourceLocation.parse("extendedae:crystal_fixer");
    public static final ResourceLocation CIRCUIT_CUTTER_PLUS =
            ResourceLocation.parse("extendedae_plus:circuit_cutter_plus");
    /** The three families the enhanced card adds on top of the L1 assembler family. */
    public static final Set<ResourceLocation> ADAPTER_SOURCE_TYPES =
            Set.of(CIRCUIT_CUTTER, CRYSTAL_FIXER, CIRCUIT_CUTTER_PLUS);

    /** Cap on the integer expectation scale so a datapack fixer recipe with an awkward chance stays sane. */
    public static final int MAX_EXPECTATION_RUNS = 100;

    private EnhancedWorkstationSupport() {
    }

    /** Called from commonSetup right after {@link ProcessorAssemblyWorkstationSupport#register()}. */
    public static void register() {
        if (!ModList.get().isLoaded("extendedae") || ModRegistration.ENHANCED_WORKSTATION_CARD == null) {
            return;
        }
        for (ResourceLocation sourceType : ADAPTER_SOURCE_TYPES) {
            // The extension registry keys adapters by their own id, not by sourceType.
            ECOWorkstationRecipeAdapters.register(
                    NeoECOPrototype.id("enhanced_workstation_" + sourceType.getPath()), 200, sourceType,
                    (recipe, registries) -> adapt(sourceType, recipe));
        }
    }

    /** Shared-type dispatch; the third-party adapters are only touched for their own source type. */
    static LargeWorkstationRecipe adapt(ResourceLocation sourceType, RecipeHolder<?> recipe) {
        if (CIRCUIT_CUTTER.equals(sourceType)) {
            return cn.dancingsnow.neoecoprototype.integration.extendedae.ExtendedAEWorkstationAdapters
                    .cutter(recipe, sourceType);
        }
        if (CRYSTAL_FIXER.equals(sourceType)) {
            return cn.dancingsnow.neoecoprototype.integration.extendedae.ExtendedAEWorkstationAdapters
                    .fixer(recipe, sourceType);
        }
        if (CIRCUIT_CUTTER_PLUS.equals(sourceType) && ModList.get().isLoaded("extendedae_plus")) {
            return cn.dancingsnow.neoecoprototype.integration.extendedae.ExtendedAEPlusWorkstationAdapter
                    .cutter(recipe, sourceType);
        }
        return null;
    }

    /**
     * Turn a chance in {@code 0..fullChance} into a deterministic integer batch: {@code runs} attempts
     * produce {@code outputs} successes, so the expected output per attempt is the original chance.
     * Uses the smallest whole-number ratio when one exists (500/10000 -> 20 runs for 1 output,
     * 8000/10000 -> 5 runs for 4 outputs). Ratios above {@link #MAX_EXPECTATION_RUNS} are rounded to
     * that cap instead of producing a 10000-input batch.
     */
    public static Expectation expectation(int chance, int fullChance) {
        if (chance <= 0 || fullChance <= 0) {
            return new Expectation(1, 0);
        }
        int clamped = Math.min(chance, fullChance);
        int divisor = gcd(clamped, fullChance);
        int exactRuns = fullChance / divisor;
        if (exactRuns <= MAX_EXPECTATION_RUNS) {
            return new Expectation(exactRuns, clamped / divisor);
        }
        int runs = MAX_EXPECTATION_RUNS;
        long scaled = (long) clamped * runs;
        int outputs = (int) Math.max(1, Math.round((double) scaled / fullChance));
        return new Expectation(runs, Math.min(outputs, runs));
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int t = a % b;
            a = b;
            b = t;
        }
        return a;
    }

    public record Expectation(int runs, int outputs) {
    }
}
