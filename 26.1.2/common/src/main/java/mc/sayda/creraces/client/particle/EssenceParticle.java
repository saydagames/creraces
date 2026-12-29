package mc.sayda.creraces.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

/** A drifting mote in an essence's colour. */
public class EssenceParticle extends VeilEmberParticle {

    protected EssenceParticle(ClientLevel level, double x, double y, double z,
            float r, float g, float b, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.rCol = r;
        this.gCol = g;
        this.bCol = b;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            // The speeds hold the RGB colour
            return new EssenceParticle(level, x, y, z,
                    (float) xSpeed, (float) ySpeed, (float) zSpeed, spriteSet.get(random));
        }
    }
}
