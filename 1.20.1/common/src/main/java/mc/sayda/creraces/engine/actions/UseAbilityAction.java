package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityIncidents;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Uses "ability" as if it was in a slot, even if the race doesn't have it, with its condition, cost
 * and cooldown. Fails if it doesn't run.
 */
public final class UseAbilityAction {
    private UseAbilityAction() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("use_ability"), json -> {
            ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "ability"));
            if (id == null) {
                throw new IllegalArgumentException("malformed ability id");
            }
            return (player, target, slot, pos) -> {
                Ability ability = AbilityRegistry.get(id);
                return ability != null && player instanceof ServerPlayer serverPlayer
                        && AbilityIncidents.use(serverPlayer, ability, null);
            };
        });
    }
}
