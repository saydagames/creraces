package mc.sayda.creraces.power;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Item powers on a stack, in its CreRacesPowers tag: a list of {Power, Slot, Hidden, Negative}.
 * They work in the slot they name. See ItemPowerRegistry for what they do.
 */
public final class ItemPowers {
    /** Where the item has to be for the power to work. */
    public enum Slot implements StringRepresentable {
        ANY("any"), MAINHAND("mainhand"), OFFHAND("offhand"), HANDS("hands"), HEAD("head"), CHEST("chest"),
        LEGS("legs"), FEET("feet"), ARMOR("armor");

        private final String name;

        Slot(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean matches(EquipmentSlot slot) {
            return switch (this) {
                case ANY -> true;
                case HANDS -> slot.getType() == EquipmentSlot.Type.HAND;
                case ARMOR -> slot.getType() == EquipmentSlot.Type.ARMOR;
                default -> slot.getName().equals(name);
            };
        }

        /** Null if there is no such slot. */
        @Nullable
        public static Slot find(String name) {
            for (Slot slot : values()) {
                if (slot.name.equals(name)) {
                    return slot;
                }
            }
            return null;
        }

        public static Slot byName(String name) {
            Slot slot = find(name);
            if (slot == null) {
                throw new IllegalArgumentException(
                        "unknown power slot '" + name
                                + "' (any, mainhand, offhand, hands, head, chest, legs, feet, armor)");
            }
            return slot;
        }
    }

    /** "hidden" hides it in the tooltip, "negative" makes it red. */
    public record Entry(ResourceLocation power, Slot slot, boolean hidden, boolean negative) {
    }

    /** For item powers that other mods store on items. */
    public interface Source {
        List<Entry> read(ItemStack stack);

        /** Removes all matching entries. */
        void remove(ItemStack stack, Predicate<Entry> which);
    }

    private static final String TAG = "CreRacesPowers";
    private static final List<Source> SOURCES = new ArrayList<>();

    private ItemPowers() {
    }

    /** Only call this during mod setup. */
    public static void addSource(Source source) {
        SOURCES.add(source);
    }

    /** All powers on the stack, for any slot. */
    public static List<Entry> of(ItemStack stack) {
        List<Entry> own = stored(stack);
        if (SOURCES.isEmpty()) {
            return own;
        }
        List<Entry> all = new ArrayList<>(own);
        for (Source source : SOURCES) {
            all.addAll(source.read(stack));
        }
        return all;
    }

    /** Whether a worn or held item gives the power. */
    public static boolean grants(LivingEntity entity, ResourceLocation power) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            for (Entry entry : of(stack)) {
                if (entry.power().equals(power) && entry.slot().matches(slot)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** All powers from worn and held items. */
    public static Set<ResourceLocation> granted(LivingEntity entity) {
        Set<ResourceLocation> powers = new HashSet<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            for (Entry entry : of(stack)) {
                if (entry.slot().matches(slot)) {
                    powers.add(entry.power());
                }
            }
        }
        return powers;
    }

    /** Replaces an entry with the same power and slot. */
    public static void add(ItemStack stack, Entry entry) {
        List<Entry> entries = new ArrayList<>(stored(stack));
        entries.removeIf(old -> old.power().equals(entry.power()) && old.slot() == entry.slot());
        entries.add(entry);
        store(stack, entries);
    }

    /** Removes all matching entries, also from other sources. */
    public static void remove(ItemStack stack, Predicate<Entry> which) {
        List<Entry> own = stored(stack);
        List<Entry> kept = own.stream().filter(which.negate()).toList();
        if (kept.size() < own.size()) {
            store(stack, kept);
        }
        SOURCES.forEach(source -> source.remove(stack, which));
    }

    /** Skips entries with an invalid power or slot. */
    private static List<Entry> stored(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(TAG, Tag.TAG_LIST)) {
            return List.of();
        }
        List<Entry> entries = new ArrayList<>();
        for (Tag element : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            ResourceLocation power = ResourceLocation.tryParse(entry.getString("Power"));
            Slot slot = entry.contains("Slot", Tag.TAG_STRING) ? Slot.find(entry.getString("Slot")) : Slot.ANY;
            if (power != null && slot != null) {
                entries.add(new Entry(power, slot, entry.getBoolean("Hidden"), entry.getBoolean("Negative")));
            }
        }
        return entries;
    }

    private static void store(ItemStack stack, List<Entry> entries) {
        if (entries.isEmpty()) {
            stack.removeTagKey(TAG);
            return;
        }
        ListTag list = new ListTag();
        for (Entry entry : entries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Power", entry.power().toString());
            tag.putString("Slot", entry.slot().getSerializedName());
            if (entry.hidden()) {
                tag.putBoolean("Hidden", true);
            }
            if (entry.negative()) {
                tag.putBoolean("Negative", true);
            }
            list.add(tag);
        }
        stack.getOrCreateTag().put(TAG, list);
    }
}
