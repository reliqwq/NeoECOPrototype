package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.dancingsnow.neoecoae.multiblock.placement.WorldPlannedBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

final class MovedBlockRefundTest {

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

    private static Level levelWith(Block... standing) {
        Level level = mock(Level.class);
        for (int i = 0; i < standing.length; i++) {
            when(level.getBlockState(new BlockPos(i, 64, 0)))
                    .thenReturn(standing[i].defaultBlockState());
        }
        return level;
    }

    private static List<WorldPlannedBlock> entries(int count) {
        List<WorldPlannedBlock> out = new java.util.ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(new WorldPlannedBlock(new BlockPos(i, 64, 0), Blocks.STONE.defaultBlockState(),
                    new ItemStack(Blocks.STONE.asItem())));
        }
        return out;
    }

    private static int countItem(List<ItemStack> stacks, Block block) {
        int n = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(block.asItem())) {
                n += stack.getCount();
            }
        }
        return n;
    }

    @Test
    void energizedCoreIsReturnedEvenWhenBlockRefundSwitchIsOff() {
        var core = Blocks.EMERALD_BLOCK;
        var level = levelWith(core, Blocks.IRON_BLOCK, Blocks.IRON_BLOCK);
        List<ItemStack> refunds = SimplifyStructureExpansionCardItem.movedBlockRefunds(
                level, entries(3), false, core);
        assertEquals(1, countItem(refunds, core), "energized core must be refunded with switch off");
        assertEquals(1, refunds.size(), "other kit blocks must not be refunded when switch is off");
    }

    @Test
    void switchOnReturnsShellBlocksAndCoreOnlyOnce() {
        var core = Blocks.EMERALD_BLOCK;
        var level = levelWith(core, Blocks.IRON_BLOCK);
        List<ItemStack> refunds = SimplifyStructureExpansionCardItem.movedBlockRefunds(
                level, entries(2), true, core);
        assertEquals(1, countItem(refunds, core), "core must not be duplicated when switch is on");
        assertEquals(1, countItem(refunds, Blocks.IRON_BLOCK), "shell block refund missing when switch on");
    }

    @Test
    void threeArgOverloadWiresRegistrationCoreIntoFourArgHelper() throws Exception {
        byte[] bytes = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(
                System.getProperty("expansionCard.classes", "build/classes/java/main"),
                "cn/dancingsnow/neoecoprototype/items/SimplifyStructureExpansionCardItem.class"));
        var node = new org.objectweb.asm.tree.ClassNode();
        new org.objectweb.asm.ClassReader(bytes).accept(node, 0);
        var m = node.methods.stream().filter(x -> "movedBlockRefunds".equals(x.name)
                && x.desc.endsWith(";Z)Ljava/util/List;")).findFirst().orElseThrow();
        boolean readsCore = false;
        boolean callsFourArg = false;
        for (var insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof org.objectweb.asm.tree.FieldInsnNode field
                    && field.name.equals("ENERGIZED_COMPUTATION_CORE_BLOCK")) {
                readsCore = true;
            }
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode call
                    && call.name.equals("movedBlockRefunds") && call.desc.endsWith("Lnet/minecraft/world/level/block/Block;)Ljava/util/List;")) {
                callsFourArg = true;
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(readsCore && callsFourArg,
                "3-arg refund helper must read ENERGIZED_COMPUTATION_CORE_BLOCK into 4-arg helper");
    }
}
