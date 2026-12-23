package cn.dancingsnow.neoecoprototype.menu;

import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.implementations.UpgradeableMenu;
import appeng.menu.interfaces.IProgressProvider;
import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyStonecuttingAssemblerBlockEntity;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;

/**
 * The assembler's menu: upgrade column and progress bar from AE2's standard toolkit, the nine grid slots
 * as a read-only preview of what the active job is consuming (the machine has no crafting grid to fill),
 * and the output slot showing the stack waiting to eject.
 */
public class ProcessorAssemblerMenu extends UpgradeableMenu<SimplifyStonecuttingAssemblerBlockEntity>
        implements IProgressProvider {
    private static final int PREVIEW_SLOTS = 9;

    public static MenuType<ProcessorAssemblerMenu> buildType() {
        return MenuTypeBuilder
                .create((id, inv, host) -> new ProcessorAssemblerMenu(id, inv, host),
                        SimplifyStonecuttingAssemblerBlockEntity.class)
                .withMenuTitle(host -> host.getBlockState().getBlock().getName())
                .buildUnregistered(NeoECOPrototype.id("processor_assembler"));
    }

    public static MenuType<ProcessorAssemblerMenu> type() {
        return ModRegistration.PROCESSOR_ASSEMBLER_MENU.get();
    }

    private final SimplifyStonecuttingAssemblerBlockEntity assembler;
    @GuiSync(2)
    private int craftProgress;

    public ProcessorAssemblerMenu(int id, Inventory inv, SimplifyStonecuttingAssemblerBlockEntity host) {
        super(type(), id, inv, host);
        assembler = host;
    }

    @Override
    protected void setupConfig() {
        super.setupConfig();
        // setupConfig runs from the super constructor, before this.assembler is assigned.
        var host = (SimplifyStonecuttingAssemblerBlockEntity) getHost();
        var inventory = host.getInternalInventory();
        // The grid is a real input inventory: the player drops materials in and the machine matches them
        // against a recipe on its own. A plain AppEngSlot writes through to the slot's inventory and lets
        // the player take leftovers back, which is exactly the hand-fed behaviour wanted here.
        for (int slot = 0; slot < PREVIEW_SLOTS; slot++) {
            addSlot(new appeng.menu.slot.AppEngSlot(inventory, slot), SlotSemantics.MACHINE_CRAFTING_GRID);
        }
        addSlot(new AssemblerOutputSlot(host, inventory, PREVIEW_SLOTS), SlotSemantics.MACHINE_OUTPUT);
    }

    @Override
    public void broadcastChanges() {
        craftProgress = assembler.getCraftingProgress();
        super.broadcastChanges();
    }

    @Override
    public int getCurrentProgress() {
        return craftProgress;
    }

    @Override
    public int getMaxProgress() {
        return 100;
    }
}
