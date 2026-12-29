package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.EventContext;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;

/**
 * Runs when the player uses "item". "consume" uses one up if the actions succeed. With "use_time"
 * the item has to be used for that long first, with the "eat" or "drink" "animation". See ItemUses.
 */
public class ItemInteractionTrait extends EventTrait {
    private final String item;
    private final boolean consume;
    private final int useTime;
    private final ItemUseAnimation animation;

    ItemInteractionTrait(JsonObject json) {
        super(json, null);
        this.item = GsonHelper.getAsString(json, "item");
        this.consume = GsonHelper.getAsBoolean(json, "consume", false);
        this.useTime = GsonHelper.getAsInt(json, "use_time", 0);
        this.animation = animation(GsonHelper.getAsString(json, "animation", "eat"));
    }

    @Override
    public boolean onInteraction(Player player, ItemStack stack) {
        // Has a use time, see ItemUses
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

    public ItemUseAnimation animation() {
        return animation;
    }

    /** Checks the cooldown and condition. */
    public boolean canStart(Player player, ItemStack stack) {
        return allows(player, null, null, EventContext.ofItem(stack));
    }

    /** Uses up an item if the actions succeed. */
    public void use(Player player, ItemStack stack) {
        if (fire(player, null, null, EventContext.ofItem(stack)) && consume && !player.isCreative()) {
            stack.shrink(1);
        }
    }

    private static ItemUseAnimation animation(String name) {
        return switch (name) {
            case "eat" -> ItemUseAnimation.EAT;
            case "drink" -> ItemUseAnimation.DRINK;
            default -> throw new IllegalArgumentException("unknown animation '" + name + "' (eat, drink)");
        };
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("item_interaction"), ItemInteractionTrait::new);
    }
}
