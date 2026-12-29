package mc.sayda.creraces.engine.condition;

import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.ItemFilter;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/** Conditions about the running event (see EventContext). False without one. */
@SuppressWarnings("null")
final class EventConditions {
    private EventConditions() {
    }

    static void register() {
        // Takes an id or #tag
        ConditionRegistry.register(ConditionRegistry.id("damage_type"), json -> {
            String type = GsonHelper.getAsString(json, "damage_type");
            if (type.startsWith("#")) {
                ResourceLocation tagId = ResourceLocation.tryParse(type.substring(1));
                if (tagId == null) {
                    throw new IllegalArgumentException("malformed damage type tag '" + type + "'");
                }
                TagKey<DamageType> tag = TagKey.create(Registries.DAMAGE_TYPE, tagId);
                return (player, target, slot, pos) -> {
                    DamageSource source = EventContext.current().damageSource();
                    return source != null && source.is(tag);
                };
            }
            ResourceLocation typeId = ResourceLocation.tryParse(type);
            if (typeId == null) {
                throw new IllegalArgumentException("malformed damage type '" + type + "'");
            }
            return (player, target, slot, pos) -> {
                DamageSource source = EventContext.current().damageSource();
                return source != null && source.typeHolder().unwrapKey()
                        .map(key -> key.location().equals(typeId)).orElse(false);
            };
        });

        // The projectile or attacker with "direct", otherwise who caused it, like the shooter
        ConditionRegistry.register(ConditionRegistry.id("damage_source"), json -> {
            String type = GsonHelper.getAsString(json, "entity_type");
            ResourceLocation id = ResourceLocation.tryParse(type.startsWith("#") ? type.substring(1) : type);
            if (id == null) {
                throw new IllegalArgumentException("malformed entity type '" + type + "'");
            }
            TagKey<EntityType<?>> tag = type.startsWith("#") ? TagKey.create(Registries.ENTITY_TYPE, id) : null;
            boolean direct = GsonHelper.getAsBoolean(json, "direct", true);
            return (player, target, slot, pos) -> {
                DamageSource source = EventContext.current().damageSource();
                Entity entity = source == null ? null : direct ? source.getDirectEntity() : source.getEntity();
                return entity != null
                        && (tag != null ? entity.getType().is(tag) : EntityType.getKey(entity.getType()).equals(id));
            };
        });

        // See ItemFilter
        ConditionRegistry.register(ConditionRegistry.id("event_item"), json -> {
            ItemFilter filter = ItemFilter.fromJson(json);
            return (player, target, slot, pos) -> filter.matches(EventContext.current().item(), player);
        });

        ConditionRegistry.register(ConditionRegistry.id("event_ability"), json -> {
            ResourceLocation ability = ResourceLocation.tryParse(GsonHelper.getAsString(json, "ability"));
            if (ability == null) {
                throw new IllegalArgumentException("malformed ability id");
            }
            return (player, target, slot, pos) -> ability.equals(EventContext.current().ability());
        });
    }
}
