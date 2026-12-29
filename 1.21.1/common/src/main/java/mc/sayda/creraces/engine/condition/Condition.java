package mc.sayda.creraces.engine.condition;

import mc.sayda.creraces.ability.AbilitySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/** A check for actions and traits. {@link ConditionRegistry} has the built-in types. */
@FunctionalInterface
public interface Condition {
    boolean evaluate(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos);
}
