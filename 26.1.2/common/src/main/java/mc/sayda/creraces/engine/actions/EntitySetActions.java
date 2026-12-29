package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.EntitySets;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.engine.traits.EntitySetTrait;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * The caster's named lists of entities (see EntitySetTrait):
 * <ul>
 * <li>creraces:modify_entity_set adds or removes the target, or clears the set. "duration" makes an
 * entry expire.</li>
 * <li>creraces:entity_set_actions runs "actions" on every loaded entity in the set that passes
 * "condition", oldest first unless "reverse", and at most "limit" of them.</li>
 * </ul>
 */
public final class EntitySetActions {
    private EntitySetActions() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("modify_entity_set"), json -> {
            String set = EntitySets.name(GsonHelper.getAsString(json, "set"));
            String operation = GsonHelper.getAsString(json, "operation", "add");
            if (!operation.equals("add") && !operation.equals("remove") && !operation.equals("clear")) {
                throw new IllegalArgumentException("unknown operation '" + operation + "' (add, remove, clear)");
            }
            ScalingValue duration = json.has("duration") ? ScalingValue.fromJson(json, "duration", 0.0) : null;
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.TARGET);
            return (player, target, slot, pos) -> {
                IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
                if (!(player instanceof ServerPlayer owner) || vars == null) {
                    return true;
                }
                EntitySets sets = vars.getEntitySets();
                if (operation.equals("clear")) {
                    for (UUID id : sets.members(set)) {
                        sets.remove(set, id);
                        EntitySetTrait.removed(owner, set, EntitySetTrait.find(owner.level().getServer(), id));
                    }
                } else {
                    LivingEntity entity = subject.resolve(player, target);
                    if (entity == null || entity.isRemoved()) {
                        return true;
                    }
                    if (operation.equals("add")) {
                        long until = duration == null ? EntitySets.NEVER
                                : owner.level().getGameTime() + (long) duration.evaluate(player, target, slot, pos);
                        if (sets.add(set, entity.getUUID(), until)) {
                            EntitySetTrait.added(owner, set, entity);
                        }
                    } else if (sets.remove(set, entity.getUUID())) {
                        EntitySetTrait.removed(owner, set, entity);
                    }
                }
                BoundaryHandler.resyncVariables(owner, owner);
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("entity_set_actions"), json -> {
            String set = EntitySets.name(GsonHelper.getAsString(json, "set"));
            List<ActionRegistry.RaceAction> actions = ActionRegistry.listFromJson(json, "actions");
            @Nullable
            Condition condition = json.has("condition") ? ConditionRegistry.fromJson(json.getAsJsonObject("condition"))
                    : null;
            int limit = GsonHelper.getAsInt(json, "limit", 0);
            boolean reverse = GsonHelper.getAsBoolean(json, "reverse", false);
            return (player, target, slot, pos) -> {
                if (!(player instanceof ServerPlayer owner)) {
                    return true;
                }
                List<UUID> members = DataUtils.getVariables(owner)
                        .map(vars -> vars.getEntitySets().members(set)).orElseGet(ArrayList::new);
                if (reverse) {
                    Collections.reverse(members);
                }
                int done = 0;
                for (UUID id : members) {
                    LivingEntity entity = EntitySetTrait.find(owner.level().getServer(), id);
                    if (entity == null || condition != null && !condition.evaluate(player, entity, slot, pos)) {
                        continue;
                    }
                    ActionRegistry.runChain(actions, player, entity, slot, pos);
                    if (limit > 0 && ++done >= limit) {
                        break;
                    }
                }
                return true;
            };
        });
    }
}
