package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Changes effects on the player: "duration" is a multiplier, "amplifier" is added. Applies to all
 * effects without "effects". Infinite effects stay infinite.
 */
public class EffectModifierTrait implements TraitRegistry.RaceTrait {
    @Nullable
    private final Condition condition;
    private final ScalingValue duration;
    private final ScalingValue amplifier;
    private final List<String> effects;

    EffectModifierTrait(JsonObject json) {
        this.condition = ConditionRegistry.optional(json, "condition");
        this.duration = ScalingValue.fromJson(json, "duration", 1.0);
        this.amplifier = ScalingValue.fromJson(json, "amplifier", 0.0);
        this.effects = GsonHelper.getStringList(json, "effects").stream()
                .map(EffectModifierTrait::withNamespace).toList();
    }

    @Override
    public MobEffectInstance modifyEffect(Player player, MobEffectInstance effect) {
        if (!matches(effect.getEffect())
                || (condition != null && !condition.evaluate(player, null, null, null))) {
            return effect;
        }
        int ticks = effect.isInfiniteDuration() ? effect.getDuration()
                : (int) Math.max(1, Math.round(effect.getDuration() * duration.evaluate(player)));
        int level = (int) Math.max(0, effect.getAmplifier() + Math.round(amplifier.evaluate(player)));
        return new MobEffectInstance(effect.getEffect(), ticks, level, effect.isAmbient(), effect.isVisible(),
                effect.showIcon());
    }

    private boolean matches(MobEffect effect) {
        if (effects.isEmpty()) {
            return true;
        }
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        for (String entry : effects) {
            if (entry.startsWith("#")) {
                ResourceLocation tag = ResourceLocation.tryParse(entry.substring(1));
                if (tag != null
                        && BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect)
                                .is(TagKey.create(Registries.MOB_EFFECT, tag))) {
                    return true;
                }
            } else if (id != null && id.toString().equals(entry)) {
                return true;
            }
        }
        return false;
    }

    /** Defaults to the minecraft namespace. */
    private static String withNamespace(String entry) {
        boolean tag = entry.startsWith("#");
        String id = tag ? entry.substring(1) : entry;
        return (tag ? "#" : "") + (id.contains(":") ? id : "minecraft:" + id);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("effect_modifier"), EffectModifierTrait::new);
    }
}
