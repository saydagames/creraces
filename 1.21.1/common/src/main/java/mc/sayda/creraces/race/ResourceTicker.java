package mc.sayda.creraces.race;

import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.ability.AbilityType;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry.RaceAction;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.WorldState;
import mc.sayda.creraces.engine.actions.BeamAction;
import mc.sayda.creraces.engine.actions.TetherAction;
import mc.sayda.creraces.engine.traits.EntitySetTrait;
import mc.sayda.creraces.faith.Faith;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.registry.ModEnchantments;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import javax.annotation.Nullable;

/**
 * Per-tick updates for races, on both sides to predict resources and cooldowns. Abilities,
 * sunlight, hunger, armor rules and syncing are only on the server.
 */
public class ResourceTicker {
    public static void tick(Player player) {
        if (!player.isAlive())
            return;

        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null)
            return;

        ResourceLocation raceId = vars.getRace();
        Race race = raceId == null || raceId.equals(RaceRegistry.NONE) ? null : RaceRegistry.get(raceId);
        if (race == null) {
            if (TraitDispatch.reachesPlayersWithoutRace()) {
                tickWithoutRace(player, vars);
            }
            return;
        }

        vars.sakuyaTimeControl();
        vars.setRaceAgeTicks(vars.getRaceAgeTicks() + 1);

        if (!tickResourcePools(player, vars))
            return;

        tickChannelledAbility(player, vars, race);
        TetherAction.tickTethers(player);

        if (player instanceof ServerPlayer serverPlayer && player.tickCount % 5 == 0) {
            // Scales can depend on states or resources
            RaceIncidents.rescaleIfChanged(serverPlayer, race);
        }

        if (player instanceof ServerPlayer serverPlayer && player.tickCount % 20 == 0) {
            // Every second, for conditional and scaling modifiers
            AttributeIncidents.eikiJudgment(serverPlayer);
            checkNewDay(serverPlayer, vars);
            Faith.upkeep(serverPlayer, vars);

            // Without resources, which the client predicts. Sudden changes send a full sync
            BoundaryHandler.syncOwnChanges(serverPlayer);
        }

        TraitDispatch.runVoid("ResourceTicker", player, trait -> trait.tick(player));

        if (!player.level().isClientSide()
                && player.tickCount % Math.max(1, CreRacesConfig.PASSIVE_EXECUTION_INTERVAL.get()) == 0) {
            runAutoAbilities(player, vars);
        }

