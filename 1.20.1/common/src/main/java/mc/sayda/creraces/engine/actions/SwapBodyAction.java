package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.BodyManager;
import mc.sayda.creraces.entity.BodyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * The caster moves into the target, one of their own bodies, which takes their place: they trade
 * positions, health and the states the body carries. Fails on anything but the caster's own body.
 */
public class SwapBodyAction implements ActionRegistry.RaceAction {
    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        return player instanceof ServerPlayer serverPlayer && target instanceof BodyEntity body
                && BodyManager.swap(serverPlayer, body);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("swap_body"), json -> new SwapBodyAction());
    }
}
