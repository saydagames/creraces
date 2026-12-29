package mc.sayda.creraces.race;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.MiningTrait;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * creraces:mining. Vanilla's harvest check doesn't have the position, so it's stored here while
 * mining and breaking a block.
 */
public final class MiningRules {
    private static final ThreadLocal<BlockPos> MINING = new ThreadLocal<>();

    private MiningRules() {
    }

    /** Returns the previous position, for {@link #end}. */
    @Nullable
    public static BlockPos begin(BlockPos pos) {
        BlockPos before = MINING.get();
        MINING.set(pos);
        return before;
    }

    public static void end(@Nullable BlockPos before) {
        if (before == null) {
            MINING.remove();
        } else {
            MINING.set(before);
        }
    }

    /** Applies all matching speeds. */
    public static float speed(Player player, BlockPos pos, float progress) {
        double speed = 1;
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof MiningTrait mining && mining.applies(player, pos)) {
                speed *= mining.speed(player, pos);
            }
        }
        return (float) (progress * Math.max(0, speed));
    }

    /** Whether the block drops its items. The first matching trait with "harvest" decides, otherwise the tool. */
    public static boolean harvest(Player player, boolean withTool) {
        BlockPos pos = MINING.get();
        if (pos == null) {
            return withTool;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof MiningTrait mining && mining.harvest() != null && mining.applies(player, pos)) {
                return mining.harvest();
            }
        }
        return withTool;
    }
}
