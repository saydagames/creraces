package mc.sayda.creraces.registry;

import mc.sayda.creraces.CreRaces;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
import java.util.Map;

/** Mermaid armor materials, one per colour. The equipment assets have the same names. */
public class ModArmorMaterials {

    /** Prismarine shards repair all mermaid armor. */
    private static final TagKey<Item> REPAIRS_MERMAID_ARMOR =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CreRaces.MODID, "repairs_mermaid_armor"));

    public static final ArmorMaterial BLUE =
            build(33, 3, 6, 8, 3, 10, SoundEvents.ARMOR_EQUIP_DIAMOND, 2.0F, 0.0F, "blue_mermaidarmor");

    public static final ArmorMaterial GREEN =
            build(15, 2, 5, 6, 2, 9, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, 0.0F, "green_mermaidarmor");

    public static final ArmorMaterial YELLOW =
            build(7, 1, 3, 5, 2, 25, SoundEvents.ARMOR_EQUIP_GOLD, 0.0F, 0.0F, "yellow_mermaidarmor");

    /** In the order boots, leggings, chestplate, helmet. */
    private static ArmorMaterial build(int durability, int boots, int leggings, int chestplate, int helmet,
            int enchantmentValue, Holder<SoundEvent> equipSound, float toughness, float knockbackResistance,
            String assetName) {
        Map<ArmorType, Integer> defense = new EnumMap<>(ArmorType.class);
        defense.put(ArmorType.BOOTS, boots);
        defense.put(ArmorType.LEGGINGS, leggings);
        defense.put(ArmorType.CHESTPLATE, chestplate);
        defense.put(ArmorType.HELMET, helmet);
        defense.put(ArmorType.BODY, chestplate);

        ResourceKey<EquipmentAsset> asset = ResourceKey.create(EquipmentAssets.ROOT_ID,
                Identifier.fromNamespaceAndPath(CreRaces.MODID, assetName));
        return new ArmorMaterial(durability, defense, enchantmentValue, equipSound, toughness, knockbackResistance,
                REPAIRS_MERMAID_ARMOR, asset);
    }
}
