package cn.dancingsnow.neoecoprototype.integration.ae2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Pins the bytecode contract of the co-processor amplifier. The mixin leans on three AE2 internals - the
 * {@code getCoProcessors} hook, the member iterator, and the fact that the 16-cap stays in addBlockEntity -
 * so a silent upstream rename must fail a test rather than quietly drop the plushie's extra threads.
 */
final class CraftingCoProcessorAmplifierTest {
    private static final String MIXIN =
            "cn/dancingsnow/neoecoprototype/mixin/CraftingCPUCoProcessorAmplifierMixin";
    private static final String INJECT_DESC = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String STORAGE =
            "cn/dancingsnow/neoecoprototype/block/crafting/CraftingStorage4MBlock";
    private static final String UNIT =
            "cn/dancingsnow/neoecoprototype/block/crafting/CraftingUnitBlock";
    private static final String DOLL =
            "cn/dancingsnow/neoecoprototype/block/crafting/DollCraftingUnitBlock";

    @Test
    void compiledMixinAmplifiesOnlyOurBlocksAtGetCoProcessors() throws Exception {
        var node = new ClassNode();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(MIXIN + ".class")) {
            assertNotNull(input, MIXIN + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }

        assertEquals("appeng/me/cluster/implementations/CraftingCPUCluster", targetOf(node),
                "the amplifier must target AE2's crafting cluster; annotations="
                        + annotations(node));

        var hook = node.methods.stream()
                .filter(m -> injectsGetCoProcessors(m))
                .findFirst()
                .orElse(null);
        assertNotNull(hook, "no method injects CraftingCPUCluster.getCoProcessors at RETURN");

        var instructions = new java.util.ArrayList<AbstractInsnNode>();
        for (var instruction : hook.instructions) {
            instructions.add(instruction);
        }

        assertTrue(instructions.stream().anyMatch(i -> i instanceof TypeInsnNode t
                        && t.getOpcode() == Opcodes.INSTANCEOF && DOLL.equals(t.desc)),
                "the hook must recognise the yang咪 plushie");
        // The user pulled the extra sixteen off our plain unit and 4M storage: they are plain AE2
        // members at sixteen each now, so recognising either here would hand them free threads again.
        assertEquals(0, instructions.stream()
                        .filter(i -> i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.INSTANCEOF)
                        .filter(i -> STORAGE.equals(((TypeInsnNode) i).desc)
                                || UNIT.equals(((TypeInsnNode) i).desc))
                        .count(),
                "only the plushie may be amplified - our unit and 4M storage must stay at AE2's sixteen");
        assertTrue(instructions.stream().anyMatch(i -> i instanceof MethodInsnNode call
                        && "setReturnValue".equals(call.name)
                        && "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable"
                                .equals(call.owner)),
                "the hook must override the returned co-processor count");
        assertTrue(instructions.stream().anyMatch(i -> i instanceof InsnNode insn
                        && insn.getOpcode() == Opcodes.IADD),
                "the hook must add the virtual threads to AE2's count");

        // The mixin must not touch the accelerator field: our number is derived per call, not accumulated
        // during formation, so repeated visits cannot double-count and reload needs no extra NBT.
        assertEquals(0, instructions.stream()
                        .filter(i -> i instanceof org.objectweb.asm.tree.FieldInsnNode)
                        .filter(i -> "accelerator".equals(((org.objectweb.asm.tree.FieldInsnNode) i).name))
                        .count(),
                "the amplifier must be idempotent and leave AE2's accelerator field alone");
    }

    /** Mixin annotations use CLASS retention, so ASM puts them in invisibleAnnotations. */
    private static List<AnnotationNode> annotations(ClassNode node) {
        var result = new java.util.ArrayList<AnnotationNode>();
        if (node.visibleAnnotations != null) {
            result.addAll(node.visibleAnnotations);
        }
        if (node.invisibleAnnotations != null) {
            result.addAll(node.invisibleAnnotations);
        }
        return result;
    }

    private static List<AnnotationNode> annotations(MethodNode method) {
        var result = new java.util.ArrayList<AnnotationNode>();
        if (method.visibleAnnotations != null) {
            result.addAll(method.visibleAnnotations);
        }
        if (method.invisibleAnnotations != null) {
            result.addAll(method.invisibleAnnotations);
        }
        return result;
    }

    private static String targetOf(ClassNode node) {
        for (var annotation : annotations(node)) {
            if (!"Lorg/spongepowered/asm/mixin/Mixin;".equals(annotation.desc)) {
                continue;
            }
            Object value = value(annotation, "value");
            if (value instanceof List<?> list && !list.isEmpty()) {
                return ((Type) list.get(0)).getInternalName();
            }
            if (value instanceof Type type) {
                return type.getInternalName();
            }
        }
        return null;
    }

    private static boolean injectsGetCoProcessors(MethodNode method) {
        for (var annotation : annotations(method)) {
            if (!INJECT_DESC.equals(annotation.desc)) {
                continue;
            }
            Object value = value(annotation, "method");
            String name = value instanceof String s ? s
                    : value instanceof List<?> list && !list.isEmpty() ? String.valueOf(list.get(0))
                    : null;
            if (!"getCoProcessors".equals(name)) {
                continue;
            }
            Object at = value(annotation, "at");
            if (at instanceof AnnotationNode atNode) {
                Object point = value(atNode, "value");
                if ("RETURN".equals(point)) {
                    return true;
                }
            }
            if (at instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof AnnotationNode atNode && "RETURN".equals(value(atNode, "value"))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** AnnotationNode.values is a flat [key, value, ...] list, not a map. */
    private static Object value(AnnotationNode annotation, String key) {
        List<Object> values = annotation.values;
        if (values == null) {
            return null;
        }
        for (int i = 0; i + 1 < values.size(); i += 2) {
            if (key.equals(values.get(i))) {
                return values.get(i + 1);
            }
        }
        return null;
    }
}
