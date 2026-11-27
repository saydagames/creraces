package mc.sayda.creraces.client;

import dev.architectury.event.events.client.ClientTickEvent;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.AmbientParticlesTrait;
import mc.sayda.creraces.race.CosmeticIncidents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Spawns the ambient_particles traits of the players around the viewer. They are made here rather
 * than sent by the server so that the player the camera looks out of, in first person, can be left
 * out: their own particles would only be in the way.
 */
public final class AmbientParticles {
    /** Vanilla spawns no particles further from the camera than this. */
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
        Vec3 cameraPos = client.gameRenderer.getMainCamera().getPosition();
        for (AbstractClientPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isInvisibleTo(client.player)
                    || player.distanceToSqr(cameraPos) > MAX_DISTANCE_SQR) {
                continue;
            }
            boolean ownView = firstPerson && player == camera;
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
                if (trait instanceof AmbientParticlesTrait ambient && (!ownView || ambient.visibleInFirstPerson())
                        && player.tickCount % ambient.interval() == 0) {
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
            // Like vanilla, the "Decreased" setting drops about a third of them.
            if (status == ParticleStatus.DECREASED && random.nextInt(3) == 0) {
                continue;
            }
            Particle particle = client.particleEngine.createParticle(ambient.particle(),
                    player.getX() + random.nextGaussian() * ambient.spreadX(),
                    y + random.nextGaussian() * ambient.spreadY(),
                    player.getZ() + random.nextGaussian() * ambient.spreadZ(),
                    random.nextGaussian() * ambient.speed(),
                    random.nextGaussian() * ambient.speed(),
                    random.nextGaussian() * ambient.speed());
            if (particle != null && rgb >= 0) {
                particle.setColor((rgb >> 16 & 0xFF) / 255F, (rgb >> 8 & 0xFF) / 255F, (rgb & 0xFF) / 255F);
            }
        }
    }
}
