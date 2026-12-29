package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.ItemSlots;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Gives "amount" of "item" to a player and drops what doesn't fit. "components" are its data
 * components, as in a recipe's result. "slot" lists single slots to fill first.
 */
@SuppressWarnings("null")
public class GiveItemAction implements ActionRegistry.RaceAction {
    private final Item item;
    private final ScalingValue amount;
    @Nullable
    private final JsonObject components;
    private final List<String> slots;
    private final EntitySelector entity;

    public GiveItemAction(Item item, ScalingValue amount, @Nullable JsonObject components, List<String> slots,
            EntitySelector entity) {
        this.item = item;
        this.amount = amount;
        this.components = components;
        this.slots = slots;
        this.entity = entity;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide() || !(entity.resolve(player, target) instanceof Player receiver)) {
            return true;
        }
        int count = (int) amount.evaluate(player, target, slot, interactPos);
        int maxCount = CreRacesConfig.GIVE_ITEM_MAX_COUNT.get();
        if (maxCount > 0) {
            count = Math.min(count, maxCount);
        }
        if (count > 0) {
            ItemStack stack = new ItemStack(item, count);
            if (components != null) {
                applyComponents(receiver, stack);
            }
            for (String name : slots) {
                putInSlot(receiver, name, stack);
            }
            if (!stack.isEmpty() && !receiver.getInventory().add(stack)) {
                receiver.drop(stack, false);
            }
        }
        return true;
    }

    /** Fills an empty slot or adds to a stack of the same item. */
    private static void putInSlot(Player receiver, String name, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemStack held = ItemSlots.stack(receiver, name);
        if (held.isEmpty()) {
            ItemStack placed = stack.split(stack.getMaxStackSize());
            if (!ItemSlots.set(receiver, name, placed)) {
                stack.grow(placed.getCount());
            }
        } else if (ItemStack.isSameItemSameComponents(held, stack)) {
            int moved = Math.min(held.getMaxStackSize() - held.getCount(), stack.getCount());
            if (moved > 0) {
                held.grow(moved);
                stack.shrink(moved);
            }
        }
    }

    /** Needs the world's registries, for enchantments and the like. */
    private void applyComponents(Player receiver, ItemStack stack) {
        DataComponentPatch.CODEC.parse(receiver.level().registryAccess().createSerializationContext(JsonOps.INSTANCE),
                        components)
                .resultOrPartial(error -> CreRaces.LOGGER.error("creraces:give_item: bad components: {}", error))
                .ifPresent(stack::applyComponents);
    }

    /** Reports unknown ids instead of returning air. */
    static Item parseItem(String text) {
        ResourceLocation id = ResourceLocation.tryParse(text);
        Item item = id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.get(id) : null;
        if (item == null || item == Items.AIR) {
            throw new IllegalArgumentException("unknown item '" + text + "'");
        }
        return item;
    }

    /** Takes one slot or a list. Only single slots work. */
    private static List<String> slots(JsonObject json) {
        JsonElement element = json.get("slot");
        List<String> slots = new ArrayList<>();
        if (element == null) {
            return slots;
        }
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(entry -> slots.add(entry.getAsString()));
        } else {
            slots.add(element.getAsString());
        }
        for (String name : slots) {
            if (!ItemSlots.isSingle(name)) {
                throw new IllegalArgumentException("\"slot\" takes single slots, not '" + name + "'");
            }
        }
        return slots;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("give_item"), json -> new GiveItemAction(
                parseItem(GsonHelper.getAsString(json, "item")),
                ScalingValue.fromJson(json, "amount", 1.0),
                json.has("components") ? json.getAsJsonObject("components") : null,
                slots(json),
                EntitySelector.fromJson(json, EntitySelector.SELF)));
    }
}
