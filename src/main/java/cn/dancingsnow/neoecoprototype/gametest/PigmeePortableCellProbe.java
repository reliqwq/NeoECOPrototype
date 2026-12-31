package cn.dancingsnow.neoecoprototype.gametest;

import cn.dancingsnow.neoecoae.api.storage.ECOStorageCells;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.items.PigmeePortableStorageCellItem;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/**
 * Isolates the AE2 / eco classes used by the pigmee portable cell GameTest from the main file.
 */
public final class PigmeePortableCellProbe {
    private PigmeePortableCellProbe() {
    }

    public static void check(GameTestHelper helper) {
        var item = ModRegistration.PIGMEE_PORTABLE_STORAGE_CELL.get();
        helper.assertTrue(item instanceof appeng.items.tools.powered.PortableCellItem,
                "the pigmee portable matrix must ride AE2's own portable cell host");

        var stack = new ItemStack(item);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        // A plain right-click without a carrot must not open the GUI and must not eat anything.
        var plain = item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(plain.getResult() == InteractionResult.PASS,
                "a plain right-click without a carrot must pass through, got " + plain.getResult());

        // A golden carrot meal: consumed from the off hand, battery full - and the pigmee keeps
        // eating, every carrot is another full charge with no limit.
        var carrot = new ItemStack(Items.GOLDEN_CARROT, 3);
        player.getInventory().offhand.set(0, carrot);
        var meal = item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(meal.getResult().consumesAction() && meal.getResult() != InteractionResult.PASS,
                "the first right-click with a carrot must feed the pigmee, got " + meal.getResult());
        helper.assertTrue(carrot.getCount() == 2,
                "exactly one golden carrot must be consumed, left=" + carrot.getCount());
        helper.assertTrue(item.getAECurrentPower(stack) == PigmeePortableStorageCellItem.BATTERY_AE,
                "the meal must fill the battery to 2.5k AE, got " + item.getAECurrentPower(stack));

        // A second carrot is eaten too: there is no charge limit, each carrot is a fresh full charge.
        var second = new ItemStack(Items.GOLDEN_CARROT, 3);
        player.getInventory().offhand.set(0, second);
        item.extractAEPower(stack, item.getAECurrentPower(stack), appeng.api.config.Actionable.MODULATE);
        helper.assertTrue(item.getAECurrentPower(stack) == 0, "the battery must drain for the second meal");
        var again = item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(again.getResult().consumesAction() && again.getResult() != InteractionResult.PASS
                        && second.getCount() == 2
                        && item.getAECurrentPower(stack) == PigmeePortableStorageCellItem.BATTERY_AE,
                "the pigmee must accept the second carrot and refill the battery");

        // Sneak-right-click opens the GUI and must answer without crashing.
        player.setShiftKeyDown(true);
        player.getInventory().offhand.set(0, ItemStack.EMPTY);
        var sneak = item.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(sneak.getResult() == InteractionResult.SUCCESS
                        || sneak.getResult() == InteractionResult.CONSUME
                        || sneak.getResult() == InteractionResult.FAIL,
                "a sneaking right-click on the portable matrix must answer without crashing, got "
                        + sneak.getResult());
        player.setShiftKeyDown(false);

        // eco drives mount the same stack as a 1K item matrix. AE2's own BasicCellHandler already
        // knows every IBasicCellItem, so the native drive accepts it too - that is AE2 being AE2.
        helper.assertTrue(ECOStorageCells.isCellHandled(stack),
                "eco's cell registry must accept the portable matrix");
        var cell = ECOStorageCells.getCellInventory(stack, null);
        helper.assertTrue(cell instanceof IECOStorageCell ecoCell && ecoCell.getTotalBytes() == 1024L,
                "eco must mount the portable matrix as a 1k matrix, got " + cell);
        helper.succeed();
    }
}
