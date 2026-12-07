package cn.dancingsnow.neoecoprototype.gametest;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import com.moakiee.ae2lt.machine.firmament.recipe.FirmamentConversionIngredient;
import com.moakiee.ae2lt.machine.firmament.recipe.FirmamentConversionRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Optional-dependency probe: keeps every ae2lt class out of the main GameTest file. */
public final class LightningConversionRecipeProbe {
    private LightningConversionRecipeProbe() {
    }

    public static void check(GameTestHelper helper) {
        ResourceLocation id = NeoECOPrototype.id("lightning_self_supply_matrix");
        var found = helper.getLevel().getRecipeManager().byKey(id);
        if (found.isEmpty()) {
            helper.fail("our firmament conversion recipe for the lightning matrix did not load: " + id);
            return;
        }
        if (!(found.orElseThrow().value() instanceof FirmamentConversionRecipe recipe)) {
            helper.fail("the lightning matrix must be crafted by ae2lt's firmament conversion, got "
                    + found.orElseThrow().value().getClass().getName());
            return;
        }
        var output = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!output.is(BuiltInRegistries.ITEM.get(id)) || output.getCount() != 1) {
            helper.fail("the firmament conversion must hand back exactly one lightning matrix, got " + output);
            return;
        }
        if (recipe.processTime() != 200) {
            helper.fail("the firmament conversion process time must be 200 ticks, got " + recipe.processTime());
            return;
        }
        var inputs = recipe.inputs();
        // ae2lt's firmament conversion hard-caps at three inputs, so the housing takes the slot the crystal
        // used to occupy. A fourth input silently drops the whole recipe at load with "at most 3 inputs".
        if (inputs.size() != 3) {
            helper.fail("the firmament conversion needs exactly three inputs, got " + inputs.size());
            return;
        }
        for (FirmamentConversionIngredient input : inputs) {
            if (input.count() != 1) {
                helper.fail("each ingredient must be count 1, got " + input.count());
                return;
            }
        }

        ItemStack collector = stack("ae2lt", "lightning_collector");
        ItemStack interfaceStack = stack(NeoECOPrototype.MOD_ID, "superconductive_interface");
        ItemStack housing = stack(NeoECOPrototype.MOD_ID, "simplify_concrete_storage_matrix_housing");
        if (collector.is(Items.AIR) || interfaceStack.is(Items.AIR) || housing.is(Items.AIR)) {
            helper.fail("one of the three advertised ingredients is not a registered item: collector="
                    + collector + " interface=" + interfaceStack + " housing=" + housing);
            return;
        }
        if (!inputs.get(0).ingredient().test(collector)
                || !inputs.get(1).ingredient().test(interfaceStack)
                || !inputs.get(2).ingredient().test(housing)) {
            helper.fail("the collector / superconductive interface / housing ingredients do not match");
            return;
        }
        if (inputs.get(0).ingredient().test(interfaceStack)
                || inputs.get(1).ingredient().test(housing)) {
            helper.fail("the three ingredients are not distinct");
            return;
        }
        helper.succeed();
    }

    private static ItemStack stack(String namespace, String path) {
        return new ItemStack(BuiltInRegistries.ITEM.get(
                ResourceLocation.fromNamespaceAndPath(namespace, path)));
    }
}
