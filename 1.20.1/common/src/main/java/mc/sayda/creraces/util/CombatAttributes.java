package mc.sayda.creraces.util;

import mc.sayda.creraces.registry.ModAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Getters for combat stats like in LoL. They use ModAttributes.resolve for Apothic Attributes,
 * except armor and healing.
 */
public class CombatAttributes {

    // Always our own, since Apothic Attributes applies its healing_received itself. Grievous Wounds changes ours
    public static double getHealingReceived(LivingEntity entity) {
        return entity.getAttributeValue(ModAttributes.HEALING_RECEIVED.get());
    }

    public static double getArmor(LivingEntity entity) {
        // Vanilla's armor
        return entity.getAttributeValue(Attributes.ARMOR);
    }

    public static double getArmorPierce(LivingEntity entity) {
        return entity.getAttributeValue(ModAttributes.resolve(ModAttributes.ARMOR_PIERCE));
    }

    public static double getArmorShred(LivingEntity entity) {
        return entity.getAttributeValue(ModAttributes.resolve(ModAttributes.ARMOR_SHRED));
    }

    public static double getMagicResist(LivingEntity entity) {
        return entity.getAttributeValue(ModAttributes.resolve(ModAttributes.MAGIC_RESIST));
    }

    public static double getMagicPierce(LivingEntity entity) {
        return entity.getAttributeValue(ModAttributes.resolve(ModAttributes.MAGIC_PIERCE));
    }

    public static double getMagicShred(LivingEntity entity) {
        return entity.getAttributeValue(ModAttributes.resolve(ModAttributes.MAGIC_SHRED));
    }
}
