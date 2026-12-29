package mc.sayda.creraces.client;

import dev.architectury.event.events.client.ClientTickEvent;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.AmbientParticlesTrait;
import mc.sayda.creraces.race.CosmeticIncidents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns the ambient_particles traits of nearby players. Done on the client so your own particles
 * can be hidden in first person.
 */
public final class AmbientParticles {
    /** Vanilla's particle range. */
    private static final double MAX_DISTANCE_SQR = 32.0 * 32.0;

    private AmbientParticles() {
    }

    public static void register() {
        ClientTickEvent.CLIENT_POST.register(AmbientParticles::tick);
    }

    private static void tick(Minecraft client) {
        ClientLevel level = client.level;
        if (client.isPaused() || level == null || client.player == null) {
            return;
        }
        ParticleStatus status = client.options.particles().get();
        if (status == ParticleStatus.MINIMAL) {
            return;
        }
        Entity camera = client.getCameraEntity();
        boolean firstPerson = client.options.getCameraType().isFirstPerson();
        Vec3 cameraPos = client.gameRenderer.getMainCamera().position();
        for (AbstractClientPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(cameraPos) > MAX_DISTANCE_SQR) {
                continue;
            }
            boolean ownView = firstPerson && player == camera;
            boolean hidden = player.isInvisibleTo(client.player);
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
                if (trait instanceof AmbientParticlesTrait ambient && (!ownView || ambient.visibleInFirstPerson())
                        && (!hidden || ambient.visibleWhileInvisible()) && player.tickCount % ambient.interval() == 0
                        && ambient.shownTo(player, client.player)) {
                    spawn(client, player, ambient, status);
                }
            }
        }
    }

    private static void spawn(Minecraft client, AbstractClientPlayer player, AmbientParticlesTrait ambient,
            ParticleStatus status) {
        RandomSource random = player.getRandom();
        int rgb = ambient.tint() != null ? CosmeticIncidents.tintFor(player, ambient.tint()) : -1;
        double y = player.getY() + player.getBbHeight() * ambient.height();
        for (int i = 0; i < ambient.count(); i++) {
            // Vanilla drops about a third on "Decreased"
            if (status == ParticleStatus.DECREASED && random.nextInt(3) == 0) {
                continue;
            }
            Particle particle = client.particleEngine.createParticle(ambient.particle(),
                    player.getX() + ambient.offsetX() + random.nextGaussian() * ambient.spreadX(),
                    y + random.nextGaussian() * ambient.spreadY(),
                    player.getZ() + ambient.offsetZ() + random.nextGaussian() * ambient.spreadZ(),
                    random.nextGaussian() * ambient.speed(),
                    random.nextGaussian() * ambient.speed(),
                    random.nextGaussian() * ambient.speed());
            if (particle instanceof SingleQuadParticle quad && rgb >= 0) {
                quad.setColor((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F);
            }
        }
    }
}
