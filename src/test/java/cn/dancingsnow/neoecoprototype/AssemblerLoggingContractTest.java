package cn.dancingsnow.neoecoprototype;

import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class AssemblerLoggingContractTest {
    private static final String ASSEMBLER =
            "cn/dancingsnow/neoecoprototype/blockentity/crafting/SimplifyStonecuttingAssemblerBlockEntity";

    @Test
    void routineFluidMessagesAreGuardedDebugOnly() throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream stream = getClass().getResourceAsStream("/" + ASSEMBLER + ".class")) {
            ClassReader reader = new ClassReader(stream);
            reader.accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }

        int info = 0;
        int debug = 0;
        int debugEnabled = 0;
        for (var method : node.methods) {
            for (var instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call)
                        || !call.owner.equals("org/slf4j/Logger")) {
                    continue;
                }
                if (call.name.equals("info")) {
                    info++;
                } else if (call.name.equals("debug")) {
                    debug++;
                } else if (call.name.equals("isDebugEnabled")) {
                    debugEnabled++;
                }
            }
        }

        assertEquals(0, info, "routine assembler fluid messages must not write INFO logs");
        assertEquals(2, debug, "completion and flush diagnostics must remain available at DEBUG");
        assertEquals(2, debugEnabled, "each fluid message must guard its argument evaluation");
    }
}
