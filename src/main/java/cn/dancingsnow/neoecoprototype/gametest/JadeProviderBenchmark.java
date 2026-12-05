package cn.dancingsnow.neoecoprototype.gametest;

import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import cn.dancingsnow.neoecoprototype.integration.jade.provider.InterfaceControllerNetworkProvider;
import net.minecraft.gametest.framework.GameTestHelper;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Standalone benchmark for the Jade controller-network line on the two power-generating interfaces.
 * The provider's server callback walks {@code grid.getNodes()} on every hover to count controller
 * block entities, so its cost scales with the size of the ME network. This drives that exact walk
 * with a synthetic grid of controllable size, so the number reflects the walk itself rather than
 * world setup or neighbouring test structures.
 *
 * <p>Reflection calls the provider's real private {@code controllerNodes(IGrid)} rather than copying the
 * loop, so a future change to the implementation is measured rather than silently left out. The grid
 * and its nodes are dynamic proxies answering only {@code getNodes()} and {@code getOwner()}, the two
 * members the walk touches.
 *
 * <p>Not a correctness assertion. Results go to the log under {@code [jade-bench]}.
 */
public final class JadeProviderBenchmark {
    /** Synthetic node counts: the provider runs once per hover regardless of network size. */
    private static final int NODE_COUNTS[] = {8, 64, 256, 1024};

    /** Hover iterations per sample; enough to get past JIT warmup and average out scheduler noise. */
    private static final int ITERATIONS[] = {20000, 20000, 10000, 5000};

    private JadeProviderBenchmark() {
    }

    public static void run(GameTestHelper helper, Consumer<String> onResult) {
        Method controllerNodes;
        try {
            controllerNodes = InterfaceControllerNetworkProvider.class
                    .getDeclaredMethod("controllerNodes", IGrid.class);
            controllerNodes.setAccessible(true);
        } catch (NoSuchMethodException e) {
            onResult.accept("[jade-bench] controllerNodes method not found: " + e.getMessage());
            helper.succeed();
            return;
        }
        for (int i = 0; i < NODE_COUNTS.length; i++) {
            onResult.accept(timeWalk(controllerNodes, NODE_COUNTS[i], ITERATIONS[i]));
        }
        helper.succeed();
    }

    private static String timeWalk(Method method, int nodeCount, int iterations) {
        IGrid grid = syntheticGrid(nodeCount);
        // Warmup outside the timed region so the number reflects steady-state hover cost.
        for (int i = 0; i < 2000; i++) {
            if (!invokeOk(method, grid)) return "[jade-bench] invoke failed";
        }
        long start = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            if (!invokeOk(method, grid)) return "[jade-bench] invoke failed";
        }
        long elapsed = System.nanoTime() - start;
        double nsPerHover = (double) elapsed / iterations;
        return String.format(
                "[jade-bench] nodes=%d iters=%d elapsed_ms=%.2f us_per_hover=%.3f",
                nodeCount, iterations, elapsed / 1_000_000.0, nsPerHover / 1000.0);
    }

    private static boolean invokeOk(Method method, IGrid grid) {
        try {
            method.invoke(null, grid);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * One proxy per node, each answering getOwner() with a plain object, plus a grid proxy returning the
     * list. controllerNodes only calls grid.getNodes() and node.getOwner(), so this is a faithful stand-in
     * with an exact node count and no world state.
     */
    private static IGrid syntheticGrid(int nodeCount) {
        List<IGridNode> nodes = new ArrayList<>(nodeCount);
        for (int i = 0; i < nodeCount; i++) {
            IGridNode node = (IGridNode) Proxy.newProxyInstance(
                    IGridNode.class.getClassLoader(),
                    new Class<?>[]{IGridNode.class},
                    (proxy, method, args) -> "getOwner".equals(method.getName())
                            ? new Object() : defaultValue(method.getReturnType()));
            nodes.add(node);
        }
        return (IGrid) Proxy.newProxyInstance(
                IGrid.class.getClassLoader(),
                new Class<?>[]{IGrid.class},
                (proxy, method, args) -> "getNodes".equals(method.getName())
                        ? nodes : defaultValue(method.getReturnType()));
    }

    private static Object defaultValue(Class<?> type) {
        if (!type.isPrimitive()) return null;
        if (type == boolean.class) return false;
        if (type == void.class) return null;
        if (type == long.class) return 0L;
        if (type == double.class) return 0D;
        if (type == float.class) return 0F;
        if (type == short.class) return (short) 0;
        if (type == byte.class) return (byte) 0;
        if (type == char.class) return '\0';
        return 0;
    }
}
