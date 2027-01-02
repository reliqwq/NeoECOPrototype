package cn.dancingsnow.neoecoprototype.registration;

import appeng.api.stacks.AEKeyType;
import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.AEBaseBlockEntity;
import appeng.blockentity.crafting.CraftingBlockEntity;
import cn.dancingsnow.neoecoprototype.block.SimplifyCasingBlock;
import cn.dancingsnow.neoecoprototype.block.SimplifyCryotheumOreBlock;
import cn.dancingsnow.neoecoprototype.block.WorkstationPreviewBlock;
import cn.dancingsnow.neoecoprototype.block.grette.GretteBuddingBlock;
import cn.dancingsnow.neoecoae.blocks.entity.ECOMachineCasingBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.ECOMachineInterfaceBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationCoolingControllerBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationParallelCoreBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationSystemBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationThreadingCoreBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationTransmitterBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingPatternBusBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingParallelCoreBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingSystemBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingWorkerBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOCraftingVentBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOFluidInputHatchBlockEntity;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOFluidOutputHatchBlockEntity;
import cn.dancingsnow.neoecoae.multiblock.calculator.NEComputationClusterCalculator;
import cn.dancingsnow.neoecoae.multiblock.cluster.NEComputationCluster;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.api.SimplifyTier;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyDriveBlock;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyEnergyCellBlock;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageCasingBlock;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageControllerBlock;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageNetworkInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.storage.SimplifyStorageVentBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationCoolingControllerBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationDriveBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationNetworkInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationParallelCoreBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationSystemBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationThreadingCoreBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyComputationTransmitterBlock;
import cn.dancingsnow.neoecoprototype.block.computation.SimplifyEnergizedComputationCoreBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.DollCraftingUnitBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.DollCraftingUnitType;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingCasingBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingNetworkInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingParallelCoreBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingPatternBusBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingSystemBlock;
import cn.dancingsnow.neoecoprototype.block.energy.EnergizedEnergyCellBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingVentBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyCraftingWorkerBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyStonecuttingAssemblerBlock;
import cn.dancingsnow.neoecoprototype.block.decoration.GiantDollBlock;
import cn.dancingsnow.neoecoprototype.block.decoration.NamedDollBlock;
import cn.dancingsnow.neoecoprototype.blockentity.decoration.NamedDollBlockEntity;
import cn.dancingsnow.neoecoprototype.item.decoration.FumoItem;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyPatternProviderBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyPoweredMEInterfaceBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifySuperconductiveInterfaceBlock;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyCraftingSystemBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.energy.EnergizedEnergyCellBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyCraftingWorkerBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyCraftingParallelCoreBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyCraftingVentBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyStonecuttingAssemblerBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyPoweredMEInterfaceBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifySuperconductiveInterfaceBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyPatternProviderBlockEntity;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyFluidInputHatchBlock;
import cn.dancingsnow.neoecoprototype.block.crafting.SimplifyFluidOutputHatchBlock;
import cn.dancingsnow.neoecoprototype.block.trinity.SimplifyTrinityControllerBlock;
import cn.dancingsnow.neoecoprototype.block.trinity.SimplifyTrinityStorageModuleBlock;
import cn.dancingsnow.neoecoprototype.block.trinity.SimplifyTrinityComputationModuleBlock;
import cn.dancingsnow.neoecoprototype.block.trinity.SimplifyTrinityCraftingModuleBlock;
import cn.dancingsnow.neoecoprototype.blockentity.trinity.SimplifyTrinityControllerBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.trinity.SimplifyTrinityStorageModuleBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.trinity.SimplifyTrinityComputationModuleBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.trinity.SimplifyTrinityCraftingModuleBlockEntity;
import cn.dancingsnow.neoecoprototype.block.wireless.CommunicationBaseBlock;
import cn.dancingsnow.neoecoprototype.block.wireless.WirelessChannelModuleBlock;
import cn.dancingsnow.neoecoprototype.blockentity.wireless.CommunicationCoreBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.wireless.WirelessChannelModuleBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyDriveBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyEnergyCellBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyStorageCasingBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyStorageHostBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyStorageInterfaceBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyStorageVentBlockEntity;
import cn.dancingsnow.neoecoprototype.blockentity.computation.SimplifyComputationDriveBlockEntity;
import cn.dancingsnow.neoecoprototype.items.AluminumArmor;
import cn.dancingsnow.neoecoprototype.items.ChargedGreenCrystalMatrixItem;
import cn.dancingsnow.neoecoprototype.items.CryotheumIceCreamItem;
import cn.dancingsnow.neoecoprototype.items.PigmeePortableStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.PigmeeStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.PigmeeStorageMatrixHousingItem;
import cn.dancingsnow.neoecoprototype.items.SimplifyComputationCellItem;
import cn.dancingsnow.neoecoprototype.items.SimplifyConcreteStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem;
import cn.dancingsnow.neoecoprototype.items.SimplifyMigrationDriveItem;
import cn.dancingsnow.neoecoprototype.items.SimplifyStructureExpansionCardItem;
import cn.dancingsnow.neoecoprototype.items.Ae2ToL1UpgradeCardItem;
import cn.dancingsnow.neoecoprototype.items.BackupDriveItem;
import cn.dancingsnow.neoecoprototype.items.SimplifyStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.SimplifySmallBulkFluidStorageCellItem;
import cn.dancingsnow.neoecoprototype.items.SimplifySmallBulkStorageCellItem;
import cn.dancingsnow.neoecoprototype.event.WirelessLinks;
import cn.dancingsnow.neoecoprototype.items.WirelessLinkCardItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.Util;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import appeng.items.parts.PartItem;
import cn.dancingsnow.neoecoprototype.part.PoweredInterfacePart;
import cn.dancingsnow.neoecoprototype.part.SuperconductiveInterfacePart;
import cn.dancingsnow.neoecoprototype.part.SimplifyPatternProviderPart;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

@SuppressWarnings({"unchecked", "rawtypes"})
public class ModRegistration {

    // ============================ Registries ============================

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(NeoECOPrototype.MOD_ID);

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, NeoECOPrototype.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.item.ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(net.minecraft.core.registries.BuiltInRegistries.ARMOR_MATERIAL,
                    NeoECOPrototype.MOD_ID);

