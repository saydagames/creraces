package mc.sayda.creraces.recipe;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * Copies a written ability scroll, spell page or spell glyph in a smithing table, with a cloning
 * template and an empty one of the same kind. SmithingMenuMixin gives back the original.
 *
 * <pre>{ "type": "creraces:cloning" }</pre>
 */
@SuppressWarnings("null")
public class CloningRecipe implements SmithingRecipe {
    private static final CloningRecipe INSTANCE = new CloningRecipe();
    public static final MapCodec<CloningRecipe> CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, CloningRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return isTemplateIngredient(input.template()) && isBaseIngredient(input.base())
                && isAdditionIngredient(input.addition()) && input.addition().is(input.base().getItem());
    }

    @Override
    @Nonnull
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        return input.base().copyWithCount(1);
    }

    @Override
    @Nonnull
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(ModItems.SPELL_PAGE.get());
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return stack.is(ModItems.CLONING_TEMPLATE.get());
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return isCloneable(stack) && !isEmpty(stack);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return isCloneable(stack) && isEmpty(stack);
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    @Nonnull
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.CLONING_SERIALIZER.get();
    }

    private static boolean isCloneable(ItemStack stack) {
        return stack.is(ModItems.ABILITY_SCROLL.get()) || stack.is(ModItems.SPELL_PAGE.get())
                || stack.is(ModItems.SPELL_GLYPH.get());
    }

    private static boolean isEmpty(ItemStack stack) {
        return ScrollItem.isEmptyScroll(stack) || SpellPageItem.isEmptyPage(stack)
                || SpellGlyphItem.isEmptyGlyph(stack);
    }

    public static class Serializer implements RecipeSerializer<CloningRecipe> {
        @Override @Nonnull public MapCodec<CloningRecipe> codec() { return CODEC; }
        @Override @Nonnull public StreamCodec<RegistryFriendlyByteBuf, CloningRecipe> streamCodec() { return STREAM_CODEC; }
    }
}
