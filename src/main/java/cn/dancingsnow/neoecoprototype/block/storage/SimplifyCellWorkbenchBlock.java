package cn.dancingsnow.neoecoprototype.block.storage;

import appeng.block.AEBaseEntityBlock;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyCellWorkbenchBlockEntity;
import cn.dancingsnow.neoecoprototype.menu.PagedCellConfigMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class SimplifyCellWorkbenchBlock extends AEBaseEntityBlock<SimplifyCellWorkbenchBlockEntity> {

    public SimplifyCellWorkbenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof SimplifyCellWorkbenchBlockEntity bench) {
            if (!level.isClientSide) {
                // The bench owns its cell slot, so the menu may open on an empty bench - the cell
                // gets inserted through the slot while the screen is up.
                PagedCellConfigMenu.open(player, bench, true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hitResult);
    }
}
