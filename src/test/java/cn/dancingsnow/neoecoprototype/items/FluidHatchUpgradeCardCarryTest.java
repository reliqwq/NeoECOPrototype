package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import appeng.api.upgrades.IUpgradeInventory;
import cn.dancingsnow.neoecoae.blocks.entity.crafting.ECOFluidInputHatchBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class FluidHatchUpgradeCardCarryTest {

    private static final BlockPos POS = new BlockPos(3, 64, -5);

    @BeforeAll
    static void bootstrapRegistries() {
        net.minecraft.SharedConstants.tryDetectVersion();
        try (var loading = Mockito.mockStatic(net.neoforged.fml.loading.LoadingModList.class)) {
            var mods = Mockito.mock(net.neoforged.fml.loading.LoadingModList.class);
            when(mods.getModFiles()).thenReturn(List.of());
            loading.when(net.neoforged.fml.loading.LoadingModList::get).thenReturn(mods);
            net.minecraft.server.Bootstrap.bootStrap();
        }
    }

    private static ItemStack card() {
        return new ItemStack(Items.AMETHYST_SHARD, 1);
    }

    private record HatchRig(Level level, ECOFluidInputHatchBlockEntity hatch, IUpgradeInventory upgrades,
                            ItemStack[] slots) {
    }

    private static HatchRig hatchWith(ItemStack initial, boolean filterAccepts) {
        Level level = mock(Level.class);
        ECOFluidInputHatchBlockEntity hatch = mock(ECOFluidInputHatchBlockEntity.class);
        IUpgradeInventory upgrades = mock(IUpgradeInventory.class);
        ItemStack[] slots = {initial == null ? ItemStack.EMPTY : initial.copy()};
        when(level.getBlockEntity(POS)).thenReturn(hatch);
        when(hatch.getUpgrades()).thenReturn(upgrades);
        when(upgrades.size()).thenReturn(1);
        when(upgrades.getStackInSlot(anyInt())).thenAnswer(inv -> slots[inv.getArgument(0, Integer.class)].copy());
        Mockito.doAnswer(inv -> {
            slots[inv.getArgument(0, Integer.class)] = inv.getArgument(1, ItemStack.class).copy();
            return null;
        }).when(upgrades).setItemDirect(anyInt(), any());
        when(upgrades.insertItem(anyInt(), any(), anyBoolean())).thenAnswer(inv -> {
            int slot = inv.getArgument(0, Integer.class);
            ItemStack stack = inv.getArgument(1, ItemStack.class);
            if (!filterAccepts || !slots[slot].isEmpty()) {
                return stack.copy();
            }
            slots[slot] = stack.copy();
            return ItemStack.EMPTY;
        });
        return new HatchRig(level, hatch, upgrades, slots);
    }

    @Test
    void carriedContentCopiesCardWithoutClearingWhenRemoveIsFalse() {
        var rig = hatchWith(card(), true);
        List<ItemStack> taken = SimplifyStructureExpansionCardItem.carriedContent(rig.level(), POS, false);
        assertEquals(1, taken.size(), "fluid hatch network pull card must be rescued");
        assertTrue(ItemStack.isSameItemSameComponents(taken.get(0), card()), "rescued stack mismatch");
        assertTrue(ItemStack.isSameItemSameComponents(rig.slots()[0], card()),
                "remove=false must leave old hatch upgrade slot untouched before replacement");
    }

    @Test
    void carriedContentClearsOldHatchSlotWhenRemoveIsTrue() {
        var rig = hatchWith(card(), true);
        List<ItemStack> taken = SimplifyStructureExpansionCardItem.carriedContent(rig.level(), POS, true);
        assertEquals(1, taken.size(), "fluid hatch network pull card must be rescued");
        assertTrue(rig.slots()[0].isEmpty(), "remove=true must clear old hatch upgrade slot so nothing duplicates");
    }

    @Test
    void restoreContentsInstallsCardIntoNewHatchSlot() {
        var rig = hatchWith(null, true);
        List<ItemStack> remaining = SimplifyStructureExpansionCardItem.restoreContents(rig.level(), POS, List.of(card()));
        assertTrue(remaining.isEmpty(), "card placed into new hatch must not be left over");
        assertTrue(ItemStack.isSameItemSameComponents(rig.slots()[0], card()), "new hatch must hold the card");
        verify(rig.upgrades()).insertItem(anyInt(), any(), Mockito.eq(false));
    }

    @Test
    void restoreContentsHandsCardBackWhenNewSlotIsOccupiedOrRefusesIt() {
        var occupied = hatchWith(card(), true);
        ItemStack other = new ItemStack(Items.REDSTONE, 1);
        List<ItemStack> remaining = SimplifyStructureExpansionCardItem.restoreContents(occupied.level(), POS, List.of(other));
        assertEquals(1, remaining.size(), "refused upgrade must be returned as remaining for backup-drive bagging");
        verify(occupied.upgrades(), never()).insertItem(anyInt(), any(), anyBoolean());

        var refused = hatchWith(null, false);
        List<ItemStack> refusedRemaining =
                SimplifyStructureExpansionCardItem.restoreContents(refused.level(), POS, List.of(card()));
        assertEquals(1, refusedRemaining.size(), "filter-refused upgrade must be returned as remaining, not dropped");
        assertTrue(refused.slots()[0].isEmpty(), "refused insert must not mutate the slot");
    }
}
