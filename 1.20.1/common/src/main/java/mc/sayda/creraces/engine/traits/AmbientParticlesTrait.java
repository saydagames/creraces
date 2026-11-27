package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.actions.SpawnParticlesAction;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.particles.ParticleOptions;

import javax.annotation.Nullable;

/**
 * Particles that keep coming off the player, such as a fairy's sparkle. Each client spawns them for
 * the players it can see (see client.AmbientParticles), which is what lets a player in first person
 * be spared their own: "visible_in_first_person" is false unless set.
 */
public class AmbientParticlesTrait implements TraitRegistry.RaceTrait {
    private final ParticleOptions particle;
    /** A "#RRGGBB" tint, or a {customization} placeholder holding one. */
    @Nullable
    private final String tint;
    private final int count;
    private final int interval;
    private final double spreadX;
    private final double spreadY;
    private final double spreadZ;
    private final double speed;
    private final double height;
    private final boolean visibleInFirstPerson;

    AmbientParticlesTrait(JsonObject json) {
        this.particle = SpawnParticlesAction.particleFromJson(json);
        this.tint = json.has("tint") ? GsonHelper.getAsString(json, "tint") : null;
        this.count = GsonHelper.getAsInt(json, "count", 1);
        this.interval = GsonHelper.getAsInt(json, "interval", 1);
        if (count < 1 || interval < 1) {
            throw new IllegalArgumentException("count and interval must be at least 1");
        }
        double spread = GsonHelper.getAsDouble(json, "spread", 0.1);
        this.spreadX = GsonHelper.getAsDouble(json, "spread_x", spread);
        this.spreadY = GsonHelper.getAsDouble(json, "spread_y", spread);
        this.spreadZ = GsonHelper.getAsDouble(json, "spread_z", spread);
        this.speed = GsonHelper.getAsDouble(json, "speed", 0.01);
        this.height = GsonHelper.getAsDouble(json, "height", 0.5);
        this.visibleInFirstPerson = GsonHelper.getAsBoolean(json, "visible_in_first_person", false);
    }

    public ParticleOptions particle() {
        return particle;
    }

    @Nullable
    public String tint() {
        return tint;
    }

    public int count() {
        return count;
    }

    public int interval() {
        return interval;
    }

    public double spreadX() {
        return spreadX;
    }

    public double spreadY() {
        return spreadY;
    }

    public double spreadZ() {
        return spreadZ;
    }

    public double speed() {
        return speed;
    }

    /** Where on the player they appear, as a share of the player's height. */
    public double height() {
        return height;
    }

    public boolean visibleInFirstPerson() {
        return visibleInFirstPerson;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("ambient_particles"), AmbientParticlesTrait::new);
    }
}