        if (!player.level().isClientSide()) {
            tickPassives(player, vars);
        }
    }

    /** Only traits of globals and item powers. */
    private static void tickWithoutRace(Player player, IPlayerVariables vars) {
        if (player instanceof ServerPlayer serverPlayer && player.tickCount % 20 == 0) {
            AttributeIncidents.eikiJudgment(serverPlayer);
            BoundaryHandler.syncOwnChanges(serverPlayer);
        }
        TraitDispatch.runVoid("ResourceTicker", player, trait -> trait.tick(player));
        if (!player.level().isClientSide()) {
            tickPassives(player, vars);
        }
    }

    /** Tick effects of the passives, on the server. */
    private static void tickPassives(Player player, IPlayerVariables vars) {
        if (player instanceof ServerPlayer serverPlayer) {
            EntitySetTrait.expire(serverPlayer, vars);
        }
        Race.Passives passives = RacePassives.of(player);
        tickSunlightBurn(player, passives);
        applyHungerAndSprintPassives(player, passives);
        if (player.tickCount % 10 == 0 && player instanceof ServerPlayer serverPlayer) {
            ArmorRules.takeOffForbidden(serverPlayer, passives);
        }
        if (player.tickCount % 20 == 0) {
            RaceInventories.returnUnclaimed(player);
        }
        if (passives.cannotGlide() && player.isFallFlying()) {
            player.stopFallFlying();
        }
    }

    /**
     * Runs on_new_day when the day has changed. The first check after joining only stores the day,
     * same if time was turned back.
     */
    public static void checkNewDay(ServerPlayer player, IPlayerVariables vars) {
        long today = WorldState.currentDay(player.server.overworld());
        long lastDay = vars.getLastDay();
        vars.setLastDay(today);
        if (lastDay != IPlayerVariables.NO_DAY && today > lastDay) {
            TraitDispatch.runVoid("onNewDay", player, trait -> trait.onNewDay(player));
        }
    }

    /**
     * Regenerates mana and energy, and decays grit and rage out of combat. Returns false if an
     * attribute is missing, which skips the rest of the tick.
     */
    private static boolean tickResourcePools(Player player, IPlayerVariables vars) {
        var maxManaAttr = ModAttributes.resolve(ModAttributes.MAX_MANA);
        var maxEnergyAttr = ModAttributes.resolve(ModAttributes.MAX_ENERGY);
        var manaRegenAttr = ModAttributes.resolve(ModAttributes.MANA_REGEN);
        var energyRegenAttr = ModAttributes.resolve(ModAttributes.ENERGY_REGEN);
        if (maxManaAttr == null || maxEnergyAttr == null || manaRegenAttr == null || energyRegenAttr == null)
            return false;
        double maxMana = player.getAttributeValue(maxManaAttr);
        double maxEnergy = player.getAttributeValue(maxEnergyAttr);
        double manaRegen = player.getAttributeValue(manaRegenAttr);
        double energyRegen = player.getAttributeValue(energyRegenAttr);

        if (vars.getMana() < maxMana) {
            vars.setMana(Math.min(maxMana, vars.getMana() + manaRegen));
        }
        if (!player.getAbilities().flying && vars.getEnergy() < maxEnergy) {
            vars.setEnergy(Math.min(maxEnergy, vars.getEnergy() + energyRegen));
        }

        long graceThreshold = CreRacesConfig.RESOURCE_DECAY_GRACE_PERIOD.get();
        boolean inGracePeriod = (player.level().getGameTime() - vars.getResourceTimer()) < graceThreshold;

        var gritDecayAttr = ModAttributes.resolve(ModAttributes.GRIT_DECAY);
        var rageDecayAttr = ModAttributes.resolve(ModAttributes.RAGE_DECAY);
        if (gritDecayAttr == null || rageDecayAttr == null)
            return false;
        double gritDecay = player.getAttributeValue(gritDecayAttr);
        double rageDecay = player.getAttributeValue(rageDecayAttr);

        if (!inGracePeriod) {
            if (vars.getGrit() > 0) {
                vars.setGrit(Math.max(0, vars.getGrit() - gritDecay));
            }
            if (vars.getRage() > 0) {
                vars.setRage(Math.max(0, vars.getRage() - rageDecay));
            }
        }
        return true;
    }

    private static void tickChannelledAbility(Player player, IPlayerVariables vars, Race race) {
        if (!vars.isAbilityActive())
            return;
        ResourceLocation abilityId = vars.getActiveAbility();
        if (abilityId == null)
            return;

        // Without resources the channel has already ended
        if (!drainChannelCost(player, vars, race, abilityId)) {
            tickChannelDuration(player, vars, abilityId);
        }

        BeamAction.tickExecution(player, abilityId);
    }

    /** Returns true if this ended the channel. */
    private static boolean drainChannelCost(Player player, IPlayerVariables vars, Race race,
            ResourceLocation abilityId) {
        double drain = vars.getActiveAbilityDrain();
        if (drain <= 0)
            return false;
        Ability ability = AbilityRegistry.get(abilityId);
        if (ability == null)
            return false;
        if (!drainResource(vars, race.resourceType(), drain))
            return false;

        deactivateAbility(player, vars, abilityId, ability, vars.getSlotForAbility(abilityId));
        return true;
    }

    /** Returns true if it's empty afterwards. */
    private static boolean drainResource(IPlayerVariables vars, ResourceType type, double amount) {
        return switch (type) {
            case MANA -> {
                vars.setMana(Math.max(0, vars.getMana() - amount));
                yield vars.getMana() <= 0;
            }
            case RAGE -> {
                vars.setRage(Math.max(0, vars.getRage() - amount));
                yield vars.getRage() <= 0;
            }
            case ENERGY -> {
                vars.setEnergy(Math.max(0, vars.getEnergy() - amount));
                yield vars.getEnergy() <= 0;
            }
            case GRIT -> {
                vars.setGrit(Math.max(0, vars.getGrit() - amount));
                yield vars.getGrit() <= 0;
            }
            case SOUL -> {
                vars.setSoul(Math.max(0, vars.getSoul() - amount));
                yield vars.getSoul() <= 0;
            }
            default -> false;
        };
    }

    private static void tickChannelDuration(Player player, IPlayerVariables vars, ResourceLocation abilityId) {
        int remaining = vars.getActiveAbilityDuration();
        if (remaining <= 0)
            return;
        vars.setActiveAbilityDuration(remaining - 1);
        if (remaining == 1) {
            deactivateAbility(player, vars, abilityId, AbilityRegistry.get(abilityId),
                    vars.getSlotForAbility(abilityId));
        }
    }

    /** Runs on_activate of innate and passive abilities, in an interval. */
    private static void runAutoAbilities(Player player, IPlayerVariables vars) {
        for (AbilitySlot slot : AbilitySlot.values()) {
            ResourceLocation abilityId = vars.getAbilityInSlot(slot);
            if (abilityId == null)
                continue;
            Ability ability = AbilityRegistry.get(abilityId);
            if (ability == null || ability.onActivate() == null)
                continue;
            if (ability.type() != AbilityType.INNATE && ability.type() != AbilityType.PASSIVE)
                continue;
            if (ability.type() == AbilityType.PASSIVE && !passiveConditionHolds(player, vars, ability, abilityId, slot))
                continue;
            for (RaceAction action : ability.onActivate()) {
                action.execute(player, null, slot, null);
            }
        }
    }

    /** Also runs on_deactivate once when the condition stops being true. */
    private static boolean passiveConditionHolds(Player player, IPlayerVariables vars, Ability ability,
            ResourceLocation abilityId, AbilitySlot slot) {
        boolean holds = ability.condition().evaluate(player, null, slot, null);
        if (ability.onDeactivate() == null || ability.onDeactivate().isEmpty()) {
            return holds;
        }
        ResourceLocation runningState = abilityId.withSuffix("_running");
        if (!holds && vars.getPersistentState(runningState) > 0) {
            for (RaceAction action : ability.onDeactivate()) {
                action.execute(player, null, slot, null);
            }
        }
        vars.setPersistentState(runningState, holds ? 1.0 : 0.0);
        return holds;
    }

    private static void tickSunlightBurn(Player player, Race.Passives passives) {
        int interval = passives.sunlightBurnInterval();
        if (interval < 0 || !player.level().isDay() || player.level().isRaining()
                || !player.level().canSeeSky(player.blockPosition()) || UmbrellaItem.shelters(player))
            return;
        if (isImmuneToSunlight(player, passives))
            return;

        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        if (helmet.isEmpty()) {
            if (player.tickCount % 20 == 0) {
                player.igniteForSeconds(CreRacesConfig.SUNLIGHT_BURN_SECONDS.get().floatValue());
            }
            return;
        }

        // Helmets protect from sunlight, but take damage
        if (interval > 0 && player.tickCount % interval == 0 && helmet.isDamageableItem()
                && !hasSunProtection(player)) {
            helmet.setDamageValue(helmet.getDamageValue() + 1);
            if (helmet.getDamageValue() >= helmet.getMaxDamage()) {
                player.onEquippedItemBroken(helmet.getItem(), EquipmentSlot.HEAD);
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            }
        }
    }

    /** Sunlight sets players on fire, so fire immunity protects from it. */
    private static boolean isImmuneToSunlight(Player player, Race.Passives passives) {
        return passives.immuneToDamageTypes().contains("minecraft:on_fire")
                || passives.unaffectedByLava()
                || player.isInvulnerable()
                || player.hasEffect(ModMobEffects.SUN_RESISTANCE);
    }

    private static boolean hasSunProtection(Player player) {
        Holder<Enchantment> sunProtection = ModEnchantments.get(player.level(), ModEnchantments.SUN_PROTECTION);
        return sunProtection != null && EnchantmentHelper.getEnchantmentLevel(sunProtection, player) > 0;
    }

    private static void applyHungerAndSprintPassives(Player player, Race.Passives passives) {
        if (passives.noHunger()) {
            player.getFoodData().setFoodLevel(CreRacesConfig.PASSIVE_DEFAULT_MAX_FOOD.get());
            player.getFoodData().setSaturation(CreRacesConfig.PASSIVE_DEFAULT_MAX_SATURATION.get().floatValue());
        } else if (passives.fixedHunger() != null) {
            double fixedHunger = passives.fixedHunger().evaluate(player);
            if (fixedHunger > 0) {
                player.getFoodData().setFoodLevel((int) fixedHunger);
            }
        }

        if (passives.cannotSprint() && player.isSprinting()) {
            player.setSprinting(false);
        }
    }

    private static void deactivateAbility(Player player, IPlayerVariables vars, ResourceLocation abilityId,
            @Nullable Ability ability, @Nullable AbilitySlot slot) {
        vars.setAbilityActive(false);
        if (ability != null) {
            vars.setCooldown(abilityId, ability.cooldown());
            if (ability.onDeactivate() != null) {
                for (RaceAction action : ability.onDeactivate()) {
                    action.execute(player, null, slot, null);
                }
            }
        }
    }
}
