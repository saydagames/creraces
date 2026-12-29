package mc.sayda.creraces.util;

import com.mojang.authlib.GameProfile;
import mc.sayda.creraces.client.waypoint.Waypoint;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/** Set by each loader or the JourneyMap plugin, the defaults do nothing. */
public class PlatformServices {
    public static Function<Player, Optional<ItemStack>> beltFinder = player -> Optional.empty();

    /** A fake player for casting without a real one, e.g. from a Spell Stone. Can return null. */
    public static BiFunction<ServerLevel, GameProfile, ServerPlayer> fakePlayer = (level, profile) -> null;

    /** Set by {@code CreRacesJourneyMapPlugin}. Gets all visible gate waypoints, or an empty list to remove them. */
    public static Consumer<List<Waypoint>> waypointSink = waypoints -> {
    };

    /** Whether the JourneyMap plugin is active, so the HUD doesn't draw waypoints as well. */
    public static BooleanSupplier journeyMapPresent = () -> false;

    public static Optional<ItemStack> findBelt(Player player) {
        return beltFinder.apply(player);
    }
}
