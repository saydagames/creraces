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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Smelts blocks and dropped items in an area. Blocks only change if the result is also a block,
 * such as sand to glass. Changing blocks needs the raceGriefing game rule.
 */
@SuppressWarnings("null")
public class SmeltBlocksAction implements ActionRegistry.RaceAction {
    private final AreaShape area;

    private SmeltBlocksAction(AreaShape area) {
        this.area = area;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Level level = player.level();
        if (level.isClientSide()) {
            return true;
        }
        AreaShape.Placed placed = area.place(player, target, slot, interactPos, CreRacesConfig.AOE_MAX_RADIUS.get());
        if (placed == null) {
            return false;
        }
        boolean smeltedAny = false;
        BlockProtection protection = new BlockProtection(player);
        boolean griefing = level.getGameRules().getBoolean(ModGameRules.RULE_RACEGRIEFING);
        if (griefing) {
            for (BlockPos pos : placed.blocks()) {
                BlockState state = level.getBlockState(pos);
                if (state.isAir() || state.hasBlockEntity()) {
                    continue;
                }
                ItemStack result = SmeltItemAction.smelted(new ItemStack(state.getBlock()), level);
                if (result.getItem() instanceof BlockItem smeltedBlock && protection.allows(pos)) {
                    level.setBlockAndUpdate(pos, smeltedBlock.getBlock().defaultBlockState());
                    smeltedAny = true;
                }
            }
        }
        // A dot's bounds are too small, so use the whole blocks
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, placed.bounds().inflate(1),
                item -> placed.contains(item.position()))) {
            ItemStack result = SmeltItemAction.smelted(item.getItem(), level);
            if (!result.isEmpty()) {
                int count = Math.min(result.getCount() * item.getItem().getCount(), result.getMaxStackSize());
                item.setItem(result.copyWithCount(count));
                smeltedAny = true;
            }
        }
        if (!griefing && !smeltedAny) {
            player.displayClientMessage(Component.translatable("msg.creraces.race_griefing_disabled"), true);
        }
        protection.tellIfRefused();
        return smeltedAny;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("smelt_blocks"), json ->
                new SmeltBlocksAction(AreaShape.fromJson(json, 3.0)));
    }
}
