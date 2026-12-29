package mc.sayda.creraces.block.scaled;

import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Explosions with MINI_RESPECT_HARDNESS on. Slots break one by one by their own blast resistance,
 * and TNT primed in a slot explodes at mini scale.
 */
public final class SlotExplosions {
    /** Marks TNT primed in a slot. */
    public static final String MINI_TNT_TAG = "creraces_mini_tnt";
    // Set while mini TNT explodes
    private static final ThreadLocal<Boolean> MINI = ThreadLocal.withInitial(() -> false);

    private SlotExplosions() {
    }

    public static boolean isMiniTnt(Entity entity) {
        return CreRacesConfig.MINI_RESPECT_HARDNESS.get() && entity.getTags().contains(MINI_TNT_TAG);
    }

    public static void explodeMini(Runnable explosion) {
        MINI.set(true);
        try {
            explosion.run();
        } finally {
            MINI.set(false);
        }
    }

    /** Scaled down for mini TNT. */
    public static float power(float power) {
        return MINI.get() ? power / MiniBlockEntity.SIZE : power;
    }

    /**
     * Takes mini blocks off the explosion's list and breaks their slots one by one. The client only
     * does the first part.
     */
    public static void breakSlots(Level level, Explosion explosion, Vec3 centre, float radius, boolean decay) {
        List<MiniBlockEntity> minis = new ArrayList<>();
        for (Iterator<BlockPos> it = explosion.getToBlow().iterator(); it.hasNext();) {
            if (level.getBlockEntity(it.next()) instanceof MiniBlockEntity mini) {
                it.remove();
                minis.add(mini);
            }
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // Mini TNT reaches as many slots as TNT does blocks
        double unit = MINI.get() ? 1.0 / MiniBlockEntity.SIZE : 1.0;
        float power = (float) (radius / unit);
        for (MiniBlockEntity mini : minis) {
            breakSlots(serverLevel, mini, explosion, centre, power, unit, decay);
        }
    }

    /** The blast weakens with distance and each slot's resistance. Slots that break drop like blocks in vanilla. */
    private static void breakSlots(ServerLevel level, MiniBlockEntity mini, Explosion explosion, Vec3 centre,
            float power, double unit, boolean decay) {
        BlockPos host = mini.getBlockPos();
        ItemStack tool = MiniBlockEntity.takingTool(level);
        RandomSource random = level.getRandom();
        int size = MiniBlockEntity.SIZE;
        for (int i = 0; i < MiniBlockEntity.TOTAL && !mini.isRemoved(); i++) {
            int x = i % size;
            int y = i / size % size;
            int z = i / (size * size);
            BlockState state = mini.getSlot(x, y, z);
            if (state.isAir()) {
                continue;
            }
            Vec3 slotCentre = new Vec3(host.getX() + (x + 0.5) / size, host.getY() + (y + 0.5) / size,
                    host.getZ() + (z + 0.5) / size);
            double distance = slotCentre.distanceTo(centre) / unit;
            float resistance = Math.max(state.getBlock().getExplosionResistance(),
                    state.getFluidState().getExplosionResistance());
            double strength = power * (0.7 + random.nextFloat() * 0.6) - distance * 0.75 - (resistance + 0.3) * 0.3;
            if (strength > 0) {
                breakSlot(level, host, x, y, z, explosion, tool, !decay || random.nextFloat() < 1.0F / power);
            }
        }
    }

    /** Same as an explosion does with a block, which also primes mini TNT. */
    private static void breakSlot(ServerLevel level, BlockPos host, int x, int y, int z, Explosion explosion,
            ItemStack tool, boolean dropsLoot) {
        List<ItemStack> loot = SlotView.runWithoutDrops(level, host, x, y, z, new ArrayList<>(), pos -> {
            BlockState state = level.getBlockState(pos);
            List<ItemStack> drops = dropsLoot
                    ? Block.getDrops(state, level, pos, level.getBlockEntity(pos), null, tool)
                    : List.of();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            state.getBlock().wasExploded(level, pos, explosion);
            return drops;
        });
        for (ItemStack stack : loot) {
            SlotView.dropAtSlot(level, host, x, y, z, stack);
        }
    }
}
