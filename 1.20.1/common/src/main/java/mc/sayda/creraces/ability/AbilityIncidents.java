package mc.sayda.creraces.ability;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry.RaceAction;
import mc.sayda.creraces.engine.CloneManager;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import javax.annotation.Nullable;

public class AbilityIncidents {
    private static final double DEFAULT_PICK_RANGE = 5.0;

    public static void tryCast(ServerPlayer player, AbilitySlot slot) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            ResourceLocation abilityId = vars.getAbilityInSlot(slot);
            Ability ability = abilityId != null ? AbilityRegistry.get(abilityId) : null;
            if (ability != null) {
                use(player, ability, slot);
            }
        });
    }

    /**
     * Uses an ability and returns whether its actions ran. {@code slot} is null when the
     * use_ability action casts it; that works without a race too, at no cost.
     */
    public static boolean use(ServerPlayer player, Ability ability, @Nullable AbilitySlot slot) {
        if (!canAct(player)) {
            return false;
        }
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null) {
            return false;
        }

        if (vars.getCooldown(ability.id()) > 0) {
            player.displayClientMessage(Component.translatable("msg.creraces.cooldown", ability.name()), true);
            return false;
        }

        Race race = RaceRegistry.get(vars.getRace());
        if (race == null && slot != null)
            return false;

        if (!canAfford(vars, race, ability.cost())) {
            player.displayClientMessage(Component.translatable("msg.creraces.no_resource"), true);
            return false;
        }

        // "self" means this ability in its own condition and actions
        if (!IdRef.whileUsing(ability.id(), () -> ability.condition().evaluate(player, null, slot, null))) {
            String failKey = ability.conditionFailMessage() != null
                    ? ability.conditionFailMessage()
                    : "msg.creraces.condition_failed";
            player.displayClientMessage(Component.translatable(failKey), true);
            return false;
        }

        try {
            if (!IdRef.whileUsing(ability.id(), () -> runJsonActions(player, ability, slot))) {
                return false;
            }
            consumeResource(vars, race, ability.cost());

            // getAh() reads Apothic's cooldown_reduction instead when that mod is installed.
            double effectiveHaste = Math.min(vars.getAh(), CreRacesConfig.ABILITY_HASTE_CAP.get());
            int cooledTicks = (int) (ability.cooldown() * (1.0 - effectiveHaste / 100.0));

            // Keep a cooldown set by one of the actions
            if (vars.getCooldown(ability.id()) <= 0) {
                vars.setCooldown(ability.id(), Math.max(0, cooledTicks));
            }

            BoundaryHandler.resyncVariables(player, player);

            TraitDispatch.runVoid("AbilityIncidents", player, trait -> trait.onAbilityUse(player, ability));
            CloneManager.replayAbility(player, ability, slot);
            return true;
        } catch (Exception e) {
            CreRaces.LOGGER.error("Failed to execute ability: {}", ability.id(), e);
            return false;
        }
    }

    /** The dead, spectators and stunned players can't use abilities or spells. */
    public static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasEffect(ModMobEffects.STUNNED.get());
    }

    /** Runs the on_activate actions in order, stopping at the first one that fails. */
    private static boolean runJsonActions(ServerPlayer player, Ability ability, AbilitySlot slot) {
        if (ability.onActivate().isEmpty())
            return false;

        // "block" is the space in front of the block face being looked at
        BlockPos lookTarget = null;
        HitResult hit = player.pick(DEFAULT_PICK_RANGE, 0f, false);
        if (hit instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            lookTarget = bhr.getBlockPos().relative(bhr.getDirection());
        }

        CreRaces.LOGGER.debug("AbilityIncidents: Executing {} actions for ability {}",
                ability.onActivate().size(), ability.id());
        for (RaceAction action : ability.onActivate()) {
            if (!action.execute(player, null, slot, lookTarget)) {
                CreRaces.LOGGER.debug("AbilityIncidents: Action failed, stopping execution for ability {}",
                        ability.id());
                return false;
            }
        }
        return true;
    }

    private static boolean canAfford(IPlayerVariables vars, @Nullable Race race, int cost) {
        if (cost <= 0 || race == null)
            return true;
        return switch (race.resourceType()) {
            case MANA -> vars.getMana() >= cost;
            case RAGE -> vars.getRage() >= cost;
            case ENERGY -> vars.getEnergy() >= cost;
            case GRIT -> vars.getGrit() >= cost;
            case SOUL -> vars.getSoul() >= cost;
            default -> true;
        };
    }

    private static void consumeResource(IPlayerVariables vars, @Nullable Race race, int cost) {
        if (cost <= 0 || race == null)
            return;
        switch (race.resourceType()) {
            case MANA -> vars.setMana(Math.max(0, vars.getMana() - cost));
            case RAGE -> vars.setRage(Math.max(0, vars.getRage() - cost));
            case ENERGY -> vars.setEnergy(Math.max(0, vars.getEnergy() - cost));
            case GRIT -> vars.setGrit(Math.max(0, vars.getGrit() - cost));
            case SOUL -> vars.setSoul(Math.max(0, vars.getSoul() - cost));
            default -> {
            }
        }
    }
}
