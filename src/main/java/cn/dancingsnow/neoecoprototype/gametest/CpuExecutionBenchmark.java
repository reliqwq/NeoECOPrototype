package cn.dancingsnow.neoecoprototype.gametest;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGrid;
import appeng.me.helpers.IGridConnectedBlockEntity;
import appeng.api.networking.crafting.ICraftingLink;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingProvider;
import appeng.api.networking.crafting.ICraftingRequester;
import appeng.api.networking.security.IActionHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.blockentity.crafting.CraftingBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.me.cluster.implementations.CraftingCPUCluster;
import appeng.me.service.CraftingService;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Standalone throughput benchmark for the addon's crafting CPU. Not a correctness test: it drives
 * {@code CraftingCpuLogic.executeCrafting} directly with a self-feeding pattern, so no assembler,
 * pattern provider block or recipe chain is involved - only the per-op cost inside AE2's CPU loop.
 *
 * <p>The pattern takes one cobblestone and returns one cobblestone. A no-op crafting provider accepts
 * every push, so the CPU's internal inventory recycles the same stack for the whole run. The plan
 * declares {@value #STEPS} pattern executions, mirroring the 9:1 compression chain in the KubeJS
 * perf probe (9+81+729+6561+59049 = 66429).
 *
 * <p>Timing wraps contiguous {@code executeCrafting} calls only, excluding setup. Results go to the
 * server log under {@code [cpu-bench]}; nothing is asserted, so callers can run this outside the
 * correctness suite.
 */
public final class CpuExecutionBenchmark {
    /** Executions of the self-feeding pattern, mirroring the KubeJS perf-probe chain. */
    public static final int STEPS = 66429;

    private CpuExecutionBenchmark() {
    }

    /** Runs the benchmark against a freshly formed plushie CPU (120 co-processors). */
    public static void runPlushie(GameTestHelper helper, Consumer<String> onResult) {
        var pos = new BlockPos(2, 3, 2);
        helper.setBlock(pos.below(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(pos.east(), AEBlocks.ME_CHEST.block());
        helper.setBlock(pos, ModRegistration.FUMO_DOLL_YANG120_CPU_BLOCK.get());
        measureWhenFormed(helper, pos, "plushie-120", onResult);
    }

    /** Runs the same load against a plain vanilla AE2 CPU for a control group. */
    public static void runVanilla(GameTestHelper helper, Consumer<String> onResult) {
        var pos = new BlockPos(2, 3, 2);
        helper.setBlock(pos.below(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        helper.setBlock(pos.east(), AEBlocks.ME_CHEST.block());
        helper.setBlock(pos, AEBlocks.CRAFTING_STORAGE_256K.block());
        measureWhenFormed(helper, pos, "vanilla-1", onResult);
    }

    private static void measureWhenFormed(GameTestHelper helper, BlockPos pos, String label,
                                          Consumer<String> onResult) {
        // AE2 forms clusters asynchronously on the server tick, so poll across delays rather than spin.
        helper.runAfterDelay(10, () -> pollFormation(helper, pos, label, onResult, 0));
    }

    private static void pollFormation(GameTestHelper helper, BlockPos pos, String label,
                                      Consumer<String> onResult, int attempts) {
        var be = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (be instanceof CraftingBlockEntity craft && craft.isFormed()
                && be instanceof IGridConnectedBlockEntity connected) {
            IGrid grid = connected.getGridNode() == null ? null : connected.getGridNode().getGrid();
            CraftingCPUCluster cluster = grid == null ? null : onlyCluster(grid);
            if (grid != null && cluster != null) {
                onResult.accept(timeExecution(helper, grid, cluster, label));
                helper.setBlock(helper.absolutePos(pos), Blocks.AIR);
                helper.setBlock(helper.absolutePos(pos.below()), Blocks.AIR);
                helper.setBlock(helper.absolutePos(pos.east()), Blocks.AIR);
                return;
            }
        }
        if (attempts >= 30) {
            onResult.accept("[cpu-bench] " + label + " CPU never formed");
            return;
        }
        helper.runAfterDelay(5, () -> pollFormation(helper, pos, label, onResult, attempts + 1));
    }

    private static CraftingCPUCluster onlyCluster(IGrid grid) {
        var cpus = grid.getCraftingService().getCpus();
        if (cpus.size() != 1) return null;
        for (var cpu : cpus) {
            if (cpu instanceof CraftingCPUCluster cluster) return cluster;
        }
        return null;
    }

    private static String timeExecution(GameTestHelper helper, IGrid grid, CraftingCPUCluster cluster,
                                        String label) {
        var pattern = selfFeedingPattern(helper);
        var plan = fixedPlan(pattern);
        var logic = cluster.craftingLogic;
        // The provider puts the pattern's output straight back into the CPU inventory, so the loop
        // always has the next cobble to consume - a real self-feeding cycle with no assembler.
        var provider = new RecyclingCraftingProvider(pattern, logic.getInventory());
        var service = (CraftingService) grid.getCraftingService();
        service.addGlobalCraftingProvider(provider);

        // Seed the CPU's own inventory directly. The plan reports no usedItems so trySubmitJob's
        // grid-side extraction is a no-op; executeCrafting then reads from this inventory, and the
        // recycling provider puts each consumed cobble back, so the loop is self-sustaining.
        var source = cluster.getSrc();
        logic.getInventory().insert(AEItemKey.of(Items.COBBLESTONE), STEPS, Actionable.MODULATE);

        var submitted = logic.trySubmitJob(grid, plan, source, new NoOpRequester(cluster.getNode()));
        if (!submitted.successful()) {
            service.removeGlobalCraftingProvider(provider);
            return "[cpu-bench] " + label + " submission failed: " + submitted.errorCode();
        }

        // One op per call makes the loop count equal the op count, so ns/call is ns/op.
        long start = System.nanoTime();
        int calls = 0;
        while (logic.hasJob() && calls < STEPS * 2) {
            logic.executeCrafting(1, service, grid.getEnergyService(), helper.getLevel());
            calls++;
        }
        long elapsed = System.nanoTime() - start;

        service.removeGlobalCraftingProvider(provider);
        double nsPerOp = calls == 0 ? Double.NaN : (double) elapsed / calls;
        return String.format(
                "[cpu-bench] %s coProcessors=%d calls=%d elapsed_ms=%.2f ns_per_op=%.1f",
                label, cluster.getCoProcessors(), calls, elapsed / 1_000_000.0, nsPerOp);
    }

    private static IPatternDetails selfFeedingPattern(GameTestHelper helper) {
        var cobble = AEItemKey.of(Items.COBBLESTONE);
        var encoded = PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(cobble, 1)),
                List.of(new GenericStack(cobble, 1)));
        var details = PatternDetailsHelper.decodePattern(encoded, helper.getLevel());
        if (details == null) throw new IllegalStateException("self-feeding pattern did not decode");
        return details;
    }

    private static ICraftingPlan fixedPlan(IPatternDetails pattern) {
        var cobble = AEItemKey.of(Items.COBBLESTONE);
        var used = new KeyCounter();
        used.add(cobble, STEPS);
        var emitted = new KeyCounter();
        emitted.add(cobble, STEPS);
        return new ICraftingPlan() {
            @Override public GenericStack finalOutput() { return new GenericStack(cobble, STEPS); }
            @Override public long bytes() { return STEPS; }
            @Override public boolean simulation() { return false; }
            @Override public boolean multiplePaths() { return false; }
            @Override public KeyCounter usedItems() { return new KeyCounter(); }
            @Override public KeyCounter emittedItems() { return emitted; }
            @Override public KeyCounter missingItems() { return new KeyCounter(); }
            @Override public Map<IPatternDetails, Long> patternTimes() {
                return Map.of(pattern, (long) STEPS);
            }
        };
    }

    private static final class RecyclingCraftingProvider implements ICraftingProvider {
        private final IPatternDetails pattern;
        private final appeng.crafting.inv.ListCraftingInventory inventory;

        private RecyclingCraftingProvider(IPatternDetails pattern,
                                          appeng.crafting.inv.ListCraftingInventory inventory) {
            this.pattern = pattern;
            this.inventory = inventory;
        }

        @Override public List<IPatternDetails> getAvailablePatterns() { return List.of(pattern); }

        @Override
        public boolean pushPattern(IPatternDetails details, KeyCounter[] inputs) {
            // inputs[0] holds what the pattern consumed; put it straight back so the CPU can run again.
            if (inputs.length > 0 && inputs[0] != null) {
                for (var entry : inputs[0]) {
                    inventory.insert(entry.getKey(), entry.getLongValue(), Actionable.MODULATE);
                }
            }
            return true;
        }

        @Override public boolean isBusy() { return false; }
    }

    private static final class NoOpRequester implements ICraftingRequester, IActionHost {
        private final appeng.api.networking.IGridNode node;

        private NoOpRequester(appeng.api.networking.IGridNode node) {
            this.node = node;
        }

        @Override public ImmutableSet<ICraftingLink> getRequestedJobs() { return ImmutableSet.of(); }
        @Override public long insertCraftedItems(ICraftingLink link, AEKey key, long amount, Actionable mode) {
            return 0;
        }
        @Override public void jobStateChange(ICraftingLink link) { }
        // AE2's CraftingLinkNexus.isDead() dereferences getActionableNode().getGrid() on the next
        // server tick; returning null here throws once the benchmark's link is cleaned up.
        @Override public appeng.api.networking.IGridNode getActionableNode() { return node; }
    }
}
