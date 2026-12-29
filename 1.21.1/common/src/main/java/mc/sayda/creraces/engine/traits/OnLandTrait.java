package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Runs when the player lands. event:fall_distance is how far they fell. */
public class OnLandTrait extends EventTrait {
    private final ResourceLocation trackedId;
    private final ResourceLocation wasOnGroundStateId;
    private final ResourceLocation fallStateId;

    OnLandTrait(JsonObject json) {
        super(json, null);
        ResourceLocation id = TraitIds.of(json);
        this.trackedId = id;
        this.wasOnGroundStateId = id.withSuffix("_was_on_ground");
        this.fallStateId = id.withSuffix("_fall_distance");
    }

    @Override
    public void tick(Player player) {
        if (player.level().isClientSide()) {
            return;
        }
        DataUtils.getVariables(player).ifPresent(vars -> {
            boolean onGround = player.onGround();
            // New players count as on the ground, or this would run after spawning
            boolean wasOnGround = vars.getPersistentState(wasOnGroundStateId) > 0.5
                    || !vars.getTraitTimers().containsKey(trackedId);

            if (onGround && !wasOnGround) {
                // Vanilla has already reset it, so use the last value
                float fallen = (float) vars.getPersistentState(fallStateId);
                fire(player, null, player.getOnPos(), EventContext.ofFall(fallen));
            }
            vars.setPersistentState(fallStateId, onGround ? 0.0 : player.fallDistance);
            vars.setPersistentState(wasOnGroundStateId, onGround ? 1.0 : 0.0);
            // Only marks the player as tracked
            vars.setTraitTimer(trackedId, 1);
        });
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("on_land"), OnLandTrait::new);
    }
}
