package mc.sayda.creraces.item;

import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * A glyph with an area or function, written at a research table and used at a spellcrafting table.
 * Saved as {"Kind": "area" or "function", "Component": id}.
 */
public class SpellGlyphItem extends Item {
    private static final String KIND = "Kind";
    private static final String COMPONENT = "Component";

    public SpellGlyphItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create(ComponentKind kind, ResourceLocation component) {
        ItemStack stack = new ItemStack(ModItems.SPELL_GLYPH.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(KIND, kind.id());
        tag.putString(COMPONENT, component.toString());
        stack.setTag(tag);
        return stack;
    }

    /** Null if it's empty or not a glyph. */
    @Nullable
    public static ComponentKind kindOf(ItemStack stack) {
        if (!stack.is(ModItems.SPELL_GLYPH.get()) || componentOf(stack) == null) {
            return null;
        }
        CompoundTag tag = stack.getTag();
        return tag == null ? null : ComponentKind.byId(tag.getString(KIND));
    }

    @Nullable
    public static ResourceLocation componentOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(COMPONENT) ? ResourceLocation.tryParse(tag.getString(COMPONENT)) : null;
    }

    /** Whether this area or function is on the glyph. */
    public static boolean holds(ItemStack stack, ComponentKind kind, ResourceLocation component) {
        return kindOf(stack) == kind && component.equals(componentOf(stack));
    }

    public static boolean isEmptyGlyph(ItemStack stack) {
        return stack.is(ModItems.SPELL_GLYPH.get()) && kindOf(stack) == null;
    }

    @Override
    public Component getName(ItemStack stack) {
        ComponentKind kind = kindOf(stack);
        ResourceLocation component = componentOf(stack);
        if (kind == null || component == null) {
            return Component.translatable("item.creraces.spell_glyph.empty");
        }
        return Component.translatable("item.creraces.spell_glyph.written",
                kind.displayName(SpellcraftingData.current(), component));
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return kindOf(stack) != null;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ComponentKind kind = kindOf(stack);
        tooltip.add(kind == null
                ? Component.translatable("tooltip.creraces.spell_glyph_blank").withStyle(ChatFormatting.GRAY)
                : Component.translatable("spellcraft.creraces.component." + kind.id()).withStyle(ChatFormatting.GRAY));
    }
}
