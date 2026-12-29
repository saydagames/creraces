package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.Possession;
import net.minecraft.core.BlockPos;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;

/**
 * Ends the possession of the target, or the caster without one. "reveal_spirit" also takes the
 * spirit out of the spirit realm, "stun_ticks" stuns it. Fails if there was no possession.
 */
public class EndPossessionAction implements ActionRegistry.RaceAction {
    private final boolean revealSpirit;
    private final int stunTicks;

    private EndPossessionAction(JsonObject json) {
        this.revealSpirit = GsonHelper.getAsBoolean(json, "reveal_spirit", false);
        this.stunTicks = GsonHelper.getAsInt(json, "stun_ticks", 0);
        if (stunTicks < 0) {
            throw new IllegalArgumentException("stun_ticks can't be below 0");
        }
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide()) {
            return true;
        }
        return Possession.end(target != null ? target : player, revealSpirit, stunTicks);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("end_possession"), EndPossessionAction::new);
    }
}
