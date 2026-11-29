package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import cn.dancingsnow.neoecoae.integration.ae2.ECOProcessingExecutionPattern;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class SimplifyAssemblerJobTest {
    @BeforeAll
    static void bootstrapRegistries() {
        SharedConstants.tryDetectVersion();
        try (var loading = mockStatic(LoadingModList.class)) {
            var mods = mock(LoadingModList.class);
            when(mods.getModFiles()).thenReturn(List.of());
            loading.when(LoadingModList::get).thenReturn(mods);
            Bootstrap.bootStrap();
        }
    }

    @Test
    void ecoBatchWrappersConsumeAndProduceExactlyTheirCraftCount() {
        AEItemKey silicon = AEItemKey.of(Items.STONE);
        AEItemKey redstone = AEItemKey.of(Items.REDSTONE);
        AEItemKey quartz = AEItemKey.of(Items.QUARTZ);
        AEItemKey result = AEItemKey.of(Items.STONE);
        IPatternDetails original = mock(IPatternDetails.class);
        IPatternDetails.IInput[] inputs = {
                input(silicon), input(redstone), input(quartz)
        };
        when(original.getInputs()).thenReturn(inputs);
        when(original.getOutputs()).thenReturn(List.of(new GenericStack(result, 1)));
        ProcessorAssemblerRecipe recipe = new ProcessorAssemblerRecipe(List.of(
                Ingredient.of(Items.STONE), Ingredient.of(Items.REDSTONE), Ingredient.of(Items.QUARTZ)),
                new ItemStack(Items.STONE));
        Level level = mock(Level.class);

        for (long copies : new long[]{1, 8, 16, 32, 64}) {
            IPatternDetails wrapped = new ECOProcessingExecutionPattern(original, copies);
            assertEquals(copies, SimplifyAssemblerJob.requestedRuns(wrapped, recipe),
                    "eco's wrapper already multiplies the outputs by its craft count");
            for (IPatternDetails.IInput input : wrapped.getInputs()) {
                assertEquals(copies, SimplifyAssemblerJob.perCraft(input),
                        "the wrapper multiplier already includes the CPU batch");
            }

            KeyCounter[] pushed = {new KeyCounter(), new KeyCounter(), new KeyCounter()};
            pushed[0].add(silicon, copies);
            pushed[1].add(redstone, copies);
            pushed[2].add(quartz, copies);
            assertTrue(SimplifyAssemblerJob.consumeJobInputs(wrapped, pushed, level),
                    "one eco batch must be accepted whole at " + copies + " copies");
            assertTrue(pushed[0].isEmpty() && pushed[1].isEmpty() && pushed[2].isEmpty(),
                    "one accepted batch must leave no materials behind");

            KeyCounter[] excess = {new KeyCounter(), new KeyCounter(), new KeyCounter()};
            excess[0].add(silicon, copies + 1);
            excess[1].add(redstone, copies);
            excess[2].add(quartz, copies);
            assertFalse(SimplifyAssemblerJob.consumeJobInputs(wrapped, excess, level),
                    "the exact-consumption guard must still reject an extra item");
            assertEquals(copies + 1, excess[0].get(silicon),
                    "a rejected batch must not consume its materials");
        }
    }

    private static IPatternDetails.IInput input(AEItemKey key) {
        IPatternDetails.IInput input = mock(IPatternDetails.IInput.class);
        when(input.getPossibleInputs()).thenReturn(new GenericStack[]{new GenericStack(key, 1)});
        when(input.getMultiplier()).thenReturn(1L);
        when(input.isValid(org.mockito.ArgumentMatchers.eq(key), org.mockito.ArgumentMatchers.any()))
                .thenReturn(true);
        return input;
    }
}
