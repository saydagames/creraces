package mc.sayda.creraces.race;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Mobs in a race's defended_by_entities attack whoever hurts the player. */
public class SocialPassivesEvent {
    public static void register() {
        EntityEvent.LIVING_HURT.register(SocialPassivesEvent::onPlayerHurt);
    }

    private static EventResult onPlayerHurt(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof Player player)) {
            return EventResult.pass();
        }

        if (player.level().isClientSide()) {
            return EventResult.pass();
        }

        if (!(source.getEntity() instanceof LivingEntity attacker)) {
            return EventResult.pass();
        }

        List<String> defenders = SocialPassivesHelper.getDefenders(player);
        if (defenders.isEmpty()) {
            return EventResult.pass();
        }

        Level level = player.level();
        AABB searchBox = player.getBoundingBox().inflate(CreRacesConfig.RACE_SOCIAL_DEFENSE_RANGE.get());
        List<Mob> nearbyMobs = level.getEntitiesOfClass(Mob.class, searchBox,
                mob -> SocialPassivesHelper.defendsRace(player, mob));

        // Unless they already have a target
        for (Mob defender : nearbyMobs) {
            if (defender.getTarget() == null || defender.getTarget() == player) {
                defender.setTarget(attacker);
            }
        }

        return EventResult.pass();
    }
}
