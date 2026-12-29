package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import dev.architectury.platform.Platform;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.power.ItemPowers;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stands in for Apoli's item powers when it isn't installed. Registers its loot functions under
 * Apoli's names so addons still load, and the powers become CreRaces item powers.
 */
public final class OriginsItemPowers {
    private static final String APOLI = "apoli";
    /** Apoli's item NBT, a list of {Slot, Power, Hidden, Negative}. */
    private static final String TAG = "Powers";

    /** The start of a power list in a command or NBT string: apoli:powers in 1.21, Powers in 1.20. */
    private static final Pattern POWER_LIST = Pattern.compile("(?:apoli:powers|\\bPowers)\\\\?[\"']?\\s*[:=]\\s*\\[");
    /** "power" in 1.21 and "Power" in 1.20, with quotes that may be escaped. */
    private static final Pattern POWER_FIELD = Pattern.compile(
            "\\bpower\\\\?[\"']?\\s*:\\s*\\\\?[\"']([a-z0-9_.-]+:[a-z0-9_./-]+)", Pattern.CASE_INSENSITIVE);

    private static RegistrySupplier<LootItemFunctionType> addPower;
    private static RegistrySupplier<LootItemFunctionType> removePower;

    private OriginsItemPowers() {
    }

    public static void register() {
        if (Platform.isModLoaded(APOLI)) {
            return;
        }
        DeferredRegister<LootItemFunctionType> functions = DeferredRegister.create(CreRaces.MODID,
                Registries.LOOT_FUNCTION_TYPE);
        addPower = functions.register(new ResourceLocation(APOLI, "add_power"),
                () -> new LootItemFunctionType(new PowerFunction.Serializer(true)));
        removePower = functions.register(new ResourceLocation(APOLI, "remove_power"),
                () -> new LootItemFunctionType(new PowerFunction.Serializer(false)));
        functions.register();

        ItemPowers.addSource(new ItemPowers.Source() {
            @Override
            public List<ItemPowers.Entry> read(ItemStack stack) {
                List<ItemPowers.Entry> entries = new ArrayList<>();
                for (CompoundTag tag : stored(stack)) {
                    ItemPowers.Entry entry = toEntry(tag);
                    if (entry != null) {
                        entries.add(entry);
                    }
                }
                return entries;
            }

            @Override
            public void remove(ItemStack stack, Predicate<ItemPowers.Entry> which) {
                List<CompoundTag> entries = stored(stack);
                List<CompoundTag> kept = entries.stream().filter(tag -> {
                    ItemPowers.Entry entry = toEntry(tag);
                    return entry == null || !which.test(entry);
                }).toList();
                if (kept.size() < entries.size()) {
                    store(stack, kept);
                }
            }
        });
    }

