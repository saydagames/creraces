package mc.sayda.creraces.engine;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.global.GlobalRegistry;
import mc.sayda.creraces.power.ItemPowerRegistry;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Runs traits for a player: their race's, the ones from global handlers and those of item powers. */
public final class TraitDispatch {
    private TraitDispatch() {
    }

    public static List<RaceTrait> forPlayer(Player player) {
        List<RaceTrait> raceTraits = DataUtils.getVariables(player)
                .map(vars -> RaceRegistry.get(vars.getRace()))
                .map(Race::traits)
                .orElse(null);
        List<RaceTrait> globalTraits = GlobalRegistry.playerScopedTraits();
        List<RaceTrait> itemTraits = ItemPowerRegistry.traits();

        // Runs every tick for some hooks, so don't copy the list if only the race has traits
        if (globalTraits.isEmpty() && itemTraits.isEmpty()) {
            return raceTraits != null ? raceTraits : List.of();
        }

        List<RaceTrait> combined = new ArrayList<>();
        if (raceTraits != null) {
            combined.addAll(raceTraits);
        }
        combined.addAll(globalTraits);
        combined.addAll(itemTraits);
        return combined;
    }

    /** Whether players without a race get ticking traits. Not with forced selection, as they are still choosing one. */
    public static boolean reachesPlayersWithoutRace() {
        return !CreRacesConfig.FORCED_SELECTION.get();
    }

    /** For hooks without a result. */
    public static void runVoid(String source, Player player, Consumer<RaceTrait> hook) {
        for (RaceTrait trait : forPlayer(player)) {
            try {
                hook.accept(trait);
            } catch (Exception e) {
                reportFailure(source, trait, e);
            }
        }
    }

    /** Stops at the first trait that returns true. */
    public static boolean runUntilTrue(String source, Player player, Predicate<RaceTrait> hook) {
        for (RaceTrait trait : forPlayer(player)) {
            try {
                if (hook.test(trait)) {
                    return true;
                }
            } catch (Exception e) {
                reportFailure(source, trait, e);
            }
        }
        return false;
    }

    /** Each trait changes the value in turn. */
    public static float runFloatChain(String source, Player player, float initial,
            BiFunction<RaceTrait, Float, Float> hook) {
        float current = initial;
        for (RaceTrait trait : forPlayer(player)) {
            try {
                current = hook.apply(trait, current);
            } catch (Exception e) {
                reportFailure(source, trait, e);
            }
        }
        return current;
    }

    private static void reportFailure(String source, RaceTrait trait, Exception e) {
        CreRaces.LOGGER.error("Trait {} failed in {}: {}", trait.getTraitId(), source, e.getMessage(), e);
    }
}
