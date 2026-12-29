package mc.sayda.creraces.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** A plain particle that drifts and doesn't fall. */
public class SpriteParticle extends TextureSheetParticle {
    public static final Settings SPARKLE = new Settings(5, 0.1F, 0.2, true, false);
    public static final Settings FEATHER = new Settings(7, 0.2F, 1.0, true, false);
    /** Translucent and without collision. */
    public static final Settings PUFF = new Settings(7, 0.2F, 0.6, false, true);

    private final boolean translucent;

    protected SpriteParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
            SpriteSet sprites, Settings settings) {
        super(level, x, y, z);
        this.setSize(settings.size(), settings.size());
        this.lifetime = settings.lifetime();
        this.gravity = 0F;
        this.hasPhysics = settings.physics();
        this.xd = vx * settings.motionScale();
        this.yd = vy * settings.motionScale();
        this.zd = vz * settings.motionScale();
        this.translucent = settings.translucent();
        this.pickSprite(sprites);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return translucent ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    /** {@code size} is the collision size, and the lifetime is in ticks. */
    public record Settings(int lifetime, float size, double motionScale, boolean physics, boolean translucent) {
        public ParticleProvider<SimpleParticleType> provider(SpriteSet sprites) {
            return (type, level, x, y, z, vx, vy, vz) -> new SpriteParticle(level, x, y, z, vx, vy, vz, sprites, this);
        }
    }
}
