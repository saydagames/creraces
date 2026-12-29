package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.Set;

/** Runs when the player right-clicks an entity. Cancels the click if the actions succeed. */
public class EntityInteractionTrait extends EventTrait {
    EntityInteractionTrait(JsonObject json) {
        super(json, Set.of("all"));
    }

    @Override
    public boolean onEntityInteraction(Player player, LivingEntity target) {
        return hasActions() && fire(player, target, null, EventContext.NONE);
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("entity_interaction"), EntityInteractionTrait::new);
    }
}
