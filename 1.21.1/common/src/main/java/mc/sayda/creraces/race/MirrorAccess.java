package mc.sayda.creraces.race;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.worldgen.FairyRealmTrees;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who can use the Mirror. From the race menu, commands and abilities it's free. A mirror item in a
 * survival inventory forces it to open and is used up when done, it can't be cancelled. Races in
 * mirror_locked_color_races and their sub-races can't change tints.
 */
public final class MirrorAccess {
    /** Players with an open Mirror, and whether it's free. */
    private static final Map<UUID, Boolean> OPEN = new ConcurrentHashMap<>();

    private MirrorAccess() {
    }

    /**
     * Opens the forced Mirror if the player has to use a mirror item, otherwise a free one, or none
     * with {@code onlyIfCarried}.
     */
    public static void request(ServerPlayer player, boolean onlyIfCarried) {
        // The Mirror pauses singleplayer, including the tree they are waiting for
        if (onlyIfCarried && FairyRealmTrees.isWaiting(player)) {
            return;
        }
        if (mustUseMirror(player)) {
            open(player, false);
        } else if (!onlyIfCarried) {
            open(player, true);
        }
    }

    /** Free ones can be cancelled, others use up a mirror item. */
    public static void open(ServerPlayer player, boolean free) {
        OPEN.put(player.getUUID(), free);
        Race race = raceOf(player);
        BoundaryHandler.sendOpenMirror(player, race != null && colorsLocked(race), !free);
    }

    /** Whether they have a mirror item, aren't in creative or spectator, and their race has something to change. */
    private static boolean mustUseMirror(ServerPlayer player) {
        if (player.getAbilities().instabuild || player.isSpectator() || !hasMirror(player)) {
            return false;
        }
        Race race = raceOf(player);
        return race != null && hasChoices(race, colorsLocked(race));
    }

    /** Whether there is anything to change for this race. */
    public static boolean hasChoices(Race race, boolean colorsLocked) {
        return race.customization() != null && race.customization().stream()
                .anyMatch(cust -> !cust.hidden() && !(colorsLocked && cust.type().equals("tint")));
    }

    @Nullable
    private static Race raceOf(Player player) {
        return DataUtils.getVariables(player).map(vars -> RaceRegistry.get(vars.getRace())).orElse(null);
    }

    /**
     * Called on save. Uses up a mirror item unless it was free or in creative. Returns false if the
     * player can't save, because the Mirror wasn't open or the item is gone.
     */
    public static boolean close(ServerPlayer player) {
        Boolean free = OPEN.remove(player.getUUID());
        if (player.getAbilities().instabuild || Boolean.TRUE.equals(free)) {
            return true;
        }
        ItemStack mirror = free == null ? null : findMirror(player);
        if (mirror == null) {
            return false;
        }
        mirror.shrink(1);
        player.level().playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS,
                0.8f, 1.0f);
        return true;
    }

    public static boolean hasMirror(Player player) {
        return findMirror(player) != null;
    }

    @Nullable
    private static ItemStack findMirror(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModItems.MIRROR.get())) {
                return stack;
            }
        }
        return null;
    }

    /** Whether the race or one of its parents is on the config's list. */
    public static boolean colorsLocked(Race race) {
        return colorsLocked(race, CreRacesConfig.MIRROR_LOCKED_COLOR_RACES.get(), new HashSet<>());
    }

    private static boolean colorsLocked(Race race, List<String> locked, Set<ResourceLocation> visited) {
        if (!visited.add(race.id())) {
            return false;
        }
        if (locked.contains(race.id().toString())) {
            return true;
        }
        for (ResourceLocation parentId : race.parentRaces()) {
            Race parent = RaceRegistry.get(parentId);
            if (locked.contains(parentId.toString()) || parent != null && colorsLocked(parent, locked, visited)) {
                return true;
            }
        }
        return false;
    }
}
