package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import appeng.api.networking.energy.IPassiveEnergyGenerator;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.helpers.InterfaceLogic;
import appeng.menu.MenuOpener;
import appeng.menu.locator.MenuHostLocator;
import cn.dancingsnow.neoecoprototype.block.crafting.InterfacePreserveDrop;
import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** AE2 interface logic plus a passive network power source, priced from server config. */
public class SimplifyPoweredMEInterfaceBlockEntity extends InterfaceBlockEntity
        implements IPassiveEnergyGenerator {
    /** Shipped default only; the live rate comes from the server config on every getRate() call. */
    public static final double GENERATION_RATE = NeoECOPrototypeServerConfig.POWERED_INTERFACE_GENERATION_RATE_DEFAULT;

    public static double generationRate() {
        // No upper bound in the spec; a negative value would make AE2 draw power, so floor it at zero.
        return Math.max(0.0D,
                NeoECOPrototypeServerConfig.current(NeoECOPrototypeServerConfig.POWERED_INTERFACE_GENERATION_RATE));
    }
    /**
     * Marker slots per side (config and storage), which {@code l1_powered_me_interface.png} draws as two
     * rows of nine per side with a spare row between the sides for the second group of amount buttons.
     * The GUI guard reads this instead of carrying its own copy of the number.
     */
    public static final int MARKER_SLOTS = 18;

    private boolean suppressed;

    public SimplifyPoweredMEInterfaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        getMainNode()
                .setIdlePowerUsage(0)
                .addService(IPassiveEnergyGenerator.class, this);
    }

    @Override
    protected InterfaceLogic createLogic() {
        return new InterfaceLogic(getMainNode(), this, getItemFromBlockEntity(), MARKER_SLOTS);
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
        return new ItemStack(ModRegistration.SIMPLIFY_POWERED_ME_INTERFACE_ITEM.get());
    }

    @Override
    public void openMenu(net.minecraft.world.entity.player.Player player, MenuHostLocator locator) {
        MenuOpener.open(ModRegistration.L1_POWERED_INTERFACE_MENU.get(), player, locator);
    }

    @Override
    public void returnToMainMenu(net.minecraft.world.entity.player.Player player, appeng.menu.ISubMenu subMenu) {
        MenuOpener.returnTo(ModRegistration.L1_POWERED_INTERFACE_MENU.get(), player, subMenu.getLocator());
    }

    /** Suppressed or not, this is what the interface would produce: AE2 compares these rates to re-pick
     *  its generator, so answering 0 while suppressed would strand the network on the weaker one. */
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
     * FE payout, shared with the superconductive interface. Only the rate differs; the sweep, the
     * full-receiver filter and the two-interface cross-feed guard all live in {@link InterfaceFeOutput}.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state) {
        InterfaceFeOutput.serverTick(level, pos, NeoECOPrototypeServerConfig.poweredInterfaceFePerTick());
    }
}

