package mc.sayda.creraces.item;

import mc.sayda.creraces.CreRaces;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.SmithingTemplateItem;

import java.util.List;

/** A smithing template that copies a scroll, spell page or glyph to an empty one. See CloningRecipe. */
public class CloningTemplateItem extends SmithingTemplateItem {
    // The same items go in both slots
    private static final List<ResourceLocation> SLOT_ICONS = List.of(icon("empty_slot_scroll"),
            icon("empty_slot_component"));

    public CloningTemplateItem() {
        super(text("applies_to").withStyle(ChatFormatting.BLUE),
                text("ingredients").withStyle(ChatFormatting.BLUE),
                Component.translatable("upgrade.creraces.cloning").withStyle(ChatFormatting.GRAY),
                text("base_slot_description"),
                text("additions_slot_description"),
                SLOT_ICONS, SLOT_ICONS);
    }

    private static MutableComponent text(String key) {
        return Component.translatable("item.creraces.smithing_template.cloning." + key);
    }

    private static ResourceLocation icon(String name) {
        return ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "item/" + name);
    }
}
