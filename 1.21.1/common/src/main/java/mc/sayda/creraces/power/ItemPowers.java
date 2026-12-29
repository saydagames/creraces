package mc.sayda.creraces.power;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.registry.ModDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Item powers on a stack, in its creraces:powers component. They work in the slot they name. See
 * ItemPowerRegistry for what they do.
 */
public final class ItemPowers {
    /** Where the item has to be for the power to work. */
    public enum Slot implements StringRepresentable {
        ANY("any"), MAINHAND("mainhand"), OFFHAND("offhand"), HANDS("hands"), HEAD("head"), CHEST("chest"),
        LEGS("legs"), FEET("feet"), ARMOR("armor");

        public static final Codec<Slot> CODEC = StringRepresentable.fromEnum(Slot::values);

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
                case ARMOR -> slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR;
                default -> slot.getName().equals(name);
            };
        }

        public static Slot byName(String name) {
            for (Slot slot : values()) {
                if (slot.name.equals(name)) {
                    return slot;
                }
            }
            throw new IllegalArgumentException(
                    "unknown power slot '" + name
                            + "' (any, mainhand, offhand, hands, head, chest, legs, feet, armor)");
        }
    }

    /** "hidden" hides it in the tooltip, "negative" makes it red. */
    public record Entry(ResourceLocation power, Slot slot, boolean hidden, boolean negative) {
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ResourceLocation.CODEC.fieldOf("power").forGetter(Entry::power),
                Slot.CODEC.optionalFieldOf("slot", Slot.ANY).forGetter(Entry::slot),
                Codec.BOOL.optionalFieldOf("hidden", false).forGetter(Entry::hidden),
                Codec.BOOL.optionalFieldOf("negative", false).forGetter(Entry::negative)
        ).apply(instance, Entry::new));
    }

    /** For item powers that other mods store on items. */
    public interface Source {
        List<Entry> read(ItemStack stack);

        /** Removes all matching entries. */
        void remove(ItemStack stack, Predicate<Entry> which);
    }

    private static final List<Source> SOURCES = new ArrayList<>();

    private ItemPowers() {
    }

    /** Only call this during mod setup. */
    public static void addSource(Source source) {
        SOURCES.add(source);
    }

    /** All powers on the stack, for any slot. */
    public static List<Entry> of(ItemStack stack) {
        List<Entry> own = stack.getOrDefault(ModDataComponents.POWERS.get(), List.of());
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
        List<Entry> entries = new ArrayList<>(stack.getOrDefault(ModDataComponents.POWERS.get(), List.of()));
        entries.removeIf(old -> old.power().equals(entry.power()) && old.slot() == entry.slot());
        entries.add(entry);
        stack.set(ModDataComponents.POWERS.get(), List.copyOf(entries));
    }

    /** Removes all matching entries, also from other sources. */
    public static void remove(ItemStack stack, Predicate<Entry> which) {
        List<Entry> own = stack.get(ModDataComponents.POWERS.get());
        if (own != null) {
            List<Entry> kept = own.stream().filter(which.negate()).toList();
            if (kept.isEmpty()) {
                stack.remove(ModDataComponents.POWERS.get());
            } else if (kept.size() < own.size()) {
                stack.set(ModDataComponents.POWERS.get(), kept);
            }
        }
        SOURCES.forEach(source -> source.remove(stack, which));
    }
}
