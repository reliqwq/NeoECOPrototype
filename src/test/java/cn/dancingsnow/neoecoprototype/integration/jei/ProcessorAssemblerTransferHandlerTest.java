package cn.dancingsnow.neoecoprototype.integration.jei;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import appeng.integration.modules.itemlists.EncodingHelper;
import appeng.menu.me.items.PatternEncodingTermMenu;
import cn.dancingsnow.neoecoprototype.integration.mekanism.MilkInfusionTestBootstrap;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import java.util.List;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Guards the JEI "+ button" check against sending AE2 filter packets.
 *
 * <p>JEI calls {@code transferRecipe(..., false, false)} every time it refreshes the button state, before
 * the player has clicked anything. AE2's {@code EncodingHelper} sends one {@code SET_FILTER} packet for
 * each of the 9 processing inputs and 3 outputs, empty slots included; doing that on preview trips the
 * server's packet rate limit and disconnects the player. Both the L1 and EC9 categories share this
 * handler, so both recipe types are checked.</p>
 */
final class ProcessorAssemblerTransferHandlerTest {

    @BeforeAll
    static void bootstrap() {
        MilkInfusionTestBootstrap.initialize();
    }

    @Test
    void previewDoesNotEncodeWhileClickingPlusStillFillsEveryIngredientSlot() {
        var menu = mock(PatternEncodingTermMenu.class);
        var recipe = new ProcessorAssemblerRecipe(
                List.of(Ingredient.of(Items.IRON_INGOT), Ingredient.of(Items.IRON_INGOT),
                        Ingredient.of(Items.GOLD_INGOT)),
                new ItemStack(Items.DIAMOND));
        var expectedInputs = List.of(
                List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1)),
                List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1)),
                List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1)));
        var expectedOutputs = List.of(new GenericStack(AEItemKey.of(Items.DIAMOND), 1));

        for (var type : List.of(ProcessorAssemblerCategory.TYPE, ProcessorAssemblerCategory.EC9_TYPE)) {
            var handler = new ProcessorAssemblerTransferHandler(mock(IRecipeTransferHandlerHelper.class), type);
            try (var encoding = Mockito.mockStatic(EncodingHelper.class);
                 var packets = Mockito.mockStatic(PacketDistributor.class)) {
                assertNull(handler.transferRecipe(menu, recipe, null, null, false, false),
                        "preview must report the recipe as transferable without encoding");
                encoding.verifyNoInteractions();
                packets.verifyNoInteractions();

                assertNull(handler.transferRecipe(menu, recipe, null, null, false, true));
                encoding.verify(() -> EncodingHelper.encodeProcessingRecipe(
                        eq(menu), eq(expectedInputs), eq(expectedOutputs)));
                encoding.verifyNoMoreInteractions();
                packets.verifyNoInteractions();
            }
        }
    }

    @Test
    void previewStillRejectsAnUnresolvableIngredient() {
        var helper = mock(IRecipeTransferHandlerHelper.class);
        when(helper.createUserErrorWithTooltip(any())).thenReturn(mock(IRecipeTransferError.class));
        var handler = new ProcessorAssemblerTransferHandler(helper, ProcessorAssemblerCategory.TYPE);
        var recipe = new ProcessorAssemblerRecipe(
                List.of(Ingredient.EMPTY, Ingredient.of(Items.IRON_INGOT), Ingredient.of(Items.GOLD_INGOT)),
                new ItemStack(Items.DIAMOND));

        try (var encoding = Mockito.mockStatic(EncodingHelper.class)) {
            assertNotNull(handler.transferRecipe(mock(PatternEncodingTermMenu.class), recipe,
                    null, null, false, false));
            encoding.verifyNoInteractions();
        }
    }
}
