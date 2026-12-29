package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.CastSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Swaps the positions of the caster (or a clone) and the target. */
public class SwapPlacesAction implements ActionRegistry.RaceAction {
    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        LivingEntity self = CastSource.self(player);
        if (target == null || target == self || target.level() != self.level()) {
            return false;
        }
        Vec3 selfAt = self.position();
        Vec3 targetAt = target.position();
        self.stopRiding();
        target.stopRiding();
        self.teleportTo(targetAt.x, targetAt.y, targetAt.z);
        target.teleportTo(selfAt.x, selfAt.y, selfAt.z);
        self.resetFallDistance();
        target.resetFallDistance();
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("swap_places"), json -> new SwapPlacesAction());
    }
}
