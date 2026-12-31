package cn.dancingsnow.neoecoprototype.gametest;

import appeng.recipes.game.StorageCellDisassemblyRecipe;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * Isolates the AE2 / eco classes used by the pigmee disassembly GameTest from the main file.
 */
public final class PigmeeDisassemblyProbe {
    private PigmeeDisassemblyProbe() {
    }

    public static void check(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var level = helper.getLevel();

        var pigmee = new ItemStack(ModRegistration.PIGMEE_STORAGE_CELL.get());
        var control = new ItemStack(ModRegistration.SIMPLIFY_ITEM_CELL_1K.get());
        var results = StorageCellDisassemblyRecipe.getDisassemblyResult(level, pigmee.getItem());
        helper.assertTrue(results.size() == 3
                        && results.get(0).is(ModRegistration.PIGMEE_STORAGE_MATRIX_HOUSING.get())
                        && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(
                                results.get(1).getItem()).equals(
                                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                        "ae2", "cell_component_1k"))
                        && results.get(2).is(Items.PORKCHOP),
                "the pigmee disassembly recipe must return its housing, a 1k component and a porkchop: "
                        + results);
        helper.assertTrue(!StorageCellDisassemblyRecipe.getDisassemblyResult(level, control.getItem())
                        .isEmpty(),
                "control: ordinary L1 matrices must still have their own disassembly recipe");

        // Not sneaking: right-clicking must leave the matrix in hand and play nothing.
        player.setShiftKeyDown(false);
        var plain = new ItemStack(ModRegistration.PIGMEE_STORAGE_CELL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, plain);
        var left = plain.getItem().use(level, player, InteractionHand.MAIN_HAND).getObject();
        helper.assertTrue(left.getItem() == ModRegistration.PIGMEE_STORAGE_CELL.get(),
                "a normal right-click must not take the pigmee matrix apart");

        // Sneak-right-click runs eco's disassembleDrive, which plays the pig cry on the server.
        player.setShiftKeyDown(true);
        var held = new ItemStack(ModRegistration.PIGMEE_STORAGE_CELL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        helper.assertTrue(player.getInventory().getSelected() == held,
                "the mock player's selected stack must be the held pigmee matrix");
        held.getItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().getSelected().getItem()
                        != ModRegistration.PIGMEE_STORAGE_CELL.get(),
                "the pigmee matrix must be consumed by disassembly");
        helper.assertTrue(player.getInventory().contains(new ItemStack(
                        ModRegistration.PIGMEE_STORAGE_MATRIX_HOUSING.get()))
                        && player.getInventory().contains(new ItemStack(Items.PORKCHOP)),
                "disassembly must give back the housing and the porkchop");

        // Control: an ordinary L1 matrix disassembles through the same eco method without the pig cry.
        var other = new ItemStack(ModRegistration.SIMPLIFY_ITEM_CELL_1K.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, other);
        other.getItem().use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getInventory().getSelected().getItem()
                        != ModRegistration.SIMPLIFY_ITEM_CELL_1K.get(),
                "control: ordinary L1 matrices must still disassemble");
        helper.succeed();
    }
}
