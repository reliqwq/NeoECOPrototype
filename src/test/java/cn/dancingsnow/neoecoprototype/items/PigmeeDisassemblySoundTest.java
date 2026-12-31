package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.gson.JsonParser;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import cn.dancingsnow.neoecoprototype.integration.mekanism.MilkInfusionTestBootstrap;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * Pins the pig's cry on pigmee matrix disassembly: the sound levels copied from pigmee-craft, the
 * server-only guard, the eco hook that calls it, and the AE2 disassembly recipe that makes the hook
 * reachable from shift-right-click.
 */
final class PigmeeDisassemblySoundTest {

    private static final String MIXIN =
            "cn/dancingsnow/neoecoprototype/mixin/PigmeeDisassemblySoundMixin";
    private static final String TARGET = "cn/dancingsnow/neoecoae/items/ECOStorageCellItem";

    @BeforeAll
    static void bootstrap() {
        MilkInfusionTestBootstrap.initialize();
    }

    @Test
    void playUsesPigDeathAtTheReferenceVolumesOnTheServerOnly() {
        var level = mock(Level.class);
        var player = mock(Player.class);
        when(level.isClientSide()).thenReturn(false);
        when(player.getX()).thenReturn(1.0);
        when(player.getY()).thenReturn(2.0);
        when(player.getZ()).thenReturn(3.0);

        PigmeeDisassemblySound.play(level, player);
        verify(level).playSound(player, 1.0, 2.0, 3.0,
                SoundEvents.PIG_DEATH, SoundSource.BLOCKS, 0.5F, 1.2F);

        var client = mock(Level.class);
        when(client.isClientSide()).thenReturn(true);
        PigmeeDisassemblySound.play(client, player);
        verify(client, never()).playSound(any(), anyDouble(), anyDouble(), anyDouble(),
                any(SoundEvent.class), any(SoundSource.class), anyFloat(), anyFloat());
    }

    @Test
    void mixinHooksEcoDisassemblyOnlyForSuccessfulPigmeeCells() throws Exception {
        var node = new ClassNode();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream(MIXIN + ".class")) {
            assertNotNull(input, MIXIN + " is missing from the test classpath");
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        var mixin = annotation(node.visibleAnnotations, node.invisibleAnnotations,
                "Lorg/spongepowered/asm/mixin/Mixin;");
        assertNotNull(mixin, "the sound hook must declare its target");
        Object value = value(mixin, "value");
        assertTrue((value instanceof org.objectweb.asm.Type type && TARGET.equals(type.getInternalName()))
                        || (value instanceof List<?> list && list.stream().anyMatch(
                                item -> TARGET.equals(item)
                                        || (item instanceof org.objectweb.asm.Type t
                                                && TARGET.equals(t.getInternalName())))),
                "the hook must target eco's cell item, got " + value);

        MethodNode hook = node.methods.stream()
                .filter(m -> "neoecoprototype$oinkOnPigmeeDisassembly".equals(m.name))
                .findFirst().orElse(null);
        assertNotNull(hook, "the disassembly sound hook is missing");
        var inject = annotation(hook.visibleAnnotations, hook.invisibleAnnotations,
                "Lorg/spongepowered/asm/mixin/injection/Inject;");
        assertNotNull(inject, "the hook must be an @Inject");
        Object methods = value(inject, "method");
        assertTrue(methods instanceof List<?> list && list.contains("disassembleDrive"),
                "the hook must inject eco's disassembly path, got " + methods);
        Object at = value(inject, "at");
        Object atNode = at instanceof List<?> list
                ? list.stream().filter(AnnotationNode.class::isInstance).findFirst().orElse(null) : at;
        assertTrue(atNode instanceof AnnotationNode atAnnotation
                        && "RETURN".equals(value(atAnnotation, "value")),
                "the sound must play only after a successful disassembly");
        assertEquals(1, value(inject, "require"),
                "missing eco's disassembly method must fail at class transform time");

        boolean checksReturn = false;
        boolean checksPigmee = false;
        boolean callsSound = false;
        for (var insn : hook.instructions) {
            if (insn instanceof MethodInsnNode call) {
                checksReturn |= "getReturnValue".equals(call.name)
                        && "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable"
                                .equals(call.owner);
                callsSound |= "play".equals(call.name)
                        && "cn/dancingsnow/neoecoprototype/items/PigmeeDisassemblySound"
                                .equals(call.owner);
            }
            if (insn instanceof TypeInsnNode type) {
                checksPigmee |= Opcodes.INSTANCEOF == type.getOpcode()
                        && "cn/dancingsnow/neoecoprototype/items/PigmeeStorageCellItem"
                                .equals(type.desc);
            }
        }
        assertTrue(checksReturn && checksPigmee && callsSound,
                "the hook must gate on disassembly success and the pigmee item class");

        try (InputStream input = getClass().getClassLoader()
                .getResourceAsStream("neoecoprototype.mixins.json")) {
            assertNotNull(input, "neoecoprototype.mixins.json is missing from the test classpath");
            var json = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
            assertTrue(json.getAsJsonArray("mixins").toString().contains("PigmeeDisassemblySoundMixin"),
                    "the sound hook must be in the common mixin list, not client-only");
        }

        var recipe = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/data/neoecoprototype/recipe/disassembly/pigmee_storage_cell.json")))
                .getAsJsonObject();
        assertEquals("ae2:storage_cell_disassembly", recipe.get("type").getAsString());
        assertEquals("neoecoprototype:pigmee_storage_cell", recipe.get("cell").getAsString());
    }

    private static AnnotationNode annotation(List<AnnotationNode> visible,
                                             List<AnnotationNode> invisible, String desc) {
        AnnotationNode found = find(visible, desc);
        return found != null ? found : find(invisible, desc);
    }

    private static AnnotationNode find(List<AnnotationNode> annotations, String desc) {
        if (annotations != null) {
            for (var annotation : annotations) {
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
