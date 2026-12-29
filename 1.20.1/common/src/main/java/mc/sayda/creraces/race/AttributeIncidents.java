package mc.sayda.creraces.race;

import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ManagedModifier;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.engine.traits.AttributeModifierTrait;
import mc.sayda.creraces.registry.ModAttributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Racial AD, trait modifiers, double jump, mana from AP, and the resource maxima from the config. */
@SuppressWarnings("null")
public class AttributeIncidents {
    // Fixed ids, to replace the modifiers and not stack them
    private static final UUID RACE_AD_MODIFIER = UUID.fromString("c0d3b4be-0001-4000-8000-000000000001");
    private static final UUID MANA_AP_MODIFIER = UUID.fromString("c0d3b4be-0001-4000-8000-000000000010");
    private static final UUID CONFIGURED_MAXIMUM_MODIFIER = UUID.fromString("c0d3b4be-0001-4000-8000-000000000011");
    private static final UUID EQUIP_DOUBLE_JUMP_MODIFIER = UUID.fromString("c0d3b4be-0001-4000-8000-000000000005");

    // purgeRacialAttributes finds trait modifiers by this prefix.
    private static final String TRAIT_MODIFIER_PREFIX = "creraces:";
    private static final ResourceLocation DOUBLE_JUMP_ABILITY = new ResourceLocation("creraces", "double_jump");
    private static final double MAX_MANA_PER_AP = 0.3;
    private static final double AMOUNT_EPSILON = 1e-6;

