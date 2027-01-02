package cn.dancingsnow.neoecoprototype;

import appeng.api.AECapabilities;
import appeng.api.implementations.blockentities.ICraftingMachine;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.parts.RegisterPartCapabilitiesEvent;
import cn.dancingsnow.neoecoprototype.blockentity.trinity.SimplifyTrinityCraftingModuleBlockEntity;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.part.PoweredInterfacePart;
import cn.dancingsnow.neoecoprototype.part.SimplifyPatternProviderPart;
import cn.dancingsnow.neoecoprototype.part.SuperconductiveInterfacePart;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import cn.dancingsnow.neoecoprototype.integration.beyond.BeyondIntegration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(NeoECOPrototype.MOD_ID)
public class NeoECOPrototype {
    public static final String MOD_ID = "neoecoprototype";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static net.minecraft.resources.ResourceLocation id(String path) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public NeoECOPrototype(IEventBus modBus, ModContainer container) {
        LOGGER.info("Loading {}...", MOD_ID);
        // The fixture Item must exist before the registry freezes, but enableGameTest can also be present
        // in the client run's VM args. The dedicated server flag distinguishes the test server from a client.
        if (Boolean.getBoolean("neoforge.gameTestServer")) {
            cn.dancingsnow.neoecoprototype.gametest.SupplyCellGuardProbe.init(modBus);
        }
        if (ModList.get().isLoaded("neoecoae") && ModList.get().isLoaded("mekanism")
                && ModList.get().isLoaded("useless_stretcher")) {
            cn.dancingsnow.neoecoprototype.integration.mekanism.MilkInfusionCompatibility.register(modBus);
        }
        // AE2's part-model list is write-once: whoever resolves the cable-bus model or handles
        // ModelEvent.RegisterAdditional first closes it, and registerModels throws after that. Mod
        // construction is the one phase where no mod can have baked anything yet, so it cannot be a race -
        // see NeoECOPrototypeClient#registerPartModels for the player-reported startup crash this fixes.
        if (net.neoforged.fml.loading.FMLEnvironment.dist == net.neoforged.api.distmarker.Dist.CLIENT) {
            cn.dancingsnow.neoecoprototype.client.NeoECOPrototypeClient.registerPartModels();
            cn.dancingsnow.neoecoprototype.client.NeoECOPrototypeClient.registerMigrationDriveHighlights();
        }
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, NeoECOPrototypeServerConfig.SPEC);

        // Register blocks / items / block entity types / creative tab.
        // The fluids come first: LiquidBlock is built from the fluid itself, not from a supplier of it.
        ModRegistration.FLUID_TYPES.register(modBus);
        ModRegistration.FLUIDS.register(modBus);
        ModRegistration.BLOCKS.register(modBus);
        ModRegistration.ARMOR_MATERIALS.register(modBus);
        if (ModList.get().isLoaded("mekanism") && ModList.get().isLoaded("appmek")) {
            cn.dancingsnow.neoecoprototype.integration.mekanism.MekanismIntegration.register(ModRegistration.ITEMS);
        }
        if (ModList.get().isLoaded("ae2omnicells")) {
            cn.dancingsnow.neoecoprototype.integration.omni.UniversalIntegration.register(ModRegistration.ITEMS);
        }
        if (ModList.get().isLoaded("beyonddimensions")) {
            BeyondIntegration.register(ModRegistration.ITEMS);
        }
        if (ModList.get().isLoaded("arseng")) {
            cn.dancingsnow.neoecoprototype.integration.arsenergistique.ArsEnergistiqueIntegration
                    .register(ModRegistration.ITEMS);
        }
        if (ModList.get().isLoaded("appflux")) {
            cn.dancingsnow.neoecoprototype.integration.appflux.FeStorageIntegration
                    .register(ModRegistration.ITEMS);
        }
        ModRegistration.ITEMS.register(modBus);
        ModRegistration.BLOCK_ENTITIES.register(modBus);
        // eco does not ask our tier object for the crafting-confirmation badge. Its mixin reports
        // NERegistries.ECO_TIER.getId(cpu.getTier()) - an int - and the client turns that int back into a
        // tier with byId(). A tier that is not in eco's registry therefore comes back as -1, the glyph
        // getter returns null before the interface method is ever reached, and the wordmark keeps showing
        // its "O": that is why implementing IECOTier's new default (eco issue #153) was not enough on its
        // own. Putting ours in the table is what makes the hook reachable. Two facts make this safe rather
        // than a gamble: nothing else in eco's jar reads ECO_TIER (the only consumers are this mixin and
        // LDLib2's accessor wrapper), and the registry is created with sync(true), so server and client
        // agree on the ids the badge round-trips through.
        modBus.addListener((net.neoforged.neoforge.registries.RegisterEvent event) -> {
            if (!event.getRegistryKey().equals(cn.dancingsnow.neoecoae.all.NERegistries.Keys.ECO_TIER)) {
                return;
            }
            int published = 0;
            for (var tier : cn.dancingsnow.neoecoprototype.api.SimplifyTier.values()) {
                event.register(cn.dancingsnow.neoecoae.all.NERegistries.Keys.ECO_TIER,
                        id(tier.name().toLowerCase(java.util.Locale.ROOT)), () -> tier);
                published++;
            }
            for (var tier : cn.dancingsnow.neoecoprototype.api.SimplifyCraftingTier.values()) {
                // Both enums have a constant named L1, and a registry key has to stay unique.
                event.register(cn.dancingsnow.neoecoae.all.NERegistries.Keys.ECO_TIER,
                        id("crafting_" + tier.name().toLowerCase(java.util.Locale.ROOT)), () -> tier);
                published++;
            }
            LOGGER.info("published {} tiers into eco's tier registry so the crafting badge can resolve them",
                    published);
        });
        modBus.addListener((net.neoforged.neoforge.registries.RegisterEvent event) -> {
            if (event.getRegistryKey().equals(net.minecraft.core.registries.Registries.PARTICLE_TYPE)) {
                event.register(net.minecraft.core.registries.Registries.PARTICLE_TYPE,
                        id("migration_spark"),
                        () -> cn.dancingsnow.neoecoprototype.particle.MigrationParticleType.INSTANCE);
            }
        });
        ModRegistration.RECIPE_TYPES.register(modBus);
        ModRegistration.RECIPE_SERIALIZERS.register(modBus);
        ModRegistration.ATTACHMENT_TYPES.register(modBus);
        ModRegistration.FEATURES.register(modBus);
        cn.dancingsnow.neoecoprototype.worldgen.ModWorldgen.STRUCTURE_TYPES.register(modBus);
        cn.dancingsnow.neoecoprototype.worldgen.ModWorldgen.STRUCTURE_PIECES.register(modBus);
        ModRegistration.CREATIVE_TABS.register(modBus);
        ModRegistration.DATA_COMPONENTS.register(modBus);
        ModRegistration.MENU_TYPES.register(modBus);

