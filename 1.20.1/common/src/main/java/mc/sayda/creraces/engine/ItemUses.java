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
 * Items a race holds in use like food before an item_interaction trait runs (its "use_time"). The
 * item asks how long a use lasts and how it looks without knowing who holds it, so each stack in
 * such a use is remembered here. By identity: the client and server hold different stacks, even
 * in singleplayer.
 */
public final class ItemUses {
    private static final Map<ItemStack, ItemInteractionTrait> IN_USE = new MapMaker().weakKeys().makeMap();

    private ItemUses() {
    }

    /** Starts holding the item in use, if the player's race uses it over time and may do so now. */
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

    /** Keeps up with the stack in hand, which an inventory sync can swap for a copy mid-use. */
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

    /**
     * Finishes a use: the server runs the trait. Null when this wasn't a race's use, so the item
     * finishes its own way.
     */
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
