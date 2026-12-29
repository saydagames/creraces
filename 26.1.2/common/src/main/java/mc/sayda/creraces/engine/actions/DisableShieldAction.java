package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ScalingValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.Weapon;

import javax.annotation.Nullable;

/** Disables a player's shield for "duration" ticks, or as long as an axe does if it's 0. */
@SuppressWarnings("null")
public class DisableShieldAction implements ActionRegistry.RaceAction {
    private final ScalingValue duration;
    private final EntitySelector entity;

    public DisableShieldAction(ScalingValue duration, EntitySelector entity) {
        this.duration = duration;
        this.entity = entity;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(entity.resolve(player, target) instanceof Player victim)
                || !(victim.level() instanceof ServerLevel level)) {
            return true;
        }
        ItemStack shield = shieldOf(victim);
        BlocksAttacks blocking = shield.get(DataComponents.BLOCKS_ATTACKS);
        double ticks = duration.evaluate(player, target, slot, interactPos);
        float seconds = ticks > 0 ? (float) ticks / 20.0f : Weapon.AXE_DISABLES_BLOCKING_FOR_SECONDS;
        blocking.disable(level, victim, seconds, shield);
        return true;
    }

    /**
     * The shield in use, then one in either hand, then a plain one, to also put shields in the
     * inventory on cooldown.
     */
    private static ItemStack shieldOf(Player player) {
        ItemStack blockingWith = player.getItemBlockingWith();
        if (blockingWith != null) {
            return blockingWith;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).has(DataComponents.BLOCKS_ATTACKS)) {
                return player.getItemInHand(hand);
            }
        }
        return new ItemStack(Items.SHIELD);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("disable_shield"), json -> new DisableShieldAction(
                ScalingValue.fromJson(json, "duration", 60.0),
                EntitySelector.fromJson(json, EntitySelector.TARGET)));
    }
}
