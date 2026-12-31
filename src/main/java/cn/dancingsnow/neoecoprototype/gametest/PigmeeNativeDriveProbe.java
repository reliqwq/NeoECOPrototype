package cn.dancingsnow.neoecoprototype.gametest;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPartHost;
import appeng.api.parts.IPartItem;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.api.storage.cells.StorageCell;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEParts;
import appeng.api.util.AEColor;
import cn.dancingsnow.neoecoae.api.storage.INativeMEStorageRestrictedItem;
import cn.dancingsnow.neoecoae.api.storage.IECOStorageCell;
import cn.dancingsnow.neoecoprototype.items.PigmeeStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.SimplifyStorageCellItem;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Isolates the AE2 / eco classes used by the pigmee native-ME-drive GameTest from the main file.
 */
public final class PigmeeNativeDriveProbe {
    private PigmeeNativeDriveProbe() {
    }

    public static void check(GameTestHelper helper) {
        var pigmee = new ItemStack(ModRegistration.PIGMEE_STORAGE_CELL.get());
        var control = new ItemStack(ModRegistration.SIMPLIFY_ITEM_CELL_1K.get());
        helper.assertTrue(pigmee.getItem() instanceof PigmeeStorageCellItem,
                "pigmee_storage_cell must use the opt-out item class");
        helper.assertTrue(control.getItem() instanceof SimplifyStorageCellItem
                && !(control.getItem() instanceof PigmeeStorageCellItem),
                "control cell must be an ordinary L1 ECO matrix");

        helper.assertFalse(((INativeMEStorageRestrictedItem) pigmee.getItem())
                .isNativeMEStorageRestricted(pigmee),
                "the pigmee cell must opt out of eco's native-ME restriction");
        helper.assertTrue(((INativeMEStorageRestrictedItem) control.getItem())
                .isNativeMEStorageRestricted(control),
                "control: ordinary L1 ECO matrices must stay restricted from AE2's native drive");
        helper.assertTrue(StorageCells.isCellHandled(pigmee),
                "AE2 must have a cell handler for the pigmee matrix");
        helper.assertFalse(StorageCells.isCellHandled(control),
                "control: AE2 must not have a cell handler for ordinary L1 ECO matrices");

        StorageCell standalone = StorageCells.getCellInventory(pigmee, () -> {
        });
        helper.assertTrue(standalone instanceof IECOStorageCell ecoCell
                && ecoCell.getTotalBytes() == SimplifyStorageCellItem.BYTES_2K5,
                "the bridge must return eco's own 2560-byte cell engine, got " + standalone);

        var power = new BlockPos(1, 2, 2);
        var bus = new BlockPos(1, 2, 3);
        var drivePos = new BlockPos(2, 2, 3);
        helper.setBlock(power, AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(bus, AEBlocks.CABLE_BUS.block().defaultBlockState());
        ((IPartHost) helper.getBlockEntity(bus))
                .addPart((IPartItem) AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT), null, null);
        helper.setBlock(drivePos, AEBlocks.DRIVE.block().defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST));

        var drive = (DriveBlockEntity) helper.getBlockEntity(drivePos);
        helper.assertFalse(drive.getInternalInventory().isItemValid(0, control),
                "control: eco's filter must still reject ordinary L1 matrices in AE2's drive slot");
        helper.assertTrue(drive.getInternalInventory().isItemValid(0, pigmee),
                "the pigmee matrix must pass AE2's drive slot filter");
        var remainder = drive.getInternalInventory().insertItem(0, pigmee, false);
        helper.assertTrue(remainder.isEmpty(),
                "the pigmee matrix must actually insert into AE2's native drive, remainder=" + remainder);

        NeoECOPrototypeGameTests.waitUntil(helper, 20,
                () -> drive.getCellInventory(0) != null,
                () -> "AE2's native drive never mounted the pigmee matrix",
                () -> {
                    var mounted = drive.getOriginalCellInventory(0);
                    helper.assertTrue(mounted instanceof IECOStorageCell ecoCell
                            && ecoCell.getTotalBytes() == SimplifyStorageCellItem.BYTES_2K5,
                            "the mounted cell must be eco's 2560-byte engine, got " + mounted);
                    var diamond = AEItemKey.of(Items.DIAMOND);
                    long inserted = mounted.insert(diamond, 64L, Actionable.MODULATE,
                            IActionSource.ofMachine(drive));
                    helper.assertTrue(inserted == 64L,
                            "the pigmee matrix in AE2's drive must accept items, inserted=" + inserted);
                    long extracted = mounted.extract(diamond, 64L, Actionable.MODULATE,
                            IActionSource.ofMachine(drive));
                    helper.assertTrue(extracted == 64L,
                            "the pigmee matrix in AE2's drive must return items, extracted=" + extracted);
                    helper.succeed();
                });
    }
}
