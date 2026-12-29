package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * creraces:mount puts "entity" on "vehicle", creraces:dismount takes it off.
 * creraces:riding_actions runs "actions" on its vehicle or passengers ("on"), or with "recursive"
 * on all of them.
 */
public final class MountActions {
    private MountActions() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("mount"), json -> {
            EntitySelector rider = EntitySelector.fromJson(json, EntitySelector.SELF);
            EntitySelector vehicle = selector(json, "vehicle", EntitySelector.TARGET);
            return (player, target, slot, pos) -> {
                LivingEntity riding = rider.resolve(player, target);
                LivingEntity ridden = vehicle.resolve(player, target);
                return riding != null && ridden != null && riding != ridden && riding.startRiding(ridden, true, true);
            };
        });

        ActionRegistry.register(CreRaces.id("dismount"), json -> {
            EntitySelector rider = EntitySelector.fromJson(json, EntitySelector.SELF);
            return (player, target, slot, pos) -> {
                LivingEntity riding = rider.resolve(player, target);
                if (riding == null || !riding.isPassenger()) {
                    return false;
                }
                riding.stopRiding();
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("riding_actions"), json -> {
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            boolean passengers = GsonHelper.getAsString(json, "on", "vehicle").equals("passengers");
            boolean recursive = GsonHelper.getAsBoolean(json, "recursive", false);
            Condition condition = ConditionRegistry.optional(json, "condition");
            List<ActionRegistry.RaceAction> actions = ActionRegistry.listFromJson(json, "actions");
            return (player, target, slot, pos) -> {
                LivingEntity entity = subject.resolve(player, target);
                if (entity == null) {
                    return false;
                }
                List<Entity> others = new ArrayList<>();
                if (passengers) {
                    addPassengers(entity, recursive, others);
                } else {
                    Entity vehicle = entity.getVehicle();
                    while (vehicle != null) {
                        others.add(vehicle);
                        vehicle = recursive ? vehicle.getVehicle() : null;
                    }
                }
                for (Entity other : others) {
                    if (other instanceof LivingEntity living
                            && (condition == null || condition.evaluate(player, living, slot, pos))) {
                        ActionRegistry.runChain(actions, player, living, slot, pos);
                    }
                }
                return true;
            };
        });
    }

    private static void addPassengers(Entity entity, boolean recursive, List<Entity> into) {
        for (Entity passenger : entity.getPassengers()) {
            into.add(passenger);
            if (recursive) {
                addPassengers(passenger, true, into);
            }
        }
    }

    private static EntitySelector selector(JsonObject json, String key, EntitySelector fallback) {
        if (!json.has(key)) {
            return fallback;
        }
        JsonObject named = new JsonObject();
        named.add("entity", json.get(key));
        return EntitySelector.fromJson(named, fallback);
    }
}
