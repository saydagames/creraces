package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** Covers the player's screen with a "color" or "texture". "strength" is from 0 to 1. Drawn by ScreenOverlays. */
public class ScreenOverlayTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;
    private final int color;
    private final ScalingValue strength;
    @Nullable
    private final ResourceLocation texture;

    ScreenOverlayTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
        this.color = GsonHelper.getAsColor(json, "color", 0xFFFFFF) & 0xFFFFFF;
        this.strength = ScalingValue.fromJson(json, "strength", 0.5);
        this.texture = json.has("texture")
                ? ResourceLocation.tryParse(GsonHelper.getAsString(json, "texture")) : null;
    }

    public boolean holds(Player player) {
        return condition == null || condition.evaluate(player, null, null, null);
    }

    /** As 0xRRGGBB. */
    public int color() {
        return color;
    }

    public float strength(Player player) {
        return (float) Math.max(0, Math.min(1, strength.evaluate(player)));
    }

    @Nullable
    public ResourceLocation texture() {
        return texture;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("screen_overlay"), ScreenOverlayTrait::new);
    }
}
