package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.power.ItemPowers;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Checks a stack against the item keys of a condition. Only the keys present are checked.
 * <p>"min_level" defaults to 1, "nbt" has to be part of the item's data, and "power_slot" limits
 * "power", "min_powers" and "max_powers" to one slot. Harvest levels go from 0 for wood and gold to
 * 4 for netherite.
 */
public final class ItemFilter {
    /** By the blocks each tier can't mine. */
    private static final Map<TagKey<Block>, Integer> HARVEST_LEVELS = Map.of(
            BlockTags.INCORRECT_FOR_WOODEN_TOOL, 0, BlockTags.INCORRECT_FOR_GOLD_TOOL, 0,
            BlockTags.INCORRECT_FOR_STONE_TOOL, 1, BlockTags.INCORRECT_FOR_COPPER_TOOL, 1,
            BlockTags.INCORRECT_FOR_IRON_TOOL, 2, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 3,
            BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 4);

    @Nullable
    private final String item;
    @Nullable
    private final String notItem;
    private final int minCount;
    @Nullable
    private final Boolean food;
    @Nullable
    private final Boolean block;
    @Nullable
    private final Boolean fuel;
    @Nullable
    private final Boolean fireproof;
    @Nullable
    private final Boolean damageable;
    @Nullable
    private final Boolean equippable;
    @Nullable
    private final Boolean enchanted;
    @Nullable
    private final Boolean enchantable;
    @Nullable
    private final Identifier enchantment;
    private final int minLevel;
    private final int minDurability;
    private final int maxDurability;
    private final double minRelativeDurability;
    private final double maxRelativeDurability;
    private final int minHarvestLevel;
    private final int maxHarvestLevel;
    @Nullable
    private final CompoundTag nbt;
    @Nullable
    private final Boolean onCooldown;
    @Nullable
    private final Identifier power;
    @Nullable
    private final ItemPowers.Slot powerSlot;
    private final int minPowers;
    private final int maxPowers;

    private ItemFilter(JsonObject json) {
        this.item = GsonHelper.getNullableString(json, "item", null);
        this.notItem = GsonHelper.getNullableString(json, "not_item", null);
        this.minCount = GsonHelper.getAsInt(json, "min_count", 0);
        this.food = flag(json, "food");
        this.block = flag(json, "block");
        this.fuel = flag(json, "fuel");
        this.fireproof = flag(json, "fireproof");
        this.damageable = flag(json, "damageable");
        this.equippable = flag(json, "equippable");
        this.enchanted = flag(json, "enchanted");
        this.enchantable = flag(json, "enchantable");
        this.enchantment = json.has("enchantment")
                ? Identifier.tryParse(GsonHelper.getAsString(json, "enchantment")) : null;
        this.minLevel = GsonHelper.getAsInt(json, "min_level", 1);
        this.minDurability = GsonHelper.getAsInt(json, "min_durability", Integer.MIN_VALUE);
        this.maxDurability = GsonHelper.getAsInt(json, "max_durability", Integer.MAX_VALUE);
        this.minRelativeDurability = GsonHelper.getAsDouble(json, "min_relative_durability", Double.NEGATIVE_INFINITY);
        this.maxRelativeDurability = GsonHelper.getAsDouble(json, "max_relative_durability", Double.POSITIVE_INFINITY);
        this.minHarvestLevel = GsonHelper.getAsInt(json, "min_harvest_level", Integer.MIN_VALUE);
        this.maxHarvestLevel = GsonHelper.getAsInt(json, "max_harvest_level", Integer.MAX_VALUE);
        this.nbt = json.has("nbt") ? GsonHelper.getAsCompound(json, "nbt") : null;
        this.onCooldown = flag(json, "on_cooldown");
        this.power = json.has("power") ? Identifier.parse(GsonHelper.getAsString(json, "power")) : null;
        this.powerSlot = json.has("power_slot") ? ItemPowers.Slot.byName(GsonHelper.getAsString(json, "power_slot"))
                : null;
        this.minPowers = GsonHelper.getAsInt(json, "min_powers", Integer.MIN_VALUE);
        this.maxPowers = GsonHelper.getAsInt(json, "max_powers", Integer.MAX_VALUE);
    }

    public static ItemFilter fromJson(JsonObject json) {
        return new ItemFilter(json);
    }

