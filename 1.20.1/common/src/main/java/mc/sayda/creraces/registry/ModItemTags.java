package mc.sayda.creraces.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModItemTags {
    /** For items whose durability is a number of uses. */
    public static final TagKey<Item> UNENCHANTABLE = TagKey.create(Registries.ITEM,
            new ResourceLocation("creraces", "unenchantable"));
}
