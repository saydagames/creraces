package mc.sayda.creraces.engine;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.IPlayerVariables;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Stops entities in the spirit realm and the normal world from targeting or hurting each other,
 * except with #creraces:crosses_spirit_realm damage.
 */
public final class SpiritRealmBarrier {
    public static final TagKey<DamageType> CROSSES = TagKey.create(Registries.DAMAGE_TYPE,
            CreRaces.id("crosses_spirit_realm"));

    private SpiritRealmBarrier() {
    }

    public static void register() {
        EntityEvent.LIVING_HURT.register(SpiritRealmBarrier::onHurt);
    }

    /** Players in the realm and mobs with the tag. Spirit mobs count too, since only players in the realm see them. */
    public static boolean inSpiritRealm(Entity entity) {
        if (entity instanceof IPlayerVariables vars) {
            return vars.isInSpiritRealm();
        }
        return entity.entityTags().contains("creraces:in_spirit_realm")
                || entity.entityTags().contains("creraces:spirit");
    }

    public static boolean apart(Entity one, Entity other) {
        return inSpiritRealm(one) != inSpiritRealm(other);
    }

    private static EventResult onHurt(LivingEntity victim, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker != null && apart(attacker, victim) && !source.is(CROSSES)) {
            return EventResult.interruptFalse();
        }
        return EventResult.pass();
    }
}
