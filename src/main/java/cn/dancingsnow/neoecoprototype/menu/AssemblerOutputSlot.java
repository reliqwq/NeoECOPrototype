package cn.dancingsnow.neoecoprototype.menu;

import appeng.api.inventories.InternalInventory;
import appeng.menu.slot.OutputSlot;
import cn.dancingsnow.neoecoprototype.blockentity.crafting.SimplifyStonecuttingAssemblerBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Shows the in-flight result without letting the player extract that preview. */
public final class AssemblerOutputSlot extends OutputSlot {
    private final SimplifyStonecuttingAssemblerBlockEntity assembler;

    public AssemblerOutputSlot(SimplifyStonecuttingAssemblerBlockEntity assembler,
            InternalInventory inventory, int slot) {
        super(inventory, slot, null);
        this.assembler = assembler;
    }

    @Override
    public ItemStack getItem() {
        ItemStack stored = super.getItem();
        if (!stored.isEmpty()) return stored;
        ItemStack preview = assembler.getAnimationDisplay();
        return preview.isEmpty() ? ItemStack.EMPTY : preview;
    }

    @Override
    public boolean mayPickup(Player player) {
        return !super.getItem().isEmpty() && super.mayPickup(player);
    }

    @Override
    public ItemStack remove(int amount) {
        return super.getItem().isEmpty() ? ItemStack.EMPTY : super.remove(amount);
    }

    @Override
    public void set(ItemStack stack) {
    }

    @Override
    public void initialize(ItemStack stack) {
    }
}
