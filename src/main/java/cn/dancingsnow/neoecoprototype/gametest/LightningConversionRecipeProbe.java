package cn.dancingsnow.neoecoprototype.gametest;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import com.moakiee.ae2lt.item.ElectroChimeCrystalItem;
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

        ItemStack crystal = stack("ae2lt", "electro_chime_crystal");
        ItemStack collector = stack("ae2lt", "lightning_collector");
        ItemStack interfaceStack = stack(NeoECOPrototype.MOD_ID, "superconductive_interface");
        if (crystal.is(Items.AIR) || collector.is(Items.AIR) || interfaceStack.is(Items.AIR)) {
            helper.fail("one of the three advertised ingredients is not a registered item: crystal=" + crystal
                    + " collector=" + collector + " interface=" + interfaceStack);
            return;
        }

        // 0-progress crystal: ae2lt ships it with no custom_data at all. A strict component ingredient
        // matching an empty map is what tells it apart from a catalysed one - writing catalysis_value:0
        // would match nothing a player can actually hold.
        if (!inputs.get(0).ingredient().test(crystal)) {
            helper.fail("a fresh 0-progress electro chime crystal is not accepted by the first ingredient");
            return;
        }
        ItemStack catalysed = crystal.copy();
        ElectroChimeCrystalItem.setCatalysisValue(catalysed, 1);
        if (inputs.get(0).ingredient().test(catalysed)) {
            helper.fail("a catalysed electro chime crystal must not be accepted: progress="
                    + ElectroChimeCrystalItem.getCatalysisValue(catalysed));
            return;
        }
        if (!inputs.get(1).ingredient().test(collector)
                || !inputs.get(2).ingredient().test(interfaceStack)) {
            helper.fail("the collector / superconductive interface ingredients do not match their items");
            return;
        }
        if (inputs.get(0).ingredient().test(collector)
                || inputs.get(1).ingredient().test(interfaceStack)) {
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