    /**
     * Finds the powers this JSON puts on items, through item data, the add_power loot function or a
     * string with either.
     */
    static void findPowers(JsonElement json, Collection<ResourceLocation> into) {
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            findPowers(json.getAsString(), into);
        } else if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> findPowers(element, into));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (Json.string(object, "function", "").equals(APOLI + ":add_power")) {
                addPower(Json.string(object, "power", ""), into);
            }
            for (JsonObject entry : Json.objects(object.get(APOLI + ":powers"))) {
                addPower(Json.string(entry, "power", ""), into);
            }
            for (JsonObject entry : Json.objects(object.get("Powers"))) {
                addPower(Json.string(entry, "Power", ""), into);
            }
            object.entrySet().forEach(field -> findPowers(field.getValue(), into));
        }
    }

    /** Finds the powers a command or other text puts on items. */
    static void findPowers(String text, Collection<ResourceLocation> into) {
        Matcher list = POWER_LIST.matcher(text);
        while (list.find()) {
            Matcher field = POWER_FIELD.matcher(text).region(list.end(), closingBracket(text, list.end() - 1));
            while (field.find()) {
                addPower(field.group(1), into);
            }
        }
    }

    private static void addPower(String text, Collection<ResourceLocation> into) {
        ResourceLocation id = ResourceLocation.tryParse(text.toLowerCase(Locale.ROOT));
        if (id != null && !text.isEmpty()) {
            into.add(id);
        }
    }

    /** The index after the closing bracket, or the end of the text. */
    private static int closingBracket(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[') {
                depth++;
            } else if (c == ']' && --depth == 0) {
                return i + 1;
            }
        }
        return text.length();
    }

    /** Null if the power or slot is invalid. */
    @Nullable
    private static ItemPowers.Entry toEntry(CompoundTag tag) {
        ResourceLocation power = ResourceLocation.tryParse(tag.getString("Power"));
        ItemPowers.Slot slot = ItemPowers.Slot.find(tag.getString("Slot"));
        return power == null || slot == null ? null
                : new ItemPowers.Entry(power, slot, tag.getBoolean("Hidden"), tag.getBoolean("Negative"));
    }

    private static List<CompoundTag> stored(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG, Tag.TAG_LIST)) {
            return List.of();
        }
        List<CompoundTag> entries = new ArrayList<>();
        for (Tag entry : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            entries.add((CompoundTag) entry);
        }
        return entries;
    }

    /** Saves the stack's Apoli NBT and removes it once empty. */
    private static void store(ItemStack stack, List<CompoundTag> entries) {
        if (entries.isEmpty()) {
            stack.removeTagKey(TAG);
            return;
        }
        ListTag list = new ListTag();
        list.addAll(entries);
        stack.getOrCreateTag().put(TAG, list);
    }

    /** apoli:add_power and apoli:remove_power, for the slot in "slot". */
    private static final class PowerFunction extends LootItemConditionalFunction {
        private final boolean add;
        private final EquipmentSlot slot;
        private final ResourceLocation power;
        private final boolean hidden;
        private final boolean negative;

        private PowerFunction(LootItemCondition[] conditions, boolean add, EquipmentSlot slot, ResourceLocation power,
                boolean hidden, boolean negative) {
            super(conditions);
            this.add = add;
            this.slot = slot;
            this.power = power;
            this.hidden = hidden;
            this.negative = negative;
        }

        @Override
        public LootItemFunctionType getType() {
            return add ? addPower.get() : removePower.get();
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            List<CompoundTag> entries = new ArrayList<>(stored(stack));
            entries.removeIf(entry -> entry.getString("Power").equals(power.toString())
                    && entry.getString("Slot").equals(slot.getName()));
            if (add) {
                CompoundTag entry = new CompoundTag();
                entry.putString("Slot", slot.getName());
                entry.putString("Power", power.toString());
                entry.putBoolean("Hidden", hidden);
                entry.putBoolean("Negative", negative);
                entries.add(entry);
            }
            store(stack, entries);
            return stack;
        }

        /** For both functions. "hidden" and "negative" are only for add_power. */
        private static final class Serializer extends LootItemConditionalFunction.Serializer<PowerFunction> {
            private final boolean add;

            private Serializer(boolean add) {
                this.add = add;
            }

            @Override
            public void serialize(JsonObject json, PowerFunction function, JsonSerializationContext context) {
                super.serialize(json, function, context);
                json.addProperty("slot", function.slot.getName());
                json.addProperty("power", function.power.toString());
                if (add) {
                    json.addProperty("hidden", function.hidden);
                    json.addProperty("negative", function.negative);
                }
            }

            @Override
            public PowerFunction deserialize(JsonObject json, JsonDeserializationContext context,
                    LootItemCondition[] conditions) {
                EquipmentSlot slot = EquipmentSlot.byName(GsonHelper.getAsString(json, "slot"));
                ResourceLocation power = new ResourceLocation(GsonHelper.getAsString(json, "power"));
                return new PowerFunction(conditions, add, slot, power,
                        add && GsonHelper.getAsBoolean(json, "hidden", false),
                        add && GsonHelper.getAsBoolean(json, "negative", false));
            }
        }
    }
}
