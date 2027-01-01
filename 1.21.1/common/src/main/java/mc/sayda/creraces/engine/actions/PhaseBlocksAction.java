package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.block.entity.PhasedBlockEntity;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.util.BlockProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Makes blocks in an area intangible for "duration" ticks by replacing them with phased blocks,
 * which put them back, even after a restart. Skips air, fluids, unbreakable blocks, block entities,
 * doors, beds and "exclude". Needs the raceGriefing game rule.
 */
@SuppressWarnings("null")
public class PhaseBlocksAction implements ActionRegistry.RaceAction {
    private final AreaShape area;
    private final ScalingValue duration;
    private final List<String> exclude;

    private PhaseBlocksAction(AreaShape area, ScalingValue duration, List<String> exclude) {
        this.area = area;
        this.duration = duration;
        this.exclude = exclude;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Level level = player.level();
        if (level.isClientSide()) {
            return true;
        }
        if (!level.getGameRules().getBoolean(ModGameRules.RULE_RACEGRIEFING)) {
            player.displayClientMessage(Component.translatable("msg.creraces.race_griefing_disabled"), true);
            return false;
        }
        int ticks = (int) duration.evaluate(player, target, slot, interactPos);
        AreaShape.Placed placed = area.place(player, target, slot, interactPos, CreRacesConfig.AOE_MAX_RADIUS.get());
        if (ticks <= 0 || placed == null) {
            return false;
        }
        Block phasedBlock = ModBlocks.PHASED_BLOCK.get();
        boolean phasedAny = false;
        BlockProtection protection = new BlockProtection(player);
        for (BlockPos pos : placed.blocks()) {
            BlockState state = level.getBlockState(pos);
            if (!canPhase(level, pos, state) || !protection.allows(pos)) {
                continue;
            }
            // No updates, or things attached to the block would drop
            level.setBlock(pos, phasedBlock.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (level.getBlockEntity(pos) instanceof PhasedBlockEntity phased) {
                phased.setOriginal(state);
            }
            level.scheduleTick(pos, phasedBlock, ticks);
            phasedAny = true;
        }
        protection.tellIfRefused();
        return phasedAny;
    }

    private boolean canPhase(Level level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity()
                && state.getDestroySpeed(level, pos) >= 0
                && !state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && !state.hasProperty(BlockStateProperties.BED_PART)
                && exclude.stream().noneMatch(definition -> BlockDefinitionMatcher.matches(state, definition));
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("phase_blocks"), json -> new PhaseBlocksAction(
                AreaShape.fromJson(json, 3.0),
                ScalingValue.fromJson(json, "duration", 100.0),
                BreakBlocksAction.blockList(json, "exclude")));
    }
}
