package mc.sayda.creraces.util;

import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModDamageTags;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;

/**
 * Critical strikes with creraces:crit_rate and creraces:crit_damage, for everything not in
 * #creraces:cannot_critically_strike. Above 100% it can crit again, with 85% of the last one's
 * damage. Vanilla's jump crits deal at least the crit damage.
 * <p>Adapted from Apothic Attributes by Shadows_of_Fire,
 * https://github.com/Shadows-of-Fire/Apothic-Attributes, MIT License
 * (META-INF/licenses/apothic_attributes.txt). Does nothing if that mod is installed, since it
 * handles crits itself.
 */
public final class CriticalStrikes {
    private CriticalStrikes() {
    }

    /** Returns the damage after crits. */
    public static float roll(LivingEntity victim, DamageSource source, float amount) {
        Holder<Attribute> critRate = ModAttributes.CRIT_RATE;
        if (ModAttributes.isApothicLoaded() || critRate == null || victim.level().isClientSide()
                || !(source.getEntity() instanceof LivingEntity attacker)
                || !attacker.getAttributes().hasAttribute(critRate)
                || source.is(ModDamageTags.CANNOT_CRITICALLY_STRIKE))
            return amount;

        double chance = attacker.getAttributeValue(critRate);
        float critDamage = critDamage(attacker);
        RandomSource random = victim.getRandom();
        float damage = amount;
        while (random.nextFloat() < chance && critDamage > 1.0F) {
            chance--;
            damage += amount * (critDamage - 1.0F);
            critDamage *= 0.85F;
        }

        return damage;
    }

    /** Shows crit particles. */
    public static void showCrit(LivingEntity victim) {
        if (victim.level() instanceof ServerLevel level) {
            level.getChunkSource().sendToTrackingPlayersAndSelf(victim,
                    new ClientboundAnimatePacket(victim, ClientboundAnimatePacket.CRITICAL_HIT));
        }
    }

    /** Vanilla's multiplier or the player's crit damage, whichever is higher. */
    public static float jumpCritMultiplier(Player player, float vanilla) {
        return ModAttributes.isApothicLoaded() ? vanilla : Math.max(vanilla, critDamage(player));
    }

    private static float critDamage(LivingEntity entity) {
        Holder<Attribute> critDamage = ModAttributes.CRIT_DAMAGE;
        return critDamage != null && entity.getAttributes().hasAttribute(critDamage)
                ? (float) entity.getAttributeValue(critDamage)
                : 1.0F;
    }
}
