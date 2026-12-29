package mc.sayda.creraces.engine;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.TraitRegistry.RaceTrait;
import mc.sayda.creraces.engine.traits.AquaticMovementTrait;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;

/**
 * Water movement for races: neutral buoyancy from the aquatic_movement trait, and walking on the
 * seabed with the unaffected_by_water and unaffected_by_lava passives.
 */
public class AquaticMovementHandler {

    public static void buoyancyTick(LivingEntity entity) {
        if (entity instanceof Player player) {
            if (player.isPassenger()) return;
            DataUtils.getVariables(player).ifPresent(vars -> {
                Race race = RaceRegistry.get(vars.getRace());
                if (race != null || TraitDispatch.reachesPlayersWithoutRace()) {
                    AquaticMovementTrait aquaticTrait = null;
                    for (RaceTrait trait : TraitDispatch.forPlayer(player)) {
                        if (trait instanceof AquaticMovementTrait at) {
                            aquaticTrait = at;
                            break;
                        }
                    }
                    handleBuoyancy(player, aquaticTrait);
                }
            });
        }
    }

    /** Whether the entity ignores this fluid's physics. */
    public static boolean isUnaffected(Entity entity, TagKey<Fluid> tag) {
        if (entity instanceof Player player) {
            Race.Passives passives = RacePassives.of(player);
            return tag.equals(FluidTags.WATER) && passives.unaffectedByWater()
                    || tag.equals(FluidTags.LAVA) && passives.unaffectedByLava();
        }
        return false;
    }

    /** For a fluid in the world. */
    public static boolean isUnaffected(Entity entity, FluidState fluid) {
        return fluid.is(FluidTags.WATER) && isUnaffected(entity, FluidTags.WATER)
                || fluid.is(FluidTags.LAVA) && isUnaffected(entity, FluidTags.LAVA);
    }

    private static void handleBuoyancy(Player player, @Nullable AquaticMovementTrait trait) {
        boolean hasTrait = trait != null && trait.isNeutralBuoyancy();
        boolean inWater = player.isInWater();

        // Seabed walkers shouldn't float
        boolean walksOnSeabed = isUnaffected(player, FluidTags.WATER) && inWater;

        if (hasTrait && inWater && !walksOnSeabed) {
            player.setNoGravity(true);
            player.resetFallDistance();
        } else if (player.isNoGravity()) {
            // Remove the flag set above
            player.setNoGravity(false);
        }
    }
}
