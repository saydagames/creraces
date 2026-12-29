package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.entity.BodyEntity;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Moves half of "state", rounded down to "step", and an equal share of health to a new body (see
 * BodyEntity). Fails if either part would be below "min" or there would be more than "max_parts".
 * <p>"copy_states" and "copy_customizations" are copied to the body, and swap places with the
 * player's when switching bodies. "follow", "follow_start" and "follow_stop" control how it follows
 * the caster. "take_over_on_death" moves the caster into it instead of dying.
 */
public class SplitBodyAction implements ActionRegistry.RaceAction {
    private final ResourceLocation state;
    private final ScalingValue min;
    private final ScalingValue step;
    private final ScalingValue maxParts;
    private final BodyManager.Copied copied;
    private final boolean follow;
    private final ScalingValue followStart;
    private final ScalingValue followStop;
    private final boolean takeOverOnDeath;

    private SplitBodyAction(ResourceLocation state, ScalingValue min, ScalingValue step, ScalingValue maxParts,
            BodyManager.Copied copied, boolean follow, ScalingValue followStart, ScalingValue followStop,
            boolean takeOverOnDeath) {
        this.state = state;
        this.min = min;
        this.step = step;
        this.maxParts = maxParts;
        this.copied = copied;
        this.follow = follow;
        this.followStart = followStart;
        this.followStop = followStop;
        this.takeOverOnDeath = takeOverOnDeath;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        return player instanceof ServerPlayer serverPlayer && BodyManager.split(serverPlayer, state,
                min.evaluate(player, target, slot, interactPos),
                step.evaluate(player, target, slot, interactPos),
                // The config's limit doesn't include the player
                Math.min((int) maxParts.evaluate(player, target, slot, interactPos),
                        CreRacesConfig.MAX_BODIES.get() + 1),
                copied,
                new BodyEntity.Behaviour(follow,
                        followStart.evaluate(player, target, slot, interactPos),
                        followStop.evaluate(player, target, slot, interactPos),
                        takeOverOnDeath));
    }

    /** Shared by split_body and merge_bodies. */
    static ResourceLocation stateId(JsonObject json) {
        ResourceLocation id = IdRef.parse(GsonHelper.getAsString(json, "state"));
        if (id == null) {
            throw new IllegalArgumentException("malformed state id '" + GsonHelper.getAsString(json, "state") + "'");
        }
        return id;
    }

    /** Empty if there is no "key". */
    static List<ResourceLocation> stateIds(JsonObject json, String key) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (String raw : strings(json, key)) {
            ResourceLocation id = IdRef.parse(raw);
            if (id == null) {
                throw new IllegalArgumentException("malformed state id '" + raw + "' in " + key);
            }
            ids.add(id);
        }
        return ids;
    }

    static List<String> strings(JsonObject json, String key) {
        List<String> values = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement element : json.getAsJsonArray(key)) {
                values.add(element.getAsString());
            }
        }
        return values;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("split_body"), json -> new SplitBodyAction(
                stateId(json),
                ScalingValue.fromJson(json, "min", 0.0),
                ScalingValue.fromJson(json, "step", 0.0),
                ScalingValue.fromJson(json, "max_parts", 16.0),
                new BodyManager.Copied(stateIds(json, "copy_states"), strings(json, "copy_customizations")),
                GsonHelper.getAsBoolean(json, "follow", true),
                ScalingValue.fromJson(json, "follow_start", 3.0),
                ScalingValue.fromJson(json, "follow_stop", 1.0),
                GsonHelper.getAsBoolean(json, "take_over_on_death", false)));
    }
}
