package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.dancingsnow.neoecoprototype.blockentity.computation.SimplifyComputationDriveBlockEntity;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import cn.dancingsnow.neoecoae.blocks.entity.computation.ECOComputationDriveBlockEntity;
import com.google.gson.JsonParser;
import com.lowdragmc.lowdraglib2.syncdata.field.ManagedKey;
import com.lowdragmc.lowdraglib2.syncdata.ref.IRef;
import com.lowdragmc.lowdraglib2.syncdata.storage.FieldManagedStorage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

final class MigrationDriveContractTest {
    private static final BlockPos ANCHOR = new BlockPos(10, 20, 30);
    private static final List<Direction> FRONTS = List.of(
            Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    @Test
    void frontParticlesUseTheHostFrontAndClampFarReplacementsToItsFace() {
        for (Direction front : FRONTS) {
            Direction right = front.getClockWise();
            BlockPos replaced = ANCHOR.relative(front.getOpposite(), 8)
                    .relative(right, 5).above(4);
            Vec3 expected = Vec3.atCenterOf(ANCHOR)
                    .add(new Vec3(front.getStepX(), front.getStepY(), front.getStepZ()).scale(1.55D))
                    .add(new Vec3(right.getStepX(), right.getStepY(), right.getStepZ()).scale(0.72D))
                    .add(new Vec3(0, 1, 0).scale(0.72D));

            Vec3 actual = MigrationManager.frontParticlePosition(
                    ANCHOR, replaced, front, Direction.UP, right);

            assertVector(expected, actual, front);
        }
    }

    @Test
    void theHostItselfPublishesParticlesJustOutsideItsFront() {
        for (Direction front : FRONTS) {
            Direction right = front.getClockWise();
            Vec3 expected = Vec3.atCenterOf(ANCHOR)
                    .add(new Vec3(front.getStepX(), front.getStepY(), front.getStepZ()).scale(1.55D));

            Vec3 actual = MigrationManager.frontParticlePosition(
                    ANCHOR, ANCHOR, front, Direction.UP, right);

            assertVector(expected, actual, front);
        }
    }

    @Test
    void completionMessageUsesTheEcoResearchSystemLine() throws Exception {
        String key = "card.neoecoprototype.migration.upgraded";
        assertEquals("[eco研究系统] 升格协议执行完毕。您的设备已完成重构，数据保护生效中。",
                language("zh_cn", key));
        assertEquals("[eco Research System] Ascension protocol complete. Your device has been reconstructed. Data protection is active.",
                language("en_us", key));
    }

    @Test
    void completionMessageUsesDeeperTargetTierColorsAndBoldText() {
        String key = "card.neoecoprototype.migration.upgraded";
        List<Integer> expected = List.of(0xFF3B7CFF, 0xFFD65A12, 0xFF8E42D4);
        int index = 0;
        for (int tierColour : List.of(ModRegistration.NAME_THEME_TIER_L4,
                ModRegistration.NAME_THEME_TIER_L6, ModRegistration.NAME_THEME_TIER_L9)) {
            var message = MigrationManager.completionMessage(key, tierColour);
            var colour = message.getStyle().getColor();
            assertEquals(expected.get(index++) & 0xFFFFFF, colour.getValue(),
                    Integer.toHexString(tierColour) + " completion colour");
            assertTrue(message.getStyle().isBold());
        }
    }

    @Test
    void migrationMarksEveryDriveAppearanceFieldForSync() {
        Set<String> marked = new HashSet<>();
        var storage = storage(ref("formedState", marked), ref("tier", marked),
                ref("isLowerDrive", marked), ref("cellStack", marked));

        MigrationManager.markDriveAppearanceDirty(storage);

        assertEquals(Set.of("formedState", "tier", "isLowerDrive"), marked);
    }

    @Test
    void migrationRejectsIncompleteDriveAppearanceMetadata() {
        Set<String> marked = new HashSet<>();
        var storage = storage(ref("formedState", marked), ref("tier", marked));

        assertThrows(IllegalStateException.class, () -> MigrationManager.markDriveAppearanceDirty(storage));
    }

    @Test
    void l1DriveChecksMigrationBeforeRunningTheAppearanceReset() throws IOException {
        ClassNode node = new ClassNode();
        try (InputStream input = SimplifyComputationDriveBlockEntity.class.getResourceAsStream(
                SimplifyComputationDriveBlockEntity.class.getSimpleName() + ".class")) {
            new ClassReader(input).accept(node, Opcodes.ASM9);
        }
        MethodNode update = node.methods.stream()
                .filter(method -> method.name.equals("updateState")
                        && method.desc.equals("(Z)V"))
                .findFirst().orElseThrow();
        List<MethodInsnNode> calls = new java.util.ArrayList<>();
        for (AbstractInsnNode instruction : update.instructions) {
            if (instruction instanceof MethodInsnNode call) {
                calls.add(call);
            }
        }
        assertTrue(calls.size() >= 2, "updateState no longer calls the migration guard and superclass");
        assertEquals(MigrationManager.class.getName().replace('.', '/'), calls.get(0).owner,
                "L1 updateState must check migration before super.updateState resets appearance");
        assertEquals("isMigratingBlock", calls.get(0).name);
        assertEquals(ECOComputationDriveBlockEntity.class.getName().replace('.', '/'), calls.get(1).owner);
        assertEquals("updateState", calls.get(1).name);
    }

    private static FieldManagedStorage storage(IRef<?>... fields) {
        return new FieldManagedStorage(null) {
            @Override
            public IRef<?>[] getSyncFields() {
                return fields;
            }
        };
    }

    private static IRef<?> ref(String name, Set<String> marked) {
        var key = new ManagedKey(name, true, false, false, false, boolean.class, null);
        return (IRef<?>) Proxy.newProxyInstance(IRef.class.getClassLoader(), new Class<?>[]{IRef.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getKey" -> key;
                    case "markAsDirty" -> {
                        marked.add(name);
                        yield null;
                    }
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static String language(String locale, String key) throws Exception {
        Path path = Path.of("src/main/resources/assets/neoecoprototype/lang", locale + ".json");
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject()
                .get(key).getAsString();
    }

    private static void assertVector(Vec3 expected, Vec3 actual, Direction front) {
        assertEquals(expected.x, actual.x, 1.0E-9D, front + " x");
        assertEquals(expected.y, actual.y, 1.0E-9D, front + " y");
        assertEquals(expected.z, actual.z, 1.0E-9D, front + " z");
    }
}
