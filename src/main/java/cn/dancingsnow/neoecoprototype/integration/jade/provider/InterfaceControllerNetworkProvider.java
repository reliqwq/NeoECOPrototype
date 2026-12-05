package cn.dancingsnow.neoecoprototype.integration.jade.provider;

import appeng.api.networking.IGrid;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.blockentity.networking.ControllerBlockEntity;
import cn.dancingsnow.neoecoprototype.integration.jade.SimplifyJadePlugin;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade line for the two power-generating L1 interfaces. Both read "online" off AE2's node state, but an
 * ad-hoc network with no controller still reports its node powered while capping the whole grid at eight
 * devices -- the player sees a working interface that cannot serve the network and cannot tell why.
 *
 * <p>The verdict counts controller nodes on the grid rather than reading {@code getControllerState()},
 * which is a cached field that lags a wireless merge by a tick. It is computed on the server because the
 * client's copy of the node does not answer grid questions.
 */
public enum InterfaceControllerNetworkProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final String DATA = "controllerNetwork";
    private static final String HAS_CONTROLLER = "hasController";
    private static final String LINKED = "linked";

    @Override
    public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
        if (!(accessor.getBlockEntity() instanceof InterfaceBlockEntity iface)) {
            return;
        }
        IGrid grid = iface.getMainNode().getGrid();
        CompoundTag data = new CompoundTag();
        // No grid yet means the node has not joined a network: that is also "no controller".
        data.putBoolean(HAS_CONTROLLER, grid != null && controllerNodes(grid) > 0);
        data.putBoolean(LINKED, grid != null);
        tag.put(DATA, data);
    }

    private static int controllerNodes(IGrid grid) {
        int controllers = 0;
        for (var node : grid.getNodes()) {
            if (node.getOwner() instanceof ControllerBlockEntity) {
                controllers++;
            }
        }
        return controllers;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        CompoundTag root = accessor.getServerData();
        if (!root.contains(DATA, CompoundTag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag data = root.getCompound(DATA);
        String key = data.getBoolean(LINKED) && data.getBoolean(HAS_CONTROLLER)
                ? "jade.neoecoprototype.interface_controller.online"
                : "jade.neoecoprototype.interface_controller.offline";
        tooltip.add(Component.translatable(key).withStyle(
                data.getBoolean(LINKED) && data.getBoolean(HAS_CONTROLLER)
                        ? ChatFormatting.GREEN
                        : ChatFormatting.RED));
    }

    @Override
    public ResourceLocation getUid() {
        return SimplifyJadePlugin.id("interface_controller_network");
    }
}
