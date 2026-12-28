package cn.dancingsnow.neoecoprototype.event;

import cn.dancingsnow.neoecoprototype.config.NeoECOPrototypeServerConfig;
import cn.dancingsnow.neoecoprototype.registration.ModRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The meteorite core is a piece of a comet that froze solid in the void between the End's islands.
 * Anything close enough to it is inside that same cold, whether the biome says so or not.
 *
 * <p>Vanilla never freezes water here: {@code ServerLevel#tickPrecipitation} only samples a column once
 * every 48 random ticks, takes the cell under the motion-blocking heightmap, and asks
 * {@code Biome#shouldFreeze}, which demands a temperature below 0.15, block light below 10, a
 * {@code LiquidBlock} of {@code Fluids.WATER}, and no water on all four sides. The End's biomes are
 * warm enough to rain, there is no precipitation, and a pool deep enough to stand in is surrounded by
 * water on every side. So this field does the freezing itself around the core, on a ten-tick pass,
 * and turns water into blue or packed ice - neither of which has {@code IceBlock}'s light-driven
 * {@code randomTick} melt, so a torch next to the core cannot thaw it.
 *
 * <p>Frost is deliberately the vanilla entity counter rather than a potion effect: there is no
 * freezing mob effect on 1.21.1. {@code LivingEntity#tick} decays {@code ticksFrozen} by 2 each tick
 * outside powder snow and deals 1 point of {@code damageSources().freeze()} every 40 ticks once it is
 * at or above {@code getTicksRequiredToFreeze()} (140). Holding the counter at {@code required + 2}
 * keeps the player fully frozen through that decay, which gives the frost overlay, the -0.05 speed
 * modifier and the recurring freeze damage without a second damage clock. Crossing into the field
 * with a counter below the threshold deals the first point immediately, so standing next to the core
 * hurts on arrival instead of making the player wait up to two seconds for a 40-tick boundary.
 *
 * <p>Everything is driven from a player's own position on the main thread: no static map of core
 * coordinates, no cross-world state, and no work at all on a client or in a level without a core
 * nearby. The guard is {@code Player} on a non-client level rather than {@code ServerPlayer}, so
 * GameTest's mock player - an anonymous {@code Player}, not a {@code ServerPlayer} - exercises the
 * same path a real server player takes.
 */
public final class MeteoriteColdField {
    private static final int WATER_PASS_INTERVAL = 10;

    private MeteoriteColdField() {}

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!NeoECOPrototypeServerConfig.current(
                NeoECOPrototypeServerConfig.METEORITE_COLD_FIELD_ENABLED)) {
            return;
        }
        int freezeRadius = NeoECOPrototypeServerConfig.current(
                NeoECOPrototypeServerConfig.METEORITE_FREEZE_RADIUS);
        int iceRadius = NeoECOPrototypeServerConfig.current(
                NeoECOPrototypeServerConfig.METEORITE_ICE_RADIUS);
        if (freezeRadius <= 0 && iceRadius <= 0) {
            return;
        }
        Level level = player.level();
        if (level.isClientSide()) {
            return;
        }
        var pos = player.blockPosition();
        BlockPos near = freezeRadius > 0 ? findCore(level, pos, freezeRadius) : null;
        if (near != null) {
            chill(player);
        }
        if (iceRadius > 0 && player.tickCount % WATER_PASS_INTERVAL == 0) {
            BlockPos core = near != null ? near : findCore(level, pos, iceRadius);
            if (core != null) {
                freezeWater((ServerLevel) level, core, freezeRadius, iceRadius);
            }
        }
    }

    /** Nearest meteorite core within a spherical radius of the player (Chebyshev box scanned first). */
    private static BlockPos findCore(Level level, BlockPos origin, int radius) {
        var coreBlock = ModRegistration.METEORITE_CORE.get();
        int limit = radius * radius;
        BlockPos best = null;
        int bestSq = limit + 1;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    int dSq = dx * dx + dy * dy + dz * dz;
                    if (dSq > limit || dSq >= bestSq) {
                        continue;
                    }
                    var pos = origin.offset(dx, dy, dz);
                    if (level.getBlockState(pos).is(coreBlock)) {
                        best = pos;
                        bestSq = dSq;
                        if (dSq == 0) {
                            return pos;
                        }
                    }
                }
            }
        }
        return best;
    }

    /** Fills the vanilla frost meter past the decay step and hurts once on entry. */
    private static void chill(Player player) {
        int required = player.getTicksRequiredToFreeze();
        boolean justEntered = player.getTicksFrozen() < required;
        player.setTicksFrozen(Math.max(player.getTicksFrozen(), required + 2));
        if (justEntered) {
            player.hurt(player.damageSources().freeze(), 1.0F);
        }
    }

    /** Freezes standing and flowing water in the core's cold field, leaving living entities untrapped. */
    private static void freezeWater(ServerLevel level, BlockPos core, int freezeRadius, int iceRadius) {
        BlockState nearIce = Blocks.BLUE_ICE.defaultBlockState();
        BlockState farIce = Blocks.PACKED_ICE.defaultBlockState();
        int innerSq = freezeRadius * freezeRadius;
        int outerSq = iceRadius * iceRadius;
        for (int dx = -iceRadius; dx <= iceRadius; dx++) {
            for (int dy = -iceRadius; dy <= iceRadius; dy++) {
                for (int dz = -iceRadius; dz <= iceRadius; dz++) {
                    int dSq = dx * dx + dy * dy + dz * dz;
                    if (dSq > outerSq) {
                        continue;
                    }
                    var pos = core.offset(dx, dy, dz);
                    if (!level.getBlockState(pos).is(Blocks.WATER)) {
                        continue;
                    }
                    // Turning the block a mob is standing in solid would suffocate it; leave that cell
                    // liquid until it steps away.
                    if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                        continue;
                    }
                    level.setBlockAndUpdate(pos, dSq <= innerSq ? nearIce : farIce);
                }
            }
        }
    }
}