    public static void eikiJudgment(ServerPlayer player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            Race race = RaceRegistry.get(vars.getRace());
            if (race == null && TraitDispatch.reachesPlayersWithoutRace()) {
                // Without a race, only for globals and item powers
                applyConfiguredMaxima(player);
                applyTraitModifiers(player);
                syncManagedModifiers(player, vars);
                return;
            }
            if (race == null) {
                purgeRacialAttributes(player);
                return;
            }

            applyConfiguredMaxima(player);
            applyRacialAttackDamage(player, vars);
            applyTraitModifiers(player);
            syncManagedModifiers(player, vars);
            applyDoubleJump(player, vars);
            applyManaScaling(player, vars);
        });
    }

    /**
     * The attribute's base value with the player's attribute_modifier traits applied, in vanilla's
     * order. Ignores gear and effects.
     */
    public static double raceValue(ServerPlayer player, Attribute attribute) {
        AttributeInstance instance = player.getAttribute(attribute);
        double base = instance != null ? instance.getBaseValue() : attribute.getDefaultValue();
        double add = 0;
        double multiplyBase = 0;
        double multiplyTotal = 1;
        List<AttributeModifierTrait> bounds = new ArrayList<>();
        for (RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (!(trait instanceof AttributeModifierTrait amt) || amt.getAttribute() != attribute
                    || amt.getCondition() != null && !amt.getCondition().evaluate(player, null, null, null))
                continue;
            if (amt.getBound() != AttributeModifierTrait.Bound.NONE) {
                bounds.add(amt);
                continue;
            }
            double amount = amt.getValue().evaluate(player);
            if (ModAttributes.isPercentAttribute(attribute))
                amount /= 100.0;
            switch (amt.getOperation()) {
                case ADDITION -> add += amount;
                case MULTIPLY_BASE -> multiplyBase += amount;
                case MULTIPLY_TOTAL -> multiplyTotal *= 1 + amount;
            }
        }
        double value = (base + add) * (1 + multiplyBase) * multiplyTotal;
        for (AttributeModifierTrait bound : bounds) {
            double to = bound.getValue().evaluate(player);
            value = bound.getBound().apply(value, ModAttributes.isPercentAttribute(attribute) ? to / 100.0 : to);
        }
        return attribute.sanitizeValue(value);
    }

    /** Multiplies attack damage, scaled by RACIAL_AD_MULTIPLIER. */
    private static void applyRacialAttackDamage(ServerPlayer player, IPlayerVariables vars) {
        AttributeInstance attackDamage = player.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attackDamage != null) {
            replaceModifier(attackDamage, RACE_AD_MODIFIER, "CreRaces AD Modifier",
                    vars.getAd() * CreRacesConfig.RACIAL_AD_MULTIPLIER.get(),
                    AttributeModifier.Operation.MULTIPLY_TOTAL);
        }
    }

    private static void applyTraitModifiers(ServerPlayer player) {
        for (RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (!(trait instanceof AttributeModifierTrait amt))
                continue;
            // Already the Apothic attribute if there is one
            Attribute attribute = amt.getAttribute();
            if (attribute == null)
                continue;

            String traitId = trait.getTraitId();
            UUID modifierId = UUID.nameUUIDFromBytes(
                    (TRAIT_MODIFIER_PREFIX + traitId).getBytes(StandardCharsets.UTF_8));
            applyStaticTraitModifier(player, amt, attribute, modifierId, traitId);
        }
    }

    /** Updates the modifier for its condition and value. */
    private static void applyStaticTraitModifier(ServerPlayer player, AttributeModifierTrait amt, Attribute attribute,
            UUID modifierId, String traitId) {
        boolean conditionMet = amt.getCondition() == null
                || amt.getCondition().evaluate(player, null, null, null);
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null)
            return;

        if (!conditionMet) {
            if (instance.getModifier(modifierId) != null) {
                instance.removeModifier(modifierId);
                CreRaces.LOGGER.debug("EikiJudgment: Removed static trait {} from {} (condition failed)", traitId,
                        player.getScoreboardName());
            }
            return;
        }

        double amount = amt.getValue().evaluate(player);
        if (ModAttributes.isPercentAttribute(attribute))
            amount /= 100.0;
        AttributeModifier.Operation op = amt.getOperation();
        AttributeModifier existing = instance.getModifier(modifierId);
        if (amt.getBound() != AttributeModifierTrait.Bound.NONE) {
            amount = boundAmount(instance, modifierId, amt.getBound(), amount);
        }
        if (needsUpdate(existing, amount, op)) {
            if (existing != null)
                instance.removeModifier(modifierId);
            instance.addPermanentModifier(new AttributeModifier(modifierId,
                    TRAIT_MODIFIER_PREFIX + traitId, amount, op));
            CreRaces.LOGGER.debug("EikiJudgment: Applied static trait {} to {}", traitId, player.getScoreboardName());
        }
    }

    /**
     * The amount to add for a set, at_least or at_most trait, on top of all other modifiers.
     * Vanilla multiplies additions too, so it's divided by the multipliers. If those are 0 nothing
     * can change the value.
     */
    private static double boundAmount(AttributeInstance instance, UUID modifierId,
            AttributeModifierTrait.Bound bound, double to) {
        double added = instance.getBaseValue();
        double multiplyBase = 1;
        double multiplyTotal = 1;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.getId().equals(modifierId))
                continue;
            switch (modifier.getOperation()) {
                case ADDITION -> added += modifier.getAmount();
                case MULTIPLY_BASE -> multiplyBase += modifier.getAmount();
                case MULTIPLY_TOTAL -> multiplyTotal *= 1 + modifier.getAmount();
            }
        }
        double scale = multiplyBase * multiplyTotal;
        if (Math.abs(scale) < AMOUNT_EPSILON) {
            return 0;
        }
        double without = added * scale;
        return (bound.apply(without, to) - without) / scale;
    }

    /**
     * Updates managed modifiers when their interval is over. Lifecycle modifiers are removed once
     * their condition fails.
     */
    private static void syncManagedModifiers(ServerPlayer player, IPlayerVariables vars) {
        List<UUID> expired = new ArrayList<>();
        long gameTime = player.level().getGameTime();
        for (ManagedModifier mod : vars.getManagedModifiers()) {
            if (!mod.shouldCheck(gameTime))
                continue;
            vars.addManagedModifier(mod.withNextCheck(gameTime));

            Attribute attribute = ModAttributes.getAttribute(mod.attributeId());
            if (attribute == null)
                continue;
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null)
                continue;

            if (mod.hasLifecycle() && mod.getCondition() != null && !mod.getCondition()
                    .evaluate(player, null, null, null)) {
                expired.add(mod.uuid());
                instance.removeModifier(mod.uuid());
                CreRaces.LOGGER.debug("ManagedModifier: Purged lifecycle modifier {} from {}", mod.name(),
                        player.getScoreboardName());
                continue;
            }

            double amount = mod.getScalingValue().evaluate(player);
            if (ModAttributes.isPercentAttribute(attribute))
                amount /= 100.0;
            AttributeModifier existing = instance.getModifier(mod.uuid());
            if (needsUpdate(existing, amount, mod.operation())) {
                if (existing != null)
                    instance.removeModifier(mod.uuid());
                instance.addPermanentModifier(new AttributeModifier(mod.uuid(), mod.name(), amount, mod.operation()));
                CreRaces.LOGGER.debug("ManagedModifier: Synced value for {} on {} (val: {})", mod.name(),
                        player.getScoreboardName(), amount);
            }
        }
        expired.forEach(vars::removeManagedModifier);
    }

    /** The double_jump ability gives the attribute for it. */
    private static void applyDoubleJump(ServerPlayer player, IPlayerVariables vars) {
        AttributeInstance doubleJump = player.getAttribute(ModAttributes.DOUBLE_JUMP.get());
        if (doubleJump == null)
            return;

        boolean equipped = false;
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (DOUBLE_JUMP_ABILITY.equals(vars.getAbilityInSlot(slot))) {
                equipped = true;
                break;
            }
        }

        AttributeModifier existing = doubleJump.getModifier(EQUIP_DOUBLE_JUMP_MODIFIER);
        if (equipped && existing == null) {
            doubleJump.addPermanentModifier(new AttributeModifier(EQUIP_DOUBLE_JUMP_MODIFIER,
                    "Double Jump Ability", 1.0, AttributeModifier.Operation.ADDITION));
            CreRaces.LOGGER.debug("EikiJudgment: Applied Double Jump modifier to {}", player.getScoreboardName());
        } else if (!equipped && existing != null) {
            doubleJump.removeModifier(EQUIP_DOUBLE_JUMP_MODIFIER);
            CreRaces.LOGGER.debug("EikiJudgment: Removed Double Jump modifier from {}", player.getScoreboardName());
        }
    }

    private static void applyManaScaling(ServerPlayer player, IPlayerVariables vars) {
        AttributeInstance maxMana = player.getAttribute(ModAttributes.resolve(ModAttributes.MAX_MANA));
        if (maxMana != null) {
            replaceModifier(maxMana, MANA_AP_MODIFIER, "Global Mana Scaling", vars.getAp() * MAX_MANA_PER_AP,
                    AttributeModifier.Operation.ADDITION);
        }
    }

    /** Attributes are created before the config loads, so set the maxima here. */
    private static void applyConfiguredMaxima(ServerPlayer player) {
        applyConfiguredMaximum(player, ModAttributes.MAX_MANA, CreRacesConfig.DEFAULT_MAX_MANA.get());
        applyConfiguredMaximum(player, ModAttributes.MAX_ENERGY, CreRacesConfig.DEFAULT_MAX_ENERGY.get());
        applyConfiguredMaximum(player, ModAttributes.MAX_RAGE, CreRacesConfig.DEFAULT_MAX_RAGE.get());
        applyConfiguredMaximum(player, ModAttributes.MAX_GRIT, CreRacesConfig.DEFAULT_MAX_GRIT.get());
    }

    private static void applyConfiguredMaximum(ServerPlayer player, RegistrySupplier<Attribute> attribute,
            double maximum) {
        AttributeInstance instance = player.getAttribute(ModAttributes.resolve(attribute));
        if (instance != null) {
            replaceModifier(instance, CONFIGURED_MAXIMUM_MODIFIER, "Configured Maximum",
                    maximum - attribute.get().getDefaultValue(), AttributeModifier.Operation.ADDITION);
        }
    }

    /** Removes the modifier if the amount is 0. */
    private static void replaceModifier(AttributeInstance instance, UUID id, String name, double amount,
            AttributeModifier.Operation op) {
        AttributeModifier existing = instance.getModifier(id);
        if (needsUpdate(existing, amount, op)) {
            if (existing != null)
                instance.removeModifier(id);
            if (amount != 0) {
                instance.addPermanentModifier(new AttributeModifier(id, name, amount, op));
            }
        }
    }

    // Unchanged ones would be synced again on every check
    private static boolean needsUpdate(@Nullable AttributeModifier existing, double amount,
            AttributeModifier.Operation op) {
        return existing == null || Math.abs(existing.getAmount() - amount) > AMOUNT_EPSILON
                || existing.getOperation() != op;
    }

    /** Removes all racial modifiers, when leaving a race or without one while selection is forced. */
    public static void purgeRacialAttributes(ServerPlayer player) {
        clearModifier(player, ModAttributes.resolve(ModAttributes.DOUBLE_JUMP), EQUIP_DOUBLE_JUMP_MODIFIER);
        clearModifier(player, Attributes.ATTACK_DAMAGE, RACE_AD_MODIFIER);
        clearModifier(player, ModAttributes.resolve(ModAttributes.MAX_MANA), MANA_AP_MODIFIER);

        DataUtils.getVariables(player).ifPresent(vars -> {
            for (ManagedModifier mod : vars.getManagedModifiers()) {
                Attribute attribute = ModAttributes.getAttribute(mod.attributeId());
                if (attribute != null) {
                    clearModifier(player, attribute, mod.uuid());
                }
            }
            vars.clearManagedModifiers();
        });

        // Static modifiers aren't tracked, so find them by name. getSyncableAttributes is missing
        // attack damage and knockback
        BuiltInRegistries.ATTRIBUTE.forEach(attribute -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null)
                return;
            List<UUID> toRemove = new ArrayList<>();
            instance.getModifiers().forEach(mod -> {
                if (mod.getName().startsWith(TRAIT_MODIFIER_PREFIX)) {
                    toRemove.add(mod.getId());
                }
            });
            toRemove.forEach(instance::removeModifier);
        });

        CreRaces.LOGGER.debug("AttributeIncidents: Purged racial attribute modifiers from {}",
                player.getScoreboardName());
    }

    private static void clearModifier(ServerPlayer player, Attribute attribute, UUID id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }
}
