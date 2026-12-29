package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.actions.SpawnParticlesAction;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Particles around the player, spawned by each client that sees them (see client.AmbientParticles).
 * The player only sees their own in first person with "visible_in_first_person", and invisible
 * players only have them with "visible_while_invisible". "viewer_condition" is checked with the
 * viewer as the target.
 */
public class AmbientParticlesTrait implements TraitRegistry.RaceTrait {
    private final ParticleOptions particle;
    /** "#RRGGBB" or a {customization}. */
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
    private final double offsetX;
    private final double offsetZ;
    private final boolean visibleWhileInvisible;
    @Nullable
    private final Condition viewers;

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
        this.offsetX = GsonHelper.getAsDouble(json, "offset_x", 0);
        this.offsetZ = GsonHelper.getAsDouble(json, "offset_z", 0);
        this.visibleWhileInvisible = GsonHelper.getAsBoolean(json, "visible_while_invisible", false);
        this.viewers = ConditionRegistry.optional(json, "viewer_condition");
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

    /** As a fraction of the player's height. */
    public double height() {
        return height;
    }

    public boolean visibleInFirstPerson() {
        return visibleInFirstPerson;
    }

    public double offsetX() {
        return offsetX;
    }

    public double offsetZ() {
        return offsetZ;
    }

    public boolean visibleWhileInvisible() {
        return visibleWhileInvisible;
    }

    public boolean shownTo(Player player, Player viewer) {
        return viewers == null || viewers.evaluate(player, viewer, null, null);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("ambient_particles"), AmbientParticlesTrait::new);
    }
}
