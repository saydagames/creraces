package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Mermaid armor materials, one per colour, and the water tub's. ArmorMaterial has no durability in
 * 1.21, ModItems sets it on mermaid pieces with durabilityFor().
 */
public class ModArmorMaterials {

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(CreRaces.MODID, Registries.ARMOR_MATERIAL);

    /** Vanilla's base durability per slot. */
    private static final Map<ArmorItem.Type, Integer> HEALTH_PER_SLOT = new EnumMap<>(ArmorItem.Type.class);
    static {
        HEALTH_PER_SLOT.put(ArmorItem.Type.BOOTS, 13);
        HEALTH_PER_SLOT.put(ArmorItem.Type.LEGGINGS, 15);
        HEALTH_PER_SLOT.put(ArmorItem.Type.CHESTPLATE, 16);
        HEALTH_PER_SLOT.put(ArmorItem.Type.HELMET, 11);
        HEALTH_PER_SLOT.put(ArmorItem.Type.BODY, 16);
    }

    public static final int BLUE_DURABILITY_MULTIPLIER = 33;
    public static final int GREEN_DURABILITY_MULTIPLIER = 15;
    public static final int YELLOW_DURABILITY_MULTIPLIER = 7;

    public static final RegistrySupplier<ArmorMaterial> BLUE = ARMOR_MATERIALS.register("blue_mermaidarmor",
            () -> build(3, 6, 8, 3, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.0F, "blue_mermaidarmor"));

    public static final RegistrySupplier<ArmorMaterial> GREEN = ARMOR_MATERIALS.register("green_mermaidarmor",
            () -> build(2, 5, 6, 2, 9, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F, "green_mermaidarmor"));

    public static final RegistrySupplier<ArmorMaterial> YELLOW = ARMOR_MATERIALS.register("yellow_mermaidarmor",
            () -> build(1, 3, 5, 2, 25, SoundEvents.ARMOR_EQUIP_GOLD, 0.0F, 0.0F, "yellow_mermaidarmor"));

    /** The tub's, with one point of armor as in Classic. No durability, so hits don't break it (see TubItem). */
    public static final RegistrySupplier<ArmorMaterial> WATER_TUB = ARMOR_MATERIALS.register("water_tub",
            () -> tub("water_tub"));

    public static final RegistrySupplier<ArmorMaterial> EMPTY_TUB = ARMOR_MATERIALS.register("empty_tub",
            () -> tub("empty_tub"));

    /** In the order boots, leggings, chestplate, helmet. */
    private static ArmorMaterial build(int boots, int leggings, int chestplate, int helmet, int enchantmentValue,
            Holder<SoundEvent> equipSound,
            float toughness, float knockbackResistance, String layerName) {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.BOOTS, boots);
        defense.put(ArmorItem.Type.LEGGINGS, leggings);
        defense.put(ArmorItem.Type.CHESTPLATE, chestplate);
        defense.put(ArmorItem.Type.HELMET, helmet);
        defense.put(ArmorItem.Type.BODY, chestplate);

        return new ArmorMaterial(
                defense,
                enchantmentValue,
                equipSound,
                () -> Ingredient.of(Items.PRISMARINE_SHARD),
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, layerName))),
                toughness,
                knockbackResistance);
    }

    private static ArmorMaterial tub(String layerName) {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 1), 0, SoundEvents.ARMOR_EQUIP_GENERIC,
                () -> Ingredient.EMPTY,
                List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, layerName))),
                0.0F, 0.0F);
    }

    /** Durability of a piece. */
    public static int durabilityFor(ArmorItem.Type type, int multiplier) {
        return HEALTH_PER_SLOT.getOrDefault(type, 13) * multiplier;
    }

    public static void register() {
        ARMOR_MATERIALS.register();
    }
}
