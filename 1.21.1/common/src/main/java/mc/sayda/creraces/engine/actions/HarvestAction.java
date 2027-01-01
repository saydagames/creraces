package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.util.BlockProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Harvests and replants all ripe crops in an area. Needs the raceGriefing game rule. */
@SuppressWarnings("null")
public class HarvestAction implements ActionRegistry.RaceAction {
    private final AreaShape area;

    private HarvestAction(AreaShape area) {
        this.area = area;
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
        AreaShape.Placed placed = area.place(player, target, slot, interactPos, CreRacesConfig.AOE_MAX_RADIUS.get());
        if (placed == null) {
            return false;
        }
        boolean harvestedAny = false;
        BlockProtection protection = new BlockProtection(player);
        for (BlockPos pos : placed.blocks()) {
            BlockState ripe = level.getBlockState(pos);
            BlockState replanted = replanted(ripe);
            if (replanted != null && protection.allows(pos)) {
                Block.dropResources(ripe, level, pos);
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(ripe));
                level.setBlockAndUpdate(pos, replanted);
                harvestedAny = true;
            }
        }
        protection.tellIfRefused();
        return harvestedAny;
    }

    /** Null if the block isn't a ripe crop. */
    @Nullable
    private static BlockState replanted(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) {
            return crop.isMaxAge(state) ? crop.getStateForAge(0) : null;
        }
        if (block instanceof NetherWartBlock) {
            return state.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE
                    ? state.setValue(NetherWartBlock.AGE, 0) : null;
        }
        if (block instanceof CocoaBlock) {
            return state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE ? state.setValue(CocoaBlock.AGE, 0) : null;
        }
        if (block instanceof SweetBerryBushBlock) {
            return state.getValue(SweetBerryBushBlock.AGE) == SweetBerryBushBlock.MAX_AGE
                    ? state.setValue(SweetBerryBushBlock.AGE, 1) : null;
        }
        return null;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("harvest"), json -> new HarvestAction(AreaShape.fromJson(json, 3.0)));
    }
}
