package mc.sayda.creraces.race;

import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.PassThroughEntitiesTrait;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * creraces:pass_through_entities, works if either of the two has it. Spirits in a body don't
 * collide with anything, or they would push the body.
 */
public final class EntityCollisionRules {
    private EntityCollisionRules() {
    }

    public static boolean passThrough(Entity first, Entity second) {
        return disembodied(first) || disembodied(second) || passes(first, second) || passes(second, first);
    }

    private static boolean disembodied(Entity entity) {
        return entity instanceof LivingEntity living && Possession.isPossessing(living);
    }

    private static boolean passes(Entity entity, Entity other) {
        if (!(entity instanceof Player player) || !(other instanceof LivingEntity living)) {
            return false;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof PassThroughEntitiesTrait passing && passing.passesThrough(player, living)) {
                return true;
            }
        }
        return false;
    }
}
