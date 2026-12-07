package cn.dancingsnow.neoecoprototype.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.DustParticleBase;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;

/** A dust particle with our sprite sheet. The fade/colour/scale behaviour is vanilla's. */
public final class MigrationParticle extends DustParticleBase<MigrationParticleOptions> {

    private MigrationParticle(ClientLevel level, double x, double y, double z,
                              double dx, double dy, double dz,
                              MigrationParticleOptions options, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz, options, sprites);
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
