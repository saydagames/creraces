package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/**
 * Runs when the player uses an "item" (an id or #tag) from their hand. With "consume", one is used
 * up when the actions complete; a failed or cancelled run keeps it. With a "use_time" in ticks the
 * item is first held in use like food, with the "animation" ("eat" or "drink"), and the actions
 * run once that is done; letting go early runs nothing. See ItemUses.
 */
public class ItemInteractionTrait extends EventTrait {
    private final String item;
    private final boolean consume;
    private final int useTime;
    private final UseAnim animation;

    ItemInteractionTrait(JsonObject json) {
        super(json, null);
        this.item = GsonHelper.getAsString(json, "item");
        this.consume = GsonHelper.getAsBoolean(json, "consume", false);
        this.useTime = GsonHelper.getAsInt(json, "use_time", 0);
        this.animation = animation(GsonHelper.getAsString(json, "animation", "eat"));
    }

    @Override
    public boolean onInteraction(Player player, ItemStack stack) {
        // An item held in use goes through the item's own use instead, see ItemUses.
        if (useTime > 0 || !matches(stack)) {
            return false;
        }
        use(player, stack);
        return true;
    }

    public boolean matches(ItemStack stack) {
        return ItemUtils.matches(stack, item);
    }

    public int useTime() {
        return useTime;
    }

    public UseAnim animation() {
        return animation;
    }

    /** Whether the player may start using the item now: off cooldown and the condition holds. */
    public boolean canStart(Player player, ItemStack stack) {
        return couldFire(player, EventContext.ofItem(stack));
    }

    /** Runs the actions and uses one up if they complete, at once or when a held use is done. */
    public void use(Player player, ItemStack stack) {
        if (fire(player, null, null, EventContext.ofItem(stack)) && consume && !player.isCreative()) {
            stack.shrink(1);
        }
    }

    private static UseAnim animation(String name) {
        return switch (name) {
            case "eat" -> UseAnim.EAT;
            case "drink" -> UseAnim.DRINK;
            default -> throw new IllegalArgumentException("unknown animation '" + name + "' (eat, drink)");
        };
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("item_interaction"), ItemInteractionTrait::new);
    }
}
