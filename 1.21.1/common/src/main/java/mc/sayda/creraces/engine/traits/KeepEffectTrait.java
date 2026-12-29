package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.actions.ApplyEffectAction;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Keeps "effect" or "effects" on the player while "condition" holds. Only removes what it added
 * itself, so potions of the same effect stay.
 */
@SuppressWarnings("null")
public class KeepEffectTrait extends PeriodicTrait {
    private final List<ApplyEffectAction.EffectData> effects;
    private final boolean ambient;
    private final boolean visible;
    private final boolean showIcon;
    @Nullable
    private final Condition condition;

    KeepEffectTrait(JsonObject json) {
        super(TraitIds.of(json), ScalingValue.fromJson(json, "interval", 1.0));
        this.effects = ApplyEffectAction.EffectData.listFromJson(json);
        this.visible = GsonHelper.getAsBoolean(json, "visible", true);
        this.ambient = GsonHelper.getAsBoolean(json, "ambient", true);
        this.showIcon = GsonHelper.getAsBoolean(json, "show_icon", visible);
        this.condition = ConditionRegistry.optional(json, "condition");
    }

    @Override
    protected boolean shouldExecute(Player player, IPlayerVariables vars) {
        return true;
    }

    @Override
    protected void execute(Player player, IPlayerVariables vars) {
        boolean wanted = condition == null || condition.evaluate(player, null, null, null);
        for (ApplyEffectAction.EffectData data : effects) {
            ResourceLocation effectId = data.effect().unwrapKey().map(ResourceKey::location).orElse(null);
            if (effectId == null) {
                continue;
            }
            // To not remove someone else's effect later
            ResourceLocation appliedId = traitId.withSuffix("/" + effectId.getNamespace() + "/" + effectId.getPath());
            int amplifier = (int) Math.round(data.amplifier().evaluate(player));
            MobEffectInstance current = player.getEffect(data.effect());
            boolean ours = current != null && isOurs(current, amplifier);

            if (wanted && !RaceUtils.isImmuneToEffect(player, effectId)) {
                if (current != null && current.isInfiniteDuration() && !ours
                        && vars.getPersistentState(appliedId) > 0) {
                    // Vanilla never lowers the amplifier, so remove ours first
                    player.removeEffect(data.effect());
                }
                player.addEffect(new MobEffectInstance(data.effect(), MobEffectInstance.INFINITE_DURATION, amplifier,
                        ambient, visible, showIcon));
                vars.setPersistentState(appliedId, 1.0);
            } else if (vars.getPersistentState(appliedId) > 0) {
                if (current == null) {
                    vars.setPersistentState(appliedId, 0.0);
                } else if (ours) {
                    player.removeEffect(data.effect());
                    vars.setPersistentState(appliedId, 0.0);
                }
                // A stronger potion is active, ours goes when it runs out
            }
        }
    }

    private boolean isOurs(MobEffectInstance instance, int amplifier) {
        return instance.isInfiniteDuration() && instance.getAmplifier() == amplifier
                && instance.isAmbient() == ambient && instance.isVisible() == visible;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("keep_effect"), KeepEffectTrait::new);
    }
}
