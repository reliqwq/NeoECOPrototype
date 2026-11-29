package cn.dancingsnow.neoecoprototype.items;

import static org.junit.jupiter.api.Assertions.assertEquals;

import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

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
    void completionMessageUsesTheTargetTierColor() {
        String key = "card.neoecoprototype.migration.upgraded";
        for (int tierColour : List.of(ModRegistration.NAME_THEME_TIER_L4,
                ModRegistration.NAME_THEME_TIER_L6, ModRegistration.NAME_THEME_TIER_L9)) {
            var message = MigrationManager.completionMessage(key, tierColour);
            var colour = message.getStyle().getColor();
            assertEquals(tierColour & 0xFFFFFF, colour.getValue(),
                    Integer.toHexString(tierColour) + " completion colour");
        }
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
