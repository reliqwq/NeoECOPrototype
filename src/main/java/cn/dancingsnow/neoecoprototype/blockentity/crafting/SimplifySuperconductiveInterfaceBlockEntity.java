package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import appeng.api.networking.energy.IPassiveEnergyGenerator;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.helpers.InterfaceLogic;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import cn.dancingsnow.neoecoprototype.block.crafting.InterfacePreserveDrop;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.integration.ae2.OversizeInterfaceLogic;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Energized superconductive interface: 8192 stock amount per marker, passive rate from server config. */
public class SimplifySuperconductiveInterfaceBlockEntity extends InterfaceBlockEntity
        implements IPassiveEnergyGenerator {
    /** Shipped default only; the live rate comes from the server config on every getRate() call. */
    public static final double GENERATION_RATE = NeoECOPrototypeServerConfig.SUPERCONDUCTIVE_GENERATION_RATE_DEFAULT;

    public static double generationRate() {
        // No upper bound in the spec - a pack can price this however it likes. The floor matters:
        // a negative rate would make AE2 subtract power from the grid instead of generating it.
        return Math.max(0.0D,
                NeoECOPrototypeServerConfig.current(NeoECOPrototypeServerConfig.SUPERCONDUCTIVE_GENERATION_RATE));
    }
    /** Marker slots per side, drawn as two rows of nine with a spare row between the sides. */
    public static final int MARKER_SLOTS = 18;

    private boolean suppressed;

    public SimplifySuperconductiveInterfaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        getMainNode()
                .setIdlePowerUsage(0)
                .addService(IPassiveEnergyGenerator.class, this);
    }

    @Override
    protected InterfaceLogic createLogic() {
        var logic = new InterfaceLogic(getMainNode(), this, getItemFromBlockEntity(), MARKER_SLOTS);
        OversizeInterfaceLogic.install(logic);
        return logic;
    }

    /**
     * A plain break already carries the whole interface state in the block item's
     * BLOCK_ENTITY_DATA (see {@link InterfacePreserveDrop}); popping the slots here as well would
     * scatter a configured interface across the floor. A wrench disassembly keeps AE2's original
     * behaviour and still pops them.
     */
    @Override
    public void addAdditionalDrops(Level level, BlockPos pos, List<ItemStack> drops) {
        if (!InterfacePreserveDrop.disassembling()) {
            return;
        }
        super.addAdditionalDrops(level, pos, drops);
    }

    /** AE2's own interface block entity always returns its ME Interface icon; our back button needs ours. */
    @Override
    public ItemStack getMainMenuIcon() {
        return new ItemStack(ModRegistration.SUPERCONDUCTIVE_INTERFACE_ITEM.get());
    }

    @Override
    public void openMenu(net.minecraft.world.entity.player.Player player, MenuHostLocator locator) {
        MenuOpener.open(ModRegistration.SUPERCONDUCTIVE_INTERFACE_MENU.get(), player, locator);
    }

    @Override
    public void returnToMainMenu(net.minecraft.world.entity.player.Player player, appeng.menu.ISubMenu subMenu) {
        MenuOpener.returnTo(ModRegistration.SUPERCONDUCTIVE_INTERFACE_MENU.get(), player, subMenu.getLocator());
    }

    /** Suppressed or not, this is what the interface would produce: AE2 compares these rates to re-pick
     *  its generator, so answering 0 while suppressed would strand the network on the weaker one. Read
     *  through the config every time (AGENTS §7) - a pack can retune the rate without a restart. */
    @Override
    public double getRate() {
        return generationRate();
    }

    @Override
    public void setSuppressed(boolean suppressed) {
        this.suppressed = suppressed;
    }

    @Override
    public boolean isSuppressed() {
        return suppressed;
    }

    /**
     * FE payout, shared with the powered interface. Only the rate differs; see
     * {@link InterfaceFeOutput} for the sweep, the full-receiver filter and the cross-feed guard.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state) {
        InterfaceFeOutput.serverTick(level, pos, NeoECOPrototypeServerConfig.superconductiveInterfaceFePerTick());
    }
}
