package mc.sayda.creraces.item;

import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.ChalkDrawingDonePacket;
import mc.sayda.creraces.spellcraft.ChalkDrawing;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Chalk for rituals. Right-click draws a line on the floor (see ChalkInput) and uses durability per
 * block. Left-click removes lines, chalk never breaks blocks.
 */
@SuppressWarnings("null")
public class ChalkItem extends Item {
    /** Furthest a point can be from the line's start. */
    public static final double MAX_SPAN = 16;
    // The player may have walked while drawing
    private static final double DRAW_REACH = MAX_SPAN + 8;
    private static final double MIN_SPACING = 0.05;

    private final int lineColor;

    public ChalkItem(Properties properties) {
        this(properties, ChalkStrokeEntity.WHITE);
    }

    /** Uses the dye's wool colour, not its text colour. */
    public ChalkItem(Properties properties, DyeColor dye) {
        this(properties, diffuseColor(dye));
    }

    private static int diffuseColor(DyeColor dye) {
        float[] rgb = dye.getTextureDiffuseColors();
        return 0xFF000000 | Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
    }

    private ChalkItem(Properties properties, int lineColor) {
        super(properties);
        this.lineColor = lineColor;
    }

    /** As ARGB, white for other items. */
    public static int lineColor(ItemStack stack) {
        return stack.getItem() instanceof ChalkItem chalk ? chalk.lineColor : ChalkStrokeEntity.WHITE;
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return false;
    }

    /**
     * Adds a line the player drew, starting at (x, floor, z) with {@code points} as offsets. Skips
     * points that aren't possible. If this completes a ritual it is tidied up. {@code guide} is the
     * spell being traced, if any.
     */
    public static void drawLine(ServerPlayer player, double x, double floor, double z, List<Spell.Point> points,
            @Nullable UUID guide) {
        ItemStack chalk = player.getMainHandItem();
        if (!ChalkDrawing.mayTouch(player) || !(chalk.getItem() instanceof ChalkItem) || points.size() < 2
                || floor != Math.floor(floor) || Math.abs(floor - player.getY()) > DRAW_REACH) {
            return;
        }
        Level level = player.level();
        Spell.Point start = points.get(0);
        List<Spell.Point> kept = new ArrayList<>();
        double length = 0;
        for (Spell.Point point : points) {
            Spell.Point last = kept.isEmpty() ? null : kept.get(kept.size() - 1);
            double step = last == null ? 0 : Math.hypot(point.x() - last.x(), point.y() - last.y());
            boolean usable = Math.hypot(x + point.x() - player.getX(), z + point.y() - player.getZ()) <= DRAW_REACH
                    && Math.hypot(point.x() - start.x(), point.y() - start.y()) <= MAX_SPAN
                    && (last == null || step >= MIN_SPACING) && onFloor(level, x + point.x(), floor, z + point.y());
            if (usable) {
                kept.add(point);
                length += step;
            }
        }
        if (kept.size() < 2) {
            return;
        }
        ChalkStrokeEntity line = ChalkStrokeEntity.create(level, x, floor, z, kept, lineColor(chalk));
        level.addFreshEntity(line);
        if (!player.getAbilities().instabuild) {
            chalk.hurtAndBreak(Math.max(1, (int) Math.ceil(length)), player,
                    broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        level.playSound(null, player.blockPosition(), SoundEvents.CALCITE_HIT, SoundSource.PLAYERS, 0.5f, 1.3f);
        UUID finished = ChalkDrawing.tidy(player, line, guide);
        if (finished != null) {
            BoundaryHandler.sendChalkDrawingDone(player, new ChalkDrawingDonePacket(finished));
        }
    }

    /** Whether there is a solid block with its top at {@code floor}. */
    private static boolean onFloor(Level level, double x, double floor, double z) {
        BlockPos below = BlockPos.containing(x, floor - 0.5, z);
        return level.isLoaded(below) && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }
}
