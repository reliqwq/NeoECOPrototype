package cn.dancingsnow.neoecoprototype.worldgen;

import cn.dancingsnow.neoecoprototype.integration.mekanism.MilkInfusionTestBootstrap;
import cn.dancingsnow.neoecoprototype.worldgen.CryotheumMeteoriteStructure.MeteoritePiece;
import cn.dancingsnow.neoecoprototype.worldgen.CryotheumMeteoriteStructure.MeteoritePiece.Tail;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The two ways a comet decides not to appear, and the branch that still lets it through. The real entry
 * point needs a {@code GenerationContext}, which cannot be built outside a running world, so the decision
 * itself lives in {@link MeteoritePlacement} where it can be reached.
 */
class MeteoriteGenerationTest {
    private static final int RADIUS = 9;
    private static final int CENTER_Y = 140;
    private static final int MIN_BUILD_HEIGHT = -64;
    private static final int MAX_BUILD_HEIGHT = 320;

    @Test
    void aDisabledCometIsNeverPlaced() {
        assertFalse(MeteoritePlacement.wantsComet(false, RADIUS, CENTER_Y,
                MIN_BUILD_HEIGHT, MAX_BUILD_HEIGHT),
                "with the switch off the End must stay empty of comets, whatever the height says");
    }

    @Test
    void anEnabledCometIsStillPlaced() {
        assertTrue(MeteoritePlacement.wantsComet(true, RADIUS, CENTER_Y,
                MIN_BUILD_HEIGHT, MAX_BUILD_HEIGHT),
                "the same call with the switch on has to produce a comet, or the gate is a plain refusal "
                        + "and turning it on would do nothing");
    }

    @Test
    void aCometThatWouldPokePastTheBuildLimitIsRefusedEvenWhenEnabled() {
        assertFalse(MeteoritePlacement.wantsComet(true, RADIUS, CENTER_Y,
                MIN_BUILD_HEIGHT, CENTER_Y + RADIUS),
                "the top of the head has to stay under the build limit even for an enabled comet");
        assertFalse(MeteoritePlacement.wantsComet(true, RADIUS, CENTER_Y,
                CENTER_Y - RADIUS, MAX_BUILD_HEIGHT),
                "and so has the bottom, which is the side that would sit in the void");
    }

    private static final int HEAD_RADIUS = 10;
    private static final double TAIL_SINE = 0.2588190451;
    private static Tail tail;

    @BeforeAll
    static void bootstrapMinecraft() {
        // MeteoritePiece extends StructurePiece, whose static init touches Blocks -> SoundEvents.
        MilkInfusionTestBootstrap.initialize();
        tail = new Tail(Math.sqrt(1.0 - TAIL_SINE * TAIL_SINE), TAIL_SINE, 0.0);
    }

    @Test
    void theIceMantleNeverFillsTheHollowCentreRoom() {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dy == -1) {
                        continue; // the mother rock floor
                    }
                    assertEquals(0.0, MeteoritePiece.comaChance(dx, dy, dz, HEAD_RADIUS, tail),
                            "the centre room has to stay air for the buds and the meteorite core");
                }
            }
        }
        // Every rock cell, including the outer skin, belongs to the meteorite rather than the coma.
        assertEquals(0.0, MeteoritePiece.comaChance(HEAD_RADIUS, 0, 0, HEAD_RADIUS, tail));
    }

    @Test
    void theIceMantleWrapsContinuouslyAndThickensTowardTheTail() {
        double front = 0.0;
        double back = 0.0;
        double frontOuter = 0.0;
        double backOuter = 0.0;
        int shell = 7;
        int reach = HEAD_RADIUS + shell;
        double[] bands = new double[shell];
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dz = -reach; dz <= reach; dz++) {
                    double shape = dx * dx * 0.7 + dy * dy * (dy > 0 ? 1.4 : 0.8) + dz * dz * 0.7;
                    if (shape < HEAD_RADIUS * HEAD_RADIUS
                            || shape >= (HEAD_RADIUS + shell) * (HEAD_RADIUS + shell)) {
                        continue;
                    }
                    double chance = MeteoritePiece.comaChance(dx, dy, dz, HEAD_RADIUS, tail);
                    double depth = Math.sqrt(shape) - HEAD_RADIUS;
                    bands[Math.min(shell - 1, (int) depth)] += chance;
                    if (depth < 0.5) {
                        assertTrue(chance >= 0.7,
                                "the first ice layer has to wrap the rock rather than scatter into gravel, got "
                                        + chance);
                    }
                    double facing = tail.along(dx, dy, dz);
                    if (facing < 0.0) {
                        front += chance;
                        if (depth >= 1.5 && depth < 2.5) {
                            frontOuter += chance;
                        }
                    } else {
                        back += chance;
                        if (depth >= 1.5 && depth < 2.5) {
                            backOuter += chance;
                        }
                    }
                }
            }
        }
        assertTrue(back > front * 1.3,
                "the tail side needs a thicker mantle so the head joins the tail; front=" + front + " back=" + back);
        assertTrue(backOuter > frontOuter * 1.1,
                "the outer coma should still be fuller toward the tail: " + frontOuter + " vs " + backOuter);
        // Soft head: the ice mass has to step down gradually over several layers instead of ending at a
        // hard shell edge. The old 4-cell crust had nothing left past band 3.
        for (int i = 1; i < shell; i++) {
            assertTrue(bands[i] < bands[i - 1],
                    "the coma has to fade outward monotonically, band " + i + " did not drop");
        }
        assertTrue(bands[4] > 200.0 && bands[5] > 80.0,
                "the outer wisps need real volume for a soft silhouette: " + bands[4] + ", " + bands[5]);
    }
}
