package mc.sayda.creraces.item;

import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import mc.sayda.creraces.util.ItemNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import javax.annotation.Nullable;
import java.util.function.Consumer;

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

    public static ItemStack create(ComponentKind kind, Identifier component) {
        ItemStack stack = new ItemStack(ModItems.SPELL_GLYPH.get());
        CompoundTag tag = new CompoundTag();
        tag.putString(KIND, kind.id());
        tag.putString(COMPONENT, component.toString());
        ItemNbt.set(stack, tag);
        return stack;
    }

    /** Null if it's empty or not a glyph. */
    @Nullable
    public static ComponentKind kindOf(ItemStack stack) {
        if (!stack.is(ModItems.SPELL_GLYPH.get()) || componentOf(stack) == null) {
            return null;
        }
        return ComponentKind.byId(ItemNbt.get(stack).getStringOr(KIND, ""));
    }

    @Nullable
    public static Identifier componentOf(ItemStack stack) {
        CompoundTag tag = ItemNbt.get(stack);
        return tag.contains(COMPONENT) ? Identifier.tryParse(tag.getStringOr(COMPONENT, "")) : null;
    }

    /** Whether this area or function is on the glyph. */
    public static boolean holds(ItemStack stack, ComponentKind kind, Identifier component) {
        return kindOf(stack) == kind && component.equals(componentOf(stack));
    }

    public static boolean isEmptyGlyph(ItemStack stack) {
        return stack.is(ModItems.SPELL_GLYPH.get()) && kindOf(stack) == null;
    }

    @Override
    public Component getName(ItemStack stack) {
        ComponentKind kind = kindOf(stack);
        Identifier component = componentOf(stack);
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
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        ComponentKind kind = kindOf(stack);
        tooltip.accept(kind == null
                ? Component.translatable("tooltip.creraces.spell_glyph_blank").withStyle(ChatFormatting.GRAY)
                : Component.translatable("spellcraft.creraces.component." + kind.id()).withStyle(ChatFormatting.GRAY));
    }
}
