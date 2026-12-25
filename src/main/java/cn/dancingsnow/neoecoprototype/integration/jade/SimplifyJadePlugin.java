package cn.dancingsnow.neoecoprototype.integration.jade;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyDriveBlock;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageControllerBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationDriveBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingSystemBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyPoweredMEInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifySuperconductiveInterfaceBlock;
import cn.dancingsnow.neoecoprototype.blockentity.computation.SimplifyComputationDriveBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyCraftingSystemBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyPoweredMEInterfaceBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifySuperconductiveInterfaceBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyDriveBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyStorageHostBlockEntity;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.EcoDriveSelfGrowProvider;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.InterfaceControllerNetworkProvider;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.SimplifyComputationDriveProvider;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.SimplifyCraftingHostProvider;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.SimplifyDriveProvider;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.SimplifyStorageHostProvider;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.WirelessLinkProvider;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade support for the L1 storage subsystem (mirrors eco's own Jade plugin). */
@WailaPlugin
public class SimplifyJadePlugin implements IWailaPlugin {

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID, path);
    }

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(
                SimplifyDriveProvider.INSTANCE, SimplifyDriveBlockEntity.class);
        registration.registerBlockDataProvider(
                EcoDriveSelfGrowProvider.INSTANCE, cn.dancingsnow.neoecoae.blocks.entity.storage.ECODriveBlockEntity.class);
        registration.registerBlockDataProvider(
                SimplifyComputationDriveProvider.INSTANCE, SimplifyComputationDriveBlockEntity.class);
        registration.registerBlockDataProvider(
                SimplifyStorageHostProvider.INSTANCE, SimplifyStorageHostBlockEntity.class);
        registration.registerBlockDataProvider(
                SimplifyCraftingHostProvider.INSTANCE, SimplifyCraftingSystemBlockEntity.class);
        registration.registerBlockDataProvider(WirelessLinkProvider.INSTANCE, net.minecraft.world.level.block.entity.BlockEntity.class);
        registration.registerBlockDataProvider(InterfaceControllerNetworkProvider.INSTANCE,
                SimplifyPoweredMEInterfaceBlockEntity.class);
        registration.registerBlockDataProvider(InterfaceControllerNetworkProvider.INSTANCE,
                SimplifySuperconductiveInterfaceBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(SimplifyDriveProvider.INSTANCE, SimplifyDriveBlock.class);
        registration.registerBlockComponent(EcoDriveSelfGrowProvider.INSTANCE,
                cn.dancingsnow.neoecoae.blocks.storage.ECODriveBlock.class);
        registration.registerBlockComponent(
                SimplifyComputationDriveProvider.INSTANCE, SimplifyComputationDriveBlock.class);
        registration.registerBlockComponent(SimplifyStorageHostProvider.INSTANCE, SimplifyStorageControllerBlock.class);
        registration.registerBlockComponent(
                SimplifyCraftingHostProvider.INSTANCE, SimplifyCraftingSystemBlock.class);
        registration.registerBlockComponent(WirelessLinkProvider.INSTANCE, net.minecraft.world.level.block.Block.class);
        registration.registerBlockComponent(InterfaceControllerNetworkProvider.INSTANCE,
                SimplifyPoweredMEInterfaceBlock.class);
        registration.registerBlockComponent(InterfaceControllerNetworkProvider.INSTANCE,
                SimplifySuperconductiveInterfaceBlock.class);
    }
}