    public static final Supplier<PartItem<PoweredInterfacePart>> POWERED_INTERFACE_PART = ITEMS.register(
            "cable_powered_me_interface",
            () -> new PartItem<>(new Item.Properties(), PoweredInterfacePart.class, PoweredInterfacePart::new));
    public static final Supplier<PartItem<SuperconductiveInterfacePart>> SUPERCONDUCTIVE_INTERFACE_PART = ITEMS.register(
            "cable_superconductive_interface",
            () -> new PartItem<>(new Item.Properties(), SuperconductiveInterfacePart.class, SuperconductiveInterfacePart::new));
    public static final Supplier<PartItem<SimplifyPatternProviderPart>> CABLE_PATTERN_PROVIDER_PART = ITEMS.register(
            "cable_pattern_provider",
            () -> new PartItem<>(new Item.Properties(), SimplifyPatternProviderPart.class, SimplifyPatternProviderPart::new));
    public static Supplier<? extends Item> OPTIONAL_CHEMICAL_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_CHEMICAL_CELL_16K;
    public static Supplier<? extends Item> OPTIONAL_CHEMICAL_CELL_64K;
    public static Supplier<? extends Item> OPTIONAL_CHEMICAL_CELL_1M;
    public static Supplier<? extends Item> OPTIONAL_CHEMICAL_CELL_4M;
    public static Supplier<? extends Item> OPTIONAL_SMALL_BULK_CHEMICAL_CELL;
    public static Supplier<? extends Item> OPTIONAL_SMALL_BULK_CHEMICAL_CELL_EXPANDED;
    public static Supplier<? extends Item> OPTIONAL_BEYOND_STORAGE_CELL;
    public static Supplier<? extends Item> OPTIONAL_UNIVERSAL_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_UNIVERSAL_CELL_1M;
    public static Supplier<? extends Item> OPTIONAL_COMPLEX_UNIVERSAL_CELL_1M;
    public static Supplier<? extends Item> OPTIONAL_COMPLEX_UNIVERSAL_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_SPENT_WASTE_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_SPENT_WASTE_CELL_1M;
    public static Supplier<? extends Item> OPTIONAL_QUANTUM_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_QUANTUM_CELL_1M;
    /** Assigned by FeStorageIntegration only when appflux is installed. */
    public static Supplier<? extends Item> OPTIONAL_FE_CELL_HOUSING;
    public static Supplier<? extends Item> OPTIONAL_FE_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_FE_CELL_1M;
    public static Supplier<? extends Item> OPTIONAL_FE_CELL_4M;
    /** Assigned by ArsEnergistiqueIntegration only when arseng (Ars Energistique) is installed. */
    public static Supplier<? extends Item> OPTIONAL_SOURCE_CELL_HOUSING;
    public static Supplier<? extends Item> OPTIONAL_SOURCE_CELL_1K;
    public static Supplier<? extends Item> OPTIONAL_SOURCE_CELL_16K;
    public static Supplier<? extends Item> OPTIONAL_SOURCE_CELL_64K;
    public static Supplier<? extends Item> OPTIONAL_SOURCE_CELL_1M;
    public static Supplier<? extends Item> OPTIONAL_SOURCE_CELL_4M;
    /** The self-growing source cell, assigned by ArsEnergistiqueIntegration on the same gate. */
    public static Supplier<? extends Item> OPTIONAL_SOURCE_GROWING_CELL;
    public static final Supplier<Item> SIMPLIFY_QUANTUM_STORAGE_MATRIX_HOUSING =
            ITEMS.register("simplify_quantum_storage_matrix_housing", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> SIMPLIFY_UNIVERSAL_STORAGE_MATRIX_HOUSING =
            ITEMS.register("simplify_universal_storage_matrix_housing", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> SIMPLIFY_COMPLEX_UNIVERSAL_STORAGE_MATRIX_HOUSING =
            ITEMS.register("simplify_complex_universal_storage_matrix_housing", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> SIMPLIFY_SPENT_NUCLEAR_WASTE_STORAGE_MATRIX_HOUSING =
            ITEMS.register("simplify_spent_nuclear_waste_storage_matrix_housing", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> SIMPLIFY_CHEMICAL_STORAGE_MATRIX_HOUSING =
            ITEMS.register("simplify_chemical_storage_matrix_housing", () -> new Item(new Item.Properties()));

    @SuppressWarnings("unchecked")
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NeoECOPrototype.MOD_ID);

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NeoECOPrototype.MOD_ID);
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, NeoECOPrototype.MOD_ID);
    /** The singularity cell's whole state: the tick it started growing from, and what has been drawn. */
    public static final Supplier<DataComponentType<cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem.Bank>>
            SINGULARITY_CELL_BANK = DATA_COMPONENTS.register("singularity_cell_bank",
            () -> DataComponentType.<cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem.Bank>builder()
                    .persistent(cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem.Bank.CODEC)
                    .networkSynchronized(cn.dancingsnow.neoecoprototype.items.SimplifySingularityCellItem.Bank.STREAM_CODEC)
                    .build());
    /**
     * A data disc's songs and how far into them the network has been paid. One component rather than three
     * fields, because the whole thing has to travel with the stack: it is read in a jukebox, in a chest, in
     * a tooltip, and by a pack script that built the disc without ever placing it.
     */
    public static final Supplier<DataComponentType<cn.dancingsnow.neoecoprototype.items.MusicPlaylist>>
            MUSIC_DATA_PLAYLIST = DATA_COMPONENTS.register("music_data_playlist",
            () -> DataComponentType.<cn.dancingsnow.neoecoprototype.items.MusicPlaylist>builder()
                    .persistent(cn.dancingsnow.neoecoprototype.items.MusicPlaylist.CODEC)
                    .networkSynchronized(cn.dancingsnow.neoecoprototype.items.MusicPlaylist.STREAM_CODEC)
                    .build());
    /** Two lightning budgets travel with the matrix stack; no NBT on 1.21. */
    public static final Supplier<DataComponentType<cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCell.Budget>>
            LIGHTNING_MATRIX_BUDGET = DATA_COMPONENTS.register("lightning_matrix_budget",
            () -> DataComponentType
                    .<cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCell.Budget>builder()
                    .persistent(cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCell.Budget.CODEC)
                    .networkSynchronized(
                            cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCell.Budget.STREAM_CODEC)
                    .build());
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, NeoECOPrototype.MOD_ID);
    /** The ore feature the cryotheum worldgen JSONs name; it is the config gate, not the shape. */
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, NeoECOPrototype.MOD_ID);
    public static final Supplier<cn.dancingsnow.neoecoprototype.worldgen.ConfigGatedOreFeature>
            CONFIG_GATED_ORE_FEATURE = FEATURES.register("configurable_ore",
            cn.dancingsnow.neoecoprototype.worldgen.ConfigGatedOreFeature::new);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, NeoECOPrototype.MOD_ID);
    /** NeoForge saves an attachment of this registry on whatever holds it, and a level is one of them. */
    public static final DeferredRegister<net.neoforged.neoforge.attachment.AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
                    NeoECOPrototype.MOD_ID);
    /** Wireless link pairs, filed on the dimension that owns the first endpoint. */
    public static final Supplier<net.neoforged.neoforge.attachment.AttachmentType<WirelessLinks.Data>>
            WIRELESS_LINKS = ATTACHMENT_TYPES.register("wireless_links", WirelessLinks::dataType);
    /**
     * AE2's MenuTypeBuilder.build() queues into its own InitMenuTypes, whose queue is already drained
     * because AE2 loads first, so the type has to go through this mod's register.
     */
    public static final DeferredRegister<net.minecraft.world.inventory.MenuType<?>> MENU_TYPES =
            DeferredRegister.create(Registries.MENU, NeoECOPrototype.MOD_ID);
    public static final Supplier<net.minecraft.world.inventory.MenuType<cn.dancingsnow.neoecoprototype.menu.ProcessorAssemblerMenu>>
            PROCESSOR_ASSEMBLER_MENU = MENU_TYPES.register("processor_assembler",
            cn.dancingsnow.neoecoprototype.menu.ProcessorAssemblerMenu::buildType);
    public static final Supplier<net.minecraft.world.inventory.MenuType<cn.dancingsnow.neoecoprototype.menu.EnergizedMEChestMenu>>
            ENERGIZED_ME_CHEST_MENU = MENU_TYPES.register("energized_me_chest",
            cn.dancingsnow.neoecoprototype.menu.EnergizedMEChestMenu::buildType);
    /**
     * Paged cell configuration (n x 63 marks). Registered as a vanilla {@code MenuType} rather than via
     * AE2's {@code MenuTypeBuilder} on purpose: the menu host is whichever drive block entity serves the
     * cell (our storage-host drives and the energized ME chest alike), and the builder keys on a single
     * host class. The drive position and installation id travel through the vanilla extra-data buffer
     * (written by {@code PagedCellConfigMenu.open}, read by {@code PagedCellConfigMenu.clientFactory}).
     */
    public static final Supplier<net.minecraft.world.inventory.MenuType<cn.dancingsnow.neoecoprototype.menu.PagedCellConfigMenu>>
            PAGED_CELL_CONFIG_MENU = MENU_TYPES.register("paged_cell_config", () ->
            // The cast matters: MenuType's constructor takes the 2-arg MenuSupplier, and only a factory
            // that is also NeoForge's IContainerFactory receives the extra-data buffer on the client.
            new net.minecraft.world.inventory.MenuType<>(
                    (net.neoforged.neoforge.network.IContainerFactory<cn.dancingsnow.neoecoprototype.menu.PagedCellConfigMenu>)
                            cn.dancingsnow.neoecoprototype.menu.PagedCellConfigMenu::clientFactory,
                    net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));
    public static final Supplier<net.minecraft.world.inventory.MenuType<appeng.menu.implementations.InterfaceMenu>>
            L1_POWERED_INTERFACE_MENU = MENU_TYPES.register("l1_powered_me_interface", () ->
            appeng.menu.implementations.MenuTypeBuilder.<appeng.menu.implementations.InterfaceMenu, appeng.helpers.InterfaceLogicHost>create(
                    (type, id, inventory, host) -> new appeng.menu.implementations.InterfaceMenu(type, id, inventory, host),
                    appeng.helpers.InterfaceLogicHost.class).buildUnregistered(NeoECOPrototype.id("l1_powered_me_interface")));
    public static final Supplier<net.minecraft.world.inventory.MenuType<appeng.menu.implementations.InterfaceMenu>>
            SUPERCONDUCTIVE_INTERFACE_MENU = MENU_TYPES.register("superconductive_interface", () ->
             appeng.menu.implementations.MenuTypeBuilder.<appeng.menu.implementations.InterfaceMenu, appeng.helpers.InterfaceLogicHost>create(
                     (type, id, inventory, host) -> new appeng.menu.implementations.InterfaceMenu(type, id, inventory, host),
                     appeng.helpers.InterfaceLogicHost.class).buildUnregistered(NeoECOPrototype.id("superconductive_interface")));
     public static final Supplier<net.minecraft.world.inventory.MenuType<appeng.menu.implementations.PatternProviderMenu>>
             L1_PATTERN_PROVIDER_MENU = MENU_TYPES.register("l1_pattern_provider", () ->
            appeng.menu.implementations.MenuTypeBuilder.<appeng.menu.implementations.PatternProviderMenu, appeng.helpers.patternprovider.PatternProviderLogicHost>create(
                    (type, id, inventory, host) -> new appeng.menu.implementations.PatternProviderMenu(type, id, inventory, host),
                    appeng.helpers.patternprovider.PatternProviderLogicHost.class).buildUnregistered(NeoECOPrototype.id("l1_pattern_provider")));
    public static final Supplier<RecipeType<ProcessorAssemblerRecipe>> PROCESSOR_ASSEMBLER_RECIPE_TYPE =
            RECIPE_TYPES.register("processor_assembler", () -> ProcessorAssemblerRecipe.TYPE);
    public static final Supplier<RecipeSerializer<ProcessorAssemblerRecipe>> PROCESSOR_ASSEMBLER_RECIPE_SERIALIZER =
            RECIPE_SERIALIZERS.register("processor_assembler", ProcessorAssemblerRecipe.Serializer::new);
    /** What a comet core can be taken apart into. KubeJS writes these tables; the machine is stage two. */
    public static final Supplier<RecipeType<cn.dancingsnow.neoecoprototype.recipe.DissociationRecipe>>
            DISSOCIATION_TYPE = RECIPE_TYPES.register("dissociation",
            () -> cn.dancingsnow.neoecoprototype.recipe.DissociationRecipe.TYPE);
    public static final Supplier<RecipeSerializer<cn.dancingsnow.neoecoprototype.recipe.DissociationRecipe>>
            DISSOCIATION_SERIALIZER = RECIPE_SERIALIZERS.register("dissociation",
            cn.dancingsnow.neoecoprototype.recipe.DissociationRecipe.Serializer::new);

    /** The green used by the names of this pack's own cells and matrices; measured as the only name
     *  colour in use before the migration ladder got its own four.
     */
    private static final int NAME_THEME_GREEN = 0xFF94EDAB;

    /**
     * The migration ladder's colours, sampled off the artist's own bands: each drive wears its start tier.
     * Public because the backup drive wears the same answer - the rung the click started on - and two copies
     * of a sampled number is how a palette drifts apart one pixel at a time.
     */
    public static final int NAME_THEME_TIER_L1 = 0xFF61D389;
    public static final int NAME_THEME_TIER_L4 = 0xFF80AEFF;
    public static final int NAME_THEME_TIER_L6 = 0xFFE57E39;
    public static final int NAME_THEME_TIER_L9 = 0xFFB379E0;

    /**
     * The CPU plushie's own name colour. Deliberately not {@link #NAME_THEME_TIER_L4}: that number means
     * "starts at L4" on the migration ladder, and a plushie CPU is not a tier rung - the letters are the
     * pack's blue, reused because the shelf needs the working doll to read apart from the plain one.
     */
    private static final int NAME_THEME_CPU_DOLL = 0xFF80AEFF;
    /** The pigmee family's own pink, the same colour {@code PigmeePink} paints its names with. */
    public static final int NAME_THEME_PIGMEE = 0xFFFF55FF;

    /** AE, not FE. eco's own top cell is 1e9, so these are 16x and 512x above it. */
    private static final double ENERGIZED_CELL_CAPACITY_16G = 16_000_000_000.0;
    private static final double ENERGIZED_CELL_CAPACITY_256G = 256_000_000_000.0;
    private static final double L1_ENERGY_CELL_CAPACITY = 100_000.0;

    private static final BlockBehaviour.Properties MACHINE_PROPS =
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F)
                    .requiresCorrectToolForDrops();
    private static final BlockBehaviour.Properties COMPUTATION_PROPS =
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).noOcclusion()
                    .requiresCorrectToolForDrops();
    // Keep noOcclusion(): measured on the L1 room, dropping it stops 10 faces being drawn (the duplicated
    // plane between stacked drives among them) but flips the drive to lightBlock=15, so the machine
    // interior goes black in the Overworld. eco's own drive reads the same false/1 pair we do.
    private static final BlockBehaviour.Properties DRIVE_PROPS =
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).noOcclusion()
                    .requiresCorrectToolForDrops();
    private static final BlockBehaviour.Properties CASING_PROPS =
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).noOcclusion()
                    .requiresCorrectToolForDrops();
    private static final BlockBehaviour.Properties GREEN_CASING_PROPS =
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).noOcclusion()
                    .requiresCorrectToolForDrops();
     private static final BlockBehaviour.Properties AE2_MACHINE_PROPS = BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).noOcclusion()
            .requiresCorrectToolForDrops();
    /** The wireless channel core mines like obsidian: 50 hardness, 1200 blast resistance, diamond pickaxe. */
    private static final BlockBehaviour.Properties OBSIDIAN_MACHINE_PROPS =
            BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(50.0F, 1200.0F)
                    .noOcclusion().requiresCorrectToolForDrops();

    // ============================ Blocks ============================

    public static final Supplier<SimplifyStorageControllerBlock> SIMPLIFY_STORAGE_CONTROLLER_BLOCK =
            BLOCKS.register("simplify_storage_controller",
                    () -> new SimplifyStorageControllerBlock(MACHINE_PROPS));

    public static final Supplier<SimplifyDriveBlock> SIMPLIFY_DRIVE_BLOCK =
            BLOCKS.register("simplify_drive",
                    () -> new SimplifyDriveBlock(DRIVE_PROPS));

    public static final Supplier<cn.dancingsnow.neoecoprototype.block.storage.EnergizedMEChestBlock> ENERGIZED_ME_CHEST_BLOCK =
            BLOCKS.register("energized_me_chest",
                    () -> new cn.dancingsnow.neoecoprototype.block.storage.EnergizedMEChestBlock());

    public static final Supplier<cn.dancingsnow.neoecoprototype.block.storage.SimplifyCellWorkbenchBlock> ENERGIZED_CELL_WORKBENCH_BLOCK =
            BLOCKS.register("energized_cell_workbench",
                    () -> new cn.dancingsnow.neoecoprototype.block.storage.SimplifyCellWorkbenchBlock(MACHINE_PROPS));
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.storage.EnergizedMEChestBlock> EC1_ME_CHEST_BLOCK =
            BLOCKS.register("ec1_me_chest",
                    () -> new cn.dancingsnow.neoecoprototype.block.storage.EnergizedMEChestBlock());

    public static final Supplier<SimplifyEnergyCellBlock> SIMPLIFY_ENERGY_CELL_BLOCK =
            BLOCKS.register("simplify_energy_cell",
                    () -> new SimplifyEnergyCellBlock(MACHINE_PROPS));

    /** Standalone batteries: each one adds its buffer to the grid's total, no multiblock involved. */
    public static final Supplier<EnergizedEnergyCellBlock> ENERGIZED_ENERGY_CELL_16G_BLOCK =
            BLOCKS.register("energized_energy_cell_16g",
                    () -> new EnergizedEnergyCellBlock(ENERGIZED_CELL_CAPACITY_16G));
    public static final Supplier<EnergizedEnergyCellBlock> ENERGIZED_ENERGY_CELL_512G_BLOCK =
            BLOCKS.register("energized_energy_cell_512g",
                    () -> new EnergizedEnergyCellBlock(ENERGIZED_CELL_CAPACITY_256G));

    public static final Supplier<EnergizedEnergyCellBlock> L1_ENERGY_CELL_BLOCK =
            BLOCKS.register("l1_energy_cell",
                    () -> new EnergizedEnergyCellBlock(L1_ENERGY_CELL_CAPACITY));

    public static final Supplier<SimplifyStorageCasingBlock> SIMPLIFY_STORAGE_CASING_BLOCK =
            BLOCKS.register("simplify_storage_casing",
                    () -> new SimplifyStorageCasingBlock(CASING_PROPS));

    public static final Supplier<SimplifyStorageInterfaceBlock> SIMPLIFY_STORAGE_INTERFACE_BLOCK =
            BLOCKS.register("simplify_storage_interface",
                    () -> new SimplifyStorageInterfaceBlock(MACHINE_PROPS));

    public static final Supplier<SimplifyStorageNetworkInterfaceBlock> SIMPLIFY_STORAGE_NETWORK_INTERFACE_BLOCK =
            BLOCKS.register("simplify_storage_network_interface",
                    () -> new SimplifyStorageNetworkInterfaceBlock(MACHINE_PROPS));

    public static final Supplier<SimplifyStorageVentBlock> SIMPLIFY_STORAGE_VENT_BLOCK =
            BLOCKS.register("simplify_storage_vent",
                    () -> new SimplifyStorageVentBlock(MACHINE_PROPS));

    // ============================ L1 computation blocks ============================

    public static final Supplier<SimplifyComputationSystemBlock> SIMPLIFY_COMPUTATION_SYSTEM_BLOCK =
            BLOCKS.register("simplify_computation_system", () -> new SimplifyComputationSystemBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyComputationDriveBlock> SIMPLIFY_COMPUTATION_DRIVE_BLOCK =
            BLOCKS.register("simplify_computation_drive", () -> new SimplifyComputationDriveBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyComputationThreadingCoreBlock> SIMPLIFY_COMPUTATION_THREADING_CORE_BLOCK =
            BLOCKS.register("simplify_computation_threading_core", () -> new SimplifyComputationThreadingCoreBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyComputationThreadingCoreBlock> ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK =
            BLOCKS.register("energized_computation_threading_core",
                    () -> new SimplifyComputationThreadingCoreBlock(COMPUTATION_PROPS,
                            SimplifyTier.L1_ENERGIZED_THREADING));
    public static final Supplier<SimplifyComputationParallelCoreBlock> SIMPLIFY_COMPUTATION_PARALLEL_CORE_BLOCK =
            BLOCKS.register("simplify_computation_parallel_core", () -> new SimplifyComputationParallelCoreBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyComputationCoolingControllerBlock> SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BLOCK =
            BLOCKS.register("simplify_computation_cooling_controller", () -> new SimplifyComputationCoolingControllerBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyComputationTransmitterBlock> SIMPLIFY_COMPUTATION_TRANSMITTER_BLOCK =
            BLOCKS.register("simplify_computation_transmitter", () -> new SimplifyComputationTransmitterBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyComputationInterfaceBlock> SIMPLIFY_COMPUTATION_INTERFACE_BLOCK =
            BLOCKS.register("simplify_computation_interface", () -> new SimplifyComputationInterfaceBlock(COMPUTATION_PROPS));
     public static final Supplier<SimplifyComputationNetworkInterfaceBlock> SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_BLOCK =
             BLOCKS.register("simplify_computation_network_interface",
                     () -> new SimplifyComputationNetworkInterfaceBlock(COMPUTATION_PROPS));
    public static final Supplier<cn.dancingsnow.neoecoae.blocks.ECOMachineCasing> SIMPLIFY_COMPUTATION_CASING_BLOCK =
            BLOCKS.register("simplify_computation_casing", () -> new cn.dancingsnow.neoecoae.blocks.ECOMachineCasing(COMPUTATION_PROPS));
     public static final Supplier<SimplifyCasingBlock> SIMPLIFY_GREEN_ALUMINUM_CASING_BLOCK =
             BLOCKS.register("simplify_green_aluminum_casing", () -> new SimplifyCasingBlock(GREEN_CASING_PROPS));

    /**
     * Guide-only, not a player block: its blockstate is the large integrated working station's working
     * model, so a GuideMe scene can show the appearance this card installs. GuideMe hands the baked model
     * {@code ModelData.EMPTY} and its level is a client-side stub with no block entities, so eco's
     * {@code WorkstationModuleBakedModel} has no module id to look up there and falls back to eco's own
     * compat model - a plain blockstate is the way around that. No BlockItem and no recipe.
     */
    public static final Supplier<WorkstationPreviewBlock> WORKSTATION_PREVIEW_BLOCK =
            BLOCKS.register("workstation_preview",
                    () -> new WorkstationPreviewBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                            .strength(1.0F).noOcclusion()));

    /**
     * eco has no ore for its 天外寒冰 - the crystal only comes out of a crafting grid - so these are the
     * world-side entry points for it. Every one of them drops eco's item, not a copy of it. Since
     * 2026-12-27 the family is two stones: the End one generates (gated by config), and the meteorite one
     * only exists inside the falling comet, matching AE2's sky stone shell around it.
     */
    public static final Supplier<SimplifyCryotheumOreBlock> SKY_STONE_CRYOTHEUM_ORE_BLOCK =
            BLOCKS.register("sky_stone_cryotheum_ore", () -> new SimplifyCryotheumOreBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                            .instrument(net.minecraft.world.level.block.state.properties
                                    .NoteBlockInstrument.BASEDRUM)
                            .strength(3.0F, 3.0F).requiresCorrectToolForDrops()));
    public static final Supplier<SimplifyCryotheumOreBlock> END_CRYOTHEUM_ORE_BLOCK =
            BLOCKS.register("end_cryotheum_ore", () -> new SimplifyCryotheumOreBlock(
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW)
                            .instrument(net.minecraft.world.level.block.state.properties
                                    .NoteBlockInstrument.BASEDRUM)
                            .strength(3.0F, 3.0F).requiresCorrectToolForDrops()));

    // ============================ Grette, the meteorite's own crystal ============================
    // Four conditions of budding rock, three bud stages, a cluster, a solid block and the item they all
    // produce. The buds and the cluster are vanilla's own cluster block: it already carries the facing and
    // waterlogging properties, the per-facing shapes and the "needs something solid behind it" rule, and it
    // takes its size from the constructor, so there is nothing to gain from rewriting it.

    private static final BlockBehaviour.Properties GRETTE_BUD_PROPS = BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIAMOND).noOcclusion().strength(0.5F)
            .sound(net.minecraft.world.level.block.SoundType.SMALL_AMETHYST_BUD)
            .requiresCorrectToolForDrops()
            .lightLevel(state -> state.getValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING)
                    .getAxis() == net.minecraft.core.Direction.Axis.Y ? 4 : 2);

    public static final Supplier<net.minecraft.world.level.block.AmethystClusterBlock> SMALL_GRETTE_BUD =
            BLOCKS.register("small_grette_bud",
                    () -> new net.minecraft.world.level.block.AmethystClusterBlock(3.0F, 3.5F, GRETTE_BUD_PROPS));
    public static final Supplier<net.minecraft.world.level.block.AmethystClusterBlock> MEDIUM_GRETTE_BUD =
            BLOCKS.register("medium_grette_bud",
                    () -> new net.minecraft.world.level.block.AmethystClusterBlock(4.0F, 3.0F, GRETTE_BUD_PROPS));
    public static final Supplier<net.minecraft.world.level.block.AmethystClusterBlock> LARGE_GRETTE_BUD =
            BLOCKS.register("large_grette_bud",
                    () -> new net.minecraft.world.level.block.AmethystClusterBlock(5.0F, 2.0F, GRETTE_BUD_PROPS));
    public static final Supplier<net.minecraft.world.level.block.AmethystClusterBlock> GRETTE_CLUSTER =
            BLOCKS.register("grette_cluster",
                    () -> new net.minecraft.world.level.block.AmethystClusterBlock(7.0F, 1.0F, GRETTE_BUD_PROPS));

    public static final Supplier<Block> GRETTE_CRYSTAL_BLOCK =
            BLOCKS.register("grette_crystal_block", () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIAMOND).strength(1.5F).noOcclusion()
                    .sound(net.minecraft.world.level.block.SoundType.AMETHYST)
                    .requiresCorrectToolForDrops().lightLevel(state -> 4)));

    // The Grette-palette counterpart of AE2's quartz building chain: six main blocks, each with its
    // slab / stairs / wall. Models and blockstates mirror AE2's vanilla geometry (no Athena CTM
    // dependency), so the whole decorative chain stays ours instead of converting into AE2 quartz.
    // Temporary art-review toggle: keep only the plain crystal block family registered while the
    // other five decorative variants are staged out of the recipe list. Flip to true and restore
    // the staged recipes to bring the full AE2-style chain back.
    public static final boolean GRETTE_FULL_BUILDING_FAMILY = false;
    private static final BlockBehaviour.Properties GRETTE_BUILDING_PROPS = BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIAMOND).strength(1.5F)
            .sound(net.minecraft.world.level.block.SoundType.AMETHYST)
            .requiresCorrectToolForDrops().lightLevel(state -> 4);

    public static final Supplier<net.minecraft.world.level.block.SlabBlock> GRETTE_CRYSTAL_SLAB =
            BLOCKS.register("grette_crystal_slab",
                    () -> new net.minecraft.world.level.block.SlabBlock(GRETTE_BUILDING_PROPS));
    public static final Supplier<net.minecraft.world.level.block.StairBlock> GRETTE_CRYSTAL_STAIRS =
            BLOCKS.register("grette_crystal_stairs", () -> new net.minecraft.world.level.block.StairBlock(
                    GRETTE_CRYSTAL_BLOCK.get().defaultBlockState(), GRETTE_BUILDING_PROPS));
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock> GRETTE_CRYSTAL_WALL =
            BLOCKS.register("grette_crystal_wall",
                    () -> new cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock(GRETTE_BUILDING_PROPS));

    public static final Supplier<Block> GRETTE_CUT_CRYSTAL_BLOCK =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_cut_crystal_block", () -> new Block(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.SlabBlock> GRETTE_CUT_CRYSTAL_SLAB =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_cut_crystal_slab",
                    () -> new net.minecraft.world.level.block.SlabBlock(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.StairBlock> GRETTE_CUT_CRYSTAL_STAIRS =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_cut_crystal_stairs", () -> new net.minecraft.world.level.block.StairBlock(
                    GRETTE_CUT_CRYSTAL_BLOCK.get().defaultBlockState(), GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock> GRETTE_CUT_CRYSTAL_WALL =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_cut_crystal_wall",
                    () -> new cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock(GRETTE_BUILDING_PROPS)) : null;

    public static final Supplier<net.minecraft.world.level.block.RotatedPillarBlock> GRETTE_PILLAR =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_pillar",
                    () -> new net.minecraft.world.level.block.RotatedPillarBlock(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.SlabBlock> GRETTE_PILLAR_SLAB =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_pillar_slab",
                    () -> new net.minecraft.world.level.block.SlabBlock(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.StairBlock> GRETTE_PILLAR_STAIRS =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_pillar_stairs", () -> new net.minecraft.world.level.block.StairBlock(
                    GRETTE_PILLAR.get().defaultBlockState(), GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock> GRETTE_PILLAR_WALL =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_pillar_wall",
                    () -> new cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock(GRETTE_BUILDING_PROPS)) : null;

    public static final Supplier<Block> GRETTE_CRYSTAL_BRICKS =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_crystal_bricks", () -> new Block(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.SlabBlock> GRETTE_CRYSTAL_BRICK_SLAB =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_crystal_brick_slab",
                    () -> new net.minecraft.world.level.block.SlabBlock(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.StairBlock> GRETTE_CRYSTAL_BRICK_STAIRS =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_crystal_brick_stairs", () -> new net.minecraft.world.level.block.StairBlock(
                    GRETTE_CRYSTAL_BRICKS.get().defaultBlockState(), GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock> GRETTE_CRYSTAL_BRICK_WALL =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_crystal_brick_wall",
                    () -> new cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock(GRETTE_BUILDING_PROPS)) : null;

    public static final Supplier<Block> GRETTE_CHISELED_CRYSTAL_BLOCK =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_chiseled_crystal_block", () -> new Block(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.SlabBlock> GRETTE_CHISELED_CRYSTAL_SLAB =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_chiseled_crystal_slab",
                    () -> new net.minecraft.world.level.block.SlabBlock(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.StairBlock> GRETTE_CHISELED_CRYSTAL_STAIRS =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_chiseled_crystal_stairs", () -> new net.minecraft.world.level.block.StairBlock(
                    GRETTE_CHISELED_CRYSTAL_BLOCK.get().defaultBlockState(), GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock> GRETTE_CHISELED_CRYSTAL_WALL =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_chiseled_crystal_wall",
                    () -> new cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock(GRETTE_BUILDING_PROPS)) : null;

    public static final Supplier<Block> GRETTE_SMOOTH_CRYSTAL_BLOCK =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_smooth_crystal_block", () -> new Block(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.SlabBlock> GRETTE_SMOOTH_CRYSTAL_SLAB =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_smooth_crystal_slab",
                    () -> new net.minecraft.world.level.block.SlabBlock(GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<net.minecraft.world.level.block.StairBlock> GRETTE_SMOOTH_CRYSTAL_STAIRS =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_smooth_crystal_stairs", () -> new net.minecraft.world.level.block.StairBlock(
                    GRETTE_SMOOTH_CRYSTAL_BLOCK.get().defaultBlockState(), GRETTE_BUILDING_PROPS)) : null;
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock> GRETTE_SMOOTH_CRYSTAL_WALL =
            GRETTE_FULL_BUILDING_FAMILY ? BLOCKS.register("grette_smooth_crystal_wall",
                    () -> new cn.dancingsnow.neoecoprototype.block.grette.GretteWallBlock(GRETTE_BUILDING_PROPS)) : null;

    // Declared worst-first: each condition names the one it decays into, and Java reads a static
    // initializer that mentions a later field as a forward reference even inside a lambda.
    public static final Supplier<GretteBuddingBlock> DAMAGED_BUDDING_GRETTE =
            BLOCKS.register("damaged_budding_grette",
                    () -> new GretteBuddingBlock(() -> GRETTE_CRYSTAL_BLOCK.get(), gretteGrowth()));
    public static final Supplier<GretteBuddingBlock> CHIPPED_BUDDING_GRETTE =
            BLOCKS.register("chipped_budding_grette",
                    () -> new GretteBuddingBlock(() -> DAMAGED_BUDDING_GRETTE.get(), gretteGrowth()));
    public static final Supplier<GretteBuddingBlock> FLAWED_BUDDING_GRETTE =
            BLOCKS.register("flawed_budding_grette",
                    () -> new GretteBuddingBlock(() -> CHIPPED_BUDDING_GRETTE.get(), gretteGrowth()));
    public static final Supplier<GretteBuddingBlock> FLAWLESS_BUDDING_GRETTE =
            BLOCKS.register("flawless_budding_grette",
                    () -> new GretteBuddingBlock(gretteGrowth()));

    private static GretteBuddingBlock.GretteGrowth gretteGrowth() {
        return new GretteBuddingBlock.GretteGrowth(SMALL_GRETTE_BUD.get(), MEDIUM_GRETTE_BUD.get(),
                LARGE_GRETTE_BUD.get(), GRETTE_CLUSTER.get(),
                net.minecraft.world.level.block.AmethystClusterBlock.FACING,
                net.minecraft.world.level.block.AmethystClusterBlock.WATERLOGGED);
    }

    public static final Supplier<Item> GRETTE_CRYSTAL = ITEMS.register("grette_crystal",
            () -> new Item(new Item.Properties()));
    /** The crushing product of {@link #GRETTE_CRYSTAL}, published as {@code #c:dusts/grette}. */
    public static final Supplier<Item> GRETTE_CRYSTAL_DUST = ITEMS.register("grette_crystal_dust",
            () -> new Item(new Item.Properties()));
    /**
     * The mod's first food: a glass jar of cryotheum ice cream, thrown together shapelessly from a glass
     * bottle, sugar, eco's cryotheum powder and a snowball. It is eaten, not drunk (it used to override the
     * use animation to DRINK honey-bottle style, until 2026-12-03), and eating it hands the bottle back
     * ({@code usingConvertsTo}), so the container is not a
     * slow leak in a player's stock. It sits at cooked chicken's rung on purpose - the guard compares it
     * against vanilla's own number rather than against this line. The icon is
     * {@code item/cryotheum_ice_cream.png}, TedXenon's flat redraw of 2026-11-18; it replaced a layered jar
     * our developer had drawn from the community concept in PR #17 (retired and since deleted outright, no
     * backup retained). The bucket shows her whole {@code item/cryotheum_ice_cream_bucket.png}
     * the same way, with no fluid painted over it - reliqwq ruled "按照她的来，我们不要修改" the same day - and that
     * is NeoForge's own shape for a bucket of fixed contents ({@code neoforge:item/bucket_milk} carries no
     * loader either). It is safe because this item is never handed out empty: both emptying paths swap it
     * for a plain bucket.
     *
     * <p>What it does to the drinker is two things and now carries no tooltip line: four minutes of fire
     * resistance ({@code 4800} ticks, probability 1.0) plus {@link CryotheumIceCreamItem#FREEZE_TICKS} ticks
     * of the same frost powder snow gives you, which is entity state rather than an effect and sits under
     * the 140 ticks where vanilla begins to deal freezing damage. reliqwq asked for the frost on 2026-11-06
     * and cut the description line in the same breath, so both numbers live here and in the release notes -
     * {@code SimplifyTooltipHandler} no longer maps this item to a {@code .desc} key, and the guard reads
     * the pair off a real player instead of off the builder.
     *
     * <p>It stacks to 64 - the number he set on 2026-11-04, written out rather than left to the
     * {@code Item.Properties} default so that a future reader sees a decision instead of an inheritance.
     * Vanilla's bottled foods are 16 (honey bottle) and 1 (potion); the guard prints both next to ours so the
     * deviation stays measured rather than assumed.
     *
     * <p>It also carries {@code alwaysEdible}, which he asked for on 2026-11-05 - "吃饱时不能，这不合理".
     * The gate is {@code player.canEat(food.canAlwaysEat())} and {@code canEat} reads
     * {@code invulnerable || ignoreHunger || foodLevel < 20}, so without the flag a full hunger bar refuses the
     * drink and the item looks broken. It is worth being exact about what that makes us: a plain food like
     * cooked chicken does refuse at a full bar, while the honey bottle and potions never reach the question -
     * {@code HoneyBottleItem#use} is {@code ItemUtils.startUsingInstantly} and consults nothing. So this item
     * sits between them: it still goes through the food path (nutrition, saturation, the returned bottle) and
     * is exempt from the hunger requirement. The guard asserts all three outcomes on one player at food
     * level 20 - ours CONSUME, chicken FAIL, honey CONSUME - because the honey line is why the chicken line is
     * the honest comparison, and I only learned that when a first version of this test named the honey bottle
     * as the one that refuses and went red on it.
     */
    public static final Supplier<Item> CRYOTHEUM_ICE_CREAM = ITEMS.register("cryotheum_ice_cream",
            () -> new CryotheumIceCreamItem(new Item.Properties().stacksTo(64)
                    // The bottle is the dessert's container in every direction, not only when it is drunk:
                    // crafting four of them back into a bucket hands the four bottles out again, which is
                    // the honey-bottle rule applied the other way. Item-level, so any future recipe that
                    // takes an ice cream as an ingredient gets a bottle back too - vanilla's honey bottle
                    // behaves the same, and that is the trade accepted for not writing a recipe type.
                    .craftRemainder(net.minecraft.world.item.Items.GLASS_BOTTLE)
                    .food(
                    new net.minecraft.world.food.FoodProperties.Builder()
                            .nutrition(6)
                            .saturationModifier(0.6F)
                            .alwaysEdible()
                            // Four minutes of fire resistance, asked for by name: 240 s = 4800 ticks.
                            // Probability 1.0 - a cold dessert that cools you down only sometimes is not a
                            // feature, it is a coin flip. The frost that goes with it is not in this builder:
                            // freezing is entity state, so it lives in CryotheumIceCreamItem.
                            .effect(() -> new net.minecraft.world.effect.MobEffectInstance(
                                            net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 4800),
                                    1.0F)
                            .usingConvertsTo(net.minecraft.world.item.Items.GLASS_BOTTLE)
                            .build())));
    public static final Supplier<BlockItem> SMALL_GRETTE_BUD_ITEM = ITEMS.register("small_grette_bud",
            () -> new BlockItem(SMALL_GRETTE_BUD.get(), new Item.Properties()));
    public static final Supplier<BlockItem> MEDIUM_GRETTE_BUD_ITEM = ITEMS.register("medium_grette_bud",
            () -> new BlockItem(MEDIUM_GRETTE_BUD.get(), new Item.Properties()));
    public static final Supplier<BlockItem> LARGE_GRETTE_BUD_ITEM = ITEMS.register("large_grette_bud",
            () -> new BlockItem(LARGE_GRETTE_BUD.get(), new Item.Properties()));
    public static final Supplier<BlockItem> GRETTE_CLUSTER_ITEM = ITEMS.register("grette_cluster",
            () -> new BlockItem(GRETTE_CLUSTER.get(), new Item.Properties()));
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_BLOCK_ITEM = ITEMS.register("grette_crystal_block",
            () -> new BlockItem(GRETTE_CRYSTAL_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_SLAB_ITEM = ITEMS.register("grette_crystal_slab",
            () -> new BlockItem(GRETTE_CRYSTAL_SLAB.get(), new Item.Properties()));
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_STAIRS_ITEM = ITEMS.register("grette_crystal_stairs",
            () -> new BlockItem(GRETTE_CRYSTAL_STAIRS.get(), new Item.Properties()));
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_WALL_ITEM = ITEMS.register("grette_crystal_wall",
            () -> new BlockItem(GRETTE_CRYSTAL_WALL.get(), new Item.Properties()));
    public static final Supplier<BlockItem> GRETTE_CUT_CRYSTAL_BLOCK_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_cut_crystal_block",
            () -> new BlockItem(GRETTE_CUT_CRYSTAL_BLOCK.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CUT_CRYSTAL_SLAB_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_cut_crystal_slab",
            () -> new BlockItem(GRETTE_CUT_CRYSTAL_SLAB.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CUT_CRYSTAL_STAIRS_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_cut_crystal_stairs",
                    () -> new BlockItem(GRETTE_CUT_CRYSTAL_STAIRS.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CUT_CRYSTAL_WALL_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_cut_crystal_wall",
            () -> new BlockItem(GRETTE_CUT_CRYSTAL_WALL.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_PILLAR_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_pillar",
            () -> new BlockItem(GRETTE_PILLAR.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_PILLAR_SLAB_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_pillar_slab",
            () -> new BlockItem(GRETTE_PILLAR_SLAB.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_PILLAR_STAIRS_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_pillar_stairs",
            () -> new BlockItem(GRETTE_PILLAR_STAIRS.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_PILLAR_WALL_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_pillar_wall",
            () -> new BlockItem(GRETTE_PILLAR_WALL.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_BRICKS_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_crystal_bricks",
            () -> new BlockItem(GRETTE_CRYSTAL_BRICKS.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_BRICK_SLAB_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_crystal_brick_slab",
            () -> new BlockItem(GRETTE_CRYSTAL_BRICK_SLAB.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_BRICK_STAIRS_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_crystal_brick_stairs",
                    () -> new BlockItem(GRETTE_CRYSTAL_BRICK_STAIRS.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CRYSTAL_BRICK_WALL_ITEM = GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_crystal_brick_wall",
            () -> new BlockItem(GRETTE_CRYSTAL_BRICK_WALL.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CHISELED_CRYSTAL_BLOCK_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_chiseled_crystal_block",
                    () -> new BlockItem(GRETTE_CHISELED_CRYSTAL_BLOCK.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CHISELED_CRYSTAL_SLAB_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_chiseled_crystal_slab",
                    () -> new BlockItem(GRETTE_CHISELED_CRYSTAL_SLAB.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CHISELED_CRYSTAL_STAIRS_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_chiseled_crystal_stairs",
                    () -> new BlockItem(GRETTE_CHISELED_CRYSTAL_STAIRS.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_CHISELED_CRYSTAL_WALL_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_chiseled_crystal_wall",
                    () -> new BlockItem(GRETTE_CHISELED_CRYSTAL_WALL.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_SMOOTH_CRYSTAL_BLOCK_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_smooth_crystal_block",
                    () -> new BlockItem(GRETTE_SMOOTH_CRYSTAL_BLOCK.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_SMOOTH_CRYSTAL_SLAB_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_smooth_crystal_slab",
                    () -> new BlockItem(GRETTE_SMOOTH_CRYSTAL_SLAB.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_SMOOTH_CRYSTAL_STAIRS_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_smooth_crystal_stairs",
                    () -> new BlockItem(GRETTE_SMOOTH_CRYSTAL_STAIRS.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> GRETTE_SMOOTH_CRYSTAL_WALL_ITEM =
            GRETTE_FULL_BUILDING_FAMILY ? ITEMS.register("grette_smooth_crystal_wall",
                    () -> new BlockItem(GRETTE_SMOOTH_CRYSTAL_WALL.get(), new Item.Properties())) : null;
    public static final Supplier<BlockItem> FLAWLESS_BUDDING_GRETTE_ITEM =
            ITEMS.register("flawless_budding_grette",
                    () -> new BlockItem(FLAWLESS_BUDDING_GRETTE.get(), new Item.Properties()));

    // ============================ 升格迁移驱动 ============================

    /**
     * The ladder, one disk per rung, plus the disk that comes back out and the one that skips to the top.
     * The four paid disks differ only in which rung they cover - {@link SimplifyMigrationDriveItem.Rung} -
     * and the creative one is not "creative mode only": it is the disk that jumps any rung straight to L9,
     * made in the integrated working station out of the other three.
     *
     * <p>All five are in the creative tab. The four recipes are the survival route. They stack because they
     * are spent on use, unlike the expansion card.</p>
     */
    public static final Supplier<SimplifyMigrationDriveItem> MIGRATION_DRIVE_1_4 =
            ITEMS.register("migration_drive_1_4",
                    () -> new SimplifyMigrationDriveItem(
                            coloredItemName("migration_drive_1_4", NAME_THEME_TIER_L1).stacksTo(16),
                            SimplifyMigrationDriveItem.Rung.ONE_TO_FOUR));
    public static final Supplier<SimplifyMigrationDriveItem> MIGRATION_DRIVE_4_6 =
            ITEMS.register("migration_drive_4_6",
                    () -> new SimplifyMigrationDriveItem(
                            coloredItemName("migration_drive_4_6", NAME_THEME_TIER_L4).stacksTo(16),
                            SimplifyMigrationDriveItem.Rung.FOUR_TO_SIX));
    public static final Supplier<SimplifyMigrationDriveItem> MIGRATION_DRIVE_6_9 =
            ITEMS.register("migration_drive_6_9",
                    () -> new SimplifyMigrationDriveItem(
                            coloredItemName("migration_drive_6_9", NAME_THEME_TIER_L6).stacksTo(16),
                            SimplifyMigrationDriveItem.Rung.SIX_TO_NINE));
    /** What the machine returns once it has taken the structure across: the drive with nothing written on it. */
    public static final Supplier<Item> MIGRATION_DRIVE_EMPTY = ITEMS.register("migration_drive_empty",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<SimplifyMigrationDriveItem> MIGRATION_DRIVE_CREATIVE =
            ITEMS.register("migration_drive_creative",
                    () -> new SimplifyMigrationDriveItem(
                            coloredItemName("migration_drive_creative", NAME_THEME_TIER_L9).stacksTo(16),
                            SimplifyMigrationDriveItem.Rung.STRAIGHT_TO_NINE));

    // ============================ 解离器的材料（陨石系列） ============================

    public static final DeferredRegister<net.neoforged.neoforge.fluids.FluidType> FLUID_TYPES =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES,
                    NeoECOPrototype.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.level.material.Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, NeoECOPrototype.MOD_ID);

    /**
     * What every comet carries at its middle. The file name of the shipped dissociation table still
     * says {@code meteorite_core}, but that table now takes eco's energized fluix crystal block -
     * {@code dissociationTableLoadsAndNormalises} fails if this block grows a table of its own again.
     */
    public static final Supplier<Block> METEORITE_CORE = BLOCKS.register("meteorite_core",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    // 200.0F = 4x obsidian's 50.0F destroyTime, 2400.0F = 2x its 1200.0F blast resistance.
                    // Diamond-tier gate lives in #minecraft:needs_diamond_tool.
                    .strength(200.0F, 2400.0F).requiresCorrectToolForDrops()
                    .lightLevel(state -> 6)));
    public static final Supplier<BlockItem> METEORITE_CORE_ITEM = ITEMS.register("meteorite_core",
            () -> new BlockItem(METEORITE_CORE.get(), new Item.Properties()));

    /**
     * Four wearable pieces made from eco's aluminum ingot. The material is registered in our own namespace
     * so its layer sprites, repair ingredient and attribute modifiers all resolve without touching eco's item
     * registry, while the ingot itself is still shared through {@code c:ingots/aluminum}.
     */
    public static final net.neoforged.neoforge.registries.DeferredHolder<
            net.minecraft.world.item.ArmorMaterial, net.minecraft.world.item.ArmorMaterial>
            ALUMINUM_ARMOR_MATERIAL = ARMOR_MATERIALS.register("aluminum",
                    () -> AluminumArmor.material(AluminumArmor.ALUMINUM));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_HELMET = ITEMS.register(
            "aluminum_helmet", () -> AluminumArmor.piece(ALUMINUM_ARMOR_MATERIAL,
                    net.minecraft.world.item.ArmorItem.Type.HELMET));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_CHESTPLATE = ITEMS.register(
            "aluminum_chestplate", () -> AluminumArmor.piece(ALUMINUM_ARMOR_MATERIAL,
                    net.minecraft.world.item.ArmorItem.Type.CHESTPLATE));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_LEGGINGS = ITEMS.register(
            "aluminum_leggings", () -> AluminumArmor.piece(ALUMINUM_ARMOR_MATERIAL,
                    net.minecraft.world.item.ArmorItem.Type.LEGGINGS));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_BOOTS = ITEMS.register(
            "aluminum_boots", () -> AluminumArmor.piece(ALUMINUM_ARMOR_MATERIAL,
                    net.minecraft.world.item.ArmorItem.Type.BOOTS));

    public static final net.neoforged.neoforge.registries.DeferredHolder<
            net.minecraft.world.item.ArmorMaterial, net.minecraft.world.item.ArmorMaterial>
            ALUMINUM_ALLOY_ARMOR_MATERIAL = ARMOR_MATERIALS.register("aluminum_alloy",
                    () -> AluminumArmor.material(AluminumArmor.ALUMINUM_ALLOY));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_ALLOY_HELMET = ITEMS.register(
            "aluminum_alloy_helmet", () -> AluminumArmor.piece(AluminumArmor.ALUMINUM_ALLOY,
                    ALUMINUM_ALLOY_ARMOR_MATERIAL, net.minecraft.world.item.ArmorItem.Type.HELMET));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_ALLOY_CHESTPLATE = ITEMS.register(
            "aluminum_alloy_chestplate", () -> AluminumArmor.piece(AluminumArmor.ALUMINUM_ALLOY,
                    ALUMINUM_ALLOY_ARMOR_MATERIAL, net.minecraft.world.item.ArmorItem.Type.CHESTPLATE));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_ALLOY_LEGGINGS = ITEMS.register(
            "aluminum_alloy_leggings", () -> AluminumArmor.piece(AluminumArmor.ALUMINUM_ALLOY,
                    ALUMINUM_ALLOY_ARMOR_MATERIAL, net.minecraft.world.item.ArmorItem.Type.LEGGINGS));
    public static final Supplier<net.minecraft.world.item.ArmorItem> ALUMINUM_ALLOY_BOOTS = ITEMS.register(
            "aluminum_alloy_boots", () -> AluminumArmor.piece(AluminumArmor.ALUMINUM_ALLOY,
                    ALUMINUM_ALLOY_ARMOR_MATERIAL, net.minecraft.world.item.ArmorItem.Type.BOOTS));

    /**
     * The comet-heart supply matrix: an eco infinite-resource cell locked to cryotheum solution, made
     * on the large integrated working station from three meteorite cores. The fluid is looked up lazily
     * on first use so registration order never resolves a half-built fluid registry.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.items.EcoSupplyCellItem>
            ECO_INFINITE_CRYOTHEUM_SOLUTION_CELL = ITEMS.register("eco_infinite_cryotheum_solution_cell",
                    () -> new cn.dancingsnow.neoecoprototype.items.EcoSupplyCellItem(
                            new Item.Properties().stacksTo(1)
                                    .rarity(net.minecraft.world.item.Rarity.EPIC),
                            cn.dancingsnow.neoecoae.api.ECOTier.L9,
                            SimplifyStorageCellItem::getItemCellType,
                            java.util.List.of(() -> {
                                var fluid = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(
                                        ResourceLocation.fromNamespaceAndPath("neoecoae", "cryotheum_solution"));
                                if (fluid == null) {
                                    throw new IllegalStateException("neoecoae:cryotheum_solution is not registered");
                                }
                                return appeng.api.stacks.AEFluidKey.of(fluid);
                            }),
                            "tooltip.neoecoae.infinite_resource",
                            NeoECOPrototype.MOD_ID + ":eco_infinite_cryotheum_solution_cell"));

    /** The machine that runs those tables. Standalone: it joins the ME grid, but no structure does. */
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.dissociation.MeteoriteDissociatorBlock>
            METEORITE_DISSOCIATOR_BLOCK = BLOCKS.register("meteorite_dissociator",
            () -> new cn.dancingsnow.neoecoprototype.block.dissociation.MeteoriteDissociatorBlock(AE2_MACHINE_PROPS));
    public static final Supplier<BlockItem> METEORITE_DISSOCIATOR_ITEM = ITEMS.register("meteorite_dissociator",
            () -> new BlockItem(METEORITE_DISSOCIATOR_BLOCK.get(), new Item.Properties()));

    // ============================ 音乐数据（唱片机与数据唱片） ============================

    /**
     * The carrier that holds a recorded playlist. Not a cell: it has no storage handler and nothing can
     * mount it, so the only way it pays the network is being played.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.items.MusicDataDiscItem> MUSIC_DATA_DISC_ITEM =
            ITEMS.register("music_data_disc",
                    () -> new cn.dancingsnow.neoecoprototype.items.MusicDataDiscItem(
                            new Item.Properties().stacksTo(1)));

    /**
     * The machine that plays it. It joins the ME grid and feeds the music key; there is no screen, only the
     * spindle and the eject.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.music.MusicJukeboxBlock>
            MUSIC_JUKEBOX_BLOCK = BLOCKS.register("music_jukebox",
            () -> new cn.dancingsnow.neoecoprototype.block.music.MusicJukeboxBlock(AE2_MACHINE_PROPS));
    public static final Supplier<BlockItem> MUSIC_JUKEBOX_ITEM = ITEMS.register("music_jukebox",
            () -> new BlockItem(MUSIC_JUKEBOX_BLOCK.get(), new Item.Properties()));

    /**
     * The machine that fills a data disc. It plays records locally while copying them, so recording and
     * listening are the same act; the finished disc is what the jukebox spends.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.music.MusicRecorderBlock>
            MUSIC_RECORDER_BLOCK = BLOCKS.register("music_recorder",
            () -> new cn.dancingsnow.neoecoprototype.block.music.MusicRecorderBlock(AE2_MACHINE_PROPS));
    public static final Supplier<BlockItem> MUSIC_RECORDER_ITEM = ITEMS.register("music_recorder",
            () -> new BlockItem(MUSIC_RECORDER_BLOCK.get(), new Item.Properties()));

    public static final Supplier<net.neoforged.neoforge.fluids.FluidType> DISSOLUTION_SOLUTION_TYPE =
            FLUID_TYPES.register("dissolution_solution",
                    () -> new net.neoforged.neoforge.fluids.FluidType(
                            net.neoforged.neoforge.fluids.FluidType.Properties.create()
                                    .supportsBoating(true)));
    /** The bath a run leaves behind: eco's coolant goes in, this comes out, so the two are different fluids. */
    public static final Supplier<net.minecraft.world.level.material.FlowingFluid> DISSOLUTION_SOLUTION =
            FLUIDS.register("dissolution_solution",
                    () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Source(dissolutionProps()));
    public static final Supplier<net.minecraft.world.level.material.FlowingFluid> FLOWING_DISSOLUTION_SOLUTION =
            FLUIDS.register("flowing_dissolution_solution",
                    () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Flowing(dissolutionProps()));
    public static final Supplier<net.minecraft.world.level.block.LiquidBlock> DISSOLUTION_SOLUTION_BLOCK =
            BLOCKS.register("dissolution_solution",
                    () -> new net.minecraft.world.level.block.LiquidBlock(DISSOLUTION_SOLUTION.get(),
                            // .replaceable() is what lets a held block swap the fluid out, the way water
                            // does: vanilla's Blocks calls it 24 times, while Registrate never does - so
                            // eco's own cryotheum bath is not placeable-through and ours deliberately is.
                            BlockBehaviour.Properties.of().noCollission().replaceable()
                                    .strength(100.0F).noLootTable()));
    public static final Supplier<net.minecraft.world.item.BucketItem> DISSOLUTION_BUCKET =
            ITEMS.register("dissolution_bucket",
                    () -> new net.minecraft.world.item.BucketItem(DISSOLUTION_SOLUTION.get(),
                            new Item.Properties().stacksTo(1)));

    /**
     * A method rather than a field: the two halves of a fluid name each other, and a static field may not
     * reach for one declared below it. Every link is a supplier, so this runs after all four are bound.
     */
    private static net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties dissolutionProps() {
        return new net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties(
                () -> DISSOLUTION_SOLUTION_TYPE.get(), () -> DISSOLUTION_SOLUTION.get(),
                () -> FLOWING_DISSOLUTION_SOLUTION.get())
                .block(() -> DISSOLUTION_SOLUTION_BLOCK.get()).bucket(() -> DISSOLUTION_BUCKET.get());
    }

    // ============ 极寒凛冰冰淇淋：流体（eco 冷却液 8 档）+ 细雪式的可放置方块 ============

    /**
     * The dessert as a fluid, so it can be pumped into a coolant bath. eco reads a coolant's rung off a
     * {@code neoecoae:cooling} recipe rather than off code - see
     * {@code data/neoecoprototype/recipe/cooling/cryotheum_ice_cream.json}, where this fluid is written as
     * {@code max_overclock: 8} (water is 2, sodium 6, eco's own cryotheum solution 9).
     */
    public static final Supplier<net.neoforged.neoforge.fluids.FluidType> CRYOTHEUM_ICE_CREAM_FLUID_TYPE =
            FLUID_TYPES.register("cryotheum_ice_cream",
                    () -> new net.neoforged.neoforge.fluids.FluidType(
                            net.neoforged.neoforge.fluids.FluidType.Properties.create()
                                    // Cold, thick and sweet: it sits in the bucket rather than running off it,
                                    // and a boat on top still floats (the same flag the dissolution bath sets).
                                    .supportsBoating(true).density(1100).viscosity(1600)));
    public static final Supplier<net.minecraft.world.level.material.FlowingFluid> CRYOTHEUM_ICE_CREAM_FLUID =
            FLUIDS.register("cryotheum_ice_cream",
                    () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Source(iceCreamProps()));
    public static final Supplier<net.minecraft.world.level.material.FlowingFluid>
            FLOWING_CRYOTHEUM_ICE_CREAM =
            FLUIDS.register("flowing_cryotheum_ice_cream",
                    () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Flowing(iceCreamProps()));

    /**
     * The fluid's own block. A {@code BaseFlowingFluid} has to name one, and this is the form the fluid
     * takes when a pipe or a dispenser puts it down - never when a player does: the bucket below places
     * {@link #CRYOTHEUM_ICE_CREAM_BLOCK} instead, which is what he asked for ("右键放置…而不是液体").
     */
    public static final Supplier<net.minecraft.world.level.block.LiquidBlock> CRYOTHEUM_ICE_CREAM_FLUID_BLOCK =
            BLOCKS.register("cryotheum_ice_cream",
                    () -> new net.minecraft.world.level.block.LiquidBlock(CRYOTHEUM_ICE_CREAM_FLUID.get(),
                            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                                    .noCollission().replaceable().strength(100.0F).noLootTable()
                                    .sound(net.minecraft.world.level.block.SoundType.HONEY_BLOCK)));

    /**
     * What a right-clicked bucket leaves in the world: powder snow's manners, not a puddle. Extending
     * {@code PowderSnowBlock} is what keeps the behaviour honest - sinking into it, the slowed fall, the
     * extinguish and the freezing are vanilla's own, and only the texture, the sound group and the name
     * are ours. Two things are deliberately not vanilla's: it can be picked back up with a plain bucket
     * into <i>our</i> bucket (see {@code CryotheumIceCreamSnowBlock}, whose vanilla parent hard-codes
     * {@code Items.POWDER_SNOW_BUCKET}), and it drops itself when broken rather than only to a bucket.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.CryotheumIceCreamSnowBlock>
            CRYOTHEUM_ICE_CREAM_BLOCK =
            BLOCKS.register("cryotheum_ice_cream_block",
                    () -> new cn.dancingsnow.neoecoprototype.block.CryotheumIceCreamSnowBlock(
                            net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                                    .replaceable().noCollission().noOcclusion()
                                    .mapColor(MapColor.COLOR_CYAN)
                                    .strength(0.125F).sound(
                                            net.minecraft.world.level.block.SoundType.POWDER_SNOW)));

    public static final Supplier<BlockItem> CRYOTHEUM_ICE_CREAM_BLOCK_ITEM =
            ITEMS.register("cryotheum_ice_cream_block",
                    () -> new BlockItem(CRYOTHEUM_ICE_CREAM_BLOCK.get(), new Item.Properties()));

    /**
     * The bucket that places that block, and the item our fluid names as its container.
     *
     * <p>It is a {@code BucketItem} subclass rather than vanilla's {@code SolidBucketItem} because that one
     * is a {@code BlockItem}, and NeoForge's built-in handler is hung on {@code getClass() ==
     * BucketItem.class} exactly, so this class needs the explicit registration in
     * {@code NeoECOPrototype.registerCapabilities}.
     * Named that way, a 1000 mB draw from a tank handed the player a bucket reporting no fluid at all - the
     * fluid left the tank and landed nowhere, which is what {@code everyBucketItemWeRegisterCarriesItsFluid}
     * measures (eco's own cryotheum solution bucket
     * answers 1000 mB to the same ruler, so that red is about ours and not about the question). Being a real
     * fluid container is also the only way this coolant reaches a bath: the input hatch and every pump ask
     * that handler.</p>
     *
     * <p>The placement is what {@code SolidBucketItem} was for and it is kept - one right-click puts down
     * one cell and leaves a plain bucket in the hand, so one cell is one bucket is 1000 mB in both
     * directions, the scooping side being {@code CryotheumIceCreamSnowBlock#pickupBlock}. The remainder
     * precedent is the milk bucket, which is what makes the four-bottle loop in
     * {@code recipe/cryotheum_ice_cream_from_bucket.json} balance instead of eating a bucket.</p>
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.items.CryotheumIceCreamBucketItem>
            CRYOTHEUM_ICE_CREAM_BUCKET =
            ITEMS.register("cryotheum_ice_cream_bucket",
                    () -> new cn.dancingsnow.neoecoprototype.items.CryotheumIceCreamBucketItem(
                            CRYOTHEUM_ICE_CREAM_BLOCK, CRYOTHEUM_ICE_CREAM_FLUID.get(),
                            new Item.Properties().stacksTo(1)
                                    .craftRemainder(net.minecraft.world.item.Items.BUCKET)));

    private static net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties iceCreamProps() {
        return new net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties(
                () -> CRYOTHEUM_ICE_CREAM_FLUID_TYPE.get(), () -> CRYOTHEUM_ICE_CREAM_FLUID.get(),
                () -> FLOWING_CRYOTHEUM_ICE_CREAM.get())
                .block(() -> CRYOTHEUM_ICE_CREAM_FLUID_BLOCK.get())
                .bucket(() -> CRYOTHEUM_ICE_CREAM_BUCKET.get());
    }

    // ====== 原版细雪的流体形式：只进储罐与细雪桶，不在世界里成形 ======

    /**
     * Powder snow as a fluid, so it can be pumped into a coolant bath and carried in a bucket. It has no
     * block, and that absence is the whole enforcement: {@code BaseFlowingFluid.Properties.block} is
     * {@code @Nullable} (21.1.251, L43-44), {@code createLegacyBlock} answers {@code Blocks.AIR} when it is
     * unset (L126-128), and {@code FluidType.canBePlacedInLevel} - final, and the first thing
     * {@code FluidUtil.tryPlaceFluid} consults (L468) - is nothing but {@code !getBlockForFluidState(...).isAir()}
     * (L772). A pump, a dispenser or any other generic pour therefore refuses it with no mixin and no
     * override. That is reliqwq's rule of 2026-11-18: the fluid may make a powder snow bucket, it may not be
     * poured into the world as a block.
     *
     * <p>The container is vanilla's own powder snow bucket, because {@code FluidUtil.getFilledBucket} hands
     * out whatever the fluid type names - an iron bucket at a tank outlet comes back a snow bucket. Reading
     * it back is ours to supply: {@code SolidBucketItem} extends {@code BlockItem}, not {@code BucketItem},
     * so NeoForge's exact-class fallback never covers it and a plain {@code FluidBucketWrapper} would report
     * no fluid at all - the 1000 mB would leave the tank and land nowhere, the same failure the dessert's
     * bucket had. See {@code PowderSnowBucketFluidHandler}. Placing the bucket still puts down vanilla's
     * snow: that route is {@code BlockItem#useOn} and it never asks a fluid handler.
     */
    public static final Supplier<net.neoforged.neoforge.fluids.FluidType> POWDER_SNOW_FLUID_TYPE =
            FLUID_TYPES.register("powder_snow",
                    // No density or viscosity on purpose: those two only ever reach an entity standing in the
                    // fluid, and this one can never be in the world to be stood in.
                    () -> new net.neoforged.neoforge.fluids.FluidType(
                            net.neoforged.neoforge.fluids.FluidType.Properties.create()));
    public static final Supplier<net.minecraft.world.level.material.FlowingFluid> POWDER_SNOW_FLUID =
            FLUIDS.register("powder_snow",
                    () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Source(powderSnowProps()));
    public static final Supplier<net.minecraft.world.level.material.FlowingFluid> FLOWING_POWDER_SNOW =
            FLUIDS.register("flowing_powder_snow",
                    () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Flowing(powderSnowProps()));

    private static net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties powderSnowProps() {
        return new net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties(
                () -> POWDER_SNOW_FLUID_TYPE.get(), () -> POWDER_SNOW_FLUID.get(),
                () -> FLOWING_POWDER_SNOW.get())
                .bucket(() -> net.minecraft.world.item.Items.POWDER_SNOW_BUCKET);
    }
    public static final Supplier<BlockItem> FLAWED_BUDDING_GRETTE_ITEM = ITEMS.register("flawed_budding_grette",
            () -> new BlockItem(FLAWED_BUDDING_GRETTE.get(), new Item.Properties()));
    public static final Supplier<BlockItem> CHIPPED_BUDDING_GRETTE_ITEM =
            ITEMS.register("chipped_budding_grette",
                    () -> new BlockItem(CHIPPED_BUDDING_GRETTE.get(), new Item.Properties()));
    public static final Supplier<BlockItem> DAMAGED_BUDDING_GRETTE_ITEM =
            ITEMS.register("damaged_budding_grette",
                    () -> new BlockItem(DAMAGED_BUDDING_GRETTE.get(), new Item.Properties()));

    /**
     * 1.3.9 shipped this family as frigit. Registering the old ids as aliases of the new ones means a
     * lookup of the old name resolves to the renamed entry - blocks already placed, stacks already in
     * inventories, and ids written into old scripts all keep working. Runs in the static initializer,
     * which is before RegisterEvent, as {@code DeferredRegister#addAlias} requires.
     */
    static {
        for (String old : new String[]{"small_frigit_bud", "medium_frigit_bud", "large_frigit_bud",
                "frigit_cluster", "frigit_crystal_block", "damaged_budding_frigit",
                "chipped_budding_frigit", "flawed_budding_frigit", "flawless_budding_frigit"}) {
            ResourceLocation from = NeoECOPrototype.id(old);
            ResourceLocation to = NeoECOPrototype.id(old.replace("frigit", "grette"));
            BLOCKS.addAlias(from, to);
            ITEMS.addAlias(from, to);
        }
        // The crystal is the one item with no block behind it.
        ITEMS.addAlias(NeoECOPrototype.id("frigit_crystal"), NeoECOPrototype.id("grette_crystal"));
    }

    // ============================ L1 crafting blocks ============================

    /** Fixed local endpoint for a wireless edge; it is intentionally not a pool of controller-face channels. */
    public static final Supplier<WirelessChannelModuleBlock> SUBSYSTEM_CHANNEL_MODULE_BLOCK =
            BLOCKS.register("subsystem_channel_module", () -> new WirelessChannelModuleBlock(OBSIDIAN_MACHINE_PROPS));

    /** The wireless family's mid-game hub: the base is the controller, the sections carry the relay. */
    public static final Supplier<CommunicationBaseBlock> COMMUNICATION_BASE_BLOCK =
            BLOCKS.register("communication_base", () -> new CommunicationBaseBlock(AE2_MACHINE_PROPS));
    public static final Supplier<Block> COMMUNICATION_CORE_BLOCK =
            BLOCKS.register("communication_core", () -> new Block(AE2_MACHINE_PROPS));
    public static final Supplier<Block> COMMUNICATION_RANGE_MODULE_BLOCK =
            BLOCKS.register("communication_range_module", () -> new Block(AE2_MACHINE_PROPS));
    public static final Supplier<Block> COMMUNICATION_EFFICIENT_MODULE_BLOCK =
            BLOCKS.register("communication_efficient_module", () -> new Block(AE2_MACHINE_PROPS));

    public static final Supplier<SimplifyCraftingSystemBlock> SIMPLIFY_CRAFTING_SYSTEM_BLOCK =
            BLOCKS.register("simplify_crafting_system", () -> new SimplifyCraftingSystemBlock(COMPUTATION_PROPS));
     public static final Supplier<SimplifyStonecuttingAssemblerBlock> SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK = BLOCKS.register("simplify_stonecutting_assembler", () -> new SimplifyStonecuttingAssemblerBlock(AE2_MACHINE_PROPS));
    public static final Supplier<SimplifyStonecuttingAssemblerBlock> EC9_ASSEMBLER_BLOCK =
            BLOCKS.register("ec9_processor_assembler", () -> new SimplifyStonecuttingAssemblerBlock(AE2_MACHINE_PROPS));
    public static final Supplier<SimplifyStonecuttingAssemblerBlock> PIGMEE_ASSEMBLER_BLOCK =
            pigmeeCompatLoaded()
                    ? BLOCKS.register("pigmee_processor_assembler",
                            () -> new SimplifyStonecuttingAssemblerBlock(AE2_MACHINE_PROPS))
                    : () -> null;
     public static final Supplier<SimplifyPatternProviderBlock> SIMPLIFY_PATTERN_PROVIDER_BLOCK = BLOCKS.register("simplify_pattern_provider", SimplifyPatternProviderBlock::new);
      public static final Supplier<SimplifyPoweredMEInterfaceBlock> SIMPLIFY_POWERED_ME_INTERFACE_BLOCK = BLOCKS.register("simplify_powered_me_interface", SimplifyPoweredMEInterfaceBlock::new);
       public static final Supplier<SimplifySuperconductiveInterfaceBlock> SUPERCONDUCTIVE_INTERFACE_BLOCK = BLOCKS.register("superconductive_interface", SimplifySuperconductiveInterfaceBlock::new);
    public static final Supplier<SimplifyComputationParallelCoreBlock> ENERGIZED_COMPUTATION_CORE_BLOCK =
            BLOCKS.register("energized_computation_core",
                    () -> new SimplifyEnergizedComputationCoreBlock(COMPUTATION_PROPS,
                            SimplifyTier.L1_PARALLEL_SWITCH));
    public static final Supplier<SimplifyCraftingPatternBusBlock> SIMPLIFY_CRAFTING_PATTERN_BUS_BLOCK =
            BLOCKS.register("simplify_crafting_pattern_bus", () -> new SimplifyCraftingPatternBusBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyCraftingWorkerBlock> SIMPLIFY_CRAFTING_WORKER_BLOCK =
            BLOCKS.register("simplify_crafting_worker", () -> new SimplifyCraftingWorkerBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyCraftingParallelCoreBlock> SIMPLIFY_CRAFTING_PARALLEL_CORE_BLOCK =
            BLOCKS.register("simplify_crafting_parallel_core", () -> new SimplifyCraftingParallelCoreBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyCraftingVentBlock> SIMPLIFY_CRAFTING_VENT_BLOCK =
            BLOCKS.register("simplify_crafting_vent", () -> new SimplifyCraftingVentBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyCraftingInterfaceBlock> SIMPLIFY_CRAFTING_INTERFACE_BLOCK =
            BLOCKS.register("simplify_crafting_interface", () -> new SimplifyCraftingInterfaceBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyCraftingNetworkInterfaceBlock> SIMPLIFY_CRAFTING_NETWORK_INTERFACE_BLOCK =
            BLOCKS.register("simplify_crafting_network_interface",
                    () -> new SimplifyCraftingNetworkInterfaceBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyCraftingCasingBlock> SIMPLIFY_CRAFTING_CASING_BLOCK =
            BLOCKS.register("simplify_crafting_casing", () -> new SimplifyCraftingCasingBlock(CASING_PROPS));
    public static final Supplier<SimplifyFluidInputHatchBlock> SIMPLIFY_FLUID_INPUT_HATCH_BLOCK =
            BLOCKS.register("simplify_fluid_input_hatch", () -> new SimplifyFluidInputHatchBlock(COMPUTATION_PROPS));
    public static final Supplier<SimplifyFluidOutputHatchBlock> SIMPLIFY_FLUID_OUTPUT_HATCH_BLOCK =
            BLOCKS.register("simplify_fluid_output_hatch", () -> new SimplifyFluidOutputHatchBlock(COMPUTATION_PROPS));

    // ============================ Trinity controller ============================

    public static final Supplier<SimplifyTrinityControllerBlock> SIMPLIFY_TRINITY_CONTROLLER_BLOCK =
            BLOCKS.register("simplify_trinity_controller", () -> new SimplifyTrinityControllerBlock(MACHINE_PROPS));

    // Trinity's dedicated modules. They exist because eco's stock parts bind themselves to their
    // own subsystem cluster in their constructors and can never be adopted by Trinity.
    public static final Supplier<SimplifyTrinityStorageModuleBlock> SIMPLIFY_TRINITY_STORAGE_MODULE_BLOCK =
            BLOCKS.register("simplify_trinity_storage_module",
                    () -> new SimplifyTrinityStorageModuleBlock(MACHINE_PROPS));
    public static final Supplier<SimplifyTrinityComputationModuleBlock> SIMPLIFY_TRINITY_COMPUTATION_MODULE_BLOCK =
            BLOCKS.register("simplify_trinity_computation_module",
                    () -> new SimplifyTrinityComputationModuleBlock(MACHINE_PROPS));
    public static final Supplier<SimplifyTrinityCraftingModuleBlock> SIMPLIFY_TRINITY_CRAFTING_MODULE_BLOCK =
            BLOCKS.register("simplify_trinity_crafting_module",
                    () -> new SimplifyTrinityCraftingModuleBlock(MACHINE_PROPS));

    // ============================ Block items ============================

    public static final Supplier<BlockItem> SIMPLIFY_TRINITY_CONTROLLER_ITEM =
            ITEMS.register("simplify_trinity_controller",
                    () -> new BlockItem(SIMPLIFY_TRINITY_CONTROLLER_BLOCK.get(),
                            coloredName(SIMPLIFY_TRINITY_CONTROLLER_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> SIMPLIFY_TRINITY_STORAGE_MODULE_ITEM =
            ITEMS.register("simplify_trinity_storage_module",
                    () -> new BlockItem(SIMPLIFY_TRINITY_STORAGE_MODULE_BLOCK.get(),
                            coloredName(SIMPLIFY_TRINITY_STORAGE_MODULE_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> SIMPLIFY_TRINITY_COMPUTATION_MODULE_ITEM =
            ITEMS.register("simplify_trinity_computation_module",
                    () -> new BlockItem(SIMPLIFY_TRINITY_COMPUTATION_MODULE_BLOCK.get(),
                            coloredName(SIMPLIFY_TRINITY_COMPUTATION_MODULE_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> SIMPLIFY_TRINITY_CRAFTING_MODULE_ITEM =
            ITEMS.register("simplify_trinity_crafting_module",
                    () -> new BlockItem(SIMPLIFY_TRINITY_CRAFTING_MODULE_BLOCK.get(),
                            coloredName(SIMPLIFY_TRINITY_CRAFTING_MODULE_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> SIMPLIFY_STORAGE_CONTROLLER_ITEM =
            ITEMS.register("simplify_storage_controller",
                    () -> new BlockItem(SIMPLIFY_STORAGE_CONTROLLER_BLOCK.get(),
                            coloredName(SIMPLIFY_STORAGE_CONTROLLER_BLOCK, NAME_THEME_GREEN)));

    public static final Supplier<BlockItem> SIMPLIFY_DRIVE_ITEM =
            ITEMS.register("simplify_drive",
                    () -> new BlockItem(SIMPLIFY_DRIVE_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> ENERGIZED_ME_CHEST_ITEM =
            ITEMS.register("energized_me_chest",
                    () -> new BlockItem(ENERGIZED_ME_CHEST_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> ENERGIZED_CELL_WORKBENCH_ITEM =
            ITEMS.register("energized_cell_workbench",
                    () -> new BlockItem(ENERGIZED_CELL_WORKBENCH_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> EC1_ME_CHEST_ITEM =
            ITEMS.register("ec1_me_chest",
                    () -> new BlockItem(EC1_ME_CHEST_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_ENERGY_CELL_ITEM =
            ITEMS.register("simplify_energy_cell",
                    () -> new BlockItem(SIMPLIFY_ENERGY_CELL_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> ENERGIZED_ENERGY_CELL_16G_ITEM =
            ITEMS.register("energized_energy_cell_16g",
                    () -> new cn.dancingsnow.neoecoprototype.items.EnergizedEnergyCellBlockItem(
                            ENERGIZED_ENERGY_CELL_16G_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> ENERGIZED_ENERGY_CELL_512G_ITEM =
            ITEMS.register("energized_energy_cell_512g",
                    () -> new cn.dancingsnow.neoecoprototype.items.EnergizedEnergyCellBlockItem(
                            ENERGIZED_ENERGY_CELL_512G_BLOCK.get(), new Item.Properties()));

    public static final Supplier<cn.dancingsnow.neoecoprototype.items.EnergizedEnergyCellBlockItem> L1_ENERGY_CELL_ITEM =
            ITEMS.register("l1_energy_cell",
                    () -> new cn.dancingsnow.neoecoprototype.items.EnergizedEnergyCellBlockItem(
                            L1_ENERGY_CELL_BLOCK.get(), new Item.Properties()));

    /** In the creative tab since 2026-11-14; still no recipe, because what a link costs is not settled. */
    public static final Supplier<BlockItem> SUBSYSTEM_CHANNEL_MODULE_ITEM = ITEMS.register(
            "subsystem_channel_module",
            () -> new BlockItem(SUBSYSTEM_CHANNEL_MODULE_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> COMMUNICATION_BASE_ITEM = ITEMS.register(
            "communication_base",
            () -> new BlockItem(COMMUNICATION_BASE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> COMMUNICATION_CORE_ITEM = ITEMS.register(
            "communication_core",
            () -> new BlockItem(COMMUNICATION_CORE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> COMMUNICATION_RANGE_MODULE_ITEM = ITEMS.register(
            "communication_range_module",
            () -> new BlockItem(COMMUNICATION_RANGE_MODULE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> COMMUNICATION_EFFICIENT_MODULE_ITEM = ITEMS.register(
            "communication_efficient_module",
            () -> new BlockItem(COMMUNICATION_EFFICIENT_MODULE_BLOCK.get(), new Item.Properties()));

    /**
     * The wireless link card's gesture, not its memory: the pairs themselves are filed on the level, so an
     * edge outlives the card that made it. Shift+scroll switches it between connect and disconnect modes,
     * so taking links off no longer needs a second item.
     */
    public static final Supplier<WirelessLinkCardItem> WIRELESS_LINK_CARD =
            ITEMS.register("wireless_link_card",
                    () -> new WirelessLinkCardItem(new Item.Properties().stacksTo(1)));

    public static final Supplier<Item> L1_SIGNAL_BOOSTER_CARD = ITEMS.register(
            "l1_signal_booster_card", () -> new Item(new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_STORAGE_CASING_ITEM =
            ITEMS.register("simplify_storage_casing",
                    () -> new BlockItem(SIMPLIFY_STORAGE_CASING_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_STORAGE_INTERFACE_ITEM =
            ITEMS.register("simplify_storage_interface",
                    () -> new BlockItem(SIMPLIFY_STORAGE_INTERFACE_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_STORAGE_NETWORK_INTERFACE_ITEM =
            ITEMS.register("simplify_storage_network_interface",
                    () -> new BlockItem(SIMPLIFY_STORAGE_NETWORK_INTERFACE_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_STORAGE_VENT_ITEM =
            ITEMS.register("simplify_storage_vent",
                    () -> new BlockItem(SIMPLIFY_STORAGE_VENT_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_SYSTEM_ITEM =
            ITEMS.register("simplify_computation_system",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_SYSTEM_BLOCK.get(),
                            coloredName(SIMPLIFY_COMPUTATION_SYSTEM_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_DRIVE_ITEM =
            ITEMS.register("simplify_computation_drive",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_DRIVE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_THREADING_CORE_ITEM =
            ITEMS.register("simplify_computation_threading_core",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_THREADING_CORE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> ENERGIZED_COMPUTATION_THREADING_CORE_ITEM =
            ITEMS.register("energized_computation_threading_core",
                    () -> new BlockItem(ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_PARALLEL_CORE_ITEM =
            ITEMS.register("simplify_computation_parallel_core",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_PARALLEL_CORE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_ITEM =
            ITEMS.register("simplify_computation_cooling_controller",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_TRANSMITTER_ITEM =
            ITEMS.register("simplify_computation_transmitter",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_TRANSMITTER_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_INTERFACE_ITEM =
            ITEMS.register("simplify_computation_interface",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_INTERFACE_BLOCK.get(), new Item.Properties()));
     public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_ITEM =
             ITEMS.register("simplify_computation_network_interface",
                     () -> new BlockItem(SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_COMPUTATION_CASING_ITEM =
            ITEMS.register("simplify_computation_casing",
                    () -> new BlockItem(SIMPLIFY_COMPUTATION_CASING_BLOCK.get(), new Item.Properties()));
     public static final Supplier<BlockItem> SIMPLIFY_GREEN_ALUMINUM_CASING_ITEM =
             ITEMS.register("simplify_green_aluminum_casing",
                     () -> new BlockItem(SIMPLIFY_GREEN_ALUMINUM_CASING_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SKY_STONE_CRYOTHEUM_ORE_ITEM =
            ITEMS.register("sky_stone_cryotheum_ore",
                    () -> new BlockItem(SKY_STONE_CRYOTHEUM_ORE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> END_CRYOTHEUM_ORE_ITEM =
            ITEMS.register("end_cryotheum_ore",
                    () -> new BlockItem(END_CRYOTHEUM_ORE_BLOCK.get(), new Item.Properties()));

    public static final Supplier<BlockItem> SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM = ITEMS.register("simplify_stonecutting_assembler", () -> new BlockItem(SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK.get(), coloredName(SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> EC9_ASSEMBLER_ITEM = ITEMS.register("ec9_processor_assembler", () -> new BlockItem(EC9_ASSEMBLER_BLOCK.get(), coloredName(EC9_ASSEMBLER_BLOCK, NAME_THEME_TIER_L9)));
    public static final Supplier<BlockItem> PIGMEE_ASSEMBLER_ITEM = pigmeeCompatLoaded()
            ? ITEMS.register("pigmee_processor_assembler",
                    () -> new BlockItem(PIGMEE_ASSEMBLER_BLOCK.get(), coloredName(PIGMEE_ASSEMBLER_BLOCK, NAME_THEME_PIGMEE)))
            : () -> null;
     public static final Supplier<BlockItem> SIMPLIFY_PATTERN_PROVIDER_ITEM = ITEMS.register("simplify_pattern_provider", () -> new BlockItem(SIMPLIFY_PATTERN_PROVIDER_BLOCK.get(), coloredName(SIMPLIFY_PATTERN_PROVIDER_BLOCK, NAME_THEME_GREEN)));
      public static final Supplier<BlockItem> SIMPLIFY_POWERED_ME_INTERFACE_ITEM = ITEMS.register("simplify_powered_me_interface", () -> new BlockItem(SIMPLIFY_POWERED_ME_INTERFACE_BLOCK.get(), coloredName(SIMPLIFY_POWERED_ME_INTERFACE_BLOCK, NAME_THEME_GREEN)));
       public static final Supplier<BlockItem> SUPERCONDUCTIVE_INTERFACE_ITEM = ITEMS.register("superconductive_interface", () -> new BlockItem(SUPERCONDUCTIVE_INTERFACE_BLOCK.get(), coloredName(SUPERCONDUCTIVE_INTERFACE_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> ENERGIZED_COMPUTATION_CORE_ITEM =
            ITEMS.register("energized_computation_core",
                    () -> new BlockItem(ENERGIZED_COMPUTATION_CORE_BLOCK.get(),
                            coloredName(ENERGIZED_COMPUTATION_CORE_BLOCK, NAME_THEME_GREEN)));
     public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_SYSTEM_ITEM =
            ITEMS.register("simplify_crafting_system",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_SYSTEM_BLOCK.get(),
                            coloredName(SIMPLIFY_CRAFTING_SYSTEM_BLOCK, NAME_THEME_GREEN)));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_PATTERN_BUS_ITEM =
            ITEMS.register("simplify_crafting_pattern_bus",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_PATTERN_BUS_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_WORKER_ITEM =
            ITEMS.register("simplify_crafting_worker",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_WORKER_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_PARALLEL_CORE_ITEM =
            ITEMS.register("simplify_crafting_parallel_core",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_PARALLEL_CORE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_VENT_ITEM =
            ITEMS.register("simplify_crafting_vent",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_VENT_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_INTERFACE_ITEM =
            ITEMS.register("simplify_crafting_interface",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_INTERFACE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_NETWORK_INTERFACE_ITEM =
            ITEMS.register("simplify_crafting_network_interface",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_NETWORK_INTERFACE_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_CRAFTING_CASING_ITEM =
            ITEMS.register("simplify_crafting_casing",
                    () -> new BlockItem(SIMPLIFY_CRAFTING_CASING_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_FLUID_INPUT_HATCH_ITEM =
            ITEMS.register("simplify_fluid_input_hatch",
                    () -> new BlockItem(SIMPLIFY_FLUID_INPUT_HATCH_BLOCK.get(), new Item.Properties()));
    public static final Supplier<BlockItem> SIMPLIFY_FLUID_OUTPUT_HATCH_ITEM =
            ITEMS.register("simplify_fluid_output_hatch",
                    () -> new BlockItem(SIMPLIFY_FLUID_OUTPUT_HATCH_BLOCK.get(), new Item.Properties()));

     public static final Supplier<Item> SIMPLIFY_GREEN_CRYSTAL_MATRIX =
             ITEMS.register("simplify_green_crystal_matrix",
                     () -> new Item(coloredItemName("simplify_green_crystal_matrix", NAME_THEME_GREEN)));
     public static final Supplier<ChargedGreenCrystalMatrixItem> CHARGED_GREEN_CRYSTAL_MATRIX =
             ITEMS.register("charged_green_crystal_matrix",
                     () -> new ChargedGreenCrystalMatrixItem(
                             coloredItemName("charged_green_crystal_matrix", NAME_THEME_CPU_DOLL)
                                     .craftRemainder(SIMPLIFY_GREEN_CRYSTAL_MATRIX.get())));

     // ============================ Storage cells (L1) ============================

     public static final Supplier<Item> SIMPLIFY_CONCRETE_STORAGE_MATRIX_HOUSING =
             ITEMS.register("simplify_concrete_storage_matrix_housing", () -> new Item(new Item.Properties()));
     public static final Supplier<SimplifyConcreteStorageCellItem> SIMPLIFY_CONCRETE_STORAGE_CELL =
             ITEMS.register("simplify_concrete_storage_cell",
                     () -> new SimplifyConcreteStorageCellItem(new Item.Properties().stacksTo(1)));

    /**
     * Creative-only source listing every item this addon and eco register. No recipe and no survival
     * route on purpose: it exists to test drives, terminals and crafting setups without hoarding items.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.items.AllItemsCreativeCellItem>
            ALL_ITEMS_CREATIVE_CELL =
            ITEMS.register("all_items_creative_cell",
                    () -> new cn.dancingsnow.neoecoprototype.items.AllItemsCreativeCellItem(
                            new Item.Properties().stacksTo(1)));

    /** AE2LT's two lightning keys on a timed budget. Without ae2lt neither the item nor its recipe exists. */
    @org.jetbrains.annotations.Nullable
    public static final Supplier<Item> LIGHTNING_SELF_SUPPLY_MATRIX = ModList.get().isLoaded("ae2lt")
            ? ITEMS.register("lightning_self_supply_matrix",
                    () -> new cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCellItem(
                            new Item.Properties().stacksTo(1), SimplifyTier.L1,
                            SimplifyStorageCellItem::getItemCellType))
            : null;

    /**
     * Creative-only: right-click hands out a random batch of encoded patterns for this addon's and eco's
     * recipes, skipping the ones already in the inventory. See {@code PatternGeneratorItem}.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.items.PatternGeneratorItem>
            PATTERN_GENERATOR =
            ITEMS.register("pattern_generator",
                    () -> new cn.dancingsnow.neoecoprototype.items.PatternGeneratorItem(
                            new Item.Properties().stacksTo(1)));

    /** Grows its own singularities and takes nothing in, so it needs no housing of another medium. */
    public static final Supplier<SimplifySingularityCellItem> SIMPLIFY_SINGULARITY_CELL =
            ITEMS.register("simplify_singularity_cell",
                    () -> new SimplifySingularityCellItem(new Item.Properties().stacksTo(1)));

    /**
     * The family's second member: it grows 陨石粉 (our {@code sky_stone_dust}) instead, on its own two
     * config entries. Same engine, same housing, same one tile - the special cells are one family, so the
     * icon is not what tells them apart; the drive names each by its own content.
     */
    public static final Supplier<SimplifySingularityCellItem> SIMPLIFY_SKY_STONE_DUST_CELL =
            ITEMS.register("simplify_sky_stone_dust_cell",
                    () -> new SimplifySingularityCellItem(new Item.Properties().stacksTo(1),
                            SimplifySingularityCellItem.SKY_STONE_DUST));

    /** eco's own builder refuses to touch a formed machine, so this card is the only way to grow one. */
    public static final Supplier<SimplifyStructureExpansionCardItem> SIMPLIFY_STRUCTURE_EXPANSION_CARD =
            ITEMS.register("simplify_structure_expansion_card",
                    () -> new SimplifyStructureExpansionCardItem(new Item.Properties().stacksTo(1)));

    /**
     * eco's workstation card for our machine: put it in the large integrated working station's module slot
     * and the station takes our processor-assembly recipes. The family it names is registered in
     * {@link ProcessorAssemblyWorkstationSupport}; this is the item that card is.
     */
    public static final Supplier<Item> PROCESSOR_ASSEMBLY_WORKSTATION_CARD =
            ITEMS.register("processor_assembly_workstation_card",
                    () -> new Item(l1Name("processor_assembly_workstation_card").stacksTo(1)));

    /**
     * The enhanced workstation card, crafted from the card above plus ExtendedAE hardware. Only exists
     * when ExtendedAE is loaded, because its whole purpose is adapting ExtendedAE's cutter and fixer
     * recipes; {@link EnhancedWorkstationSupport} holds the matching module and adapters.
     */
    @org.jetbrains.annotations.Nullable
    public static final Supplier<Item> ENHANCED_WORKSTATION_CARD = ModList.get().isLoaded("extendedae")
            ? ITEMS.register("enhanced_workstation_card",
                    () -> new Item(l1Name("enhanced_workstation_card").stacksTo(1)))
            : null;

    public static final Supplier<Item> AE2_PATTERN_PROVIDER_TO_L1_CARD = ITEMS.register(
            "ae2_pattern_provider_to_l1_card", () -> new Ae2ToL1UpgradeCardItem(
                    l1Name("ae2_pattern_provider_to_l1_card"),
                    appeng.blockentity.crafting.PatternProviderBlockEntity.class,
                    appeng.parts.crafting.PatternProviderPart.class,
                    () -> ModRegistration.SIMPLIFY_PATTERN_PROVIDER_BLOCK.get(),
                    () -> ModRegistration.SIMPLIFY_PATTERN_PROVIDER_BE.get(),
                    () -> ModRegistration.CABLE_PATTERN_PROVIDER_PART.get()));
    public static final Supplier<Item> AE2_INTERFACE_TO_L1_POWERED_CARD = ITEMS.register(
            "ae2_interface_to_l1_powered_card", () -> new Ae2ToL1UpgradeCardItem(
                    l1Name("ae2_interface_to_l1_powered_card"),
                    appeng.blockentity.misc.InterfaceBlockEntity.class, appeng.parts.misc.InterfacePart.class,
                    () -> ModRegistration.SIMPLIFY_POWERED_ME_INTERFACE_BLOCK.get(),
                    () -> ModRegistration.SIMPLIFY_POWERED_ME_INTERFACE_BE.get(),
                    () -> ModRegistration.POWERED_INTERFACE_PART.get()));
    public static final Supplier<Item> AE2_INTERFACE_TO_L1_SUPERCONDUCTIVE_CARD = ITEMS.register(
            "ae2_interface_to_l1_superconductive_card", () -> new Ae2ToL1UpgradeCardItem(
                    l1Name("ae2_interface_to_l1_superconductive_card"),
                    appeng.blockentity.misc.InterfaceBlockEntity.class, appeng.parts.misc.InterfacePart.class,
                    () -> ModRegistration.SUPERCONDUCTIVE_INTERFACE_BLOCK.get(),
                    () -> ModRegistration.SUPERCONDUCTIVE_INTERFACE_BE.get(),
                    () -> ModRegistration.SUPERCONDUCTIVE_INTERFACE_PART.get()));

    /**
     * What a structure card hands over when the blocks it took out of a machine no longer fit in the
     * player's bag: one item instead of ninety loose blocks at the machine's own cells. Right-click it to
     * pour the contents back; it stays if even that does not fit.
     */
    public static final Supplier<BackupDriveItem> BACKUP_DRIVE =
            ITEMS.register("backup_drive",
                    () -> new BackupDriveItem(new Item.Properties().stacksTo(1)));

    /** The card hands this out instead of a note when an L1 storage room cannot be paid for. */
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_L1_STORAGE =
            ITEMS.register("simplify_work_order_grow_l1_storage",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    /** The exchange pattern for an L6 storage room that cannot be paid for prints this. */
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_UPGRADE_STORAGE_L9 =
            ITEMS.register("simplify_work_order_upgrade_storage_l9",
                    () -> new Item(new Item.Properties().stacksTo(16)));

    /**
     * One work order per machine the expansion card can be pointed at: a ticket is the only thing an AE2
     * pattern can hold as an output, since GenericStack stores an id and an amount and nothing else. The names
     * are those machines' own display names with 扩容/升级 in front, copied from upstream wording.
     */
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_STORAGE_L4 =
            ITEMS.register("simplify_work_order_grow_storage_l4",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_STORAGE_L6 =
            ITEMS.register("simplify_work_order_grow_storage_l6",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_STORAGE_L9 =
            ITEMS.register("simplify_work_order_grow_storage_l9",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_COMPUTATION_L4 =
            ITEMS.register("simplify_work_order_grow_computation_l4",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_COMPUTATION_L6 =
            ITEMS.register("simplify_work_order_grow_computation_l6",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_COMPUTATION_L9 =
            ITEMS.register("simplify_work_order_grow_computation_l9",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_CRAFTING_L4 =
            ITEMS.register("simplify_work_order_grow_crafting_l4",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_CRAFTING_L6 =
            ITEMS.register("simplify_work_order_grow_crafting_l6",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_CRAFTING_L9 =
            ITEMS.register("simplify_work_order_grow_crafting_l9",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_F1_CRAFTING =
            ITEMS.register("simplify_work_order_grow_f1_crafting",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_GROW_TRINITY =
            ITEMS.register("simplify_work_order_grow_trinity",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_UPGRADE_COMPUTATION_L9 =
            ITEMS.register("simplify_work_order_upgrade_computation_l9",
                    () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Supplier<Item> SIMPLIFY_WORK_ORDER_UPGRADE_CRAFTING_L9 =
            ITEMS.register("simplify_work_order_upgrade_crafting_l9",
                    () -> new Item(new Item.Properties().stacksTo(16)));

    public static final Supplier<Item> SIMPLIFY_ITEM_STORAGE_MATRIX_HOUSING =
             ITEMS.register("simplify_item_storage_matrix_housing", () -> new Item(new Item.Properties()));
     public static final Supplier<Item> SIMPLIFY_FLUID_STORAGE_MATRIX_HOUSING =
             ITEMS.register("simplify_fluid_storage_matrix_housing", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> PIGMEE_STORAGE_MATRIX_HOUSING =
            ITEMS.register("pigmee_storage_matrix_housing",
                    () -> new PigmeeStorageMatrixHousingItem(pigmeeHousingProperties()));
    public static final Supplier<PigmeeStorageCellItem> PIGMEE_STORAGE_CELL =
             ITEMS.register("pigmee_storage_cell",
                     () -> new PigmeeStorageCellItem(
                             matrixName("pigmee_storage_cell", SimplifyStorageCellItem.BYTES_2K5).stacksTo(1)));
    /**
     * Whether the pigmeecraft crossover family may register. The matrix and its housing predate the
     * crossover and stay permanent; everything else pigmee (the portable matrix, the pigmee processor
     * assembler) registers only with pigmeecraft present, so packs without it never see the family.
     * Null-safe on purpose: plain JUnit runs have no ModList at all.
     */
    public static boolean pigmeeCompatLoaded() {
        net.neoforged.fml.ModList list = net.neoforged.fml.ModList.get();
        return list != null && list.isLoaded("pigmeecraft");
    }
    public static final Supplier<PigmeePortableStorageCellItem> PIGMEE_PORTABLE_STORAGE_CELL =
            pigmeeCompatLoaded()
                    ? ITEMS.register("pigmee_portable_storage_cell",
                            () -> new PigmeePortableStorageCellItem(new Item.Properties()))
                    : () -> null;

    /**
     * 3-type L1 long-capacity item cell. Upgrade through AE2's cell-upgrade recipe.
     * Registered only with MegaCells present (needs eco's mega_item cell type); null otherwise.
     */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_CELL;
    /** 10-type expansion target for {@link #SIMPLIFY_SMALL_BULK_CELL}; null without MegaCells. */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_CELL_EXPANDED;
    /** Expansion card consumed by the small bulk upgrade recipe; null without MegaCells. */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_EXPANSION_CARD;
    /** Housing for the L1 small-bulk item matrix; null without MegaCells. */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_STORAGE_MATRIX_HOUSING;
    /** Housing for the L1 small-bulk fluid matrix; null without MegaCells. */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_FLUID_STORAGE_MATRIX_HOUSING;
    /** Housing for the L1 small-bulk chemical matrix; null without MegaCells. */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_CHEMICAL_STORAGE_MATRIX_HOUSING;

    /**
     * 3-type L1 long-capacity fluid cell. Upgrade through AE2's cell-upgrade recipe.
     * Registered only with MegaCells present (needs eco's mega_fluid cell type); null otherwise.
     */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_FLUID_CELL;
    /** 10-type expansion target for {@link #SIMPLIFY_SMALL_BULK_FLUID_CELL}; null without MegaCells. */
    public static Supplier<? extends Item> SIMPLIFY_SMALL_BULK_FLUID_CELL_EXPANDED;

    // The family only needs eco's mega_item / mega_fluid cell types, and eco registers those inside
    // its MEGA Cells integration. The storage engine is eco's standard ECOStorageCell - the MEGA
    // long-bulk backend this family used to sit on is gone (c5241b8). Without MegaCells the types do
    // not exist, so the whole family stays unregistered instead of failing startup.
    static {
        if (ModList.get().isLoaded("megacells")) {
            SIMPLIFY_SMALL_BULK_CELL = ITEMS.register("simplify_small_bulk_storage_cell",
                    () -> new SimplifySmallBulkStorageCellItem(new Item.Properties().stacksTo(1),
                            SimplifyStorageCellItem::getMegaItemCellType, 3));
            SIMPLIFY_SMALL_BULK_CELL_EXPANDED = ITEMS.register("simplify_small_bulk_storage_cell_expanded",
                    () -> new SimplifySmallBulkStorageCellItem(new Item.Properties().stacksTo(1),
                            SimplifyStorageCellItem::getMegaItemCellType, 10));
            SIMPLIFY_SMALL_BULK_FLUID_CELL = ITEMS.register("simplify_small_bulk_fluid_storage_cell",
                    () -> new SimplifySmallBulkFluidStorageCellItem(new Item.Properties().stacksTo(1),
                            SimplifySmallBulkFluidStorageCellItem::getMegaFluidCellType, 3));
            SIMPLIFY_SMALL_BULK_FLUID_CELL_EXPANDED =
                    ITEMS.register("simplify_small_bulk_fluid_storage_cell_expanded",
                            () -> new SimplifySmallBulkFluidStorageCellItem(new Item.Properties().stacksTo(1),
                                    SimplifySmallBulkFluidStorageCellItem::getMegaFluidCellType, 10));
            SIMPLIFY_SMALL_BULK_EXPANSION_CARD =
                    ITEMS.register("simplify_small_bulk_expansion_card", () -> new Item(new Item.Properties()));
            SIMPLIFY_SMALL_BULK_STORAGE_MATRIX_HOUSING =
                    ITEMS.register("simplify_small_bulk_storage_matrix_housing", () -> new Item(new Item.Properties()));
            SIMPLIFY_SMALL_BULK_FLUID_STORAGE_MATRIX_HOUSING =
                    ITEMS.register("simplify_small_bulk_fluid_storage_matrix_housing", () -> new Item(new Item.Properties()));
            SIMPLIFY_SMALL_BULK_CHEMICAL_STORAGE_MATRIX_HOUSING =
                    ITEMS.register("simplify_small_bulk_chemical_storage_matrix_housing", () -> new Item(new Item.Properties()));
        }
    }

    /**
     * What the four dolls are made of. Their face is in their texture, so nothing resolves a skin and no
     * client renderer is involved - only the shared {@link NamedDollBlockEntity}, which exists to sweep
     * for creepers. The plushie CPU ships the same model on a block of its own.
     *
     * <p>The light level is deliberate rather than a leftover: 11e4d69 put it on the plushie on purpose
     * ("the block lights its cell at level 15") and the four inherited it. No reason beyond that was
     * recorded, so treat the value as a design choice, not as a fact this file can justify.
     */
    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties dollProperties() {
        return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of().strength(0.8f)
                .sound(net.minecraft.world.level.block.SoundType.WOOL).noOcclusion()
                .lightLevel(state -> 15);
    }

    /** A doll's worn stats: its own armour, then whatever effects it hands out on top of the night vision. */
    private static FumoItem.DollStats dollStats(float armor, float toughness,
            FumoItem.DollEffect... extra) {
        return new FumoItem.DollStats(armor, toughness, java.util.List.of(extra), 0.0D,
                FumoItem.ManaBonus.NONE);
    }

    /**
     * A doll that also hands out Ars Nouveau mana. The two numbers are attribute amounts - added to the
     * wearer's mana regeneration and maximum mana - and they only land when Ars Nouveau is installed,
     * because {@link FumoItem#manaGrants} looks the attributes up by id instead of naming their classes.
     */
    private static FumoItem.DollStats manaDollStats(float armor, float toughness,
            double manaRegen, double maxMana, FumoItem.DollEffect... extra) {
        return new FumoItem.DollStats(armor, toughness, java.util.List.of(extra), 0.0D,
                new FumoItem.ManaBonus(manaRegen, maxMana));
    }

    /**
     * The same, for the doll that also feeds what its wearer is carrying. The stat is the shipped default
     * rate and marks the doll as the charging one; the live rate is the server config's, read on every
     * sweep, so a pack can turn the charging down or off without a new jar.
     */
    private static FumoItem.DollStats chargingDollStats(float armor, float toughness,
            FumoItem.DollEffect... extra) {
        return new FumoItem.DollStats(armor, toughness, java.util.List.of(extra),
                NeoECOPrototypeServerConfig.FUMO_CHARGE_AE_PER_TICK_DEFAULT, FumoItem.ManaBonus.NONE);
    }

    /** One effect at one level - amplifier 0 is the first level, as everywhere else in vanilla. */
    private static FumoItem.DollEffect dollEffect(
            net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int amplifier) {
        return new FumoItem.DollEffect(effect, amplifier);
    }

    public static final Supplier<NamedDollBlock> FUMO_DOLL_RELIQWQ_BLOCK =
            BLOCKS.register("fumo_doll_reliqwq", () -> new NamedDollBlock(dollProperties()));
    public static final Supplier<FumoItem> FUMO_DOLL_RELIQWQ_ITEM =
            ITEMS.register("fumo_doll_reliqwq", () -> new FumoItem(FUMO_DOLL_RELIQWQ_BLOCK.get(),
                    coloredName(FUMO_DOLL_RELIQWQ_BLOCK, NAME_THEME_GREEN).stacksTo(16), dollStats(4.0F, 2.0F)));
    public static final Supplier<NamedDollBlock> FUMO_DOLL_YANG120_BLOCK =
            BLOCKS.register("fumo_doll_yang120", () -> new NamedDollBlock(dollProperties()));
    public static final Supplier<FumoItem> FUMO_DOLL_YANG120_ITEM =
            ITEMS.register("fumo_doll_yang120", () -> new FumoItem(FUMO_DOLL_YANG120_BLOCK.get(),
                    coloredName(FUMO_DOLL_YANG120_BLOCK, NAME_THEME_GREEN).stacksTo(16), dollStats(4.0F, 2.0F)));

    /**
     * The same plushie with a crafting CPU inside it. It is a second block rather than the shipped doll
     * turned into one, because {@code fumo_doll_yang120} has been in every jar since 1.3.0: a world that
     * already has one set down loads its saved {@code NamedDollBlockEntity} against a crafting-unit block,
     * and vanilla refuses that. Read in the dev client on 2026-10-24, once per chunk load:
     * {@code IllegalStateException: Invalid block entity neoecoprototype:fumo_doll ... got
     * DollCraftingUnitBlock[fumo_doll_yang120]}, thrown out of {@code BlockEntity.create}, so that cell
     * comes back with no block entity of any kind.
     */
    public static final Supplier<DollCraftingUnitBlock> FUMO_DOLL_YANG120_CPU_BLOCK =
            BLOCKS.register("fumo_doll_yang120_cpu", ModRegistration::newYang120CpuDoll);
    public static final Supplier<FumoItem> FUMO_DOLL_YANG120_CPU_ITEM =
            ITEMS.register("fumo_doll_yang120_cpu", () -> new FumoItem(FUMO_DOLL_YANG120_CPU_BLOCK.get(),
                    coloredName(FUMO_DOLL_YANG120_CPU_BLOCK, NAME_THEME_CPU_DOLL).stacksTo(16), dollStats(4.0F, 2.0F)));

    /**
     * Built in a method rather than in the field's own initializer, because the unit names the doll's item
     * and the item names this block: the unit resolves the item when AE2 asks it, which is after both are
     * registered, but a forward reference in an initializer is illegal to the compiler either way.
     */
    private static DollCraftingUnitBlock newYang120CpuDoll() {
        return new DollCraftingUnitBlock(dollProperties(), new DollCraftingUnitType(
                // One hundred and twenty mebibytes, matching the doll's name. The twelve declared threads
                // stay under AE2's sixteen-per-block gate; the amplifier raises the reported count to 120.
                120L << 20, 12, () -> FUMO_DOLL_YANG120_CPU_ITEM.get(), "yang咪口算单元"));
    }

    /** Our plain crafting unit - the L1 block a CPU is built from before a component is installed. */
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.crafting.CraftingUnitType>
            CRAFTING_UNIT_TYPE = craftingUnitType();

    private static Supplier<cn.dancingsnow.neoecoprototype.block.crafting.CraftingUnitType>
            craftingUnitType() {
        return () -> new cn.dancingsnow.neoecoprototype.block.crafting.CraftingUnitType(
                () -> CRAFTING_UNIT_ITEM.get());
    }

    public static final Supplier<cn.dancingsnow.neoecoprototype.block.crafting.CraftingUnitBlock>
            CRAFTING_UNIT_BLOCK = BLOCKS.register("simplify_crafting_unit",
                    () -> new cn.dancingsnow.neoecoprototype.block.crafting.CraftingUnitBlock(
                            AE2_MACHINE_PROPS, CRAFTING_UNIT_TYPE.get()));

    public static final Supplier<BlockItem> CRAFTING_UNIT_ITEM =
            ITEMS.register("simplify_crafting_unit",
                    () -> new BlockItem(CRAFTING_UNIT_BLOCK.get(),
                            coloredName(CRAFTING_UNIT_BLOCK, NAME_THEME_TIER_L1)));

    public static final Supplier<BlockEntityType<CraftingBlockEntity>> CRAFTING_UNIT_BE =
            registerCraftingUnitBe();

    private static Supplier<BlockEntityType<CraftingBlockEntity>> registerCraftingUnitBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_unit", () -> BlockEntityType.Builder.of(
                (pos, state) -> new CraftingBlockEntity(CRAFTING_UNIT_BE.get(), pos, state),
                CRAFTING_UNIT_BLOCK.get()).build(null));
    }

    /**
     * A 4M crafting storage for a CPU, made from our L1 4M storage component. The type is registered first
     * because the block factories need it; the item is resolved late through a supplier, exactly as on the
     * plushie CPU, because the block is registered before the item. AE2's block entity is used as-is so the
     * CPU calculator accepts the block as a member.
     */
    public static final Supplier<cn.dancingsnow.neoecoprototype.block.crafting.CraftingStorage4MType>
            CRAFTING_STORAGE_4M_TYPE = craftingStorage4MType();

    private static Supplier<cn.dancingsnow.neoecoprototype.block.crafting.CraftingStorage4MType>
            craftingStorage4MType() {
        return () -> new cn.dancingsnow.neoecoprototype.block.crafting.CraftingStorage4MType(
                () -> CRAFTING_STORAGE_4M_ITEM.get());
    }

    public static final Supplier<BlockEntityType<CraftingBlockEntity>> CRAFTING_STORAGE_4M_BE =
            registerCraftingStorage4MBe();

    private static Supplier<BlockEntityType<CraftingBlockEntity>> registerCraftingStorage4MBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_storage_4m", () -> BlockEntityType.Builder.of(
                (pos, state) -> new CraftingBlockEntity(CRAFTING_STORAGE_4M_BE.get(), pos, state),
                CRAFTING_STORAGE_4M_BLOCK.get()).build(null));
    }

    public static final Supplier<cn.dancingsnow.neoecoprototype.block.crafting.CraftingStorage4MBlock>
            CRAFTING_STORAGE_4M_BLOCK = BLOCKS.register("simplify_crafting_storage_4m",
                    () -> new cn.dancingsnow.neoecoprototype.block.crafting.CraftingStorage4MBlock(
                            AE2_MACHINE_PROPS, CRAFTING_STORAGE_4M_TYPE.get()));

    public static final Supplier<BlockItem> CRAFTING_STORAGE_4M_ITEM =
            ITEMS.register("simplify_crafting_storage_4m",
                    () -> new BlockItem(CRAFTING_STORAGE_4M_BLOCK.get(),
                            coloredName(CRAFTING_STORAGE_4M_BLOCK, NAME_THEME_TIER_L1)));


    /**
     * The plushie drawn three times her size, standing on the one block she was set down on. It is
     * decoration only - no CPU, no grid node - and it carries no model of its own: the block declares
     * itself {@link net.minecraft.world.level.block.RenderShape#INVISIBLE} and
     * {@link cn.dancingsnow.neoecoprototype.client.renderer.blockentity.GiantPlushieRenderer} draws the
     * plain doll's model scaled up, which is why the blockstate still names her model (breaking particles
     * and the fallback path read it).
     */
    public static final Supplier<GiantDollBlock> FUMO_DOLL_YANG120_GIANT_BLOCK =
            BLOCKS.register("fumo_doll_yang120_giant", () -> new GiantDollBlock(dollProperties()));
    public static final Supplier<FumoItem> FUMO_DOLL_YANG120_GIANT_ITEM =
            ITEMS.register("fumo_doll_yang120_giant", () -> new FumoItem(
                    FUMO_DOLL_YANG120_GIANT_BLOCK.get(), new Item.Properties().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true).stacksTo(16),
                    dollStats(4.0F, 2.0F)));
    public static final Supplier<NamedDollBlock> FUMO_DOLL_KOOOKI_BLOCK =
            BLOCKS.register("fumo_doll_kouooki", () -> new NamedDollBlock(dollProperties()));
    /**
     * The mage's doll: +2 mana regeneration and +6 maximum mana, both Ars Nouveau attributes. The pair is
     * the whole of her difference - no other doll carries a bonus, and with Ars Nouveau absent the numbers
     * resolve to nothing at all, which is why she can stay an ordinary doll in the same creative tab.
     */
    public static final Supplier<FumoItem> FUMO_DOLL_KOOOKI_ITEM =
            ITEMS.register("fumo_doll_kouooki", () -> new FumoItem(FUMO_DOLL_KOOOKI_BLOCK.get(),
                    coloredName(FUMO_DOLL_KOOOKI_BLOCK, NAME_THEME_GREEN).stacksTo(16),
                    manaDollStats(1.0F, 5.0F, 2.0D, 6.0D)));
    public static final Supplier<NamedDollBlock> FUMO_DOLL_TEDXENON_BLOCK =
            BLOCKS.register("fumo_doll_tedxenon", () -> new NamedDollBlock(dollProperties()));
    public static final Supplier<FumoItem> FUMO_DOLL_TEDXENON_ITEM =
            ITEMS.register("fumo_doll_tedxenon", () -> new FumoItem(FUMO_DOLL_TEDXENON_BLOCK.get(),
                    coloredName(FUMO_DOLL_TEDXENON_BLOCK, NAME_THEME_GREEN).stacksTo(16),
                    chargingDollStats(6.0F, 1.0F,
                            dollEffect(net.minecraft.world.effect.MobEffects.REGENERATION, 1),
                            dollEffect(net.minecraft.world.effect.MobEffects.LUCK, 0))));

    /**
     * The plushie CPU is AE2's own crafting-unit block entity, and it has to be exactly that class: the grid
     * keys its machine table by the runtime class of the block entity, so a subclass of ours would never be
     * collected as a CPU. The factory below reads this field, which is assigned by the time the supplier is
     * consulted - that is why it is a method rather than an initializer.
     */
    public static final Supplier<BlockEntityType<CraftingBlockEntity>> FUMO_DOLL_CPU_BE =
            registerYang120CpuBe();

    private static Supplier<BlockEntityType<CraftingBlockEntity>> registerYang120CpuBe() {
        return (Supplier) BLOCK_ENTITIES.register("fumo_doll_cpu", () -> BlockEntityType.Builder.of(
                (pos, state) -> new CraftingBlockEntity(FUMO_DOLL_CPU_BE.get(), pos, state),
                FUMO_DOLL_YANG120_CPU_BLOCK.get()).build(null));
    }

    /**
     * All four dolls share one block entity: it saves nothing and exists only to sweep for creepers. The
     * giant plushie is on this list too, which is what lets one client renderer cover her - renderers are
     * registered per block entity type, not per block.
     */
    public static final Supplier<BlockEntityType<NamedDollBlockEntity>> FUMO_DOLL_BE =
            BLOCK_ENTITIES.register("fumo_doll", () -> BlockEntityType.Builder.of(NamedDollBlockEntity::new,
                    FUMO_DOLL_RELIQWQ_BLOCK.get(), FUMO_DOLL_YANG120_BLOCK.get(),
                    FUMO_DOLL_KOOOKI_BLOCK.get(), FUMO_DOLL_TEDXENON_BLOCK.get(),
                    FUMO_DOLL_YANG120_GIANT_BLOCK.get()).build(null));

    public static final Supplier<Item> SIMPLIFY_STORAGE_COMPONENT_1M =
             ITEMS.register("simplify_storage_component_1m", () -> new Item(new Item.Properties()));
     public static final Supplier<Item> SIMPLIFY_STORAGE_COMPONENT_4M =
             ITEMS.register("simplify_storage_component_4m", () -> new Item(new Item.Properties()));

     public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_ITEM_CELL_1K =
             ITEMS.register("simplify_item_storage_cell_1k",
                     () -> storageCell("simplify_item_storage_cell_1k", AEKeyType.items(),
                             SimplifyStorageCellItem::getItemCellType,
                             SimplifyStorageCellItem.BYTES_1K));

     public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_ITEM_CELL_16K =
             ITEMS.register("simplify_item_storage_cell_16k",
                     () -> storageCell("simplify_item_storage_cell_16k", AEKeyType.items(),
                             SimplifyStorageCellItem::getItemCellType,
                             SimplifyStorageCellItem.BYTES_16K));

     public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_ITEM_CELL_64K =
            ITEMS.register("simplify_item_storage_cell_64k",
                    () -> storageCell("simplify_item_storage_cell_64k", AEKeyType.items(),
                            SimplifyStorageCellItem::getItemCellType,
                            SimplifyStorageCellItem.BYTES_64K));

    public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_ITEM_CELL_1M =
            ITEMS.register("simplify_item_storage_cell_1m",
                    () -> storageCell("simplify_item_storage_cell_1m", AEKeyType.items(),
                            SimplifyStorageCellItem::getItemCellType,
                            SimplifyStorageCellItem.BYTES_1M));

    public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_ITEM_CELL_4M =
            ITEMS.register("simplify_item_storage_cell_4m",
                    () -> storageCell("simplify_item_storage_cell_4m", AEKeyType.items(),
                            SimplifyStorageCellItem::getItemCellType,
                            SimplifyStorageCellItem.BYTES_4M));

    public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_FLUID_CELL_1K =
             ITEMS.register("simplify_fluid_storage_cell_1k",
                     () -> storageCell("simplify_fluid_storage_cell_1k", AEKeyType.fluids(),
                             SimplifyStorageCellItem::getFluidCellType,
                             SimplifyStorageCellItem.BYTES_1K));

     public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_FLUID_CELL_16K =
             ITEMS.register("simplify_fluid_storage_cell_16k",
                     () -> storageCell("simplify_fluid_storage_cell_16k", AEKeyType.fluids(),
                             SimplifyStorageCellItem::getFluidCellType,
                             SimplifyStorageCellItem.BYTES_16K));

     public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_FLUID_CELL_64K =
            ITEMS.register("simplify_fluid_storage_cell_64k",
                    () -> storageCell("simplify_fluid_storage_cell_64k", AEKeyType.fluids(),
                            SimplifyStorageCellItem::getFluidCellType,
                            SimplifyStorageCellItem.BYTES_64K));

    public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_FLUID_CELL_1M =
            ITEMS.register("simplify_fluid_storage_cell_1m",
                    () -> storageCell("simplify_fluid_storage_cell_1m", AEKeyType.fluids(),
                            SimplifyStorageCellItem::getFluidCellType,
                            SimplifyStorageCellItem.BYTES_1M));

    public static final Supplier<SimplifyStorageCellItem> SIMPLIFY_FLUID_CELL_4M =
            ITEMS.register("simplify_fluid_storage_cell_4m",
                    () -> storageCell("simplify_fluid_storage_cell_4m", AEKeyType.fluids(),
                            SimplifyStorageCellItem::getFluidCellType,
                            SimplifyStorageCellItem.BYTES_4M));

    /**
     * A coloured default name goes on ITEM_NAME, never on CUSTOM_NAME: the first is a display
     * override every stack of the item carries, the second is an anvil rename, and only that one
     * makes the tooltip italic and the stack count as renamed. ItemStack#getHoverName reads
     * CUSTOM_NAME first, then ITEM_NAME, then the item's own description id.
     */
    private static Item.Properties coloredName(Supplier<? extends Block> block, int color) {
        return coloredName(block.get().getDescriptionId(), color);
    }

    private static Item.Properties coloredName(String descriptionId, int color) {
        return new Item.Properties()
                .component(DataComponents.ITEM_NAME,
                        Component.translatable(descriptionId).withStyle(Style.EMPTY.withColor(color)));
    }

    /** The same, given an item path in this mod's namespace, so callers do not spell out the key. */
    private static Item.Properties coloredItemName(String itemPath, int color) {
        return coloredName(
                Util.makeDescriptionId("item", ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID, itemPath)),
                color);
    }

    /**
     * Held in the main hand, this housing reads as a weapon. Measured off the stack by
     * NeoECOPrototypeGameTests#pigmeeHousingReportsItsModifiersInHand: attack_damage +5.6, attack_speed
     * -2.4 and entity_interaction_range +2.0, all ADD_VALUE. The first two carry vanilla's own modifier
     * ids (base_attack_damage / base_attack_speed) and the third is ours (pigmee_reach). What reusing
     * those ids costs is not measured here - two modifiers with the same id on one holder is MC's own
     * de-duplication rule, so treat the id choice as "vanilla's lines", not as a proven no-stack result.
     */
    private static Item.Properties pigmeeHousingProperties() {
        return new Item.Properties()
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE,
                                new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 5.6,
                                        AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED,
                                new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4,
                                        AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ENTITY_INTERACTION_RANGE,
                                new AttributeModifier(
                                        ResourceLocation.fromNamespaceAndPath(NeoECOPrototype.MOD_ID, "pigmee_reach"),
                                        2.0, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build());
    }

    /**
     * The L1 shelf colour: the workstation card and the megabyte-and-up matrix cells carry it on
     * ITEM_NAME (never CUSTOM_NAME), in the same green the migration drive's L1 rung wears.
     */
    public static Item.Properties l1Name(String itemPath) {
        return coloredItemName(itemPath, NAME_THEME_TIER_L1);
    }

    /**
     * The colour a storage matrix wears: only the rungs that hold a megabyte or more carry the L1 green.
     * The smaller rungs of the same ladder stay white, so the colour reads as capacity rather than as a
     * second tier - 1K and 4M are both L1, and a half-coloured family would suggest otherwise.
     */
    public static Item.Properties matrixName(String itemPath, long bytes) {
        return bytes >= SimplifyStorageCellItem.BYTES_1M
                ? l1Name(itemPath)
                : new Item.Properties();
    }

    /** One rung of the L1 storage-matrix ladder; the green follows its capacity, not the family. */
    private static SimplifyStorageCellItem storageCell(String itemPath,
            AEKeyType keyType, Supplier<cn.dancingsnow.neoecoae.api.storage.ECOCellType> cellType,
            long bytes) {
        return new SimplifyStorageCellItem(
                matrixName(itemPath, bytes).stacksTo(1), keyType, cellType, bytes,
                SimplifyStorageCellItem.typeFee(bytes, SimplifyStorageCellItem.MATRIX_TYPES),
                SimplifyStorageCellItem.MATRIX_TYPES);
    }

    public static final Supplier<SimplifyComputationCellItem> SIMPLIFY_COMPUTATION_CELL_1M =
            ITEMS.register("simplify_computation_cell_1m",
                    () -> new SimplifyComputationCellItem(
                            coloredItemName("simplify_computation_cell_1m", NAME_THEME_GREEN).stacksTo(64)));
    public static final Supplier<SimplifyComputationCellItem> ENERGIZED_COMPUTATION_CELL_4M =
            ITEMS.register("energized_computation_cell_4m",
                    () -> new SimplifyComputationCellItem(
                            coloredItemName("energized_computation_cell_4m", NAME_THEME_GREEN).stacksTo(64),
                            SimplifyTier.L1_REINFORCED));

    // ============================ Block entity types ============================
    public static final Supplier<BlockEntityType<SimplifyTrinityControllerBlockEntity>> SIMPLIFY_TRINITY_CONTROLLER_BE =
            registerTrinityControllerBe();

    private static Supplier<BlockEntityType<SimplifyTrinityControllerBlockEntity>> registerTrinityControllerBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_trinity_controller",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyTrinityControllerBlockEntity(
                                SIMPLIFY_TRINITY_CONTROLLER_BE.get(), pos, state),
                        SIMPLIFY_TRINITY_CONTROLLER_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyTrinityStorageModuleBlockEntity>> SIMPLIFY_TRINITY_STORAGE_MODULE_BE =
            registerTrinityStorageModuleBe();

    private static Supplier<BlockEntityType<SimplifyTrinityStorageModuleBlockEntity>> registerTrinityStorageModuleBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_trinity_storage_module",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyTrinityStorageModuleBlockEntity(
                                SIMPLIFY_TRINITY_STORAGE_MODULE_BE.get(), pos, state),
                        SIMPLIFY_TRINITY_STORAGE_MODULE_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyTrinityComputationModuleBlockEntity>> SIMPLIFY_TRINITY_COMPUTATION_MODULE_BE =
            registerTrinityComputationModuleBe();

    private static Supplier<BlockEntityType<SimplifyTrinityComputationModuleBlockEntity>> registerTrinityComputationModuleBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_trinity_computation_module",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyTrinityComputationModuleBlockEntity(
                                SIMPLIFY_TRINITY_COMPUTATION_MODULE_BE.get(), pos, state),
                        SIMPLIFY_TRINITY_COMPUTATION_MODULE_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyTrinityCraftingModuleBlockEntity>> SIMPLIFY_TRINITY_CRAFTING_MODULE_BE =
            registerTrinityCraftingModuleBe();

    private static Supplier<BlockEntityType<SimplifyTrinityCraftingModuleBlockEntity>> registerTrinityCraftingModuleBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_trinity_crafting_module",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyTrinityCraftingModuleBlockEntity(
                                SIMPLIFY_TRINITY_CRAFTING_MODULE_BE.get(), pos, state),
                        SIMPLIFY_TRINITY_CRAFTING_MODULE_BLOCK.get()).build(null));
    }

    // The vanilla BlockEntitySupplier only passes (pos, state), so each factory
    // closes over the not-yet-assigned Supplier and resolves it lazily when a
    // block entity is actually created in the world. The registrations happen
    // inside helper methods to avoid javac's "self-reference in initializer".

    public static final Supplier<BlockEntityType<SimplifyStorageHostBlockEntity>> SIMPLIFY_STORAGE_CONTROLLER_BE =
            registerStorageControllerBe();

    public static final Supplier<BlockEntityType<SimplifyDriveBlockEntity>> SIMPLIFY_DRIVE_BE =
            registerDriveBe();

    public static final Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity>>
            ENERGIZED_ME_CHEST_BE = registerEnergizedMEChestBe();

    public static final Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyCellWorkbenchBlockEntity>>
            ENERGIZED_CELL_WORKBENCH_BE = registerCellWorkbenchBe();

    private static Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyCellWorkbenchBlockEntity>>
            registerCellWorkbenchBe() {
        return (Supplier) BLOCK_ENTITIES.register("energized_cell_workbench",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyCellWorkbenchBlockEntity(
                                ENERGIZED_CELL_WORKBENCH_BE.get(), pos, state),
                        ENERGIZED_CELL_WORKBENCH_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyEnergyCellBlockEntity>> SIMPLIFY_ENERGY_CELL_BE =
            registerEnergyCellBe();

    public static final Supplier<BlockEntityType<EnergizedEnergyCellBlockEntity>> ENERGIZED_ENERGY_CELL_BE =
            registerEnergizedEnergyCellBe();

    public static final Supplier<BlockEntityType<SimplifyStorageCasingBlockEntity>> SIMPLIFY_STORAGE_CASING_BE =
            registerStorageCasingBe();

    public static final Supplier<BlockEntityType<SimplifyStorageInterfaceBlockEntity>> SIMPLIFY_STORAGE_INTERFACE_BE =
            registerStorageInterfaceBe();

    public static final Supplier<BlockEntityType<SimplifyStorageVentBlockEntity>> SIMPLIFY_STORAGE_VENT_BE =
            registerStorageVentBe();

    private static Supplier<BlockEntityType<SimplifyStorageHostBlockEntity>> registerStorageControllerBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_storage_controller",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyStorageHostBlockEntity(
                                SIMPLIFY_STORAGE_CONTROLLER_BE.get(), pos, state),
                        SIMPLIFY_STORAGE_CONTROLLER_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<SimplifyDriveBlockEntity>> registerDriveBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_drive",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyDriveBlockEntity(
                                SIMPLIFY_DRIVE_BE.get(), pos, state),
                        SIMPLIFY_DRIVE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity>>
            registerEnergizedMEChestBe() {
        return (Supplier) BLOCK_ENTITIES.register("energized_me_chest",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity(
                                ENERGIZED_ME_CHEST_BE.get(), pos, state),
                        ENERGIZED_ME_CHEST_BLOCK.get(), EC1_ME_CHEST_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<SimplifyEnergyCellBlockEntity>> registerEnergyCellBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_energy_cell",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyEnergyCellBlockEntity(
                                SIMPLIFY_ENERGY_CELL_BE.get(), pos, state),
                        SIMPLIFY_ENERGY_CELL_BLOCK.get()).build(null));
    }

    @SuppressWarnings("unchecked")
    private static Supplier<BlockEntityType<EnergizedEnergyCellBlockEntity>> registerEnergizedEnergyCellBe() {
        return (Supplier) BLOCK_ENTITIES.register("energized_energy_cell",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new EnergizedEnergyCellBlockEntity(
                                ENERGIZED_ENERGY_CELL_BE.get(), pos, state),
                        ENERGIZED_ENERGY_CELL_16G_BLOCK.get(),
                        ENERGIZED_ENERGY_CELL_512G_BLOCK.get(),
                        L1_ENERGY_CELL_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<SimplifyStorageCasingBlockEntity>> registerStorageCasingBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_storage_casing",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyStorageCasingBlockEntity(
                                SIMPLIFY_STORAGE_CASING_BE.get(), pos, state),
                        SIMPLIFY_STORAGE_CASING_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<SimplifyStorageInterfaceBlockEntity>> registerStorageInterfaceBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_storage_interface",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyStorageInterfaceBlockEntity(
                                SIMPLIFY_STORAGE_INTERFACE_BE.get(), pos, state),
                        SIMPLIFY_STORAGE_INTERFACE_BLOCK.get(),
                        SIMPLIFY_STORAGE_NETWORK_INTERFACE_BLOCK.get()).build(null));
    }

          private static Supplier<BlockEntityType<SimplifySuperconductiveInterfaceBlockEntity>> registerSuperconductiveInterfaceBe() {
          return (Supplier) BLOCK_ENTITIES.register("superconductive_interface", () -> BlockEntityType.Builder.of((pos, state) -> new SimplifySuperconductiveInterfaceBlockEntity(SUPERCONDUCTIVE_INTERFACE_BE.get(), pos, state), SUPERCONDUCTIVE_INTERFACE_BLOCK.get()).build(null));
      }

    private static Supplier<BlockEntityType<ECOComputationParallelCoreBlockEntity>> registerEnergizedComputationCoreBe() {
        return (Supplier) BLOCK_ENTITIES.register("energized_computation_core",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationParallelCoreBlockEntity(
                                ENERGIZED_COMPUTATION_CORE_BE.get(), pos, state,
                                SimplifyTier.L1_PARALLEL_SWITCH),
                        ENERGIZED_COMPUTATION_CORE_BLOCK.get()).build(null));
    }

private static Supplier<BlockEntityType<SimplifyStorageVentBlockEntity>> registerStorageVentBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_storage_vent",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyStorageVentBlockEntity(
                                SIMPLIFY_STORAGE_VENT_BE.get(), pos, state),
                        SIMPLIFY_STORAGE_VENT_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<ECOComputationSystemBlockEntity>> SIMPLIFY_COMPUTATION_SYSTEM_BE =
            registerComputationSystemBe();
    public static final Supplier<BlockEntityType<SimplifyComputationDriveBlockEntity>> SIMPLIFY_COMPUTATION_DRIVE_BE =
            registerComputationDriveBe();
    public static final Supplier<BlockEntityType<ECOComputationThreadingCoreBlockEntity>> SIMPLIFY_COMPUTATION_THREADING_CORE_BE =
            registerComputationThreadingCoreBe();
    public static final Supplier<BlockEntityType<ECOComputationThreadingCoreBlockEntity>> ENERGIZED_COMPUTATION_THREADING_CORE_BE =
            registerEnergizedComputationThreadingCoreBe();
    public static final Supplier<BlockEntityType<ECOComputationParallelCoreBlockEntity>> SIMPLIFY_COMPUTATION_PARALLEL_CORE_BE =
            registerComputationParallelCoreBe();
    public static final Supplier<BlockEntityType<ECOComputationCoolingControllerBlockEntity>> SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BE =
            registerComputationCoolingControllerBe();
    public static final Supplier<BlockEntityType<ECOComputationTransmitterBlockEntity>> SIMPLIFY_COMPUTATION_TRANSMITTER_BE =
            registerComputationTransmitterBe();
    public static final Supplier<BlockEntityType<ECOMachineInterfaceBlockEntity<NEComputationCluster>>>
            SIMPLIFY_COMPUTATION_INTERFACE_BE = registerComputationInterfaceBe();
    public static final Supplier<BlockEntityType<ECOMachineCasingBlockEntity<NEComputationCluster>>>
            SIMPLIFY_COMPUTATION_CASING_BE = registerComputationCasingBe();

    public static final Supplier<BlockEntityType<SimplifyStonecuttingAssemblerBlockEntity>> SIMPLIFY_STONECUTTING_ASSEMBLER_BE = registerStonecuttingAssemblerBe();

    private static Supplier<BlockEntityType<SimplifyStonecuttingAssemblerBlockEntity>> registerEc9AssemblerBe() {
        return (Supplier) BLOCK_ENTITIES.register("ec9_processor_assembler", () -> BlockEntityType.Builder.of(
                (pos, state) -> new SimplifyStonecuttingAssemblerBlockEntity(EC9_ASSEMBLER_BE.get(), pos, state,
                        SimplifyStonecuttingAssemblerBlockEntity.Family.EC9),
                EC9_ASSEMBLER_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyStonecuttingAssemblerBlockEntity>> EC9_ASSEMBLER_BE =
            registerEc9AssemblerBe();

    private static Supplier<BlockEntityType<SimplifyStonecuttingAssemblerBlockEntity>> registerPigmeeAssemblerBe() {
        if (!pigmeeCompatLoaded()) return () -> null;
        return (Supplier) BLOCK_ENTITIES.register("pigmee_processor_assembler", () -> BlockEntityType.Builder.of(
                (pos, state) -> new SimplifyStonecuttingAssemblerBlockEntity(PIGMEE_ASSEMBLER_BE.get(), pos, state,
                        SimplifyStonecuttingAssemblerBlockEntity.Family.PIGMEE),
                PIGMEE_ASSEMBLER_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyStonecuttingAssemblerBlockEntity>> PIGMEE_ASSEMBLER_BE =
            registerPigmeeAssemblerBe();

    public static final Supplier<BlockEntityType<WirelessChannelModuleBlockEntity>> SUBSYSTEM_CHANNEL_MODULE_BE =
            registerSubsystemChannelModuleBe();

    public static final Supplier<BlockEntityType<CommunicationCoreBlockEntity>> COMMUNICATION_CORE_BE =
            registerCommunicationCoreBe();

    private static Supplier<BlockEntityType<CommunicationCoreBlockEntity>> registerCommunicationCoreBe() {
        return (Supplier) BLOCK_ENTITIES.register("communication_core", () -> BlockEntityType.Builder.of(
                (pos, state) -> new CommunicationCoreBlockEntity(COMMUNICATION_CORE_BE.get(), pos, state),
                COMMUNICATION_BASE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<WirelessChannelModuleBlockEntity>> registerSubsystemChannelModuleBe() {
        return (Supplier) BLOCK_ENTITIES.register("subsystem_channel_module", () -> BlockEntityType.Builder.of(
                (pos, state) -> new WirelessChannelModuleBlockEntity(SUBSYSTEM_CHANNEL_MODULE_BE.get(), pos, state),
                SUBSYSTEM_CHANNEL_MODULE_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<SimplifyPatternProviderBlockEntity>> SIMPLIFY_PATTERN_PROVIDER_BE = registerPatternProviderBe();
      public static final Supplier<BlockEntityType<SimplifyPoweredMEInterfaceBlockEntity>> SIMPLIFY_POWERED_ME_INTERFACE_BE = registerPoweredMEInterfaceBe();
       public static final Supplier<BlockEntityType<SimplifySuperconductiveInterfaceBlockEntity>> SUPERCONDUCTIVE_INTERFACE_BE = registerSuperconductiveInterfaceBe();
    public static final Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.dissociation.MeteoriteDissociatorBlockEntity>>
            METEORITE_DISSOCIATOR_BE = registerMeteoriteDissociatorBe();
    public static final Supplier<BlockEntityType<ECOComputationParallelCoreBlockEntity>> ENERGIZED_COMPUTATION_CORE_BE =
            registerEnergizedComputationCoreBe();
     public static final Supplier<BlockEntityType<ECOCraftingSystemBlockEntity>> SIMPLIFY_CRAFTING_SYSTEM_BE =
            registerCraftingSystemBe();
    public static final Supplier<BlockEntityType<ECOCraftingPatternBusBlockEntity>> SIMPLIFY_CRAFTING_PATTERN_BUS_BE =
            registerCraftingPatternBusBe();
    public static final Supplier<BlockEntityType<ECOCraftingWorkerBlockEntity>> SIMPLIFY_CRAFTING_WORKER_BE =
            registerCraftingWorkerBe();
    public static final Supplier<BlockEntityType<ECOCraftingParallelCoreBlockEntity>> SIMPLIFY_CRAFTING_PARALLEL_CORE_BE =
            registerCraftingParallelCoreBe();
    public static final Supplier<BlockEntityType<ECOCraftingVentBlockEntity>> SIMPLIFY_CRAFTING_VENT_BE =
            registerCraftingVentBe();
    public static final Supplier<BlockEntityType<ECOFluidInputHatchBlockEntity>> SIMPLIFY_FLUID_INPUT_HATCH_BE =
            registerFluidInputHatchBe();
    public static final Supplier<BlockEntityType<ECOFluidOutputHatchBlockEntity>> SIMPLIFY_FLUID_OUTPUT_HATCH_BE =
            registerFluidOutputHatchBe();
    public static final Supplier<BlockEntityType<ECOMachineInterfaceBlockEntity<cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster>>>
            SIMPLIFY_CRAFTING_INTERFACE_BE = registerCraftingInterfaceBe();
    public static final Supplier<BlockEntityType<ECOMachineCasingBlockEntity<cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster>>>
            SIMPLIFY_CRAFTING_CASING_BE = registerCraftingCasingBe();

    private static Supplier<BlockEntityType<SimplifyStonecuttingAssemblerBlockEntity>> registerStonecuttingAssemblerBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_stonecutting_assembler", () -> BlockEntityType.Builder.of((pos, state) -> new SimplifyStonecuttingAssemblerBlockEntity(SIMPLIFY_STONECUTTING_ASSEMBLER_BE.get(), pos, state), SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.dissociation.MeteoriteDissociatorBlockEntity>>
    registerMeteoriteDissociatorBe() {
        return (Supplier) BLOCK_ENTITIES.register("meteorite_dissociator",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new cn.dancingsnow.neoecoprototype.blockentity.dissociation
                                .MeteoriteDissociatorBlockEntity(METEORITE_DISSOCIATOR_BE.get(), pos, state),
                        METEORITE_DISSOCIATOR_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.music.MusicJukeboxBlockEntity>>
            MUSIC_JUKEBOX_BE = registerMusicJukeboxBe();

    private static Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.music.MusicJukeboxBlockEntity>>
    registerMusicJukeboxBe() {
        return (Supplier) BLOCK_ENTITIES.register("music_jukebox",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new cn.dancingsnow.neoecoprototype.blockentity.music
                                .MusicJukeboxBlockEntity(MUSIC_JUKEBOX_BE.get(), pos, state),
                        MUSIC_JUKEBOX_BLOCK.get()).build(null));
    }

    public static final Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.music.MusicRecorderBlockEntity>>
            MUSIC_RECORDER_BE = registerMusicRecorderBe();

    private static Supplier<BlockEntityType<cn.dancingsnow.neoecoprototype.blockentity.music.MusicRecorderBlockEntity>>
    registerMusicRecorderBe() {
        return (Supplier) BLOCK_ENTITIES.register("music_recorder",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new cn.dancingsnow.neoecoprototype.blockentity.music
                                .MusicRecorderBlockEntity(MUSIC_RECORDER_BE.get(), pos, state),
                        MUSIC_RECORDER_BLOCK.get()).build(null));
    }
     private static Supplier<BlockEntityType<SimplifyPoweredMEInterfaceBlockEntity>> registerPoweredMEInterfaceBe() {
         return (Supplier) BLOCK_ENTITIES.register("simplify_powered_me_interface", () -> BlockEntityType.Builder.of((pos, state) -> new SimplifyPoweredMEInterfaceBlockEntity(SIMPLIFY_POWERED_ME_INTERFACE_BE.get(), pos, state), SIMPLIFY_POWERED_ME_INTERFACE_BLOCK.get()).build(null));
     }

    private static Supplier<BlockEntityType<SimplifyPatternProviderBlockEntity>> registerPatternProviderBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_pattern_provider", () -> BlockEntityType.Builder.of((pos, state) -> new SimplifyPatternProviderBlockEntity(SIMPLIFY_PATTERN_PROVIDER_BE.get(), pos, state), SIMPLIFY_PATTERN_PROVIDER_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOCraftingSystemBlockEntity>> registerCraftingSystemBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_system",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyCraftingSystemBlockEntity(
                                SIMPLIFY_CRAFTING_SYSTEM_BE.get(), pos, state, cn.dancingsnow.neoecoprototype.api.SimplifyCraftingTier.L1),
                        SIMPLIFY_CRAFTING_SYSTEM_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOCraftingPatternBusBlockEntity>> registerCraftingPatternBusBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_pattern_bus",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new cn.dancingsnow.neoecoprototype.blockentity.crafting
                                .SimplifyCraftingPatternBusBlockEntity(
                                SIMPLIFY_CRAFTING_PATTERN_BUS_BE.get(), pos, state),
                        SIMPLIFY_CRAFTING_PATTERN_BUS_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOCraftingWorkerBlockEntity>> registerCraftingWorkerBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_worker",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyCraftingWorkerBlockEntity(
                                SIMPLIFY_CRAFTING_WORKER_BE.get(), pos, state),
                        SIMPLIFY_CRAFTING_WORKER_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOCraftingParallelCoreBlockEntity>> registerCraftingParallelCoreBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_parallel_core",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyCraftingParallelCoreBlockEntity(
                                SIMPLIFY_CRAFTING_PARALLEL_CORE_BE.get(), pos, state, cn.dancingsnow.neoecoprototype.api.SimplifyCraftingTier.L1),
                        SIMPLIFY_CRAFTING_PARALLEL_CORE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOCraftingVentBlockEntity>> registerCraftingVentBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_vent",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyCraftingVentBlockEntity(
                                SIMPLIFY_CRAFTING_VENT_BE.get(), pos, state),
                        SIMPLIFY_CRAFTING_VENT_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOFluidInputHatchBlockEntity>> registerFluidInputHatchBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_fluid_input_hatch",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOFluidInputHatchBlockEntity(
                                SIMPLIFY_FLUID_INPUT_HATCH_BE.get(), pos, state),
                        SIMPLIFY_FLUID_INPUT_HATCH_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOFluidOutputHatchBlockEntity>> registerFluidOutputHatchBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_fluid_output_hatch",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOFluidOutputHatchBlockEntity(
                                SIMPLIFY_FLUID_OUTPUT_HATCH_BE.get(), pos, state),
                        SIMPLIFY_FLUID_OUTPUT_HATCH_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOMachineInterfaceBlockEntity<cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster>>>
            registerCraftingInterfaceBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_interface",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOMachineInterfaceBlockEntity<cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster>(
                                SIMPLIFY_CRAFTING_INTERFACE_BE.get(), pos, state,
                                cn.dancingsnow.neoecoae.multiblock.calculator.NECraftingClusterCalculator::new),
                        SIMPLIFY_CRAFTING_INTERFACE_BLOCK.get(),
                         SIMPLIFY_CRAFTING_NETWORK_INTERFACE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOMachineCasingBlockEntity<cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster>>>
            registerCraftingCasingBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_crafting_casing",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOMachineCasingBlockEntity<cn.dancingsnow.neoecoae.multiblock.cluster.NECraftingCluster>(
                                SIMPLIFY_CRAFTING_CASING_BE.get(), pos, state,
                                cn.dancingsnow.neoecoae.multiblock.calculator.NECraftingClusterCalculator::new),
                        SIMPLIFY_CRAFTING_CASING_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOComputationSystemBlockEntity>> registerComputationSystemBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_system",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationSystemBlockEntity(
                                SIMPLIFY_COMPUTATION_SYSTEM_BE.get(), pos, state, cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1),
                        SIMPLIFY_COMPUTATION_SYSTEM_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<SimplifyComputationDriveBlockEntity>> registerComputationDriveBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_drive",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new SimplifyComputationDriveBlockEntity(
                                SIMPLIFY_COMPUTATION_DRIVE_BE.get(), pos, state),
                        SIMPLIFY_COMPUTATION_DRIVE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOComputationThreadingCoreBlockEntity>> registerEnergizedComputationThreadingCoreBe() {
        return (Supplier) BLOCK_ENTITIES.register("energized_computation_threading_core",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationThreadingCoreBlockEntity(
                                ENERGIZED_COMPUTATION_THREADING_CORE_BE.get(), pos, state,
                                SimplifyTier.L1_ENERGIZED_THREADING),
                        ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOComputationThreadingCoreBlockEntity>> registerComputationThreadingCoreBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_threading_core",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationThreadingCoreBlockEntity(
                                SIMPLIFY_COMPUTATION_THREADING_CORE_BE.get(), pos, state,
                                cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1),
                        SIMPLIFY_COMPUTATION_THREADING_CORE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOComputationParallelCoreBlockEntity>> registerComputationParallelCoreBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_parallel_core",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationParallelCoreBlockEntity(
                                SIMPLIFY_COMPUTATION_PARALLEL_CORE_BE.get(), pos, state,
                                cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1),
                        SIMPLIFY_COMPUTATION_PARALLEL_CORE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOComputationCoolingControllerBlockEntity>> registerComputationCoolingControllerBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_cooling_controller",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationCoolingControllerBlockEntity(
                                SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BE.get(), pos, state,
                                cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1),
                        SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOComputationTransmitterBlockEntity>> registerComputationTransmitterBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_transmitter",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOComputationTransmitterBlockEntity(
                                SIMPLIFY_COMPUTATION_TRANSMITTER_BE.get(), pos, state),
                        SIMPLIFY_COMPUTATION_TRANSMITTER_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOMachineInterfaceBlockEntity<NEComputationCluster>>>
            registerComputationInterfaceBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_interface",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOMachineInterfaceBlockEntity<NEComputationCluster>(
                                SIMPLIFY_COMPUTATION_INTERFACE_BE.get(), pos, state,
                                NEComputationClusterCalculator::new),
                        SIMPLIFY_COMPUTATION_INTERFACE_BLOCK.get(),
                         SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_BLOCK.get()).build(null));
    }

    private static Supplier<BlockEntityType<ECOMachineCasingBlockEntity<NEComputationCluster>>>
            registerComputationCasingBe() {
        return (Supplier) BLOCK_ENTITIES.register("simplify_computation_casing",
                () -> BlockEntityType.Builder.of(
                        (pos, state) -> new ECOMachineCasingBlockEntity<NEComputationCluster>(
                                SIMPLIFY_COMPUTATION_CASING_BE.get(), pos, state,
                                NEComputationClusterCalculator::new),
                        SIMPLIFY_COMPUTATION_CASING_BLOCK.get()).build(null));
    }

    // ============================ Creative tab ============================

    public static final Supplier<CreativeModeTab> SIMPLIFY_TAB =
            CREATIVE_TABS.register("tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.neoecoprototype"))
                    .icon(() -> new ItemStack(SIMPLIFY_STORAGE_CONTROLLER_ITEM.get()))
                    .displayItems((params, output) -> {
                        // --- Storage: hosts and drives --------------------------------------------

                        output.accept(SIMPLIFY_STORAGE_CONTROLLER_ITEM.get());
                        output.accept(SIMPLIFY_DRIVE_ITEM.get());
                        output.accept(EC1_ME_CHEST_ITEM.get());
                        output.accept(ENERGIZED_ME_CHEST_ITEM.get());
                        output.accept(ENERGIZED_CELL_WORKBENCH_ITEM.get());
                        // --- Storage: energy cells --------------------------------------------------

                        output.accept(L1_ENERGY_CELL_ITEM.get());
                        output.accept(SIMPLIFY_ENERGY_CELL_ITEM.get());
                        output.accept(ENERGIZED_ENERGY_CELL_16G_ITEM.get());
                        output.accept(ENERGIZED_ENERGY_CELL_512G_ITEM.get());
                        // --- Storage: casings and parts ---------------------------------------------

                        output.accept(SIMPLIFY_STORAGE_CASING_ITEM.get());
                        output.accept(SIMPLIFY_GREEN_ALUMINUM_CASING_ITEM.get());
                        // The cryotheum ore family ships in the tab as of 2026-12-27 once both 16x16
                        // tiles were final. Neither ore has a survival recipe or default worldgen, so
                        // the tab is how a pack author places or tests them without a command.
                        output.accept(SKY_STONE_CRYOTHEUM_ORE_ITEM.get());
                        output.accept(END_CRYOTHEUM_ORE_ITEM.get());
                        output.accept(SIMPLIFY_STORAGE_INTERFACE_ITEM.get());
                        output.accept(SIMPLIFY_STORAGE_NETWORK_INTERFACE_ITEM.get());
                        output.accept(SIMPLIFY_STORAGE_VENT_ITEM.get());
                        // --- Storage: item cells ----------------------------------------------------

                        output.accept(SIMPLIFY_ITEM_CELL_1K.get());
                        output.accept(SIMPLIFY_ITEM_CELL_16K.get());
                        output.accept(SIMPLIFY_ITEM_CELL_64K.get());
                        output.accept(SIMPLIFY_STORAGE_COMPONENT_1M.get());
                        output.accept(SIMPLIFY_STORAGE_COMPONENT_4M.get());
                        output.accept(CRAFTING_STORAGE_4M_ITEM.get());
                        output.accept(CRAFTING_UNIT_ITEM.get());
                        output.accept(SIMPLIFY_ITEM_CELL_1M.get());
                        output.accept(SIMPLIFY_ITEM_CELL_4M.get());
                        if (SIMPLIFY_SMALL_BULK_CELL != null) {
                            output.accept(SIMPLIFY_SMALL_BULK_CELL.get());
                            output.accept(SIMPLIFY_SMALL_BULK_CELL_EXPANDED.get());
                            output.accept(SIMPLIFY_SMALL_BULK_EXPANSION_CARD.get());
                            output.accept(SIMPLIFY_SMALL_BULK_STORAGE_MATRIX_HOUSING.get());
                            output.accept(SIMPLIFY_SMALL_BULK_FLUID_STORAGE_MATRIX_HOUSING.get());
                            output.accept(SIMPLIFY_SMALL_BULK_CHEMICAL_STORAGE_MATRIX_HOUSING.get());
                            output.accept(SIMPLIFY_SMALL_BULK_FLUID_CELL.get());
                            output.accept(SIMPLIFY_SMALL_BULK_FLUID_CELL_EXPANDED.get());
                        }
                        if (OPTIONAL_SMALL_BULK_CHEMICAL_CELL != null) {
                            output.accept(OPTIONAL_SMALL_BULK_CHEMICAL_CELL.get());
                            output.accept(OPTIONAL_SMALL_BULK_CHEMICAL_CELL_EXPANDED.get());
                        }
                        // --- Storage: fluid cells ---------------------------------------------------

                        output.accept(SIMPLIFY_FLUID_CELL_1K.get());
                        output.accept(SIMPLIFY_FLUID_CELL_16K.get());
                        output.accept(SIMPLIFY_FLUID_CELL_64K.get());
                        output.accept(SIMPLIFY_FLUID_CELL_1M.get());
                        output.accept(SIMPLIFY_FLUID_CELL_4M.get());
                        // --- Storage: chemical / FE / Source cells (optional) -----------------------

                        if (OPTIONAL_CHEMICAL_CELL_1K != null) {
                            output.accept(OPTIONAL_CHEMICAL_CELL_1K.get());
                            output.accept(OPTIONAL_CHEMICAL_CELL_16K.get());
                            output.accept(OPTIONAL_CHEMICAL_CELL_64K.get());
                            output.accept(OPTIONAL_CHEMICAL_CELL_1M.get());
                            output.accept(OPTIONAL_CHEMICAL_CELL_4M.get());
                        }
                        if (OPTIONAL_FE_CELL_1M != null) {
                            output.accept(OPTIONAL_FE_CELL_1K.get());
                            output.accept(OPTIONAL_FE_CELL_1M.get());
                            output.accept(OPTIONAL_FE_CELL_4M.get());
                            output.accept(OPTIONAL_FE_CELL_HOUSING.get());
                        }
                        if (OPTIONAL_SOURCE_CELL_1K != null) {
                            output.accept(OPTIONAL_SOURCE_CELL_HOUSING.get());
                            output.accept(OPTIONAL_SOURCE_CELL_1K.get());
                            output.accept(OPTIONAL_SOURCE_CELL_16K.get());
                            output.accept(OPTIONAL_SOURCE_CELL_64K.get());
                            output.accept(OPTIONAL_SOURCE_CELL_1M.get());
                            output.accept(OPTIONAL_SOURCE_CELL_4M.get());
                            output.accept(OPTIONAL_SOURCE_GROWING_CELL.get());
                        }
                        if (OPTIONAL_BEYOND_STORAGE_CELL != null) {
                            output.accept(OPTIONAL_BEYOND_STORAGE_CELL.get());
                        }
                        // --- Storage: matrix housings -----------------------------------------------

                        output.accept(SIMPLIFY_CHEMICAL_STORAGE_MATRIX_HOUSING.get());
                        output.accept(SIMPLIFY_ITEM_STORAGE_MATRIX_HOUSING.get());
                        output.accept(PIGMEE_STORAGE_MATRIX_HOUSING.get());
                        output.accept(PIGMEE_STORAGE_CELL.get());
                        if (pigmeeCompatLoaded()) {
                            output.accept(PIGMEE_PORTABLE_STORAGE_CELL.get());
                        }
                        output.accept(SIMPLIFY_FLUID_STORAGE_MATRIX_HOUSING.get());
                        if (OPTIONAL_UNIVERSAL_CELL_1K != null) {
                            output.accept(SIMPLIFY_UNIVERSAL_STORAGE_MATRIX_HOUSING.get());
                            output.accept(OPTIONAL_UNIVERSAL_CELL_1K.get());
                            output.accept(OPTIONAL_UNIVERSAL_CELL_1M.get());
                        }
                        if (OPTIONAL_QUANTUM_CELL_1K != null) {
                            output.accept(SIMPLIFY_QUANTUM_STORAGE_MATRIX_HOUSING.get());
                            output.accept(OPTIONAL_QUANTUM_CELL_1K.get());
                            output.accept(OPTIONAL_QUANTUM_CELL_1M.get());
                        }
                        if (OPTIONAL_SPENT_WASTE_CELL_1M != null) {
                            output.accept(SIMPLIFY_SPENT_NUCLEAR_WASTE_STORAGE_MATRIX_HOUSING.get());
                            output.accept(OPTIONAL_SPENT_WASTE_CELL_1K.get());
                            output.accept(OPTIONAL_SPENT_WASTE_CELL_1M.get());
                        }
                        if (OPTIONAL_COMPLEX_UNIVERSAL_CELL_1M != null) {
                            output.accept(SIMPLIFY_COMPLEX_UNIVERSAL_STORAGE_MATRIX_HOUSING.get());
                            output.accept(OPTIONAL_COMPLEX_UNIVERSAL_CELL_1K.get());
                            output.accept(OPTIONAL_COMPLEX_UNIVERSAL_CELL_1M.get());
                        }
                        output.accept(SIMPLIFY_CONCRETE_STORAGE_MATRIX_HOUSING.get());
                        output.accept(SIMPLIFY_CONCRETE_STORAGE_CELL.get());
                        // --- Storage: creative helpers and growing cells ----------------------------

                        // Creative-only helpers: an endless everything-cell, and the pattern generator.
                        // Neither has a survival recipe; they exist so testers can build a crafting
                        // setup without hand-encoding hundreds of patterns.
                        output.accept(ALL_ITEMS_CREATIVE_CELL.get());
                        if (LIGHTNING_SELF_SUPPLY_MATRIX != null) {
                            output.accept(LIGHTNING_SELF_SUPPLY_MATRIX.get());
                        }
                        output.accept(PATTERN_GENERATOR.get());
                        output.accept(SIMPLIFY_SINGULARITY_CELL.get());
                        output.accept(SIMPLIFY_SKY_STONE_DUST_CELL.get());
                        // Crafted in survival on the large integrated working station, but listed here
                        // beside the other endless supply cells so pack authors can grab it directly.
                        output.accept(ECO_INFINITE_CRYOTHEUM_SOLUTION_CELL.get());
                        // --- Computation --------------------------------------------------------------

                        output.accept(SIMPLIFY_COMPUTATION_SYSTEM_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_DRIVE_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_THREADING_CORE_ITEM.get());
                        output.accept(ENERGIZED_COMPUTATION_THREADING_CORE_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_PARALLEL_CORE_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_TRANSMITTER_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_INTERFACE_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_CASING_ITEM.get());
                        output.accept(SIMPLIFY_COMPUTATION_CELL_1M.get());
                        output.accept(ENERGIZED_COMPUTATION_CELL_4M.get());
                        output.accept(ENERGIZED_COMPUTATION_CORE_ITEM.get());
                        // --- Crafting -----------------------------------------------------------------

                        output.accept(SIMPLIFY_CRAFTING_SYSTEM_ITEM.get());
                        output.accept(SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get());
                        output.accept(EC9_ASSEMBLER_ITEM.get());
                        output.accept(PIGMEE_STORAGE_MATRIX_HOUSING.get());
                        output.accept(PIGMEE_STORAGE_CELL.get());
                        if (pigmeeCompatLoaded()) {
                            output.accept(PIGMEE_PORTABLE_STORAGE_CELL.get());
                            output.accept(PIGMEE_ASSEMBLER_ITEM.get());
                        }
                        output.accept(SIMPLIFY_PATTERN_PROVIDER_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_PATTERN_BUS_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_WORKER_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_PARALLEL_CORE_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_VENT_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_INTERFACE_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_NETWORK_INTERFACE_ITEM.get());
                        output.accept(SIMPLIFY_CRAFTING_CASING_ITEM.get());
                        output.accept(SIMPLIFY_FLUID_INPUT_HATCH_ITEM.get());
                        output.accept(SIMPLIFY_FLUID_OUTPUT_HATCH_ITEM.get());
                        // --- Interfaces and parts -----------------------------------------------------

                        output.accept(SIMPLIFY_POWERED_ME_INTERFACE_ITEM.get());
                        output.accept(POWERED_INTERFACE_PART.get());
                        output.accept(SUPERCONDUCTIVE_INTERFACE_ITEM.get());
                        output.accept(SUPERCONDUCTIVE_INTERFACE_PART.get());
                        output.accept(CABLE_PATTERN_PROVIDER_PART.get());
                        // --- Crystal lattices ---------------------------------------------------------

                        output.accept(SIMPLIFY_GREEN_CRYSTAL_MATRIX.get());
                        output.accept(CHARGED_GREEN_CRYSTAL_MATRIX.get());
                        // --- Upgrade cards and migration drives --------------------------------------

                        output.accept(SIMPLIFY_STRUCTURE_EXPANSION_CARD.get());
                        output.accept(AE2_PATTERN_PROVIDER_TO_L1_CARD.get());
                        output.accept(AE2_INTERFACE_TO_L1_POWERED_CARD.get());
                        output.accept(AE2_INTERFACE_TO_L1_SUPERCONDUCTIVE_CARD.get());
                        // This one belongs to eco's machine, not ours: it goes in the large workstation's module
                        // slot. In the tab next to the card above so the two directions of "insert a card" can
                        // be held at once, and it does have a survival recipe.
                        output.accept(PROCESSOR_ASSEMBLY_WORKSTATION_CARD.get());
                        if (ENHANCED_WORKSTATION_CARD != null) {
                            output.accept(ENHANCED_WORKSTATION_CARD.get());
                        }
                        // In the tab so the pour path can be held in hand without first overflowing a bag:
                        // in game the card only ever produces one when the refund genuinely had nowhere to
                        // go, and it never carries a recipe.
                        output.accept(BACKUP_DRIVE.get());
                        // The whole ladder, next to the card it replaces: the four usable disks and the spent
                        // shell, so a tester can hold both ends of a rung at once. The four recipes are the
                        // survival route and a server switch can take them away, so the tab entry stays either
                        // way.
                        output.accept(MIGRATION_DRIVE_1_4.get());
                        output.accept(MIGRATION_DRIVE_4_6.get());
                        output.accept(MIGRATION_DRIVE_6_9.get());
                        output.accept(MIGRATION_DRIVE_CREATIVE.get());
                        output.accept(MIGRATION_DRIVE_EMPTY.get());
                        // --- Wireless and channel modules -------------------------------------------

                        // The wireless family is in the tab as of 2026-11-14 and still has no recipe: a
                        // pack author can place a module and bind links in creative, while what a link should
                        // cost a survival player stays open. Bringing the survival route back is this line
                        // plus data/neoecoprototype/recipe/processor_assembler/wireless_link_card.json - that
                        // recipe block is kept in _removed_sources/.
                        output.accept(SUBSYSTEM_CHANNEL_MODULE_ITEM.get());
                        // The whole tower stays registered for existing structures, but is withheld
                        // from the tab while its modules and recipes are disabled.
                        output.accept(L1_SIGNAL_BOOSTER_CARD.get());
                        output.accept(WIRELESS_LINK_CARD.get());
                        // --- Fumo dolls ---------------------------------------------------------------

                        output.accept(FUMO_DOLL_RELIQWQ_ITEM.get());
                        output.accept(FUMO_DOLL_YANG120_ITEM.get());
                        output.accept(FUMO_DOLL_KOOOKI_ITEM.get());
                        output.accept(FUMO_DOLL_TEDXENON_ITEM.get());
                        output.accept(FUMO_DOLL_YANG120_CPU_ITEM.get());
                        output.accept(FUMO_DOLL_YANG120_GIANT_ITEM.get());
                        // --- Food ----------------------------------------------------------------------

                        output.accept(CRYOTHEUM_ICE_CREAM.get());
                        // The dessert's two world forms: the block it pours into and the bucket that places
                        // it. Both are obtainable on their own, since the block drops itself and the bucket
                        // is what the crafting loop between four bottles and one bucket needs.
                        output.accept(CRYOTHEUM_ICE_CREAM_BLOCK_ITEM.get());
                        output.accept(CRYOTHEUM_ICE_CREAM_BUCKET.get());
                        // --- Grette family ----------------------------------------------------------

                        // Released to the tab on 2026-12-27 once the art was final: the whole crystal
                        // ladder, products first, then the growing rungs down to the four budding rocks.
                        output.accept(GRETTE_CRYSTAL.get());
                        output.accept(GRETTE_CRYSTAL_DUST.get());
                        output.accept(GRETTE_CRYSTAL_BLOCK_ITEM.get());
                        output.accept(GRETTE_CRYSTAL_SLAB_ITEM.get());
                        output.accept(GRETTE_CRYSTAL_STAIRS_ITEM.get());
                        output.accept(GRETTE_CRYSTAL_WALL_ITEM.get());
                        if (GRETTE_FULL_BUILDING_FAMILY) {
                            output.accept(GRETTE_CUT_CRYSTAL_BLOCK_ITEM.get());
                            output.accept(GRETTE_CUT_CRYSTAL_SLAB_ITEM.get());
                            output.accept(GRETTE_CUT_CRYSTAL_STAIRS_ITEM.get());
                            output.accept(GRETTE_CUT_CRYSTAL_WALL_ITEM.get());
                            output.accept(GRETTE_PILLAR_ITEM.get());
                            output.accept(GRETTE_PILLAR_SLAB_ITEM.get());
                            output.accept(GRETTE_PILLAR_STAIRS_ITEM.get());
                            output.accept(GRETTE_PILLAR_WALL_ITEM.get());
                            output.accept(GRETTE_CRYSTAL_BRICKS_ITEM.get());
                            output.accept(GRETTE_CRYSTAL_BRICK_SLAB_ITEM.get());
                            output.accept(GRETTE_CRYSTAL_BRICK_STAIRS_ITEM.get());
                            output.accept(GRETTE_CRYSTAL_BRICK_WALL_ITEM.get());
                            output.accept(GRETTE_CHISELED_CRYSTAL_BLOCK_ITEM.get());
                            output.accept(GRETTE_CHISELED_CRYSTAL_SLAB_ITEM.get());
                            output.accept(GRETTE_CHISELED_CRYSTAL_STAIRS_ITEM.get());
                            output.accept(GRETTE_CHISELED_CRYSTAL_WALL_ITEM.get());
                            output.accept(GRETTE_SMOOTH_CRYSTAL_BLOCK_ITEM.get());
                            output.accept(GRETTE_SMOOTH_CRYSTAL_SLAB_ITEM.get());
                            output.accept(GRETTE_SMOOTH_CRYSTAL_STAIRS_ITEM.get());
                            output.accept(GRETTE_SMOOTH_CRYSTAL_WALL_ITEM.get());
                        }
                        output.accept(SMALL_GRETTE_BUD_ITEM.get());
                        output.accept(MEDIUM_GRETTE_BUD_ITEM.get());
                        output.accept(LARGE_GRETTE_BUD_ITEM.get());
                        output.accept(GRETTE_CLUSTER_ITEM.get());
                        output.accept(FLAWLESS_BUDDING_GRETTE_ITEM.get());
                        output.accept(FLAWED_BUDDING_GRETTE_ITEM.get());
                        output.accept(CHIPPED_BUDDING_GRETTE_ITEM.get());
                        output.accept(DAMAGED_BUDDING_GRETTE_ITEM.get());
                        // --- Aluminum and aluminum-alloy armor --------------------------------------
                        output.accept(ALUMINUM_HELMET.get());
                        output.accept(ALUMINUM_CHESTPLATE.get());
                        output.accept(ALUMINUM_LEGGINGS.get());
                        output.accept(ALUMINUM_BOOTS.get());
                        output.accept(ALUMINUM_ALLOY_HELMET.get());
                        output.accept(ALUMINUM_ALLOY_CHESTPLATE.get());
                        output.accept(ALUMINUM_ALLOY_LEGGINGS.get());
                        output.accept(ALUMINUM_ALLOY_BOOTS.get());
                        // --- Withheld families (registrations stay, tab entries do not) --------------

                        // The music family is registered but withheld: the Data Energistics half it feeds
                        // is unfinished, so the recorder, the jukebox and the blank disc have no tab entry
                        // and no survival recipe this release, and each carries the red not-implemented
                        // line. Registrations, models, loot tables, the client key icon and the whole suite
                        // stay - a world that already has one of these machines still loads and still runs.
                        // Restoring it is these three lines plus the three recipe files.
                        // output.accept(MUSIC_JUKEBOX_ITEM.get());
                        // output.accept(MUSIC_RECORDER_ITEM.get());
                        // output.accept(MUSIC_DATA_DISC_ITEM.get());
                        // The dissociator family is registered but withheld: it has no survival recipe, and
                        // its input block only comes out of the comet - which does generate by default
                        // since 1.5.10, so the withholding here is a tab decision, not a worldgen one.
                        // Keeping the four items out of the tab is the whole hiding - registrations,
                        // models, the dissociation table and the suite all stay, so a world that already
                        // has one still loads and still runs.
                        // The Trinity family is registered but withheld for this release: its four recipes are
                        // out of the jar and it stays out of JEI. Keeping the four items out of the tab is the
                        // player-facing half - registrations, models, loot tables, the structure definition and
                        // the trinity_room suite all stay, so a world that already has one still loads and runs.
                    })
                    .build());

    private ModRegistration() {
    }

    /**
     * The one cast in the file. A bare {@code (AEBaseEntityBlock) block} would surface as a
     * ClassCastException deep inside common setup with no name attached; this names the block and says
     * what it was expected to extend.
     */
    private static AEBaseEntityBlock asEntityBlock(Supplier<? extends Block> block) {
        var value = block.get();
        if (!(value instanceof AEBaseEntityBlock)) {
            throw new IllegalStateException(value + " must extend AEBaseEntityBlock to carry a block entity");
        }
        return (AEBaseEntityBlock) value;
    }

    /**
     * Binds every block to its {@link BlockEntityType} via the AE2 block API.
     * Call once from common setup (all entries are resolvable by then).
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void linkBlockEntityTypes() {
        asEntityBlock(SUBSYSTEM_CHANNEL_MODULE_BLOCK).setBlockEntity(
                WirelessChannelModuleBlockEntity.class, SUBSYSTEM_CHANNEL_MODULE_BE.get(), null, null);
        asEntityBlock(COMMUNICATION_BASE_BLOCK).setBlockEntity(
                CommunicationCoreBlockEntity.class, COMMUNICATION_CORE_BE.get(), null,
                (level, pos, state, blockEntity) -> CommunicationCoreBlockEntity.serverTick(
                        level, pos, state, (CommunicationCoreBlockEntity) blockEntity));
        asEntityBlock(SIMPLIFY_TRINITY_CONTROLLER_BLOCK).setBlockEntity(
                SimplifyTrinityControllerBlockEntity.class, SIMPLIFY_TRINITY_CONTROLLER_BE.get(), null,
                (level, pos, state, blockEntity) -> SimplifyTrinityControllerBlockEntity.tick(
                        level, pos, state, (SimplifyTrinityControllerBlockEntity) blockEntity));
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_TRINITY_CONTROLLER_BE.get(),
                SIMPLIFY_TRINITY_CONTROLLER_ITEM.get().asItem());
        asEntityBlock(SIMPLIFY_TRINITY_STORAGE_MODULE_BLOCK).setBlockEntity(
                SimplifyTrinityStorageModuleBlockEntity.class, SIMPLIFY_TRINITY_STORAGE_MODULE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_TRINITY_COMPUTATION_MODULE_BLOCK).setBlockEntity(
                SimplifyTrinityComputationModuleBlockEntity.class, SIMPLIFY_TRINITY_COMPUTATION_MODULE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_TRINITY_CRAFTING_MODULE_BLOCK).setBlockEntity(
                SimplifyTrinityCraftingModuleBlockEntity.class, SIMPLIFY_TRINITY_CRAFTING_MODULE_BE.get(), null, null);

        asEntityBlock(SIMPLIFY_STORAGE_CONTROLLER_BLOCK).setBlockEntity(
                SimplifyStorageHostBlockEntity.class, SIMPLIFY_STORAGE_CONTROLLER_BE.get(), null,
                (level, pos, state, blockEntity) -> SimplifyStorageHostBlockEntity.tick(
                        level, pos, state, (SimplifyStorageHostBlockEntity) blockEntity));
        asEntityBlock(SIMPLIFY_DRIVE_BLOCK).setBlockEntity(
                SimplifyDriveBlockEntity.class, SIMPLIFY_DRIVE_BE.get(), null, null);
        asEntityBlock(ENERGIZED_ME_CHEST_BLOCK).setBlockEntity(
                cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity.class,
                ENERGIZED_ME_CHEST_BE.get(), null,
                (level, pos, state, blockEntity) ->
                        ((cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity) blockEntity).serverTick());
        asEntityBlock(EC1_ME_CHEST_BLOCK).setBlockEntity(
                cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity.class,
                ENERGIZED_ME_CHEST_BE.get(), null,
                (level, pos, state, blockEntity) ->
                        ((cn.dancingsnow.neoecoprototype.blockentity.storage.EnergizedMEChestBlockEntity) blockEntity).serverTick());
        asEntityBlock(ENERGIZED_CELL_WORKBENCH_BLOCK).setBlockEntity(
                cn.dancingsnow.neoecoprototype.blockentity.storage.SimplifyCellWorkbenchBlockEntity.class,
                ENERGIZED_CELL_WORKBENCH_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_ENERGY_CELL_BLOCK).setBlockEntity(
                SimplifyEnergyCellBlockEntity.class, SIMPLIFY_ENERGY_CELL_BE.get(), null, null);
        asEntityBlock(ENERGIZED_ENERGY_CELL_16G_BLOCK).setBlockEntity(
                EnergizedEnergyCellBlockEntity.class, ENERGIZED_ENERGY_CELL_BE.get(), null, null);
        asEntityBlock(ENERGIZED_ENERGY_CELL_512G_BLOCK).setBlockEntity(
                EnergizedEnergyCellBlockEntity.class, ENERGIZED_ENERGY_CELL_BE.get(), null, null);
        asEntityBlock(L1_ENERGY_CELL_BLOCK).setBlockEntity(
                EnergizedEnergyCellBlockEntity.class, ENERGIZED_ENERGY_CELL_BE.get(), null, null);
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_ENERGY_CELL_BE.get(),
                ENERGIZED_ENERGY_CELL_16G_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_ENERGY_CELL_BE.get(),
                ENERGIZED_ENERGY_CELL_512G_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_ENERGY_CELL_BE.get(),
                L1_ENERGY_CELL_ITEM.get().asItem());
        asEntityBlock(SIMPLIFY_STORAGE_CASING_BLOCK).setBlockEntity(
                SimplifyStorageCasingBlockEntity.class, SIMPLIFY_STORAGE_CASING_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_STORAGE_INTERFACE_BLOCK).setBlockEntity(
                SimplifyStorageInterfaceBlockEntity.class, SIMPLIFY_STORAGE_INTERFACE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_STORAGE_NETWORK_INTERFACE_BLOCK).setBlockEntity(
                 SimplifyStorageInterfaceBlockEntity.class, SIMPLIFY_STORAGE_INTERFACE_BE.get(), null, null);
         asEntityBlock(SIMPLIFY_STORAGE_VENT_BLOCK).setBlockEntity(
                SimplifyStorageVentBlockEntity.class, SIMPLIFY_STORAGE_VENT_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_SYSTEM_BLOCK).setBlockEntity(
                ECOComputationSystemBlockEntity.class, SIMPLIFY_COMPUTATION_SYSTEM_BE.get(), null,
                (level, pos, state, blockEntity) -> ((ECOComputationSystemBlockEntity) blockEntity).tick(level, pos, state));
        asEntityBlock(SIMPLIFY_COMPUTATION_DRIVE_BLOCK).setBlockEntity(
                SimplifyComputationDriveBlockEntity.class, SIMPLIFY_COMPUTATION_DRIVE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_THREADING_CORE_BLOCK).setBlockEntity(
                ECOComputationThreadingCoreBlockEntity.class, SIMPLIFY_COMPUTATION_THREADING_CORE_BE.get(), null, null);
        asEntityBlock(ENERGIZED_COMPUTATION_THREADING_CORE_BLOCK).setBlockEntity(
                ECOComputationThreadingCoreBlockEntity.class, ENERGIZED_COMPUTATION_THREADING_CORE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_PARALLEL_CORE_BLOCK).setBlockEntity(
                ECOComputationParallelCoreBlockEntity.class, SIMPLIFY_COMPUTATION_PARALLEL_CORE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BLOCK).setBlockEntity(
                ECOComputationCoolingControllerBlockEntity.class, SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_TRANSMITTER_BLOCK).setBlockEntity(
                ECOComputationTransmitterBlockEntity.class, SIMPLIFY_COMPUTATION_TRANSMITTER_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_INTERFACE_BLOCK).setBlockEntity(
                ECOMachineInterfaceBlockEntity.class, SIMPLIFY_COMPUTATION_INTERFACE_BE.get(), null, null);
         asEntityBlock(SIMPLIFY_COMPUTATION_NETWORK_INTERFACE_BLOCK).setBlockEntity(
                 ECOMachineInterfaceBlockEntity.class, SIMPLIFY_COMPUTATION_INTERFACE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_COMPUTATION_CASING_BLOCK).setBlockEntity(
                ECOMachineCasingBlockEntity.class, SIMPLIFY_COMPUTATION_CASING_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_STONECUTTING_ASSEMBLER_BLOCK).setBlockEntity(
                SimplifyStonecuttingAssemblerBlockEntity.class, SIMPLIFY_STONECUTTING_ASSEMBLER_BE.get(), null,
                (level, pos, state, blockEntity) -> SimplifyStonecuttingAssemblerBlockEntity.serverTick(
                        level, pos, state, (SimplifyStonecuttingAssemblerBlockEntity) blockEntity));
        asEntityBlock(EC9_ASSEMBLER_BLOCK).setBlockEntity(
                SimplifyStonecuttingAssemblerBlockEntity.class, EC9_ASSEMBLER_BE.get(), null,
                (level, pos, state, blockEntity) -> SimplifyStonecuttingAssemblerBlockEntity.serverTick(
                        level, pos, state, (SimplifyStonecuttingAssemblerBlockEntity) blockEntity));
        if (pigmeeCompatLoaded()) {
            asEntityBlock(PIGMEE_ASSEMBLER_BLOCK).setBlockEntity(
                    SimplifyStonecuttingAssemblerBlockEntity.class, PIGMEE_ASSEMBLER_BE.get(), null,
                    (level, pos, state, blockEntity) -> SimplifyStonecuttingAssemblerBlockEntity.serverTick(
                            level, pos, state, (SimplifyStonecuttingAssemblerBlockEntity) blockEntity));
        }
        ((AEBaseEntityBlock<cn.dancingsnow.neoecoprototype.blockentity.dissociation.MeteoriteDissociatorBlockEntity>)
                METEORITE_DISSOCIATOR_BLOCK.get()).setBlockEntity(
                cn.dancingsnow.neoecoprototype.blockentity.dissociation.MeteoriteDissociatorBlockEntity.class,
                METEORITE_DISSOCIATOR_BE.get(), null,
                cn.dancingsnow.neoecoprototype.blockentity.dissociation.MeteoriteDissociatorBlockEntity::serverTick);
        ((AEBaseEntityBlock<cn.dancingsnow.neoecoprototype.blockentity.music.MusicJukeboxBlockEntity>)
                MUSIC_JUKEBOX_BLOCK.get()).setBlockEntity(
                cn.dancingsnow.neoecoprototype.blockentity.music.MusicJukeboxBlockEntity.class,
                MUSIC_JUKEBOX_BE.get(), null,
                cn.dancingsnow.neoecoprototype.blockentity.music.MusicJukeboxBlockEntity::serverTick);
        ((AEBaseEntityBlock<cn.dancingsnow.neoecoprototype.blockentity.music.MusicRecorderBlockEntity>)
                MUSIC_RECORDER_BLOCK.get()).setBlockEntity(
                cn.dancingsnow.neoecoprototype.blockentity.music.MusicRecorderBlockEntity.class,
                MUSIC_RECORDER_BE.get(), null,
                cn.dancingsnow.neoecoprototype.blockentity.music.MusicRecorderBlockEntity::serverTick);
        asEntityBlock(SIMPLIFY_PATTERN_PROVIDER_BLOCK).setBlockEntity(SimplifyPatternProviderBlockEntity.class, SIMPLIFY_PATTERN_PROVIDER_BE.get(), null, null);
         asEntityBlock(SIMPLIFY_POWERED_ME_INTERFACE_BLOCK).setBlockEntity(SimplifyPoweredMEInterfaceBlockEntity.class, SIMPLIFY_POWERED_ME_INTERFACE_BE.get(), null,
                 (level, pos, state, blockEntity) -> SimplifyPoweredMEInterfaceBlockEntity.serverTick(level, pos, state));
         asEntityBlock(SUPERCONDUCTIVE_INTERFACE_BLOCK).setBlockEntity(SimplifySuperconductiveInterfaceBlockEntity.class, SUPERCONDUCTIVE_INTERFACE_BE.get(), null,
                 (level, pos, state, blockEntity) -> SimplifySuperconductiveInterfaceBlockEntity.serverTick(level, pos, state));
        // The plushie CPU keeps sweeping for creepers on AE2's own block entity, and takes its CPU-list
        // name from the same tick, because the block entity is not ours to give a constructor hook.
        ((AEBaseEntityBlock<CraftingBlockEntity>) FUMO_DOLL_YANG120_CPU_BLOCK.get()).setBlockEntity(
                CraftingBlockEntity.class, FUMO_DOLL_CPU_BE.get(), null, DollCraftingUnitBlock::tick);
        ((AEBaseEntityBlock<CraftingBlockEntity>) CRAFTING_STORAGE_4M_BLOCK.get()).setBlockEntity(
                CraftingBlockEntity.class, CRAFTING_STORAGE_4M_BE.get(), null, null);
        ((AEBaseEntityBlock<CraftingBlockEntity>) CRAFTING_UNIT_BLOCK.get()).setBlockEntity(
                CraftingBlockEntity.class, CRAFTING_UNIT_BE.get(), null, null);
        asEntityBlock(ENERGIZED_COMPUTATION_CORE_BLOCK).setBlockEntity(
                ECOComputationParallelCoreBlockEntity.class, ENERGIZED_COMPUTATION_CORE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_CRAFTING_SYSTEM_BLOCK).setBlockEntity(
                ECOCraftingSystemBlockEntity.class, SIMPLIFY_CRAFTING_SYSTEM_BE.get(), null,
                (level, pos, state, blockEntity) -> ((ECOCraftingSystemBlockEntity) blockEntity).tick(level, pos, state));
        asEntityBlock(SIMPLIFY_CRAFTING_PATTERN_BUS_BLOCK).setBlockEntity(
                ECOCraftingPatternBusBlockEntity.class, SIMPLIFY_CRAFTING_PATTERN_BUS_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_CRAFTING_WORKER_BLOCK).setBlockEntity(
                ECOCraftingWorkerBlockEntity.class, SIMPLIFY_CRAFTING_WORKER_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_CRAFTING_PARALLEL_CORE_BLOCK).setBlockEntity(
                ECOCraftingParallelCoreBlockEntity.class, SIMPLIFY_CRAFTING_PARALLEL_CORE_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_CRAFTING_VENT_BLOCK).setBlockEntity(
                ECOCraftingVentBlockEntity.class, SIMPLIFY_CRAFTING_VENT_BE.get(), null, null);
        asEntityBlock(SIMPLIFY_FLUID_INPUT_HATCH_BLOCK).setBlockEntity(
                ECOFluidInputHatchBlockEntity.class, SIMPLIFY_FLUID_INPUT_HATCH_BE.get(), null,
                (level, pos, state, blockEntity) -> ((ECOFluidInputHatchBlockEntity) blockEntity).tick(level, pos, state));
        asEntityBlock(SIMPLIFY_FLUID_OUTPUT_HATCH_BLOCK).setBlockEntity(
                ECOFluidOutputHatchBlockEntity.class, SIMPLIFY_FLUID_OUTPUT_HATCH_BE.get(), null,
                (level, pos, state, blockEntity) -> ((ECOFluidOutputHatchBlockEntity) blockEntity).tick(level, pos, state));
        asEntityBlock(SIMPLIFY_CRAFTING_INTERFACE_BLOCK).setBlockEntity(
                ECOMachineInterfaceBlockEntity.class, SIMPLIFY_CRAFTING_INTERFACE_BE.get(), null,
                (level, pos, state, blockEntity) -> ((ECOMachineInterfaceBlockEntity<?>) blockEntity).tick());
        asEntityBlock(SIMPLIFY_CRAFTING_NETWORK_INTERFACE_BLOCK).setBlockEntity(
                ECOMachineInterfaceBlockEntity.class, SIMPLIFY_CRAFTING_INTERFACE_BE.get(), null,
                 (level, pos, state, blockEntity) -> ((ECOMachineInterfaceBlockEntity<?>) blockEntity).tick());
        asEntityBlock(SIMPLIFY_CRAFTING_CASING_BLOCK).setBlockEntity(
                ECOMachineCasingBlockEntity.class, SIMPLIFY_CRAFTING_CASING_BE.get(), null, null);

        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_STORAGE_CONTROLLER_BE.get(),
                SIMPLIFY_STORAGE_CONTROLLER_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_DRIVE_BE.get(),
                SIMPLIFY_DRIVE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_ME_CHEST_BE.get(),
                ENERGIZED_ME_CHEST_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_ME_CHEST_BE.get(),
                EC1_ME_CHEST_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_CELL_WORKBENCH_BE.get(),
                ENERGIZED_CELL_WORKBENCH_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_ENERGY_CELL_BE.get(),
                SIMPLIFY_ENERGY_CELL_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_STORAGE_CASING_BE.get(),
                SIMPLIFY_STORAGE_CASING_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_STORAGE_INTERFACE_BE.get(),
                SIMPLIFY_STORAGE_INTERFACE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_STORAGE_INTERFACE_BE.get(),
                 SIMPLIFY_STORAGE_NETWORK_INTERFACE_ITEM.get().asItem());
         AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_STORAGE_VENT_BE.get(),
                SIMPLIFY_STORAGE_VENT_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_SYSTEM_BE.get(),
                SIMPLIFY_COMPUTATION_SYSTEM_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_DRIVE_BE.get(),
                SIMPLIFY_COMPUTATION_DRIVE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_THREADING_CORE_BE.get(),
                SIMPLIFY_COMPUTATION_THREADING_CORE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(ENERGIZED_COMPUTATION_THREADING_CORE_BE.get(),
                ENERGIZED_COMPUTATION_THREADING_CORE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_PARALLEL_CORE_BE.get(),
                SIMPLIFY_COMPUTATION_PARALLEL_CORE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BE.get(),
                SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_TRANSMITTER_BE.get(),
                SIMPLIFY_COMPUTATION_TRANSMITTER_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_INTERFACE_BE.get(),
                SIMPLIFY_COMPUTATION_INTERFACE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_COMPUTATION_CASING_BE.get(),
                SIMPLIFY_COMPUTATION_CASING_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_STONECUTTING_ASSEMBLER_BE.get(), SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(EC9_ASSEMBLER_BE.get(), EC9_ASSEMBLER_ITEM.get().asItem());
        if (pigmeeCompatLoaded()) {
            AEBaseBlockEntity.registerBlockEntityItem(PIGMEE_ASSEMBLER_BE.get(), PIGMEE_ASSEMBLER_ITEM.get().asItem());
        }
        AEBaseBlockEntity.registerBlockEntityItem(METEORITE_DISSOCIATOR_BE.get(),
                METEORITE_DISSOCIATOR_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(MUSIC_JUKEBOX_BE.get(),
                MUSIC_JUKEBOX_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(MUSIC_RECORDER_BE.get(),
                MUSIC_RECORDER_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SUBSYSTEM_CHANNEL_MODULE_BE.get(),
                SUBSYSTEM_CHANNEL_MODULE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(COMMUNICATION_CORE_BE.get(),
                COMMUNICATION_BASE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_PATTERN_PROVIDER_BE.get(), SIMPLIFY_PATTERN_PROVIDER_ITEM.get().asItem());
         AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_POWERED_ME_INTERFACE_BE.get(), SIMPLIFY_POWERED_ME_INTERFACE_ITEM.get().asItem());
         AEBaseBlockEntity.registerBlockEntityItem(SUPERCONDUCTIVE_INTERFACE_BE.get(), SUPERCONDUCTIVE_INTERFACE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_SYSTEM_BE.get(),
                SIMPLIFY_CRAFTING_SYSTEM_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_PATTERN_BUS_BE.get(),
                SIMPLIFY_CRAFTING_PATTERN_BUS_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_WORKER_BE.get(),
                SIMPLIFY_CRAFTING_WORKER_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_PARALLEL_CORE_BE.get(),
                SIMPLIFY_CRAFTING_PARALLEL_CORE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_VENT_BE.get(),
                SIMPLIFY_CRAFTING_VENT_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_FLUID_INPUT_HATCH_BE.get(),
                SIMPLIFY_FLUID_INPUT_HATCH_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_FLUID_OUTPUT_HATCH_BE.get(),
                SIMPLIFY_FLUID_OUTPUT_HATCH_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_INTERFACE_BE.get(),
                SIMPLIFY_CRAFTING_INTERFACE_ITEM.get().asItem());
        AEBaseBlockEntity.registerBlockEntityItem(SIMPLIFY_CRAFTING_CASING_BE.get(),
                SIMPLIFY_CRAFTING_CASING_ITEM.get().asItem());
    }
}
