package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

final class ManualAssemblerBatchTest {

    @org.junit.jupiter.api.BeforeAll
    static void bootstrapRegistries() {
        net.minecraft.SharedConstants.tryDetectVersion();
        try (var loading = org.mockito.Mockito.mockStatic(net.neoforged.fml.loading.LoadingModList.class)) {
            var mods = org.mockito.Mockito.mock(net.neoforged.fml.loading.LoadingModList.class);
            org.mockito.Mockito.when(mods.getModFiles()).thenReturn(java.util.List.of());
            loading.when(net.neoforged.fml.loading.LoadingModList::get).thenReturn(mods);
            net.minecraft.server.Bootstrap.bootStrap();
        }
    }

    private static net.minecraft.world.item.ItemStack[] stacks(int... counts) {
        var arr = new net.minecraft.world.item.ItemStack[counts.length];
        for (int i = 0; i < counts.length; i++) {
            arr[i] = counts[i] > 0
                    ? new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.REDSTONE, counts[i])
                    : net.minecraft.world.item.ItemStack.EMPTY;
        }
        return arr;
    }

    private static int[] counts(net.minecraft.world.item.ItemStack[] stacks) {
        int[] out = new int[stacks.length];
        for (int i = 0; i < stacks.length; i++) out[i] = stacks[i].getCount();
        return out;
    }

    @Test
    void l1TakesUpToFourCompleteSetsPerManualBatch() {
        org.junit.jupiter.api.Assertions.assertEquals(4,
                SimplifyStonecuttingAssemblerBlockEntity.L1_MAX_RUNS_PER_CYCLE, "base L1 parallelism must be 4");
        var held = stacks(64, 10, 64, 0, 64);
        assertEquals(4L, SimplifyStonecuttingAssemblerBlockEntity.consumeManualBatch(
                held, SimplifyStonecuttingAssemblerBlockEntity.L1_MAX_RUNS_PER_CYCLE));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{60, 6, 60, 0, 60}, counts(held));

        var shortSlot = stacks(64, 2, 64);
        assertEquals(2L, SimplifyStonecuttingAssemblerBlockEntity.consumeManualBatch(
                shortSlot, SimplifyStonecuttingAssemblerBlockEntity.L1_MAX_RUNS_PER_CYCLE));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{62, 0, 62}, counts(shortSlot));
    }

    @Test
    void l1PatternCapIsFourAndIgnoresEc9ConfigCap() {
        var family = SimplifyStonecuttingAssemblerBlockEntity.Family.L1;
        var ec9 = SimplifyStonecuttingAssemblerBlockEntity.Family.EC9;
        for (long runs = 1; runs <= 4; runs++) {
            org.junit.jupiter.api.Assertions.assertTrue(
                    SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(runs, family, 1),
                    "L1 must accept " + runs + " runs regardless of EC9 cap");
        }
        org.junit.jupiter.api.Assertions.assertFalse(
                SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(5, family, 64),
                "L1 must refuse 5 runs even when EC9 cap is higher");
        org.junit.jupiter.api.Assertions.assertFalse(
                SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(0, family, 64));
        org.junit.jupiter.api.Assertions.assertTrue(
                SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(4, ec9, 4));
        org.junit.jupiter.api.Assertions.assertFalse(
                SimplifyStonecuttingAssemblerBlockEntity.isBatchWithinCap(5, ec9, 4));
    }

    @Test
    void ec9RunsEveryCompleteSetInOneBatchAndLeavesUnevenRemainderInPlace() {
        var held = stacks(64, 10, 64);
        assertEquals(10L, SimplifyStonecuttingAssemblerBlockEntity.consumeManualBatch(held, 64));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{54, 0, 54}, counts(held));

        assertEquals(54L, SimplifyStonecuttingAssemblerBlockEntity.consumeManualBatch(held, 64));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[3], counts(held));
    }

    @Test
    void ec9FullStacksRunOneFullGroupOf64() {
        var held = stacks(64, 64, 64);
        assertEquals(64L, SimplifyStonecuttingAssemblerBlockEntity.consumeManualBatch(held, 64));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[3], counts(held));
    }

    @Test
    void ec9BatchIsCappedByConfiguredMaxRuns() {
        var held = stacks(64, 64, 32);
        assertEquals(16L, SimplifyStonecuttingAssemblerBlockEntity.consumeManualBatch(held, 16));
        org.junit.jupiter.api.Assertions.assertArrayEquals(new int[]{48, 48, 16}, counts(held));
    }

    @Test
    void manualJobStartsWithTheConsumedRunCount() throws Exception {
        byte[] bytecode = Files.readAllBytes(Path.of(
                System.getProperty("manualAssembler.classes", "build/classes/java/main"),
                "cn/dancingsnow/neoecoprototype/blockentity/crafting/"
                        + "SimplifyStonecuttingAssemblerBlockEntity.class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        var method = node.methods.stream().filter(m -> "tryStartManualJob".equals(m.name))
                .findFirst().orElseThrow(() -> new AssertionError("tryStartManualJob is gone"));
        boolean callsHelper = false;
        boolean passesRunsToJob = false;
        boolean readsCapFresh = false;
        for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call) {
                if (call.name.equals("consumeManualBatch")) callsHelper = true;
                if (call.name.equals("processorAssemblerMaxRunsPerCycle")) readsCapFresh = true;
                if (call.name.equals("<init>") && call.desc.contains("ProcessorAssemblerRecipe;J)V")
                        && call.owner.endsWith("SimplifyAssemblerJob")) {
                    passesRunsToJob = true;
                }
            }
        }
        var canRun = node.methods.stream().filter(m -> "canRun".equals(m.name)).findFirst()
                .orElseThrow(() -> new AssertionError("canRun is gone"));
        boolean checksCapHelper = false;
        for (var insn = canRun.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof MethodInsnNode call && call.name.equals("isBatchWithinCap")) {
                checksCapHelper = true;
            }
        }
        org.junit.jupiter.api.Assertions.assertTrue(checksCapHelper, "pattern intake must check isBatchWithinCap");
        org.junit.jupiter.api.Assertions.assertTrue(callsHelper, "manual start must consume via consumeManualBatch");
        org.junit.jupiter.api.Assertions.assertTrue(readsCapFresh, "max runs cap must be read from config each start");
        org.junit.jupiter.api.Assertions.assertTrue(passesRunsToJob, "job must carry the consumed run count");
    }
}
