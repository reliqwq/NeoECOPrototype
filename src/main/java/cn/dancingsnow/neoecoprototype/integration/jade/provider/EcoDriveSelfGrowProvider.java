package cn.dancingsnow.neoecoprototype.integration.jade.provider;

import cn.dancingsnow.neoecoae.blocks.entity.storage.ECODriveBlockEntity;
import cn.dancingsnow.neoecoprototype.integration.jade.SimplifyJadePlugin;
import net.minecraft.nbt.CompoundTag;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * The self-growing matrix stock line on eco's LD drive. Upgrading an L1 storage host to L4/L9 swaps our
 * {@code SimplifyDriveBlockEntity} for eco's {@link ECODriveBlockEntity} and carries the installed cell
 * across; eco's own {@code ECODriveProvider} reports only unbounded bytes and type count, so the matrix
 * looked empty from L4 up even though the network was reading it. A second Jade provider on the same
 * block lets the stock line follow the cell without patching eco's provider.
 */
public enum EcoDriveSelfGrowProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        SimplifyDriveProvider.appendSelfGrowStock(tooltip, accessor.getServerData());
    }

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        if (accessor.getBlockEntity() instanceof ECODriveBlockEntity drive) {
            var cell = drive.getCellStack();
            SimplifyDriveProvider.writeCellIdentity(tag, cell);
            SimplifyDriveProvider.writeSelfGrowStock(tag, cell);
        }
    }

    @Override
    public net.minecraft.resources.ResourceLocation getUid() {
        return SimplifyJadePlugin.id("eco_drive_self_grow");
    }
}
