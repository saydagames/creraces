package mc.sayda.creraces.race;

import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.registry.ModEntities;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * Makes undead, aquatic and arthropod players count as creraces:undead_player,
 * creraces:aquatic_player and creraces:arthropod_player in entity tags. Those types are in
 * #minecraft:undead, #minecraft:aquatic and #minecraft:arthropod.
 */
public final class StandInEntityTypes {
    private StandInEntityTypes() {}

    /** Checks the entity's own type and its stand-ins. */
    public static boolean is(Entity entity, TagKey<EntityType<?>> tag) {
        return entity.is(tag) || standInIs(entity, tag);
    }

    /** Checks only the stand-ins. */
    public static boolean standInIs(@Nullable Entity entity, TagKey<EntityType<?>> tag) {
        return anyMatch(entity, type -> type.builtInRegistryHolder().is(tag));
    }

    /** Only players have stand-ins. */
    public static boolean anyMatch(@Nullable Entity entity, Predicate<EntityType<?>> test) {
        if (!(entity instanceof IPlayerVariables vars))
            return false;

        Identifier raceId = vars.getRace();
        Race race = raceId != null ? RaceRegistry.get(raceId) : null;
        boolean undead = vars.isUndead() || (race != null && race.isUndead());
        boolean aquatic = vars.isAquatic() || (race != null && race.isAquatic());
        boolean arthropod = race != null && race.isArthropod();

        return (undead && test.test(ModEntities.UNDEAD_PLAYER.get()))
                || (aquatic && test.test(ModEntities.AQUATIC_PLAYER.get()))
                || (arthropod && test.test(ModEntities.ARTHROPOD_PLAYER.get()));
    }

    /** Makes a target selector skip entities with a stand-in in the tag. */
    public static TargetingConditions.Selector excluding(TargetingConditions.Selector selector,
            TagKey<EntityType<?>> tag) {
        return (target, level) -> selector.test(target, level) && !standInIs(target, tag);
    }
}
