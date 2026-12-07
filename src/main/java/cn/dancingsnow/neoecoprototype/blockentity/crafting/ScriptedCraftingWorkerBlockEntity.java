package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingWorkerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A script-defined crafting worker: same eco worker, but its idle draw comes from the script. */
public final class ScriptedCraftingWorkerBlockEntity extends ECOCraftingWorkerBlockEntity {
    private final double idlePower;

    public ScriptedCraftingWorkerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                             double idlePower) {
        super(type, pos, state);
        this.idlePower = idlePower;
    }

    @Override
    public void onReady() {
        super.onReady();
        getMainNode().setIdlePowerUsage(idlePower);
    }
}
