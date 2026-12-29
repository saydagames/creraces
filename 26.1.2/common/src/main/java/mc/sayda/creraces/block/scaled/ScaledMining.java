package mc.sayda.creraces.block.scaled;

import com.google.common.collect.MapMaker;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Mines mini blocks with vanilla's rules for hardness, tools and drops. The client counts the
 * progress and the server checks the time. The rules come from the server's config.
 */
public final class ScaledMining {
    /** Vanilla also accepts a break at 70% of the time. */
    private static final float LAG_ALLOWANCE = 0.7F;
    /** Avoids dividing by zero. */
    private static final float SHORTEST_TIME = 0.01F;

    /** The server's config for mini and large blocks, synced to clients. */
    public record Rules(boolean timed, float timeMultiplier, boolean respectHardness,
            boolean largeTimed, float largeTimeMultiplier, boolean largeRespectHardness, int miniLightStrength,
            int largeLightStrength) {
        public static Rules fromConfig() {
            return new Rules(CreRacesConfig.MINI_TIMED_MINING.get(),
                    CreRacesConfig.MINI_MINING_TIME_MULTIPLIER.get().floatValue(),
                    CreRacesConfig.MINI_RESPECT_HARDNESS.get(),
                    CreRacesConfig.LARGE_TIMED_MINING.get(),
                    CreRacesConfig.LARGE_MINING_TIME_MULTIPLIER.get().floatValue(),
                    CreRacesConfig.LARGE_RESPECT_HARDNESS.get(),
                    CreRacesConfig.MINI_LIGHT_STRENGTH.get(),
                    CreRacesConfig.LARGE_LIGHT_STRENGTH.get());
        }

        /** The server's own rules, or the ones it sent to this client. */
        public static Rules on(Level level) {
            return level.isClientSide() ? clientRules() : fromConfig();
        }

        public static Rules read(FriendlyByteBuf buf) {
            return new Rules(buf.readBoolean(), buf.readFloat(), buf.readBoolean(),
                    buf.readBoolean(), buf.readFloat(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
        }

        public void write(FriendlyByteBuf buf) {
            buf.writeBoolean(timed);
            buf.writeFloat(timeMultiplier);
            buf.writeBoolean(respectHardness);
            buf.writeBoolean(largeTimed);
            buf.writeFloat(largeTimeMultiplier);
            buf.writeBoolean(largeRespectHardness);
            buf.writeVarInt(miniLightStrength);
            buf.writeVarInt(largeLightStrength);
        }
    }

    /** What this client is mining and how far along it is, 0 to 9. */
    public record Cracks(BlockPos host, int slot, int stage) {
    }

    /** When and where a player started mining, on the server. */
    private record Start(BlockPos host, int slot, int tick) {
    }

    @Nullable
    private static volatile Rules clientRules;
    @Nullable
    private static volatile Cracks cracks;
    // Weak keys, so players who leave are dropped
    private static final Map<ServerPlayer, Start> STARTS = new MapMaker().weakKeys().makeMap();

    private ScaledMining() {
    }

    /** The client's own config until the server's arrives. */
    public static Rules clientRules() {
        Rules rules = clientRules;
        return rules != null ? rules : Rules.fromConfig();
    }

    public static void setClientRules(Rules rules) {
        clientRules = rules;
    }

    @Nullable
    public static Cracks cracks() {
        return cracks;
    }

    public static void showCracks(@Nullable Cracks shown) {
        cracks = shown;
    }

    /** Progress per tick: 1 or more breaks at once, 0 never. */
    public static float progressPerTick(Player player, Level level, BlockPos host, int x, int y, int z,
            BlockState state, float timeMultiplier) {
        float progress = SlotView.run(level, host, x, y, z, pos -> state.getDestroyProgress(player, level, pos));
        return progress / Math.max(timeMultiplier, SHORTEST_TIME);
    }

    /** See {@link #minedLongEnough}. */
    public static void started(ServerPlayer player, BlockPos host, int slot) {
        STARTS.put(player, new Start(host.immutable(), slot, player.level().getServer().getTickCount()));
    }

    /** Whether enough time has passed since the player started, with vanilla's allowance for lag. */
    public static boolean minedLongEnough(ServerPlayer player, BlockPos host, int x, int y, int z,
            BlockState state) {
        Start start = STARTS.remove(player);
        int ticks = 0;
        if (start != null && start.host().equals(host) && start.slot() == MiniBlockEntity.toIndex(x, y, z)) {
            ticks = player.level().getServer().getTickCount() - start.tick();
        }
        float perTick = progressPerTick(player, player.level(), host, x, y, z, state,
                CreRacesConfig.MINI_MINING_TIME_MULTIPLIER.get().floatValue());
        return perTick * (ticks + 1) >= LAG_ALLOWANCE;
    }

    /** The held tool, or silk touch shears with MINI_SILK_TOUCH on. */
    public static ItemStack dropTool(ServerPlayer player) {
        return CreRacesConfig.MINI_SILK_TOUCH.get() ? MiniBlockEntity.takingTool(player.level())
                : player.getMainHandItem();
    }

    /** Tool wear, statistics and hunger. A fraction in MINI_TOOL_WEAR is the chance of one more point. */
    public static void afterMining(ServerPlayer player, BlockPos host, int x, int y, int z, BlockState mined,
            boolean harvested) {
        double wear = Math.max(0.0, CreRacesConfig.MINI_TOOL_WEAR.get());
        int uses = (int) wear + (player.getRandom().nextDouble() < wear % 1.0 ? 1 : 0);
        ItemStack tool = player.getMainHandItem();
        Level level = player.level();
        SlotView.run(level, host, x, y, z, pos -> {
            for (int i = 0; i < uses && !tool.isEmpty(); i++) {
                tool.mineBlock(level, mined, pos, player);
            }
            return null;
        });
        if (harvested) {
            player.awardStat(Stats.BLOCK_MINED.get(mined.getBlock()));
            player.causeFoodExhaustion(0.005F);
        }
    }
}
