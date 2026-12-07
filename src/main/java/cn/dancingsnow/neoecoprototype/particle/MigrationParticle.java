package cn.dancingsnow.neoecoprototype.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DustParticleBase;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import org.joml.Vector3f;

/** A dust particle with our sprite sheet. The fade/colour/scale behaviour is vanilla's. */
public final class MigrationParticle extends DustParticleBase<MigrationParticleOptions> {

    private MigrationParticle(ClientLevel level, double x, double y, double z,
                              double dx, double dy, double dz,
                              MigrationParticleOptions options, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz, options, sprites);
        // DustParticleBase only reads getScale(); vanilla's DustParticle subclass is what seeds rCol/gCol/bCol
        // from the options' colour. Without this block every tier renders the same default white.
        float shade = this.random.nextFloat() * 0.4F + 0.6F;
        Vector3f color = options.color();
        this.rCol = this.randomizeColor(color.x(), shade);
        this.gCol = this.randomizeColor(color.y(), shade);
        this.bCol = this.randomizeColor(color.z(), shade);
    }

    /** Mirrors vanilla DustParticle.Provider: the SpriteSet comes from registerSpriteSet. */
    public static final class Provider implements ParticleProvider<MigrationParticleOptions> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(MigrationParticleOptions options, ClientLevel level,
                                       double x, double y, double z,
                                       double dx, double dy, double dz) {
            return new MigrationParticle(level, x, y, z, dx, dy, dz, options, sprites);
        }
    }
}
