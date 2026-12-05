package cn.dancingsnow.neoecoprototype.integration.jade;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dancingsnow.neoecoprototype.integration.jade.provider.InterfaceControllerNetworkProvider;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Pins the two power interfaces' Jade "connected to a controller network" line. The bug it answers is a
 * false online: an ad-hoc AE2 network reports its nodes powered while capping the whole grid at eight
 * devices, so a player sees a working interface that cannot serve the network and has no way to tell why.
 *
 * <p>The verdict must count controller nodes off the grid, not read {@code getControllerState()} -- that
 * field is cached and lags a wireless merge, a trap already recorded in the wireless-channel notes.
 */
final class InterfaceControllerNetworkTest {

    private static final String PROVIDER =
            "cn/dancingsnow/neoecoprototype/integration/jade/provider/InterfaceControllerNetworkProvider";
    private static final List<String> KEYS = List.of(
            "jade.neoecoprototype.interface_controller.online",
            "jade.neoecoprototype.interface_controller.offline");

    @Test
    void verdictCountsControllerNodesRatherThanReadingTheCachedState() throws Exception {
        var node = new ClassNode();
        try (var input = getClass().getClassLoader().getResourceAsStream(PROVIDER + ".class")) {
            assertNotNull(input, PROVIDER + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        boolean checksController = false;
        for (var method : node.methods) {
            for (var instruction : method.instructions) {
                if (instruction instanceof TypeInsnNode type && type.desc != null
                        && type.desc.endsWith("/ControllerBlockEntity")) {
                    checksController = true;
                }
            }
        }
        String bytecode = node.methods.toString();
        assertTrue(checksController, "the provider must count ControllerBlockEntity nodes on the grid");
        assertFalse(bytecode.contains("getControllerState"),
                "getControllerState is cached and lags a wireless merge; count nodes instead");
    }

    @Test
    void providerIsRegisteredForBothInterfacesAndBothBlockEntities() throws IOException {
        String source = Files.readString(Path.of(
                "src/main/java/cn/dancingsnow/neoecoprototype/integration/jade/SimplifyJadePlugin.java"));
        for (String target : List.of(
                "SimplifyPoweredMEInterfaceBlock",
                "SimplifySuperconductiveInterfaceBlock",
                "SimplifyPoweredMEInterfaceBlockEntity",
                "SimplifySuperconductiveInterfaceBlockEntity")) {
            assertTrue(source.contains("InterfaceControllerNetworkProvider.INSTANCE, " + target)
                            || source.contains("InterfaceControllerNetworkProvider.INSTANCE,\n                " + target),
                    "Jade provider is not registered for " + target);
        }
    }

    @Test
    void bothLanguagesCarryBothStateLines() throws IOException {
        for (String lang : List.of("en_us", "zh_cn")) {
            Path file = Path.of("src/main/resources/assets/neoecoprototype/lang/" + lang + ".json");
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            for (String key : KEYS) {
                assertTrue(root.has(key) && !root.get(key).getAsString().isBlank(),
                        lang + " is missing a value for " + key);
            }
        }
    }
}
