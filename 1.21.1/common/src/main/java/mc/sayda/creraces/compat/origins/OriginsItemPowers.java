package mc.sayda.creraces.compat.origins;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.architectury.platform.Platform;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.power.ItemPowers;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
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
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stands in for Apoli's item powers when it isn't installed. Registers its item data and loot
 * functions under Apoli's names so addons still load, and the powers become CreRaces item powers.
 */
public final class OriginsItemPowers {
    private static final String APOLI = "apoli";

    /** A power in Apoli's item data. */
    record ApoliEntry(ResourceLocation power, EquipmentSlotGroup slot, boolean hidden, boolean negative) {
        static final Codec<ApoliEntry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("power").forGetter(ApoliEntry::power),
                EquipmentSlotGroup.CODEC.fieldOf("slot").forGetter(ApoliEntry::slot),
                Codec.BOOL.optionalFieldOf("hidden", false).forGetter(ApoliEntry::hidden),
                Codec.BOOL.optionalFieldOf("negative", false).forGetter(ApoliEntry::negative)
        ).apply(instance, ApoliEntry::new));

        /** Null for the body slot, players don't have one. */
        @Nullable
        ItemPowers.Entry toEntry() {
            ItemPowers.Slot creracesSlot = switch (slot) {
                case ANY -> ItemPowers.Slot.ANY;
                case MAINHAND -> ItemPowers.Slot.MAINHAND;
                case OFFHAND -> ItemPowers.Slot.OFFHAND;
                case HAND -> ItemPowers.Slot.HANDS;
                case HEAD -> ItemPowers.Slot.HEAD;
                case CHEST -> ItemPowers.Slot.CHEST;
                case LEGS -> ItemPowers.Slot.LEGS;
                case FEET -> ItemPowers.Slot.FEET;
                case ARMOR -> ItemPowers.Slot.ARMOR;
                case BODY -> null;
            };
            return creracesSlot == null ? null : new ItemPowers.Entry(power, creracesSlot, hidden, negative);
        }
    }

    /** One slot group or a list. */
    private static final Codec<List<EquipmentSlotGroup>> SLOTS =
            Codec.withAlternative(EquipmentSlotGroup.CODEC.listOf(), EquipmentSlotGroup.CODEC, List::of);

    /** The start of a power list in a command or NBT string: apoli:powers in 1.21, Powers in 1.20. */
    private static final Pattern POWER_LIST = Pattern.compile("(?:apoli:powers|\\bPowers)\\\\?[\"']?\\s*[:=]\\s*\\[");
    /** "power" in 1.21 and "Power" in 1.20, with quotes that may be escaped. */
    private static final Pattern POWER_FIELD = Pattern.compile(
            "\\bpower\\\\?[\"']?\\s*:\\s*\\\\?[\"']([a-z0-9_.-]+:[a-z0-9_./-]+)", Pattern.CASE_INSENSITIVE);

    private static RegistrySupplier<DataComponentType<List<ApoliEntry>>> powers;
    private static RegistrySupplier<LootItemFunctionType<PowerFunction>> addPower;
    private static RegistrySupplier<LootItemFunctionType<PowerFunction>> removePower;

    private OriginsItemPowers() {
    }

    public static void register() {
        if (Platform.isModLoaded(APOLI)) {
            return;
        }
        DeferredRegister<DataComponentType<?>> components = DeferredRegister.create(CreRaces.MODID,
                Registries.DATA_COMPONENT_TYPE);
        powers = components.register(ResourceLocation.fromNamespaceAndPath(APOLI, "powers"),
                () -> DataComponentType.<List<ApoliEntry>>builder()
                        .persistent(ApoliEntry.CODEC.listOf())
                        .networkSynchronized(ByteBufCodecs.fromCodec(ApoliEntry.CODEC.listOf()))
                        .build());
        components.register();

        DeferredRegister<LootItemFunctionType<?>> functions = DeferredRegister.create(CreRaces.MODID,
                Registries.LOOT_FUNCTION_TYPE);
        addPower = functions.register(ResourceLocation.fromNamespaceAndPath(APOLI, "add_power"),
                () -> new LootItemFunctionType<>(PowerFunction.ADD_CODEC));
        removePower = functions.register(ResourceLocation.fromNamespaceAndPath(APOLI, "remove_power"),
                () -> new LootItemFunctionType<>(PowerFunction.REMOVE_CODEC));
        functions.register();

        ItemPowers.addSource(new ItemPowers.Source() {
            @Override
            public List<ItemPowers.Entry> read(ItemStack stack) {
                List<ItemPowers.Entry> entries = new ArrayList<>();
                for (ApoliEntry entry : stored(stack)) {
                    ItemPowers.Entry converted = entry.toEntry();
                    if (converted != null) {
                        entries.add(converted);
                    }
                }
                return entries;
            }

            @Override
            public void remove(ItemStack stack, Predicate<ItemPowers.Entry> which) {
                edit(stack, entries -> entries.removeIf(entry -> entry.toEntry() != null
                        && which.test(entry.toEntry())));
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

    private static List<ApoliEntry> stored(ItemStack stack) {
        return stack.getOrDefault(powers.get(), List.of());
    }

    /** Changes the stack's Apoli data and removes it once empty. */
    private static void edit(ItemStack stack, Consumer<List<ApoliEntry>> change) {
        List<ApoliEntry> entries = new ArrayList<>(stored(stack));
        change.accept(entries);
        if (entries.isEmpty()) {
            stack.remove(powers.get());
        } else {
            stack.set(powers.get(), List.copyOf(entries));
        }
    }

    /**
     * apoli:add_power and apoli:remove_power, for the slot groups in "slot". Adding defaults to
     * any, removing to all of them.
     */
    private static final class PowerFunction extends LootItemConditionalFunction {
        static final MapCodec<PowerFunction> ADD_CODEC = RecordCodecBuilder.mapCodec(instance -> commonFields(instance)
                .and(instance.group(
                        SLOTS.optionalFieldOf("slot", List.of(EquipmentSlotGroup.ANY))
                                .forGetter(function -> function.slots),
                        ResourceLocation.CODEC.fieldOf("power").forGetter(function -> function.power),
                        Codec.BOOL.optionalFieldOf("hidden", false).forGetter(function -> function.hidden),
                        Codec.BOOL.optionalFieldOf("negative", false).forGetter(function -> function.negative)))
                .apply(instance, (conditions, slots, power, hidden, negative) ->
                        new PowerFunction(conditions, true, slots, power, hidden, negative)));
        static final MapCodec<PowerFunction> REMOVE_CODEC = RecordCodecBuilder.mapCodec(instance ->
                commonFields(instance)
                .and(instance.group(
                        SLOTS.optionalFieldOf("slot", List.of(EquipmentSlotGroup.values()))
                                .forGetter(function -> function.slots),
                        ResourceLocation.CODEC.fieldOf("power").forGetter(function -> function.power)))
                .apply(instance, (conditions, slots, power) ->
                        new PowerFunction(conditions, false, slots, power, false, false)));

        private final boolean add;
        private final List<EquipmentSlotGroup> slots;
        private final ResourceLocation power;
        private final boolean hidden;
        private final boolean negative;

        private PowerFunction(List<LootItemCondition> conditions, boolean add, List<EquipmentSlotGroup> slots,
                ResourceLocation power, boolean hidden, boolean negative) {
            super(conditions);
            this.add = add;
            this.slots = slots;
            this.power = power;
            this.hidden = hidden;
            this.negative = negative;
        }

        @Override
        public LootItemFunctionType<PowerFunction> getType() {
            return add ? addPower.get() : removePower.get();
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            edit(stack, entries -> {
                entries.removeIf(entry -> entry.power().equals(power) && slots.contains(entry.slot()));
                if (add) {
                    slots.forEach(slot -> entries.add(new ApoliEntry(power, slot, hidden, negative)));
                }
            });
            return stack;
        }
    }
}
