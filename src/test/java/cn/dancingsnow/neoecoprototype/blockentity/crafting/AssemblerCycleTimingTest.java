package cn.dancingsnow.neoecoprototype.blockentity.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The L1 assembler now derives recipes like the EC9 but takes three times as long per batch. That trade is
 * a single multiplier in tickingRequest; a typo there would quietly make it as fast as the EC9 again.
 * Read the compiled bytecode so the guard runs without standing up a powered AE grid.
 */
final class AssemblerCycleTimingTest {

    private static final String BE = "cn/dancingsnow/neoecoprototype/blockentity/crafting/"
            + "SimplifyStonecuttingAssemblerBlockEntity";

    private static MethodNode tickingRequest() throws Exception {
        byte[] bytecode = Files.readAllBytes(Path.of("build/classes/java/main/" + BE + ".class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        return node.methods.stream()
                .filter(method -> "tickingRequest".equals(method.name))
                .findFirst().orElseThrow(() -> new AssertionError("tickingRequest is gone"));
    }

    @Test
    void l1ProgressUsesAThirdOfTheEarnedAmount() throws Exception {
        MethodNode method = tickingRequest();
        double third = 0.0D;
        boolean readsFamily = false;
        boolean asksForTicks = false;
        for (var insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof LdcInsnNode constant && constant.cst instanceof Double value
                    && value > 0.0D && value < 1.0D) {
                third = Math.max(third, value);
            }
            if (insn instanceof FieldInsnNode field && "family".equals(field.name)) {
                readsFamily = true;
            }
            if (insn instanceof MethodInsnNode call && "userPower".equals(call.name)) {
                asksForTicks = true;
            }
        }
        assertTrue(readsFamily, "the cycle must branch on the machine family");
        assertTrue(asksForTicks, "the cycle must still earn progress from the grid's energy service");
        assertEquals(1.0D / 3.0D, third, 1e-9,
                "L1 must fill its bar a third as fast as the EC9 (a 200% longer cycle)");
    }

    @Test
    void l1SlowdownIsANamedConstant() throws Exception {
        // Derivation came back to L1, but batching must stay with the EC9 - the shipped guard covers the
        // machine behaviour. This one pins that the family split and the named factor are still there.
        byte[] bytecode = Files.readAllBytes(Path.of("build/classes/java/main/" + BE + ".class"));
        var node = new ClassNode();
        new ClassReader(bytecode).accept(node, 0);
        boolean hasEnum = node.fields.stream().anyMatch(field -> "family".equals(field.name));
        assertTrue(hasEnum, "the assembler must keep its family field after restoring L1 derivation");
        boolean hasFactor = node.fields.stream().anyMatch(field -> "L1_PROGRESS_FACTOR".equals(field.name));
        assertTrue(hasFactor, "the L1 slowdown must be a named constant, not an inline magic number");
    }
}
