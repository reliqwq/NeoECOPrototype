package cn.dancingsnow.neoecoprototype.gametest;

import cn.dancingsnow.neoecoprototype.NeoECOPrototype;
import cn.dancingsnow.neoecoprototype.event.WirelessLinks;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Burst-cost benchmark for the chunk-wake rebuild path in {@link WirelessLinks}. A wake only marks a
 * pair urgent; the main thread then spends every tick of a 20-tick window checking that pair, and the
 * pass that finally finds both nodes asks AE2 for a virtual edge - two grid propagations plus a repath
 * of the merged network. That is the tick spike the {@code mayReadBlocks} guard exists to defer, and
 * this measures both halves of it at 11 and 36 devices.
 *
 * <p>The "adopt" half keeps AE2's edge but forgets ours, so every pass lands in {@code rebuildLink}
 * and finds the edge already there. It is the expensive upper bound of a probing tick: when a node is
 * still missing the same walk returns earlier. The "rebuild" half destroys the edge before asking for
 * it back, which is the full create-and-merge cost of the tick that actually restores a link.
 *
 * <p>Blocks are written at absolute positions and removed afterwards, because the y spacing needed to
 * keep 36 pairs on separate grids is larger than a GameTest structure box. Not a correctness
 * assertion: results go to the log under {@code [wireless-bench]}.
 */
public final class WirelessBurstBenchmark {
    /** The two scales from the channel-ceiling probes: a small network and the 36-device case. */
    private static final int[] DEVICE_COUNTS = {11, 36};

    /** Timed passes through the adopt path; the first few warm the JIT outside the timed region. */
    private static final int ADOPT_PASSES = 200;

    private static final int BIND_TRIES = 30;

    private WirelessBurstBenchmark() {
    }

    public static void run(GameTestHelper helper, Consumer<String> onResult) {
        ServerLevel level = (ServerLevel) helper.getLevel();
        clearAll(level);
        measure(helper, level, onResult, 0);
    }

    private static void measure(GameTestHelper helper, ServerLevel level, Consumer<String> out, int index) {
        if (index == DEVICE_COUNTS.length) {
            helper.succeed();
            return;
        }
        int count = DEVICE_COUNTS[index];
        Fixture fixture = buildFixture(helper, level, count);
        bindAll(helper, level, fixture, BIND_TRIES, () -> {
            int bound = 0;
            for (WirelessLinks.Link link : fixture.links()) {
                if (WirelessLinks.edgeOf(level, ModRegistration.WIRELESS_LINKS, link) != null) {
                    bound++;
                }
            }
            out.accept(String.format("[wireless-bench] devices=%d bound=%d/%d", count, bound, count));
            if (bound != count) {
                out.accept("[wireless-bench] devices=" + count + " could not bind every pair, skipping");
                clearFixture(level, fixture);
                measure(helper, level, out, index + 1);
                return;
            }
            // bind() goes through ensureEdge, which stamps REBUILD_COOLDOWN_TICKS onto every pair. A
            // full rebuild asked for in the same tick would only measure the cooldown check. sweep()
            // also takes its whole-table branch on gameTime % 100 == 0, so land just after both gates.
            long boundAt = level.getGameTime();
            waitForTick(helper, level,
                    () -> level.getGameTime() - boundAt > 100 && level.getGameTime() % 100 != 0, 130, () -> {
                        timeAdopt(level, fixture, out);
                        timeRebuild(level, fixture, out);
                        clearFixture(level, fixture);
                        clearAll(level);
                        measure(helper, level, out, index + 1);
                    });
        });
    }

    /** Cost of one tick that checks every urgent pair and adopts the edge AE2 already holds. */
    private static void timeAdopt(ServerLevel level, Fixture fixture, Consumer<String> out) {
        long elapsed = 0;
        int warmup = 20;
        for (int pass = 0; pass < ADOPT_PASSES + warmup; pass++) {
            for (WirelessLinks.Link link : fixture.links()) {
                WirelessLinks.forgetEdge(level, ModRegistration.WIRELESS_LINKS, link);
            }
            WirelessLinks.rebuildAround(level, ModRegistration.WIRELESS_LINKS,
                    fixture.chunkX(), fixture.chunkZ());
            long start = System.nanoTime();
            WirelessLinks.sweep(level, ModRegistration.WIRELESS_LINKS);
            long took = System.nanoTime() - start;
            if (pass >= warmup) {
                elapsed += took;
            }
        }
        int count = fixture.links().size();
        out.accept(String.format(
                "[wireless-bench] devices=%d adopt_passes=%d elapsed_ms=%.2f us_per_tick=%.2f us_per_link=%.3f",
                count, ADOPT_PASSES, elapsed / 1_000_000.0, elapsed / 1000.0 / ADOPT_PASSES,
                elapsed / 1000.0 / ADOPT_PASSES / count));
    }

    /** Cost of the tick that actually restores the edges: createConnection, grid merge and repath. */
    private static void timeRebuild(ServerLevel level, Fixture fixture, Consumer<String> out) {
        int dropped = 0;
        for (WirelessLinks.Link link : fixture.links()) {
            var edge = WirelessLinks.edgeOf(level, ModRegistration.WIRELESS_LINKS, link);
            if (edge != null) {
                edge.destroy();
                dropped++;
            }
            WirelessLinks.forgetEdge(level, ModRegistration.WIRELESS_LINKS, link);
        }
        long start = System.nanoTime();
        WirelessLinks.rebuildNow(level, ModRegistration.WIRELESS_LINKS);
        long elapsed = System.nanoTime() - start;
        int restored = 0;
        for (WirelessLinks.Link link : fixture.links()) {
            if (WirelessLinks.edgeOf(level, ModRegistration.WIRELESS_LINKS, link) != null) {
                restored++;
            }
        }
        out.accept(String.format(
                "[wireless-bench] devices=%d edges_dropped=%d edges_restored=%d elapsed_ms=%.2f us_per_link=%.1f",
                fixture.links().size(), dropped, restored, elapsed / 1_000_000.0,
                elapsed / 1000.0 / Math.max(1, restored)));
    }

