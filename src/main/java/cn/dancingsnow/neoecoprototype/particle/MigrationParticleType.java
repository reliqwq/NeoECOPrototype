package cn.dancingsnow.neoecoprototype.particle;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** Registered on the particle-type registry; the sprite sheet is ours alone. */
public final class MigrationParticleType extends ParticleType<MigrationParticleOptions> {

    public static final MigrationParticleType INSTANCE = new MigrationParticleType();

    private MigrationParticleType() {
        // true: never allow the /particle throttle to cull these - a migration is a one-off event.
        super(true);
    }

    @Override
    public MapCodec<MigrationParticleOptions> codec() {
        return MigrationParticleOptions.CODEC;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, MigrationParticleOptions> streamCodec() {
        return MigrationParticleOptions.STREAM_CODEC;
    }
}
