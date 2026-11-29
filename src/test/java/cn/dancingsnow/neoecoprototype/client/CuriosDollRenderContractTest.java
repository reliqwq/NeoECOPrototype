package cn.dancingsnow.neoecoprototype.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** GameTest never loads Curios' client render layer, so this pins the client-only wiring. */
final class CuriosDollRenderContractTest {
    private static final String CLIENT_SUPPORT =
            "cn/dancingsnow/neoecoprototype/integration/curios/CuriosDollClientSupport";
    private static final String RENDERER = CLIENT_SUPPORT + "$DollHeadRenderer";
    private static final String CLIENT = "cn/dancingsnow/neoecoprototype/client/NeoECOPrototypeClient";
    private static final String COMMON_SUPPORT =
            "cn/dancingsnow/neoecoprototype/integration/curios/CuriosDollSupport";
    private static final String REGISTRATION =
            "cn/dancingsnow/neoecoprototype/registration/ModRegistration";
    private static final List<String> DOLLS = List.of(
            "FUMO_DOLL_RELIQWQ_ITEM", "FUMO_DOLL_YANG120_ITEM", "FUMO_DOLL_YANG120_CPU_ITEM",
            "FUMO_DOLL_YANG120_GIANT_ITEM", "FUMO_DOLL_KOOOKI_ITEM", "FUMO_DOLL_TEDXENON_ITEM");
    private static final List<String> DOLL_IDS = List.of(
            "neoecoprototype:fumo_doll_reliqwq", "neoecoprototype:fumo_doll_yang120",
            "neoecoprototype:fumo_doll_yang120_cpu", "neoecoprototype:fumo_doll_yang120_giant",
            "neoecoprototype:fumo_doll_kouooki", "neoecoprototype:fumo_doll_tedxenon");
    private static final Path ASSETS = Path.of("src/main/resources/assets/neoecoprototype");
    private static final Path HEAD_TAG = Path.of("src/main/resources/data/curios/tags/item/head.json");

    @Test
    void everyHeadCurioHasAHeadDisplayAndRendererRegistration() throws Exception {
        JsonObject tag = JsonParser.parseString(Files.readString(HEAD_TAG, StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> dolls = tag.getAsJsonArray("values").asList().stream()
                .map(element -> element.getAsString())
                .toList();
        assertEquals(6, dolls.size(), "the Curios head tag must keep all six dolls");
        assertEquals(DOLL_IDS, dolls, "the Curios head tag must keep the same six dolls as common setup");
        var sharedDolls = method(read(COMMON_SUPPORT), "<clinit>");
        for (String field : DOLLS) {
            assertEquals(1, fields(sharedDolls, REGISTRATION, field),
                    "the shared registration list must include " + field);
        }

        for (String id : dolls) {
            assertTrue(id.startsWith("neoecoprototype:fumo_doll_"), "unexpected Curios head item: " + id);
            Path model = ASSETS.resolve("models/item/" + id.substring("neoecoprototype:".length()) + ".json");
            assertTrue(Files.isRegularFile(model), "missing item model for " + id + " at " + model);
            JsonObject json = JsonParser.parseString(Files.readString(model, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject display = json.getAsJsonObject("display");
            assertNotNull(display, id + " has no display transforms");
            assertTrue(display.has("head") && display.get("head").isJsonObject(),
                    id + " has no head display transform for the Curios renderer");
        }
        var register = method(read(CLIENT_SUPPORT), "registerRenderers");
        assertEquals(1, calls(register, "top/theillusivec4/curios/api/client/CuriosRendererRegistry", "register"),
                "all head curios must be registered through CuriosRendererRegistry");
        assertEquals(1, fields(register, CLIENT_SUPPORT.replace("CuriosDollClientSupport", "CuriosDollSupport"), "DOLLS"),
                "the renderer registration must iterate the same six-doll list as common setup");
    }

    @Test
    void rendererReusesTheItemModelThroughTheEntityHead() throws Exception {
        var render = method(read(RENDERER), "render");
        assertTrue(calls(render, "net/minecraft/client/model/HeadedModel", "getHead") >= 1,
                "the doll must follow the rendered entity's head model");
        assertTrue(calls(render, "net/minecraft/client/renderer/entity/layers/CustomHeadLayer", "translateToHead") == 1,
                "the item model must use vanilla's head-equipment placement");
        assertEquals(1, fields(render, "net/minecraft/world/item/ItemDisplayContext", "HEAD"),
                "the renderer must bake the item with its head display transform");
        assertEquals(1, calls(render, "net/minecraft/client/renderer/ItemInHandRenderer", "renderItem"),
                "the renderer must draw the existing baked item model");
        assertTrue(calls(render, "com/mojang/blaze3d/vertex/PoseStack", "pushPose") == 1,
                "the renderer must isolate its pose transforms");
        assertTrue(calls(render, "com/mojang/blaze3d/vertex/PoseStack", "popPose") == 1,
                "the renderer must restore the entity pose");
    }

    @Test
    void clientSetupRegistersCuriosRenderersBehindTheModGate() throws Exception {
        var client = read(CLIENT);
        var setup = client.methods.stream()
                .filter(method -> method.name.equals("onClientSetup")
                        || method.name.startsWith("lambda$onClientSetup$"))
                .toList();
        assertTrue(setup.stream().anyMatch(method -> method.name.equals("onClientSetup")),
                "NeoECOPrototypeClient no longer declares onClientSetup");
        long registrations = setup.stream()
                .mapToLong(method -> calls(method, CLIENT_SUPPORT, "registerRenderers"))
                .sum();
        assertEquals(1, registrations, "client setup must register the Curios doll renderers");
        boolean gated = setup.stream()
                .filter(method -> calls(method, CLIENT_SUPPORT, "registerRenderers") == 1)
                .anyMatch(method -> calls(method, "net/neoforged/fml/ModList", "isLoaded") == 1
                        && constants(method).contains("curios"));
        assertTrue(gated, "the client-only Curios class must stay behind a ModList.isLoaded(\"curios\") gate");
    }

    private static ClassNode read(String internalName) throws Exception {
        var node = new ClassNode();
        try (InputStream input = CuriosDollRenderContractTest.class.getClassLoader()
                .getResourceAsStream(internalName + ".class")) {
            assertNotNull(input, internalName + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        return node;
    }

    private static MethodNode method(ClassNode node, String name) {
        var matches = node.methods.stream().filter(method -> method.name.equals(name)).toList();
        assertEquals(1, matches.size(), node.name + " must declare exactly one " + name);
        return matches.get(0);
    }

    private static long calls(MethodNode method, String owner, String name) {
        long count = 0;
        for (AbstractInsnNode node : method.instructions) {
            if (node instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals(name)) {
                count++;
            }
        }
        return count;
    }

    private static long fields(MethodNode method, String owner, String name) {
        long count = 0;
        for (AbstractInsnNode node : method.instructions) {
            if (node instanceof FieldInsnNode field && field.owner.equals(owner) && field.name.equals(name)) {
                count++;
            }
        }
        return count;
    }

    private static List<Object> constants(MethodNode method) {
        var values = new ArrayList<Object>();
        for (AbstractInsnNode node : method.instructions) {
            if (node instanceof org.objectweb.asm.tree.LdcInsnNode ldc) {
                values.add(ldc.cst);
            }
        }
        return values;
    }
}