    @Nullable
    private static Boolean flag(JsonObject json, String key) {
        return json.has(key) ? json.get(key).getAsBoolean() : null;
    }

    /** Empty stacks never match. */
    public boolean matches(ItemStack stack, Entity holder) {
        if (stack.isEmpty() || stack.getCount() < minCount
                || (item != null && !ItemUtils.matches(stack, item))
                || (notItem != null && ItemUtils.matches(stack, notItem))) {
            return false;
        }
        if (!is(food, isFood(stack)) || !is(block, stack.getItem() instanceof BlockItem)
                || !is(fuel, holder.level().fuelValues().isFuel(stack)) || !is(fireproof, isFireproof(stack))
                || !is(damageable, stack.isDamageableItem()) || !is(equippable, stack.has(DataComponents.EQUIPPABLE))
                || !is(enchanted, stack.isEnchanted()) || !is(enchantable, stack.isEnchantable())) {
            return false;
        }
        if (enchantment != null && levelOf(stack) < minLevel) {
            return false;
        }
        int usesLeft = stack.getMaxDamage() - stack.getDamageValue();
        if ((minDurability != Integer.MIN_VALUE || maxDurability != Integer.MAX_VALUE)
                && (!stack.isDamageableItem() || usesLeft < minDurability || usesLeft > maxDurability)) {
            return false;
        }
        if (minRelativeDurability != Double.NEGATIVE_INFINITY || maxRelativeDurability != Double.POSITIVE_INFINITY) {
            double share = stack.isDamageableItem() ? usesLeft / (double) stack.getMaxDamage() : -1;
            if (share < 0 || share < minRelativeDurability || share > maxRelativeDurability) {
                return false;
            }
        }
        if (minHarvestLevel != Integer.MIN_VALUE || maxHarvestLevel != Integer.MAX_VALUE) {
            int level = harvestLevel(stack);
            if (level < 0 || level < minHarvestLevel || level > maxHarvestLevel) {
                return false;
            }
        }
        if (nbt != null && !hasNbt(stack)) {
            return false;
        }
        if ((power != null || minPowers != Integer.MIN_VALUE || maxPowers != Integer.MAX_VALUE) && !hasPowers(stack)) {
            return false;
        }
        return onCooldown == null || !(holder instanceof Player player)
                || player.getCooldowns().isOnCooldown(stack) == onCooldown;
    }

    private boolean hasPowers(ItemStack stack) {
        List<ItemPowers.Entry> entries = ItemPowers.of(stack).stream()
                .filter(entry -> powerSlot == null || entry.slot() == powerSlot)
                .toList();
        if (power != null && entries.stream().noneMatch(entry -> entry.power().equals(power))) {
            return false;
        }
        return entries.size() >= minPowers && entries.size() <= maxPowers;
    }

    /** Whether the stack's custom data includes "nbt". */
    private boolean hasNbt(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).matchedBy(nbt);
    }

    /**
     * From 0 for wood and gold to 4 for netherite, -1 for other items. Tools don't have a tier, so
     * it goes by the blocks they can't mine.
     */
    private static int harvestLevel(ItemStack stack) {
        Tool tool = stack.get(DataComponents.TOOL);
        if (tool == null) {
            return -1;
        }
        for (Tool.Rule rule : tool.rules()) {
            Integer level = rule.blocks().unwrapKey().map(HARVEST_LEVELS::get).orElse(null);
            if (level != null && rule.correctForDrops().equals(Optional.of(false))) {
                return level;
            }
        }
        return -1;
    }

    private static boolean is(@Nullable Boolean wanted, boolean actual) {
        return wanted == null || wanted == actual;
    }

    private static boolean isFood(ItemStack stack) {
        return stack.has(DataComponents.FOOD);
    }

    /** Whether the item survives fire, like netherite. */
    private static boolean isFireproof(ItemStack stack) {
        DamageResistant resistant = stack.get(DataComponents.DAMAGE_RESISTANT);
        return resistant != null && resistant.types().unwrapKey().equals(Optional.of(DamageTypeTags.IS_FIRE));
    }

    private int levelOf(ItemStack stack) {
        for (var entry : stack.getEnchantments().entrySet()) {
            if (entry.getKey().is(enchantment)) {
                return entry.getIntValue();
            }
        }
        return 0;
    }
}
