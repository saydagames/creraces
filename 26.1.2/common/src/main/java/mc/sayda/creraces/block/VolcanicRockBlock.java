package mc.sayda.creraces.block;

import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModGameRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;

import javax.annotation.Nonnull;

public class VolcanicRockBlock extends Block {

    public VolcanicRockBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static BlockBehaviour.Properties getDefaultProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.NETHER)
                .strength(-1.0f, 3600000.0f)
                .requiresCorrectToolForDrops()
                .postProcess((state, level, pos) -> pos)
                .emissiveRendering((state, level, pos) -> true)
                .instrument(NoteBlockInstrument.BASEDRUM)
                .lightLevel(state -> 15);
    }

    @Override
    public void onPlace(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos,
            @Nonnull BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        level.scheduleTick(pos, this, 200); // 10 seconds
    }

    @Override
    public void tick(@Nonnull BlockState state, @Nonnull ServerLevel level, @Nonnull BlockPos pos,
            @Nonnull RandomSource random) {
        super.tick(state, level, pos, random);
        if (ModGameRules.allowsRaceGriefing(level)) {
            level.setBlock(pos, ModBlocks.VOLCANIC_ROCK_HARDENED.get().defaultBlockState(), Block.UPDATE_ALL);
        } else {
            level.destroyBlock(pos, false);
        }
    }

    @Override
    public void stepOn(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
            @Nonnull Entity entity) {
        super.stepOn(level, pos, state, entity);
        if (!(entity instanceof LivingEntity livingEntity && livingEntity.hasEffect(MobEffects.FIRE_RESISTANCE))) {
            entity.igniteForSeconds(3);
        }
    }
}