        // One S2C packet: the expansion card names the coordinate of a foreign block when a click is
        // refused, and this lets the client put a box on that square instead of leaving the player to
        // hunt for it. Registered on both sides; the handler is a client method reached only when a
        // client actually receives the packet.
        modBus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(
                    cn.dancingsnow.neoecoprototype.network.HighlightBlockPayload.TYPE,
                    cn.dancingsnow.neoecoprototype.network.HighlightBlockPayload.STREAM_CODEC,
                    cn.dancingsnow.neoecoprototype.network.HighlightBlockPayload::handle);
            registrar.playToServer(
                    cn.dancingsnow.neoecoprototype.network.WirelessCardModePayload.TYPE,
                    cn.dancingsnow.neoecoprototype.network.WirelessCardModePayload.STREAM_CODEC,
                    cn.dancingsnow.neoecoprototype.network.WirelessCardModePayload::handle);
            registrar.playToServer(
                    cn.dancingsnow.neoecoprototype.network.ImportJeiBookmarksPayload.TYPE,
                    cn.dancingsnow.neoecoprototype.network.ImportJeiBookmarksPayload.STREAM_CODEC,
                    cn.dancingsnow.neoecoprototype.network.ImportJeiBookmarksPayload::handle);
        });

        // eco registers its ECO cell handler during its own construction; since we are a
        // mandatory dependency of nothing, but eco is our mandatory dependency, its
        // constructor runs before ours, so our cells (subclasses of eco's ECOStorageCellItem)
        // are already handled by eco's registered IECOCellHandler.
        modBus.addListener(NeoECOPrototype::commonSetup);
        modBus.addListener(NeoECOPrototype::registerCapabilities);
        modBus.addListener(NeoECOPrototype::registerPartCapabilities);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                cn.dancingsnow.neoecoprototype.recipe.ProcessorAssemblerRecipeReloadListener::onTagsUpdated);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.RegisterCommandsEvent event) ->
                        event.getDispatcher().register(net.minecraft.commands.Commands.literal("neoecoprototype")
                                .then(net.minecraft.commands.Commands.literal("wireless")
                                        .then(net.minecraft.commands.Commands.literal("clear_recent_nodes")
                                                .requires(source -> source.hasPermission(2))
                                                .executes(context -> {
                                                    var source = context.getSource();
                                                    int removed = cn.dancingsnow.neoecoprototype.event.WirelessLinks
                                                            .unlinkMostRecent(source.getLevel(),
                                                                    ModRegistration.WIRELESS_LINKS, 16);
                                                    source.sendSuccess(() -> net.minecraft.network.chat.Component
                                                            .translatable("commands.neoecoprototype.wireless"
                                                                    + ".clear_recent_nodes", removed), true);
                                                    return removed;
                                                })))));
        // The C1 host parks measured blockstate bits in a static table keyed by dimension, so the entries
        // outlive an integrated server unless something clears them -- and one client process can open
        // several saves in a row.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.server.ServerStoppingEvent event) -> {
                        cn.dancingsnow.neoecoprototype.block.computation
                                .SimplifyComputationSystemBlock.clearPendingShapes();
                        cn.dancingsnow.neoecoprototype.items.MigrationManager.clearSessions();
                });
        // eco drops its replacement reservations per level on unload. Our session table now follows
        // the same shape, so a migration in a level that went away must not keep a live reference.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.level.LevelEvent.Unload event) -> {
                    if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        cn.dancingsnow.neoecoprototype.items.MigrationManager.discard(serverLevel);
                    }
                });
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
                    if (event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                        cn.dancingsnow.neoecoprototype.items.MigrationManager.tick(serverLevel);
                    }
                });
        // One refill clock for every mounted lightning matrix. The active set is weak, so unmounted cells
        // leave it on their own; without ae2lt the set stays empty and this listener is a no-op.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> {
                    cn.dancingsnow.neoecoprototype.items.LightningSelfSupplyCells.onServerTick();
                    cn.dancingsnow.neoecoprototype.items.SingularityCellHandler.onServerTick();
                });
        // A wireless link joins two devices that belong to other mods, so there is no hook inside them to
        // rebuild it from: the probe measured a pairing that survived a reload while nothing ever put the
        // edge back. This pass is that rebuild, and it only walks the links the dimension signed up for -
        // every hundred ticks, which is why it can be that leisurely.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.tick.LevelTickEvent.Post event) -> {
                    // Both callees refuse a client level, so this handler has nothing to ask on one - and a
                    // client that joined a server without this addon cannot ask anyway (see current()).
                    if (event.getLevel().isClientSide()) {
                        return;
                    }
                    if (!cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig
                            .current(cn.dancingsnow.neoecoprototype.config
                                    .NeoECOPrototypeServerConfig.WIRELESS_LINKS)) {
                        return;
                    }
                    cn.dancingsnow.neoecoprototype.event.WirelessLinks.processAutoConnect(
                            event.getLevel(), ModRegistration.WIRELESS_LINKS);
                    cn.dancingsnow.neoecoprototype.event.WirelessLinks.sweep(
                            event.getLevel(), ModRegistration.WIRELESS_LINKS);
                });
        // The event that actually matters is a chunk waking up next to a link. ChunkEvent.Load still fires
        // before AE2 has built the endpoint's node (that happens on the block entity's first tick), so what
        // this really buys is the short burst of follow-up passes it arms - the link comes back in under a
        // second instead of on the next slow sweep.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.level.ChunkEvent.Load event) -> {
                    // getLevel() is a @Nullable LevelAccessor on this event, and a client chunk load has no
                    // business here.
                    net.minecraft.world.level.LevelAccessor loadedLevel = event.getLevel();
                    if (loadedLevel == null || loadedLevel.isClientSide()) {
                        return;
                    }
                    if (!cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig
                            .current(cn.dancingsnow.neoecoprototype.config
                                    .NeoECOPrototypeServerConfig.WIRELESS_LINKS)) {
                        return;
                    }
                    cn.dancingsnow.neoecoprototype.event.WirelessLinks.wakeChunk(
                            loadedLevel, ModRegistration.WIRELESS_LINKS,
                            event.getChunk().getPos().x, event.getChunk().getPos().z);
                });
        // A broken endpoint has to lose its pairing at the moment of the break: a later pass can only ask
        // whether some device stands on that square, and a player who replaces the machine answers yes, so
        // the new device would inherit the link of the one that left. Measured firing point on 21.1.251:
        // ServerPlayerGameMode#destroyBlock -> CommonHooks#fireBlockBreak, which is how both the survival
        // and the instant-break paths leave the block, so this is not survival-only. Reads nothing but the
        // position it is handed and runs on the main thread, per AGENTS section 6. Deliberately not gated on
        // the switch: a pairing recorded while the feature was on must stop claiming a coordinate once the
        // machine is gone, even if the switch is off now. Non-player removal (explosion, piston, setBlock)
        // leaves the square empty first, which is the case the slow sweep already detects correctly.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) -> cn.dancingsnow.neoecoprototype.event
                        .WirelessLinks.noteBlockBroken(event.getLevel(),
                                ModRegistration.WIRELESS_LINKS, event.getPos()));
        // The meteorite core carries its own cold: players inside 3 blocks freeze outright, and water
        // around it turns to ice that a torch cannot melt. Read from the player's position each tick,
        // with no cached core coordinates or level-keyed static state.
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                cn.dancingsnow.neoecoprototype.event.MeteoriteColdField::onPlayerTick);
    }

    /**
     * Exposes the cable-mounted provider's return inventory. AE2 posts this event from its own
     * capability hook and builds one shared lookup out of every registration, so the host type is
     * already there and only our part class has to be described. Its javadoc promises a walk up the
     * class hierarchy, but the lookup is by exact class, so inheriting {@code PatternProviderPart}
     * does not inherit the capability.
     *
     * <p>The same exact-class rule bites the two cable interfaces. AE2 registers its own
     * {@code InterfacePart} for {@code GENERIC_INTERNAL_INV} and {@code ME_STORAGE}, which is what a
     * neighbouring interface or storage bus reads when two networks meet through an interface. Our
     * parts inherit the logic but not the registration, so without these four lines they generate
     * power and hold markers while staying invisible as the subnet interface from the other side.
     */
    private static void registerPartCapabilities(final RegisterPartCapabilitiesEvent event) {
        event.register(AECapabilities.GENERIC_INTERNAL_INV,
                (part, side) -> part.getLogic().getReturnInv(),
                SimplifyPatternProviderPart.class);
        event.register(AECapabilities.GENERIC_INTERNAL_INV,
                (part, side) -> part.getInterfaceLogic().getStorage(),
                PoweredInterfacePart.class);
        event.register(AECapabilities.ME_STORAGE,
                (part, side) -> part.getInterfaceLogic().getInventory(),
                PoweredInterfacePart.class);
        event.register(AECapabilities.GENERIC_INTERNAL_INV,
                (part, side) -> part.getInterfaceLogic().getStorage(),
                SuperconductiveInterfacePart.class);
        event.register(AECapabilities.ME_STORAGE,
                (part, side) -> part.getInterfaceLogic().getInventory(),
                SuperconductiveInterfacePart.class);
    }

    private static void registerCapabilities(final RegisterCapabilitiesEvent event) {
        // NeoForge's own item fluid handler is hung on `getClass() == BucketItem.class` exactly - it walks
        // BuiltInRegistries.ITEM and skips anything else (CapabilityHooks.registerFallbackVanillaProviders,
        // 21.1.251) - so the dissolution bath's plain `new BucketItem(...)` is covered and a subclass is not.
        // That is how the dessert's bucket came back from a 1000 mB draw reporting no fluid at all: the class
        // change alone did not fix it, and the measured red is pinned by
        // everyBucketItemWeRegisterCarriesItsFluid.
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new net.neoforged.neoforge.fluids.capability.wrappers.FluidBucketWrapper(stack),
                ModRegistration.CRYOTHEUM_ICE_CREAM_BUCKET.get());
        // The powder snow bucket needs the same explicit call: SolidBucketItem is a BlockItem, so the
        // exact-class fallback above never sees it and it would otherwise report no fluid at all.
        event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, context) -> new cn.dancingsnow.neoecoprototype.items.PowderSnowBucketFluidHandler(
                        stack, ModRegistration.POWDER_SNOW_FLUID::get),
                net.minecraft.world.item.Items.POWDER_SNOW_BUCKET);
        // Trinity's crafting module must accept products back from the machines it feeds,
        // otherwise a crafting job can push ingredients out but never recover its output.
        event.registerBlock(Capabilities.ItemHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> blockEntity
                        instanceof SimplifyTrinityCraftingModuleBlockEntity module
                        ? module.getReturnHandler() : null,
                ModRegistration.SIMPLIFY_TRINITY_CRAFTING_MODULE_BLOCK.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_TRINITY_CONTROLLER_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_TRINITY_STORAGE_MODULE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_TRINITY_COMPUTATION_MODULE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_TRINITY_CRAFTING_MODULE_BE.get());
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE,
                ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_BE.get(),
                (blockEntity, side) -> (ICraftingMachine) blockEntity);
        event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE,
                ModRegistration.EC9_ASSEMBLER_BE.get(),
                (blockEntity, side) -> (ICraftingMachine) blockEntity);
        if (ModRegistration.pigmeeCompatLoaded()) {
            event.registerBlockEntity(AECapabilities.CRAFTING_MACHINE,
                    ModRegistration.PIGMEE_ASSEMBLER_BE.get(),
                    (blockEntity, side) -> (ICraftingMachine) blockEntity);
        }
        // AE2 registers the node-host block capability for its own block entity types only. A machine we
        // leave out of this list is invisible from the outside, so a cable placed against an already
        // standing machine finds nothing and never joins its grid.
        registerNodeHost(event, ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_BE.get());
        registerNodeHost(event, ModRegistration.EC9_ASSEMBLER_BE.get());
        if (ModRegistration.pigmeeCompatLoaded()) {
            registerNodeHost(event, ModRegistration.PIGMEE_ASSEMBLER_BE.get());
        }
        // The assembler can only eject a finished product into a neighbour that answers
        // Capabilities.ItemHandler.BLOCK, and AE2 never registers that capability directly for its
        // provider: it exposes the return inventory as GENERIC_INTERNAL_INV and lets its own
        // lowest-priority hook wrap every such block into an item (and fluid) handler. Registering
        // the inner capability is therefore the only way to reuse that adapter; a hand-written item
        // handler would have to reimplement the insert-while-injecting guard as well.
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV,
                ModRegistration.SIMPLIFY_PATTERN_PROVIDER_BE.get(),
                (blockEntity, side) -> blockEntity.getLogic().getReturnInv());
        registerNodeHost(event, ModRegistration.SIMPLIFY_PATTERN_PROVIDER_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_POWERED_ME_INTERFACE_BE.get());
        registerNodeHost(event, ModRegistration.SUPERCONDUCTIVE_INTERFACE_BE.get());
        registerNodeHost(event, ModRegistration.CRAFTING_STORAGE_4M_BE.get());
        registerNodeHost(event, ModRegistration.CRAFTING_UNIT_BE.get());
        // The 4M crafting storage uses AE2's CraftingBlockEntity as-is, so the CPU calculator accepts it;
        // AE2 only registers that class's own block types for the node-host capability, so ours needs it.
        registerNodeHost(event, ModRegistration.SIMPLIFY_STORAGE_CONTROLLER_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_DRIVE_BE.get());
        registerNodeHost(event, ModRegistration.ENERGIZED_ME_CHEST_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_ENERGY_CELL_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_STORAGE_CASING_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_STORAGE_INTERFACE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_STORAGE_VENT_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_SYSTEM_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_DRIVE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_THREADING_CORE_BE.get());
        registerNodeHost(event, ModRegistration.ENERGIZED_COMPUTATION_THREADING_CORE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_PARALLEL_CORE_BE.get());
        registerNodeHost(event, ModRegistration.ENERGIZED_COMPUTATION_CORE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_COOLING_CONTROLLER_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_TRANSMITTER_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_INTERFACE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_COMPUTATION_CASING_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_SYSTEM_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_PATTERN_BUS_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_WORKER_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_PARALLEL_CORE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_VENT_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_FLUID_INPUT_HATCH_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_FLUID_OUTPUT_HATCH_BE.get());
        // Read through eco's accessor, not the field. 21.2.11 re-typed the input hatch's tank from
        // FluidTank to util.LongFluidTank, and a getfield eats the exact descriptor, so the released 1.4.2
        // threw NoSuchFieldError on 21.2.11 from these two lines without a single source change of ours.
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                ModRegistration.SIMPLIFY_FLUID_INPUT_HATCH_BE.get(),
                (blockEntity, side) -> blockEntity.getFluidTankHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                ModRegistration.SIMPLIFY_FLUID_OUTPUT_HATCH_BE.get(),
                (blockEntity, side) -> blockEntity.getFluidTankHandler());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_INTERFACE_BE.get());
        registerNodeHost(event, ModRegistration.SIMPLIFY_CRAFTING_CASING_BE.get());
        // The dissociator must be in this list too, or a cable placed against a machine that was already
        // standing finds no node host and the grid never sees it.
        registerNodeHost(event, ModRegistration.METEORITE_DISSOCIATOR_BE.get());
        // Same rule for the two batteries, and it is the whole point of them: AE2's neighbour discovery asks
        // the block entity for this capability (GridHelper.getNodeHost), and AE2 only registers it for the
        // block entity types in its own registry. Without this line each battery sits alone in its own grid
        // of one node and no controller ever adds its buffer.
        registerNodeHost(event, ModRegistration.ENERGIZED_ENERGY_CELL_BE.get());
        // Same rule again, and the plushie CPU is the newest proof of it: AE2 asks the neighbour's block
        // entity for this capability, and AE2 only posts it for the block entity types in its own registry,
        // so an unlisted type sits alone in a grid of one node however correctly its faces are exposed.
        registerNodeHost(event, ModRegistration.FUMO_DOLL_CPU_BE.get());
        // The jukebox pays the grid through its node too; without this line it sits alone in a grid of one
        // node and the music it plays reaches no store at all.
        registerNodeHost(event, ModRegistration.MUSIC_JUKEBOX_BE.get());
        registerNodeHost(event, ModRegistration.SUBSYSTEM_CHANNEL_MODULE_BE.get());
        // Same rule, third verse: the communication core's base carries the tower's node, and AE2
        // only posts the capability for types in its own registry - without this line the card can
        // never mark the tower at all, however correctly its faces are exposed.
        registerNodeHost(event, ModRegistration.COMMUNICATION_CORE_BE.get());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,
                ModRegistration.METEORITE_DISSOCIATOR_BE.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage(side));
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK,
                ModRegistration.ENERGIZED_ME_CHEST_BE.get(),
                (blockEntity, side) -> blockEntity.getEnergyStorage(side));
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                ModRegistration.METEORITE_DISSOCIATOR_BE.get(),
                (blockEntity, side) -> blockEntity.getFluidInterface(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                ModRegistration.METEORITE_DISSOCIATOR_BE.get(),
                (blockEntity, side) -> blockEntity.getItemInterface(side));
        // A Mekanism transporter asks Capabilities.ItemHandler.BLOCK and references nothing in appeng, so
        // it can only reach an interface through AE2's generic-adapter hook - which wraps whichever blocks
        // answer GENERIC_INTERNAL_INV, keyed on the block entity type. Both of our interfaces carry their
        // own type, so until this pair is posted a pipe standing next to one finds nothing at all.
        registerInterface(event, ModRegistration.SIMPLIFY_POWERED_ME_INTERFACE_BE.get());
        registerInterface(event, ModRegistration.SUPERCONDUCTIVE_INTERFACE_BE.get());
        // The F1 smart pattern bus holds its patterns in its own slots, and a player asked that pipes be
        // able to move them. eco publishes no pipe face for its own bus - read off 21.2.9, no class there
        // touches GENERIC_INTERNAL_INV and NEBlockEntityEntry posts only the node host - but its block
        // entity does carry a public item handler over those slots, and the inventory under it already has
        // eco's own AEEncodedPatternFilter set on it. That filter is what makes handing it out safe: a
        // pipe can move patterns and nothing else.
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                ModRegistration.SIMPLIFY_CRAFTING_PATTERN_BUS_BE.get(),
                (blockEntity, unused) -> blockEntity.itemHandler);
    }

    /**
     * The same two values AE2 posts for its own interface ({@code InitCapabilityProviders.initInterface}),
     * for a block entity type of ours: the interface buffer as the generic internal inventory, which is
     * what an outside pipe pushes into and pulls back out of, and the network side as {@code ME_STORAGE}.
     */
    private static <T extends appeng.blockentity.misc.InterfaceBlockEntity> void registerInterface(
            RegisterCapabilitiesEvent event,
            net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        event.registerBlockEntity(AECapabilities.GENERIC_INTERNAL_INV, type,
                (blockEntity, unused) -> blockEntity.getInterfaceLogic().getStorage());
        event.registerBlockEntity(AECapabilities.ME_STORAGE, type,
                (blockEntity, unused) -> blockEntity.getInterfaceLogic().getInventory());
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> void registerNodeHost(
            RegisterCapabilitiesEvent event,
            net.minecraft.world.level.block.entity.BlockEntityType<T> type) {
        event.registerBlockEntity(
                AECapabilities.IN_WORLD_GRID_NODE_HOST,
                type,
                (blockEntity, unused) -> (IInWorldGridNodeHost) blockEntity);
    }

    private static boolean isOurBlock(net.minecraft.world.level.block.state.BlockState state) {
        var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return key != null && MOD_ID.equals(key.getNamespace());
    }

    private static void commonSetup(final FMLCommonSetupEvent event) {
        // Bind each block to its BlockEntityType (AE2's AEBaseEntityBlock#setBlockEntity).
        ModRegistration.linkBlockEntityTypes();
        // Our storage cell items accept the same three upgrade cards eco registers for its own cells
        // (OptionalCellUpgrades: fuzzy / inverter / void, one each, grouped under "Storage Cells").
        // Without this the paged cell config's upgrade strip accepts nothing and lists nothing - AE2's
        // Upgrades registry is keyed per Item instance, and ours are distinct from eco's.
        event.enqueueWork(() -> {
            java.util.List<net.minecraft.world.item.Item> cells = java.util.List.of(
                    ModRegistration.SIMPLIFY_ITEM_CELL_1K.get(),
                    ModRegistration.SIMPLIFY_ITEM_CELL_16K.get(),
                    ModRegistration.SIMPLIFY_ITEM_CELL_64K.get(),
                    ModRegistration.SIMPLIFY_ITEM_CELL_1M.get(),
                    ModRegistration.SIMPLIFY_ITEM_CELL_4M.get(),
                    ModRegistration.SIMPLIFY_FLUID_CELL_1K.get(),
                    ModRegistration.SIMPLIFY_FLUID_CELL_16K.get(),
                    ModRegistration.SIMPLIFY_FLUID_CELL_64K.get(),
                    ModRegistration.SIMPLIFY_FLUID_CELL_1M.get(),
                    ModRegistration.SIMPLIFY_FLUID_CELL_4M.get(),
                    ModRegistration.PIGMEE_STORAGE_CELL.get());
            for (var cell : cells) {
                appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.FUZZY_CARD.get(),
                        cell, 1, appeng.core.localization.GuiText.StorageCells.getTranslationKey());
                appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.INVERTER_CARD.get(),
                        cell, 1, appeng.core.localization.GuiText.StorageCells.getTranslationKey());
                appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.VOID_CARD.get(),
                        cell, 1, appeng.core.localization.GuiText.StorageCells.getTranslationKey());
            }
        });
        // The L1 definitions are deliberately NOT touched here. Reading NEMultiBlocks.DEFINITIONS runs
        // eco's class initialiser, which reads NEConfig values that its server config has not filled in
        // yet, and that leaves eco's own L4-L9 definitions with a build range of 1 .. -4 - their host UI
        // then throws IllegalArgumentException: 1 > -4 the moment a player opens it. Both recipe viewers
        // get our structures from our own plugins instead (NeoECOPrototypeJeiPlugin and
        // NeoECOPrototypeEmiPlugin), which never touches that list.
        // eco 21.2.1 routes a structure check to the calculator of the controller it finds in the range
        // (NEComputationClusterCalculator#controllerCalculator), so naming L1 geometry against the host's
        // block entity type covers every member block of the machine. This replaces the mixin that built a
        // throwaway calculator on every check - including for eco's own L2-L4 machines.
        cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity.registerCalculatorFactory(
                ModRegistration.SIMPLIFY_COMPUTATION_SYSTEM_BE.get(),
                cn.dancingsnow.neoecoprototype.multiblock.calculator.SimplifyComputationClusterCalculator::new);
        // Same on the crafting side: NECraftingClusterCalculator has the same controllerCalculator
        // routing, so naming the addon calculator against the F1 host covers the whole machine.
        cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity.registerCalculatorFactory(
                ModRegistration.SIMPLIFY_CRAFTING_SYSTEM_BE.get(),
                cn.dancingsnow.neoecoprototype.multiblock.calculator.SimplifyCraftingClusterCalculator::new);
        // The C1 frame's block entity type is eco's own ECOComputationSystemBlockEntity, and since 21.2.10 that
        // class asks ECOMultiblockDefinitions.resolve, which consults registered providers before its tier
        // hook and before the caller's own supplier. Answering here is what the HEAD injection on that class
        // used to do; the condition is the same one - only the L1 tier constant, not the three member tiers.
        cn.dancingsnow.neoecoae.api.multiblock.ECOMultiblockDefinitions.register(id("l1_computation_definition"),
                100,
                context -> context.tier() == cn.dancingsnow.neoecoprototype.api.SimplifyTier.L1
                        && context.kind() == cn.dancingsnow.neoecoae.api.multiblock.ECOMachineKind.COMPUTATION
                        ? cn.dancingsnow.neoecoprototype.multiblock.definition.SimplifyComputationDefinition.L1
                        : null);
        // eco sizes every networked block entity's idle draw through ECOPowerProfiles.resolve, which asks its
        // providers before falling back to the caller's base number, and NEBlockEntity#onReady always finishes
        // with a COMPONENT pass-through. Answering that for our namespace is what this mod's onReady injection
        // used to do, and it is the only shape that covers our machines: the sweep `addonMachineIdlePowerInventory`
        // reports 20 of 32 block entities with tier=null, so IECOTier#getComponentIdlePower - the hook eco added
        // for exactly this request - never sees them. The role stays pinned to COMPONENT so the controller and
        // member callers keep the numbers they set for themselves.
        cn.dancingsnow.neoecoae.api.power.ECOPowerProfiles.register(id("addon_component_idle_power"), 100,
                context -> context.role() == cn.dancingsnow.neoecoae.api.power.ECOPowerRole.COMPONENT
                        && isOurBlock(context.state())
                        ? cn.dancingsnow.neoecoprototype.api.SimplifyPowerProfile.L1.baseComponentIdlePower()
                        : null);
        // eco's large workstation takes its recipe families from two public addon registries, both of them
        // revision-checked inside the recipe cache, so registering here - after registries are frozen, before
        // any level loads recipes - is the same window the three registrations above use.
        cn.dancingsnow.neoecoprototype.registration.ProcessorAssemblyWorkstationSupport.register();
        cn.dancingsnow.neoecoprototype.registration.EnhancedWorkstationSupport.register();
        // AE2 only lets a card into a machine when the card is associated with that machine's item,
        // and the machine tooltip is generated from the same association. The slot count mirrors the
        // inherited molecular assembler, which allows five cards.
        var assembler = ModRegistration.SIMPLIFY_STONECUTTING_ASSEMBLER_ITEM.get();
        appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.SPEED_CARD.asItem(), assembler, 5);
        appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.ENERGY_CARD.asItem(), assembler, 5);
        var ec9 = ModRegistration.EC9_ASSEMBLER_ITEM.get();
        appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.SPEED_CARD.asItem(), ec9, 6);
        appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.ENERGY_CARD.asItem(), ec9, 5);
        // ECO registers the network pull card against its own INPUT_HATCH only. Our fluid input hatch is
        // a different BlockItem even though its block entity is ECO's, so AE2's upgrade table has no row
        // for ours: the card cannot be installed, hasNetworkPullCard() stays false, and the ME-side
        // sync in tick() never runs. Register the same single slot against our item to close that gap.
        appeng.api.upgrades.Upgrades.add(
                cn.dancingsnow.neoecoae.all.NEItems.NETWORK_PULL_CARD.asItem(),
                ModRegistration.SIMPLIFY_FLUID_INPUT_HATCH_ITEM.get(), 1);
        var interfaceGroup = appeng.core.localization.GuiText.Interface.getTranslationKey();
        var poweredInterfaceBlock = ModRegistration.SIMPLIFY_POWERED_ME_INTERFACE_ITEM.get();
        var poweredInterfacePart = ModRegistration.POWERED_INTERFACE_PART.get();
        var superconductiveInterfaceBlock = ModRegistration.SUPERCONDUCTIVE_INTERFACE_ITEM.get();
        var superconductiveInterfacePart = ModRegistration.SUPERCONDUCTIVE_INTERFACE_PART.get();
        for (var item : java.util.List.of(poweredInterfaceBlock, poweredInterfacePart,
                superconductiveInterfaceBlock, superconductiveInterfacePart)) {
            appeng.api.upgrades.Upgrades.add(
                    appeng.core.definitions.AEItems.CRAFTING_CARD.asItem(), item, 1, interfaceGroup);
            appeng.api.upgrades.Upgrades.add(
                    appeng.core.definitions.AEItems.FUZZY_CARD.asItem(), item, 1, interfaceGroup);
        }
        // AppliedFlux's induction card ("lets an AE device receive power") is mixed into AE2's own
        // InterfaceLogic and PatternProviderLogic, and our machines use those classes rather than
        // subclasses of them, so only the allowance was missing. One card per machine, like appflux
        // asks for on AE2's own four.
        if (ModList.get().isLoaded("appflux")) {
            cn.dancingsnow.neoecoprototype.integration.appflux.FeStorageIntegration.registerUpgradeCards();
        }
        // Curios' head accessory slot (its Chinese name is 「首饰」): the six dolls register as a curio there
        // and the head-slot tag carries them; a curio contributes no attribute modifiers, so a doll worn
        // that way grants the same effects without the armour. All of it lives behind this check, so
        // without Curios the dolls stay helmet-only.
        if (ModList.get().isLoaded("curios")) {
            cn.dancingsnow.neoecoprototype.integration.curios.CuriosDollSupport.register();
        }
        // AE2 的卡↔元件关联表决定：卡片 tooltip 的"可用于"清单、元件工作台升级槽放行
        // （查无登记即拒绝，界面标红"与单元格不兼容"）。按命名空间扫描以同时覆盖
        // KubeJS 脚本创建的矩阵；getConfigInventory 返回 null 的固定无限源没有分区，
        // 跳过（其 isEditable=false，工作台本就拒收）。这里认 AE2 的 ICellWorkbenchItem
        // 而不是 eco 的 IBasicECOCellItem：Omni Cells 那一族只 implements eco 的
        // IECOStorageCellItem，真正带分区表与升级槽的是基类 AEUniversalCellItem ——
        // 按旧口径扫时整族被 continue 掉，元件工作台里反向/模糊两格永远是红的。
        // 关联带同一分组翻译键，卡片清单里我们的几十个矩阵合并为一行"L1 存储元件"，
        // 与 AE2/eco 的分组展示一致。
        //
        // 溢出销毁卡对普通矩阵开放，但小宗那六只不收：它们的类型上限只有 3（扩容后 10），
        // 误插一张就会在超类型时静默吞掉玩家已经存进去的货，而普通盘至少有足够的类型
        // 空间让玩家先看见"满了"。按 id 前缀排除而不是按类，因为化学品那只住在
        // integration/mekanism 里，核心层不能为了一个 instanceof 去解析可选 mod 的类。
        var storageCellGroup = "gui.neoecoprototype.l1_storage_cells";
        var smallBulkPrefix = "simplify_small_bulk_";
        for (var entry : net.minecraft.core.registries.BuiltInRegistries.ITEM.entrySet()) {
            var item = entry.getValue();
            var namespace = entry.getKey().location().getNamespace();
            boolean ourNamespace = namespace.equals(MOD_ID) || namespace.equals("kubejs");
            if (!ourNamespace
                    || !(item instanceof appeng.api.storage.cells.ICellWorkbenchItem cell)
                    || cell.getConfigInventory(net.minecraft.world.item.ItemStack.EMPTY) == null) {
                continue;
            }
            appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.FUZZY_CARD.asItem(), item, 1, storageCellGroup);
            appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.INVERTER_CARD.asItem(), item, 1, storageCellGroup);
            if (!entry.getKey().location().getPath().startsWith(smallBulkPrefix)) {
                appeng.api.upgrades.Upgrades.add(appeng.core.definitions.AEItems.VOID_CARD.asItem(), item, 1, storageCellGroup);
            }
        }
        // eco's storage hosts enumerate neoecoae:cell_type, so a failed cross-mod registration would
        // silently hide our matrices' rows on eco's own storage systems.
        if (ModList.get().isLoaded("ae2omnicells")) {
            event.enqueueWork(() -> LOGGER.debug("universal cell type registry id = {}",
                    cn.dancingsnow.neoecoae.all.NERegistries.CELL_TYPE.getId(
                            cn.dancingsnow.neoecoprototype.integration.omni.SimplifyUniversalStorageCellItem
                                    .getUniversalCellType())));
        }
        // The infinite concrete matrix is vanilla-only, so its handler needs no mod check.
        event.enqueueWork(
                cn.dancingsnow.neoecoprototype.items.InfiniteConcreteCellHandler::register);
        // Creative-only everything-cell: it only reacts to its own item, and its key list is read lazily
        // on first use, so no mod check or extra ordering is involved.
        event.enqueueWork(
                cn.dancingsnow.neoecoprototype.items.AllItemsCreativeCellHandler::register);
        // Same for the singularity cell: AE2's own singularity is the only thing it ever holds.
        event.enqueueWork(
                cn.dancingsnow.neoecoprototype.items.SingularityCellHandler::register);
        // KubeJS custom infinite matrices: the handler only reacts to
        // CustomInfiniteCellItem instances, which exist only when scripts created them.
        event.enqueueWork(
                cn.dancingsnow.neoecoprototype.items.CustomInfiniteCellHandler::register);
        // The pigmee matrix is the one ECO cell allowed into AE2's native drive: it opts out of
        // eco's INativeMEStorageRestrictedItem filter and this handler bridges its ECO cell engine
        // into AE2's StorageCells registry. All other ECO / L1 matrices stay restricted.
        event.enqueueWork(
                cn.dancingsnow.neoecoprototype.items.PigmeeNativeDriveCellHandler::register);
        // The pigmee portable matrix is the same stack in two worlds: AE2's portable-cell menu opens
        // it in hand, and this handler lets eco drives mount it as a 1K item matrix.
        event.enqueueWork(
                cn.dancingsnow.neoecoprototype.items.PigmeePortableEcoCellHandler::register);
        if (ModList.get().isLoaded("beyonddimensions")) {
            // Hand eco's cell registry a handler for the network-bound cell.
            event.enqueueWork(BeyondIntegration::registerCellHandler);
        }
        // Last work item of startup: after this nothing may join the matrix table. KubeJS' own dynamic
        // lifecycle has already had its say, which is what the registry's javadoc waits for.
        event.enqueueWork(cn.dancingsnow.neoecoprototype.api.StorageMatrixRegistry::freeze);
    }
}

