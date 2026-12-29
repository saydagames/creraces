package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Saves the player from dying, before any totem would. Leaves them at half a heart and runs the actions. */
public class PreventDeathTrait extends EventTrait {
    PreventDeathTrait(JsonObject json) {
        super(json, null);
    }

    @Override
    public boolean preventsDeath(Player player, DamageSource source, float damage) {
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        EventContext event = EventContext.ofDamage(source, damage);
        if (!allows(player, attacker, null, event)) {
            return false;
        }
        player.setHealth(1.0F);
        fire(player, attacker, null, event);
        return true;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("prevent_death"), PreventDeathTrait::new);
    }
}
