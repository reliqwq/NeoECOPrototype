package cn.dancingsnow.neoecoprototype.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LocalVariableNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Issue #23: opening the subsystem channel module's panel on a dedicated server killed the server thread
 * with {@code NoClassDefFoundError: net/minecraft/client/player/LocalPlayer} at {@code new GuidePulse()}.
 *
 * <p>LDLib2 builds the panel on the server too, so every {@code WirelessChannelModuleUI*} class is verified
 * against the dedicated server's classpath. A {@code getfield Minecraft.player : LocalPlayer} descriptor in
 * any of them makes that verification resolve {@code LocalPlayer} before the binding ever fires, and NeoForge's
 * {@code RuntimeDistCleaner} turns it into a hard failure. The bytecode guard below pins the rule directly on
 * the compiled classes rather than on source text: no client-player or guidebook reference may appear in the
 * shared UI's instructions, descriptors or locals; the local player and guide call must live in the client-only
 * bridge; and the shared class must reach that bridge only behind a physical-dist check.
 */
final class DedicatedServerGuideBridgeTest {

    private static final String UI_PACKAGE = "cn/dancingsnow/neoecoprototype/items";
    private static final String UI_PREFIX = "WirelessChannelModuleUI";
    private static final String GUIDE_PULSE = "cn/dancingsnow/neoecoprototype/items/WirelessChannelModuleUI$GuidePulse";
    private static final String BRIDGE = "cn/dancingsnow/neoecoprototype/client/ChannelModuleGuideBridge";
    private static final String BRIDGE_CALL = BRIDGE + ".openGuide";

    @Test
    void noSharedUiClassCarriesAClientPlayerOrGuideReference() throws Exception {
        List<ClassNode> classes = sharedUiClasses();
        assertTrue(classes.size() >= 2, "expected the panel and its nested classes on the test classpath");
        for (ClassNode node : classes) {
            assertClean(node.name, node.superName);
            for (String iface : node.interfaces) {
                assertClean(node.name, iface);
            }
            for (FieldNode field : node.fields) {
                assertClean(node.name, field.desc);
            }
            for (MethodNode method : node.methods) {
                assertClean(node.name, method.desc);
                for (AbstractInsnNode insn : method.instructions) {
                    assertClean(node.name, describe(insn));
                }
                for (LocalVariableNode local : method.localVariables) {
                    assertClean(node.name, local.desc);
                }
            }
        }
    }

    /**
     * The guide pulse was not the only place a client-only class could leak into common code: any shared
     * class referring to {@code LocalPlayer} or to guideme's client-side guidebook API reproduces issue #23
     * the moment RuntimeDistCleaner transforms it, even if the offending method is never called. Everything
     * under {@code client/} is excluded because that package is only loaded on the physical client.
     */
    @Test
    void noSharedClassAnywhereReferencesLocalPlayerOrGuideme() throws Exception {
        List<ClassNode> classes = allSharedClasses();
        assertTrue(classes.size() > 100, "expected the compiled main classes on the test classpath");
        for (ClassNode node : classes) {
            assertNoClientPlayerOrGuideApi(node.name, node.superName);
            for (String iface : node.interfaces) {
                assertNoClientPlayerOrGuideApi(node.name, iface);
            }
            for (FieldNode field : node.fields) {
                assertNoClientPlayerOrGuideApi(node.name, field.desc);
            }
            for (MethodNode method : node.methods) {
                assertNoClientPlayerOrGuideApi(node.name, method.desc);
                for (AbstractInsnNode insn : method.instructions) {
                    assertNoClientPlayerOrGuideApi(node.name, describe(insn));
                }
                if (method.localVariables != null) {
                    for (LocalVariableNode local : method.localVariables) {
                        assertNoClientPlayerOrGuideApi(node.name, local.desc);
                    }
                }
            }
        }
    }

