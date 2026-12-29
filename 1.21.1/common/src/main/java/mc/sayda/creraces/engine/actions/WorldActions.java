package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LevelEvent;

import java.util.List;

/**
 * Smaller actions:
 * <ul>
 * <li>creraces:bonemeal uses bone meal on the block at "position".</li>
 * <li>creraces:block_area runs "actions" on every matching block in an area.</li>
 * <li>creraces:swing_hand swings the "main" or "off" "hand".</li>
 * <li>creraces:award_stat adds "amount" to the statistic "stat".</li>
 * </ul>
 */
public final class WorldActions {
    private WorldActions() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("bonemeal"), json -> {
            Position position = Position.fromJson(json, "position", Position.of(Position.Source.BLOCK));
            return (player, target, slot, pos) -> {
                BlockPos at = position.resolveBlock(player, target, slot, pos);
                if (at == null || player.level().isClientSide()) {
                    return false;
                }
                boolean grew = BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), player.level(), at);
                if (grew) {
                    player.level().levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, at, 15);
                }
                return grew;
            };
        });

        ActionRegistry.register(CreRaces.id("block_area"), json -> {
            AreaShape area = AreaShape.fromJson(json, 3.0);
            Condition condition = ConditionRegistry.optional(json, "condition");
            List<ActionRegistry.RaceAction> actions = ActionRegistry.listFromJson(json, "actions");
            return (player, target, slot, pos) -> {
                AreaShape.Placed placed = area.place(player, target, slot, pos, 32);
                if (placed == null) {
                    return false;
                }
                for (BlockPos block : placed.blocks()) {
                    if (condition == null || condition.evaluate(player, target, slot, block)) {
                        ActionRegistry.runChain(actions, player, target, slot, block);
                    }
                }
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("swing_hand"), json -> {
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            InteractionHand hand = GsonHelper.getAsString(json, "hand", "main").equals("off")
                    ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
            return (player, target, slot, pos) -> {
                LivingEntity entity = subject.resolve(player, target);
                if (entity == null) {
                    return false;
                }
                entity.swing(hand, true);
                return true;
            };
        });

        ActionRegistry.register(CreRaces.id("award_stat"), json -> {
            ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "stat"));
            // Statistics are compared by identity, so use the registered id
            ResourceLocation stat = id != null ? BuiltInRegistries.CUSTOM_STAT.getOptional(id).orElse(null) : null;
            if (stat == null) {
                throw new IllegalArgumentException("\"stat\" must be the id of a custom statistic");
            }
            ScalingValue amount = ScalingValue.fromJson(json, "amount", 1.0);
            return (player, target, slot, pos) -> {
                player.awardStat(Stats.CUSTOM.get(stat), (int) Math.round(amount.evaluate(player, target, slot, pos)));
                return true;
            };
        });
    }
}