    private record Fixture(List<GlobalPos> near, List<GlobalPos> far, List<BlockPos> blocks,
                           List<WirelessLinks.Link> links, int chunkX, int chunkZ) {
    }

    /**
     * One pair every three y levels, at the same x/z. Adjacent AE2 block entities would silently join
     * one grid through their faces, which would make 36 "devices" a single network and the reading
     * meaningless.
     */
    private static Fixture buildFixture(GameTestHelper helper, ServerLevel level, int count) {
        var nearBlock = ModRegistration.SUPERCONDUCTIVE_INTERFACE_BLOCK.get().defaultBlockState();
        var farBlock = ModRegistration.SIMPLIFY_STORAGE_CASING_BLOCK.get().defaultBlockState();
        List<GlobalPos> near = new ArrayList<>(count);
        List<GlobalPos> far = new ArrayList<>(count);
        List<BlockPos> blocks = new ArrayList<>(count * 2);
        List<WirelessLinks.Link> links = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            var nearPos = helper.absolutePos(new BlockPos(0, 1 + 3 * i, 0));
            var farPos = helper.absolutePos(new BlockPos(0, 1 + 3 * i, 8));
            level.setBlock(nearPos, nearBlock, 3);
            level.setBlock(farPos, farBlock, 3);
            blocks.add(nearPos);
            blocks.add(farPos);
            var a = GlobalPos.of(level.dimension(), nearPos);
            var b = GlobalPos.of(level.dimension(), farPos);
            near.add(a);
            far.add(b);
            links.add(WirelessLinks.linkOf(a, b));
        }
        return new Fixture(near, far, blocks, links, near.get(0).pos().getX() >> 4,
                near.get(0).pos().getZ() >> 4);
    }

    /** AE2 builds a placed block's node on its first tick, so the first bind attempt can be too early. */
    private static void bindAll(GameTestHelper helper, ServerLevel level, Fixture fixture,
                                int triesLeft, Runnable onBound) {
        List<WirelessLinks.Link> pending = new ArrayList<>();
        for (int i = 0; i < fixture.links().size(); i++) {
            var reply = WirelessLinks.bind(level, ModRegistration.WIRELESS_LINKS,
                    fixture.near().get(i), fixture.far().get(i));
            if (!reply.startsWith("linked ") && !alreadyLinked(level, fixture.links().get(i))) {
                pending.add(fixture.links().get(i));
            }
        }
        if (pending.isEmpty() || triesLeft <= 0) {
            onBound.run();
            return;
        }
        helper.runAfterDelay(10, () -> bindPending(helper, level, fixture, pending, triesLeft - 1, onBound));
    }

    private static void bindPending(GameTestHelper helper, ServerLevel level, Fixture fixture,
                                    List<WirelessLinks.Link> pending, int triesLeft, Runnable onBound) {
        List<WirelessLinks.Link> still = new ArrayList<>();
        for (int i = 0; i < fixture.links().size(); i++) {
            if (!pending.contains(fixture.links().get(i))) {
                continue;
            }
            var reply = WirelessLinks.bind(level, ModRegistration.WIRELESS_LINKS,
                    fixture.near().get(i), fixture.far().get(i));
            if (!reply.startsWith("linked ") && !alreadyLinked(level, fixture.links().get(i))) {
                still.add(fixture.links().get(i));
            }
        }
        if (still.isEmpty() || triesLeft <= 0) {
            onBound.run();
            return;
        }
        helper.runAfterDelay(10, () -> bindPending(helper, level, fixture, still, triesLeft - 1, onBound));
    }

    private static boolean alreadyLinked(ServerLevel level, WirelessLinks.Link link) {
        return WirelessLinks.edgeOf(level, ModRegistration.WIRELESS_LINKS, link) != null;
    }

    /** Waits for a tick on which sweep() takes the urgent branch rather than the whole-table branch. */
    private static void waitForTick(GameTestHelper helper, ServerLevel level,
                                    java.util.function.BooleanSupplier condition, int triesLeft,
                                    Runnable onReady) {
        if (condition.getAsBoolean()) {
            onReady.run();
            return;
        }
        if (triesLeft <= 0) {
            helper.fail("wireless burst benchmark never reached a non-sweep tick");
            return;
        }
        helper.runAfterDelay(1, () -> waitForTick(helper, level, condition, triesLeft - 1, onReady));
    }

    private static void clearFixture(ServerLevel level, Fixture fixture) {
        for (WirelessLinks.Link link : fixture.links()) {
            WirelessLinks.unlink(level, ModRegistration.WIRELESS_LINKS, link.a());
        }
        for (BlockPos pos : fixture.blocks()) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    private static void clearAll(ServerLevel level) {
        for (ServerLevel each : level.getServer().getAllLevels()) {
            if (!each.hasData(ModRegistration.WIRELESS_LINKS.get())) {
                continue;
            }
            for (WirelessLinks.Link link : each.getData(ModRegistration.WIRELESS_LINKS.get()).links()) {
                WirelessLinks.unlink(each, ModRegistration.WIRELESS_LINKS, link.a());
            }
        }
    }
}