    @Test
    void guidePulseReachesTheClientBridgeOnlyOnTheClientDist() throws Exception {
        ClassNode pulse = read("/" + GUIDE_PULSE + ".class");
        MethodNode setValue = pulse.methods.stream()
                .filter(method -> method.name.equals("setValue")
                        && method.desc.startsWith("(Ljava/lang/String;)"))
                .findFirst()
                .orElseThrow(() -> new AssertionError(GUIDE_PULSE + " no longer declares setValue(String)"));

        int dist = -1;
        int clientConstant = -1;
        int bridgeCall = -1;
        int index = 0;
        for (AbstractInsnNode insn : setValue.instructions) {
            if (insn instanceof FieldInsnNode field && field.getOpcode() == Opcodes.GETSTATIC) {
                if (field.owner.equals("net/neoforged/fml/loading/FMLEnvironment")
                        && field.name.equals("dist")) {
                    dist = index;
                }
                if (field.owner.equals("net/neoforged/api/distmarker/Dist")
                        && field.name.equals("CLIENT")) {
                    clientConstant = index;
                }
            }
            if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESTATIC
                    && call.owner.equals(BRIDGE) && call.name.equals("openGuide")) {
                assertEquals("(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;)V",
                        call.desc, "the bridge must take only shared types, so a stray call from common code"
                                + " cannot drag a client class into a signature");
                bridgeCall = index;
            }
            index++;
        }
        assertTrue(dist >= 0 && clientConstant > dist && bridgeCall > clientConstant,
                "GuidePulse.setValue must check FMLEnvironment.dist == Dist.CLIENT before calling "
                        + BRIDGE_CALL + "; dist=" + dist + ", CLIENT=" + clientConstant
                        + ", call=" + bridgeCall);
    }

    @Test
    void theBridgeItselfStillOpensTheGuideForTheLocalPlayer() throws Exception {
        ClassNode bridge = read("/" + BRIDGE + ".class");
        assertEquals(BRIDGE, bridge.name, "the guide bridge must stay under client/ so the server never loads it");
        MethodNode open = bridge.methods.stream()
                .filter(method -> method.name.equals("openGuide"))
                .findFirst()
                .orElseThrow(() -> new AssertionError(BRIDGE + " has no openGuide method"));
        assertEquals("(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;)V",
                open.desc, "the bridge signature should stay in shared types");

        boolean getsLocalPlayer = false;
        boolean opensGuide = false;
        for (AbstractInsnNode insn : open.instructions) {
            if (insn instanceof FieldInsnNode field && field.owner.equals("net/minecraft/client/Minecraft")
                    && field.name.equals("player")
                    && field.desc.equals("Lnet/minecraft/client/player/LocalPlayer;")) {
                getsLocalPlayer = true;
            }
            if (insn instanceof MethodInsnNode call && call.owner.equals("guideme/GuidesCommon")
                    && call.name.equals("openGuide")) {
                opensGuide = true;
            }
        }
        assertTrue(getsLocalPlayer, "the client bridge no longer reads Minecraft.getInstance().player, so the"
                + " guide chip has lost its viewer");
        assertTrue(opensGuide, "the client bridge no longer calls GuidesCommon.openGuide, so the guide chip"
                + " opens nothing");
    }

    private static List<ClassNode> sharedUiClasses() throws Exception {
        List<ClassNode> nodes = new ArrayList<>();
        var urls = DedicatedServerGuideBridgeTest.class.getClassLoader().getResources(UI_PACKAGE);
        while (urls.hasMoreElements()) {
            URL url = urls.nextElement();
            if (!url.getProtocol().equals("file")) {
                continue;
            }
            List<Path> files;
            try (Stream<Path> stream = Files.list(Path.of(url.toURI()))) {
                files = stream
                        .filter(path -> path.getFileName().toString().startsWith(UI_PREFIX)
                                && path.getFileName().toString().endsWith(".class"))
                        .sorted()
                        .toList();
            }
            for (Path file : files) {
                try (InputStream input = Files.newInputStream(file)) {
                    ClassNode node = new ClassNode();
                    new ClassReader(input).accept(node, 0);
                    if (nodes.stream().noneMatch(existing -> existing.name.equals(node.name))) {
                        nodes.add(node);
                    }
                }
            }
        }
        return nodes;
    }

    private static List<ClassNode> allSharedClasses() throws Exception {
        String root = "cn/dancingsnow/neoecoprototype";
        List<ClassNode> nodes = new ArrayList<>();
        var urls = DedicatedServerGuideBridgeTest.class.getClassLoader().getResources(root);
        while (urls.hasMoreElements()) {
            URL url = urls.nextElement();
            if (!url.getProtocol().equals("file")
                    || !url.getPath().replace('\\', '/').contains("/classes/java/main/")) {
                continue;
            }
            Path base = Path.of(url.toURI());
            List<Path> files;
            try (Stream<Path> stream = Files.walk(base)) {
                files = stream
                        .filter(path -> path.getFileName().toString().endsWith(".class"))
                        .sorted()
                        .toList();
            }
            for (Path file : files) {
                String relative = base.relativize(file).toString().replace('\\', '/');
                if (relative.startsWith("client/") || relative.contains("/client/")) {
                    continue;
                }
                try (InputStream input = Files.newInputStream(file)) {
                    ClassNode node = new ClassNode();
                    new ClassReader(input).accept(node, 0);
                    if (nodes.stream().noneMatch(existing -> existing.name.equals(node.name))) {
                        nodes.add(node);
                    }
                }
            }
        }
        return nodes;
    }

    private static ClassNode read(String resource) throws Exception {
        try (InputStream input = DedicatedServerGuideBridgeTest.class.getResourceAsStream(resource)) {
            assertNotNull(input, resource + " is not on the test classpath");
            ClassNode node = new ClassNode();
            new ClassReader(input).accept(node, 0);
            return node;
        }
    }

    private static String describe(AbstractInsnNode insn) {
        if (insn instanceof FieldInsnNode field) {
            return field.owner + " " + field.name + " " + field.desc;
        }
        if (insn instanceof MethodInsnNode call) {
            return call.owner + " " + call.name + " " + call.desc;
        }
        if (insn instanceof TypeInsnNode type) {
            return type.desc;
        }
        if (insn instanceof org.objectweb.asm.tree.InvokeDynamicInsnNode dynamic) {
            return dynamic.desc;
        }
        if (insn instanceof LdcInsnNode constant) {
            return String.valueOf(constant.cst);
        }
        return "";
    }

    private static void assertClean(String where, String text) {
        if (text == null) {
            return;
        }
        assertFalse(text.contains("net/minecraft/client/Minecraft")
                        || text.contains("net/minecraft/client/player")
                        || text.contains("LocalPlayer")
                        || text.contains("guideme/"),
                where + " still carries a dedicated-server-hostile reference: " + text);
    }

    private static void assertNoClientPlayerOrGuideApi(String where, String text) {
        if (text == null) {
            return;
        }
        assertFalse(text.contains("LocalPlayer") || text.contains("guideme/"),
                where + " still carries a dedicated-server-hostile reference: " + text);
    }
}
