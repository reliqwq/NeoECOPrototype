package cn.dancingsnow.neoecoprototype.client;

import java.io.InputStream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class AssemblerStyleReloadContractTest {
    private static final String CLIENT =
            "cn/dancingsnow/neoecoprototype/client/NeoECOPrototypeClient";

    @Test
    void assemblerStyleCacheUsesForgeReloadEventNotWrongThreadCall() throws Exception {
        ClassNode node = new ClassNode();
        try (InputStream stream = getClass().getResourceAsStream("/" + CLIENT + ".class")) {
            assertNotNull(stream, "compiled client class must be on the test classpath");
            new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }

        var setup = node.methods.stream()
                .filter(method -> method.name.equals("onClientSetup"))
                .findFirst()
                .orElseThrow();
        long directRegistrations = StreamSupport.stream(setup.instructions.spliterator(), false)
                .filter(instruction -> instruction instanceof MethodInsnNode call)
                .map(instruction -> (MethodInsnNode) instruction)
                .filter(call -> call.owner.equals("net/minecraft/server/packs/resources/ReloadableResourceManager")
                        && call.name.equals("registerReloadListener"))
                .count();
        assertEquals(0, directRegistrations,
                "client setup must not call ReloadableResourceManager.registerReloadListener directly");

        var listener = node.methods.stream()
                .filter(method -> method.name.equals("registerAssemblerStyleReloadListener"))
                .findFirst()
                .orElseThrow();
        boolean addsListener = StreamSupport.stream(listener.instructions.spliterator(), false)
                .filter(instruction -> instruction instanceof MethodInsnNode call)
                .map(instruction -> (MethodInsnNode) instruction)
                .anyMatch(call -> call.owner.equals(
                                "net/neoforged/neoforge/client/event/RegisterClientReloadListenersEvent")
                        && call.name.equals("registerReloadListener"));
        assertTrue(addsListener, "style cache must be cleared by the client resource reload event");
    }
}
