package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Teleports an entity to a random spot within "width" and "height" blocks, on solid ground. Runs
 * "on_fail" if none of its "attempts" work, by default twice the width plus height.
 */
public final class RandomTeleportAction {
    private RandomTeleportAction() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("random_teleport"), json -> {
            EntitySelector subject = EntitySelector.fromJson(json, EntitySelector.SELF);
            ScalingValue width = ScalingValue.fromJson(json, "width", 8.0);
            ScalingValue height = ScalingValue.fromJson(json, "height", 8.0);
            int attempts = GsonHelper.getAsInt(json, "attempts", -1);
            List<ActionRegistry.RaceAction> onFail = ActionRegistry.listFromJson(json, "on_fail");
            return (player, target, slot, pos) -> {
                LivingEntity entity = subject.resolve(player, target);
                if (entity == null || player.level().isClientSide()) {
                    return false;
                }
                double w = width.evaluate(player, target, slot, pos);
                double h = height.evaluate(player, target, slot, pos);
                int tries = attempts > 0 ? attempts : (int) Math.max(1, w * 2 + h * 2);
                Level level = entity.level();
                for (int i = 0; i < tries; i++) {
                    double x = entity.getX() + (level.getRandom().nextDouble() * 2 - 1) * w;
                    double y = Math.floor(entity.getY() + (level.getRandom().nextDouble() * 2 - 1) * h);
                    double z = entity.getZ() + (level.getRandom().nextDouble() * 2 - 1) * w;
                    BlockPos feet = BlockPos.containing(x, y, z);
                    if (!level.isLoaded(feet) || !level.getBlockState(feet.below()).blocksMotion()) {
                        continue;
                    }
                    AABB box = entity.getBoundingBox().move(x - entity.getX(), y - entity.getY(), z - entity.getZ());
                    if (level.noCollision(entity, box) && !level.containsAnyLiquid(box)) {
                        entity.teleportTo(x, y, z);
                        entity.resetFallDistance();
                        return true;
                    }
                }
                ActionRegistry.runChain(onFail, player, target, slot, pos);
                return false;
            };
        });
    }
}
