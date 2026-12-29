package mc.sayda.creraces.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class VeilMistParticle extends SingleQuadParticle {
    private static final float PEAK_ALPHA = 0.55f;

    protected VeilMistParticle(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        this.quadSize = 0.6f + level.getRandom().nextFloat() * 0.8f;
        this.lifetime = 140 + level.getRandom().nextInt(80);
        this.hasPhysics = false;
        this.xd = (level.getRandom().nextDouble() - 0.5) * 0.006;
        this.yd = 0;
        this.zd = (level.getRandom().nextDouble() - 0.5) * 0.006;
        this.alpha = 0f;
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        this.move(this.xd, this.yd, this.zd);
        float progress = (float) this.age / this.lifetime;
        this.alpha = progress < 0.15f
                ? progress / 0.15f * PEAK_ALPHA
                : (progress > 0.7f ? (1.0f - progress) / 0.3f * PEAK_ALPHA : PEAK_ALPHA);
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Provider(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level,
                double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new VeilMistParticle(level, x, y, z, spriteSet.get(random));
        }
    }
}
