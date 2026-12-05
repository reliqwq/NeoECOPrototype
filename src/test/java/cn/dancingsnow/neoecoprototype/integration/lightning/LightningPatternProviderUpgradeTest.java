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
 * Pins the lightning upgrade bridge. ae2lt's card decides support from a hard-coded four-id whitelist,
 * so a rename of either the mixin target, the hook name or our block id would make the card silently
 * ignore the L1 provider again - exactly the bug this bridge fixes.
 */
final class LightningPatternProviderUpgradeTest {
    private static final String MIXIN =
            "cn/dancingsnow/neoecoprototype/mixin/LightningPatternProviderUpgradeMixin";
    private static final String TARGET =
            "com.moakiee.ae2lt.item.OverloadedPatternProviderUpgradeItem";

    @Test
    void mixinTargetsTheLightningUpgradeWhitelistAndAcceptsOurL1Id() throws Exception {
        var node = new ClassNode();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(MIXIN + ".class")) {
            assertNotNull(input, MIXIN + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }

        var mixin = annotation(node, "Lorg/spongepowered/asm/mixin/Mixin;");
        assertNotNull(mixin, "the bridge must declare its target");
        Object targets = value(mixin, "targets");
        assertTrue(targets instanceof List<?> list && list.contains(TARGET),
                "the bridge must target ae2lt's upgrade item, got " + targets);
        assertNotNull(annotation(node, "Lorg/spongepowered/asm/mixin/Pseudo;"),
                "ae2lt is optional, so the bridge must be @Pseudo");

        MethodNode hook = node.methods.stream()
                .filter(m -> "neoecoprototype$acceptL1PatternProvider".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(hook, "the whitelist hook is missing");
        var inject = annotation(hook, "Lorg/spongepowered/asm/mixin/injection/Inject;");
        assertNotNull(inject, "the hook must be an @Inject");
        Object methods = value(inject, "method");
        assertTrue(methods instanceof List<?> list && list.contains("supportsSource"),
                "the hook must inject supportsSource, got " + methods);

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
        assertTrue(constants.contains("neoecoprototype") && constants.contains("simplify_pattern_provider"),
                "the hook must whitelist exactly our L1 pattern-provider id, got " + constants);
        assertTrue(overridesReturn, "the hook must override supportsSource's return value");
    }

    @Test
    void bridgeIsRegisteredForBothSides() throws Exception {
        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("neoecoprototype.mixins.json")) {
            assertNotNull(input, "neoecoprototype.mixins.json is missing from the test classpath");
            var json = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            assertTrue(json.getAsJsonArray("mixins").toString().contains("LightningPatternProviderUpgradeMixin"),
                    "the lightning bridge must be in the common mixin list, not client-only");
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
        // @Inject is RUNTIME retention (visible); @Mixin and @Pseudo are CLASS retention (invisible).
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

    /** AnnotationNode.values is a flat [key, value, ...] list, not a map. */
    private static Object value(AnnotationNode annotation, String key) {
        List<Object> values = annotation.values;
        if (values == null) return null;
        for (int i = 0; i + 1 < values.size(); i += 2) {
            if (key.equals(values.get(i))) return values.get(i + 1);
        }
        return null;
    }
}
