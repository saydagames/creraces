package mc.sayda.creraces.block;

import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** The layouts of the Runic Altar and the ritual circle. */
public final class RunicStructures {
    public static final List<BlockPos> ALTAR_PILLARS = List.of(
            new BlockPos(1, 0, 1), new BlockPos(1, 0, -1), new BlockPos(-1, 0, 1), new BlockPos(-1, 0, -1));
    /** Four blocks out on each side and three by three on each diagonal. */
    public static final List<BlockPos> RITUAL_ENHANCERS = List.of(
            new BlockPos(4, 0, 0), new BlockPos(-4, 0, 0), new BlockPos(0, 0, 4), new BlockPos(0, 0, -4),
            new BlockPos(3, 0, 3), new BlockPos(3, 0, -3), new BlockPos(-3, 0, 3), new BlockPos(-3, 0, -3));

    private RunicStructures() {
    }

    public static boolean isFuelledPillar(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RunicPillarBlockEntity pillar && pillar.hasFuel();
    }

    /** The altar's pillars that hold fuel. */
    public static List<RunicPillarBlockEntity> fuelledAltarPillars(BlockGetter level, BlockPos altar) {
        List<RunicPillarBlockEntity> pillars = new ArrayList<>();
        for (BlockPos offset : ALTAR_PILLARS) {
            if (level.getBlockEntity(altar.offset(offset)) instanceof RunicPillarBlockEntity pillar
                    && pillar.hasFuel()) {
                pillars.add(pillar);
            }
        }
        return pillars;
    }

    public static boolean altarReady(BlockGetter level, BlockPos altar) {
        return fuelledAltarPillars(level, altar).size() == ALTAR_PILLARS.size();
    }

    /** The altar pillars' fuel in ALTAR_PILLARS order. */
    public static List<ItemStack> altarPillarFuel(BlockGetter level, BlockPos altar) {
        List<ItemStack> fuel = new ArrayList<>();
        for (BlockPos offset : ALTAR_PILLARS) {
            fuel.add(level.getBlockEntity(altar.offset(offset)) instanceof RunicPillarBlockEntity pillar
                    ? pillar.fuel() : ItemStack.EMPTY);
        }
        return fuel;
    }

    public static boolean ritualCircleComplete(BlockGetter level, BlockPos steppingStone) {
        for (BlockPos offset : RITUAL_ENHANCERS) {
            BlockState state = level.getBlockState(steppingStone.offset(offset));
            if (!(state.getBlock() instanceof RunicEnhancerBlock) || !state.getValue(RunicEnhancerBlock.ACTIVE)) {
                return false;
            }
        }
        return true;
    }

    /** Called when a pillar or its fuel changes. The altars are too far away for block updates. */
    public static void pillarChanged(Level level, BlockPos pillar) {
        for (BlockPos offset : ALTAR_PILLARS) {
            RunicAltarBlock.refresh(level, pillar.subtract(offset));
        }
        RunicEnhancerBlock.refresh(level, pillar.below());
    }
}
