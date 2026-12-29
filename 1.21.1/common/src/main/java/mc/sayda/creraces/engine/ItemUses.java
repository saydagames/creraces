package mc.sayda.creraces.engine;

import com.google.common.collect.MapMaker;
import mc.sayda.creraces.engine.traits.ItemInteractionTrait;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Map;

/**
 * Items that a race uses over time, like food (an item_interaction trait with "use_time"). Items
 * don't know who holds them when asked for the duration, so this remembers the stacks in use.
 * Compared by identity, since client and server have different stacks.
 */
public final class ItemUses {
    private static final Map<ItemStack, ItemInteractionTrait> IN_USE = new MapMaker().weakKeys().makeMap();

    private ItemUses() {
    }

    /** Starts using the item if a trait allows it. */
    public static boolean begin(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemInteractionTrait trait = timedUseOf(player, stack);
        if (trait == null || !trait.canStart(player, stack)) {
            IN_USE.remove(stack);
            return false;
        }
        IN_USE.put(stack, trait);
        player.startUsingItem(hand);
        return true;
    }

    /** Inventory syncs can replace the stack with a copy. */
    public static void keep(LivingEntity entity, ItemStack stack) {
        if (!IN_USE.containsKey(stack) && entity instanceof Player player) {
            ItemInteractionTrait trait = timedUseOf(player, stack);
            if (trait != null) {
                IN_USE.put(stack, trait);
            }
        }
    }

    @Nullable
    public static ItemInteractionTrait of(ItemStack stack) {
        return IN_USE.get(stack);
    }

    /** Runs the trait on the server. Null if it wasn't used by a race. */
    @Nullable
    public static ItemStack finish(Level level, LivingEntity entity, ItemStack stack) {
        IN_USE.remove(stack);
        ItemInteractionTrait trait = entity instanceof Player player ? timedUseOf(player, stack) : null;
        if (trait == null) {
            return null;
        }
        if (!level.isClientSide()) {
            trait.use((Player) entity, stack);
        }
        return stack;
    }

    @Nullable
    private static ItemInteractionTrait timedUseOf(Player player, ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof ItemInteractionTrait use && use.useTime() > 0 && use.matches(stack)) {
                return use;
            }
        }
        return null;
    }
}
