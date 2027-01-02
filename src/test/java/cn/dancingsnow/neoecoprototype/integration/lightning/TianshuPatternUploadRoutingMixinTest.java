package cn.dancingsnow.neoecoprototype.integration.lightning;

import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pins the Tianshu encoding upload bridge. ae2lt decides which pattern containers can receive
 * auto-uploaded crafting patterns from a hard-coded id whitelist, so a rename of the mixin target,
 * the hook method or either of our group icon ids would make encoded patterns silently skip our L1
 * crafting host or the large integrated working station running our workstation card.
 */
final class TianshuPatternUploadRoutingMixinTest {
    private static final String MIXIN =
            "cn/dancingsnow/neoecoprototype/mixin/TianshuPatternUploadRoutingMixin";
    private static final String TARGET =
            "com.moakiee.ae2lt.logic.tianshu.terminal.TianshuPatternUploadRouting";

    @Test
    void mixinTargetsTheTianshuCraftingUploadWhitelistAndAcceptsOurL1Id() throws Exception {
        var node = new ClassNode();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(MIXIN + ".class")) {
            assertNotNull(input, MIXIN + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }

        var mixin = annotation(node, "Lorg/spongepowered/asm/mixin/Mixin;");
        assertNotNull(mixin, "the bridge must declare its target");
        Object targets = value(mixin, "targets");
        assertTrue(targets instanceof List<?> list && list.contains(TARGET),
                "the bridge must target ae2lt's upload routing, got " + targets);
        assertNotNull(annotation(node, "Lorg/spongepowered/asm/mixin/Pseudo;"),
                "ae2lt is optional, so the bridge must be @Pseudo");

        MethodNode hook = node.methods.stream()
                .filter(m -> "neoecoprototype$acceptL1CraftingSystem".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(hook, "the whitelist hook is missing");
        var inject = annotation(hook, "Lorg/spongepowered/asm/mixin/injection/Inject;");
        assertNotNull(inject, "the hook must be an @Inject");
        Object methods = value(inject, "method");
        assertTrue(methods instanceof List<?> list && list.contains("isCraftingUploadGroupId"),
                "the hook must inject isCraftingUploadGroupId, got " + methods);
        Object require = value(inject, "require");
        assertTrue(require instanceof Integer n && n == 1,
                "missing the upstream whitelist hook must fail at class transform time");

        var constants = new ArrayList<String>();
        boolean overridesReturn = false;
        for (var insn : hook.instructions) {
            if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String s) {
                constants.add(s);
            }
            if (insn instanceof MethodInsnNode call && "setReturnValue".equals(call.name)
                    && "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable"
                            .equals(call.owner)) {
                overridesReturn = true;
            }
        }
        assertTrue(constants.contains("neoecoprototype") && constants.contains("simplify_crafting_system")
                        && constants.contains("processor_assembly_workstation_card")
                        && constants.contains("enhanced_workstation_card"),
                "the hook must whitelist our L1 crafting host and both workstation card ids, got " + constants);
        assertTrue(overridesReturn, "the hook must override isCraftingUploadGroupId's return value");
    }

    @Test
    void bridgeIsRegisteredForBothSides() throws Exception {
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("neoecoprototype.mixins.json")) {
            assertNotNull(input, "neoecoprototype.mixins.json is missing from the test classpath");
            var json = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            assertTrue(json.getAsJsonArray("mixins").toString().contains("TianshuPatternUploadRoutingMixin"),
                    "the Tianshu bridge must be in the common mixin list, not client-only");
        }
    }

    private static AnnotationNode annotation(ClassNode node, String desc) {
        return annotation(node.visibleAnnotations, node.invisibleAnnotations, desc);
    }

    private static AnnotationNode annotation(MethodNode method, String desc) {
        return annotation(method.visibleAnnotations, method.invisibleAnnotations, desc);
    }

    private static AnnotationNode annotation(List<AnnotationNode> visible, List<AnnotationNode> invisible,
                                             String desc) {
        if (visible != null) {
            for (var annotation : visible) {
                if (desc.equals(annotation.desc)) return annotation;
            }
        }
        if (invisible != null) {
            for (var annotation : invisible) {
                if (desc.equals(annotation.desc)) return annotation;
            }
        }
        return null;
    }

    private static Object value(AnnotationNode annotation, String key) {
        List<Object> values = annotation.values;
        if (values == null) return null;
        for (int i = 0; i + 1 < values.size(); i += 2) {
            if (key.equals(values.get(i))) return values.get(i + 1);
        }
        return null;
    }
}
