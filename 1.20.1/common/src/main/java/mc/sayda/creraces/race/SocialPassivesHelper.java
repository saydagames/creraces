package mc.sayda.creraces.race;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Checks entities against a race's social passives. Entries can be entity ids ("minecraft:zombie")
 * or tags ("#minecraft:undead"), and a "!" in front excludes them.
 */
public class SocialPassivesHelper {
    private static final Map<String, TagKey<EntityType<?>>> TAG_CACHE = new ConcurrentHashMap<>();

    @SuppressWarnings("null")
    private static TagKey<EntityType<?>> getOrCreateTag(@Nonnull String path) {
        return TAG_CACHE.computeIfAbsent(path, p -> TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(p)));
    }

    public static boolean isHatedBy(Player player, LivingEntity entity) {
        return matchesAnyEntry(entity, RacePassives.of(player).hatedByEntities());
    }

    public static boolean isRespectedBy(Player player, LivingEntity entity) {
        return matchesAnyEntry(entity, RacePassives.of(player).respectedByEntities());
    }

    public static boolean defendsRace(Player player, LivingEntity entity) {
        return matchesAnyEntry(entity, RacePassives.of(player).defendedByEntities());
    }

    public static List<String> getDefenders(Player player) {
        return RacePassives.of(player).defendedByEntities();
    }

    /** True if any entry matches and none excludes it. */
    private static boolean matchesAnyEntry(LivingEntity entity, List<String> entries) {
        EntityType<?> entityType = entity.getType();
        ResourceLocation entityId = EntityType.getKey(entityType);

        boolean included = false;
        for (String entry : entries) {
            if (!entry.startsWith("!") && matchesEntry(entity, entityType, entityId, entry)) {
                included = true;
                break;
            }
        }
        if (!included) {
            return false;
        }

        for (String entry : entries) {
            if (entry.startsWith("!") && matchesEntry(entity, entityType, entityId, entry.substring(1))) {
                return false;
            }
        }
        return true;
    }

    /** {@code entry} is an entity id or #tag. */
    private static boolean matchesEntry(LivingEntity entity, EntityType<?> entityType, ResourceLocation entityId,
            String spec) {
        if (!spec.startsWith("#")) {
            return entityId.toString().equals(spec);
        }

        String tagPath = spec.substring(1);
        if (entityType.is(getOrCreateTag(tagPath))) {
            return true;
        }

        // There is no such tag in 1.20.1, so use the mob type. LivingEntityMixin makes undead players UNDEAD as well
        return tagPath.equals("minecraft:undead") && entity.getMobType() == MobType.UNDEAD;
    }
}
