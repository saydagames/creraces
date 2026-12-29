package mc.sayda.creraces.capability;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/** Access to a player's CreRaces variables, plus small checks and NBT helpers. */
public class DataUtils {
    private static final Identifier MINI_BUILD_ABILITY = CreRaces.id("mini_build");
    private static final Identifier LARGE_BUILD_ABILITY = CreRaces.id("large_build");

    /** A cast, since PlayerMixin implements IPlayerVariables on Player. */
    public static Optional<IPlayerVariables> getVariables(Player player) {
        if (player instanceof IPlayerVariables vars) {
            return Optional.of(vars);
        }
        return Optional.empty();
    }

    /**
     * Everyone, unless MINI_BUILD_REQUIRES_LEARNED is on. Then only mini races and players with the
     * mini_build ability.
     */
    public static boolean canInteractWithMiniBuild(Player player) {
        return !CreRacesConfig.MINI_BUILD_REQUIRES_LEARNED.get() || RaceUtils.isMini(player)
                || getVariables(player).map(vars -> vars.isAbilityUnlocked(MINI_BUILD_ABILITY)).orElse(false);
    }

    /**
     * Everyone, unless LARGE_BUILD_REQUIRES_LEARNED is on. Then only large races and players with
     * the large_build ability.
     */
    public static boolean canInteractWithLargeBuild(Player player) {
        return !CreRacesConfig.LARGE_BUILD_REQUIRES_LEARNED.get() || RaceUtils.isLarge(player)
                || getVariables(player).map(vars -> vars.isAbilityUnlocked(LARGE_BUILD_ABILITY)).orElse(false);
    }

    /** Reads a UUID saved as an int array or a string. Null if it is missing or invalid. */
    @Nullable
    public static UUID loadUUID(CompoundTag nbt, String key) {
        return nbt.read(key, UUIDUtil.LENIENT_CODEC).orElse(null);
    }
}
