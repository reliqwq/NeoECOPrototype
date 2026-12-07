package cn.dancingsnow.neoecoprototype.particle;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ScalableParticleOptionsBase;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import org.joml.Vector3f;

/** The migration drive's own spark: same colour-per-tier and scale as the dust particle it replaces, but a
 * type of our own so its sprite sheet stays independent of vanilla's redstone dust. */
public final class MigrationParticleOptions extends ScalableParticleOptionsBase {

    public static final MapCodec<MigrationParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    ExtraCodecs.VECTOR3F.fieldOf("color").forGetter(MigrationParticleOptions::color),
                    SCALE.fieldOf("scale").forGetter(MigrationParticleOptions::getScale)
            ).apply(instance, MigrationParticleOptions::new));

    public static final StreamCodec<ByteBuf, MigrationParticleOptions> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F, MigrationParticleOptions::color,
            ByteBufCodecs.FLOAT, MigrationParticleOptions::getScale,
            MigrationParticleOptions::new);

    private final Vector3f color;

    public MigrationParticleOptions(Vector3f color, float scale) {
        super(scale);
        this.color = color;
    }

    public Vector3f color() {
        return color;
    }

    @Override
    public ParticleType<?> getType() {
        return MigrationParticleType.INSTANCE;
    }
}
