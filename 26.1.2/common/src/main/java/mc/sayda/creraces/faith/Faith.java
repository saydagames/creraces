package mc.sayda.creraces.faith;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.WorldState;
import mc.sayda.creraces.race.RaceFaith;
import mc.sayda.creraces.race.RaceRoster;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Faith for races with creraces:faith. Believers and visitors give devotion, counted in prayers,
 * which the race's prayer_value turns into faith.
 */
public final class Faith {
    private Faith() {
    }

    /** Turns {@code devotion} into faith and returns how much. */
    public static double kanakoGatherFaith(ServerPlayer owner, double devotion) {
        RaceFaith raceFaith = RaceFaith.of(owner);
        IPlayerVariables vars = DataUtils.getVariables(owner).orElse(null);
        if (raceFaith == null || vars == null || devotion <= 0) {
            return 0;
        }
        double gained = devotion * raceFaith.prayerValue().evaluate(owner);
        vars.setFaith(Math.max(0, vars.getFaith() + gained));
        return gained;
    }

    /**
     * Runs once a second. Adds devotion from while the player was offline, saves their faith for the
     * rank, and stops them following anyone.
     */
    public static void upkeep(ServerPlayer player, IPlayerVariables vars) {
        if (RaceFaith.of(player) == null) {
            return;
        }
        FaithLedger ledger = FaithLedger.get(player.level().getServer());
        // Their own faith comes first
        ledger.follow(player.getUUID(), null, "");
        double held = ledger.takeHeldDevotion(player.getUUID());
        if (held > 0) {
            kanakoGatherFaith(player, held);
        }
        ledger.record(player.getUUID(), vars.getFaith(), today(player.level().getServer()));
    }

    /** They picked a race without faith, so everyone who believed in them is let go. */
    public static void releaseBelievers(ServerPlayer owner) {
        Followers.withdrawOffers(owner.getUUID());
        MinecraftServer server = owner.level().getServer();
        for (UUID follower : FaithLedger.get(server).releaseBelievers(owner.getUUID())) {
            ServerPlayer player = server.getPlayerList().getPlayer(follower);
            if (player != null) {
                player.sendSystemMessage(Component.translatable("msg.creraces.follow.released",
                        owner.getDisplayName()));
            }
        }
    }

    /** From 1 for the most faith in their race, 0 if it has none. */
    public static int rank(ServerPlayer player) {
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null || RaceFaith.of(player) == null) {
            return 0;
        }
        MinecraftServer server = player.level().getServer();
        return FaithLedger.get(server).rank(player.getUUID(), vars.getFaith(), vars.getRace(),
                RaceRoster.get(server), today(server), CreRacesConfig.FAITH_RANK_INACTIVE_DAYS.get());
    }

    /** 1 if one of their shrine maidens worked today or yesterday, for race:maiden_worked. */
    public static double maidenWorked(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        return FaithLedger.get(server).maidenWorkedSince(player.getUUID(), today(server) - 1) ? 1 : 0;
    }

    /** From the overworld, to be the same in every dimension. */
    public static long today(MinecraftServer server) {
        return WorldState.currentDay(server.overworld());
    }
}
