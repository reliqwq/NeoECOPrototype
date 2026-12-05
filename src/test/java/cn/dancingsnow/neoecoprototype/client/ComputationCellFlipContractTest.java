package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * Both computation-drive renderers must draw the lower row's cell upside down.
 *
 * <p>Two renderers reach the screen: our L1 drive uses {@code SimplifyComputationDriveRenderer}, while a
 * 1-4 migration replaces it with eco's L4 drive and its {@code ECOComputationDriveRenderer}. A cell model
 * is not vertically symmetric (handle and pillars sit on specific rows), so a renderer that puts both rows
 * in the same pose shows two identical faces. The game-test server never loads a renderer, so our own
 * renderer is read off the compiled class and the eco-side hook is pinned by its source.</p>
 */
final class ComputationCellFlipContractTest {
    private static final String OUR_RENDERER =
            "cn/dancingsnow/neoecoprototype/client/renderer/blockentity/SimplifyComputationDriveRenderer";
    private static final String ECO_MIXIN_SOURCE =
            "src/main/java/cn/dancingsnow/neoecoprototype/mixin/ECOComputationCellFlipMixin.java";

    @Test
    void ourL1DriveFlipsTheLowerCellInsideItsOwnPushPop() throws Exception {
        var renderFixed = ourRenderer().methods.stream()
                .filter(method -> method.name.equals("renderFixed"))
                .findFirst()
                .orElse(null);
        assertNotNull(renderFixed, "our drive renderer lost renderFixed(...), so there is no cell to flip");

        List<String> calls = new ArrayList<>();
        for (AbstractInsnNode node : renderFixed.instructions) {
            if (!(node instanceof MethodInsnNode call)) {
                continue;
            }
            if (call.name.equals("tessellateModel")) {
                calls.add("tessellate");
            } else if (call.name.equals("pushPose")) {
                calls.add("push");
            } else if (call.name.equals("popPose")) {
                calls.add("pop");
            } else if (call.name.equals("rotationDegrees")) {
                calls.add("rotate");
            } else if (call.name.equals("isLowerDrive")) {
                calls.add("isLowerDrive");
            }
        }
        int firstTessellate = calls.indexOf("tessellate");
        assertEquals(2, calls.stream().filter(c -> c.equals("tessellate")).count(),
                "renderFixed should draw exactly two models: the cell and the cable. Sequence=" + calls);

        int push = -1;
        for (int i = firstTessellate - 1; i >= 0; i--) {
            if (calls.get(i).equals("push")) {
                push = i;
                break;
            }
        }
        int pop = -1;
        for (int i = firstTessellate + 1; i < calls.size(); i++) {
            if (calls.get(i).equals("pop")) {
                pop = i;
                break;
            }
        }
        assertTrue(push >= 0 && pop > firstTessellate,
                "the first tessellation must sit inside its own push/pop. Sequence=" + calls);
        assertTrue(calls.subList(push, pop).contains("isLowerDrive"),
                "the cell no longer asks isLowerDrive(), so both rows show the same face. Sequence=" + calls);
        assertTrue(calls.subList(push, pop).contains("rotate"),
                "the lower row's cell is not rotated. Sequence=" + calls);
        assertTrue(pop < calls.lastIndexOf("tessellate"),
                "the cable must be drawn after the cell's pop. Sequence=" + calls);
    }

    @Test
    void migratedL4DriveFlipsEcosCellThroughTheMixin() throws Exception {
        String source = Files.readString(Path.of(ECO_MIXIN_SOURCE));
        assertTrue(source.contains("@Mixin(cn.dancingsnow.neoecoae.client.renderer.blockentity"
                        + ".ECOComputationDriveRenderer.class"),
                "the eco-side mixin must target the renderer that draws a migrated L4 drive");
        assertTrue(source.contains("isLowerDrive()"),
                "the eco-side mixin no longer reads the drive row");
        assertTrue(source.contains("Axis.ZP.rotationDegrees(180)"),
                "the eco-side mixin no longer applies the real 180-degree flip");
        assertTrue(source.contains("ordinal = 0") && source.contains("TESSELLATE"),
                "the eco-side mixin must bracket only the first tessellate call - the cell, not the cable");
        assertTrue(source.contains("pushPose()") && source.contains("popPose()"),
                "the eco-side flip must be isolated so the cable keeps eco's own pose");
    }

    private static ClassNode ourRenderer() throws Exception {
        try (InputStream input = ComputationCellFlipContractTest.class.getClassLoader()
                .getResourceAsStream(OUR_RENDERER + ".class")) {
            assertNotNull(input, "no " + OUR_RENDERER + ".class on the test classpath");
            var node = new ClassNode();
            new org.objectweb.asm.ClassReader(input).accept(node, 0);
            return node;
        }
    }
}
