package mc.sayda.creraces.recipe;

import com.google.gson.JsonObject;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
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
    // Slots of the smithing menu
    private static final int TEMPLATE = 0;
    private static final int BASE = 1;
    private static final int ADDITION = 2;

    private final ResourceLocation id;

    public CloningRecipe(ResourceLocation id) {
        this.id = id;
    }

    @Override
    public boolean matches(Container input, Level level) {
        ItemStack base = input.getItem(BASE);
        ItemStack addition = input.getItem(ADDITION);
        return isTemplateIngredient(input.getItem(TEMPLATE)) && isBaseIngredient(base)
                && isAdditionIngredient(addition) && addition.is(base.getItem());
    }

    @Override
    @Nonnull
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return input.getItem(BASE).copyWithCount(1);
    }

    @Override
    @Nonnull
    public ItemStack getResultItem(RegistryAccess registries) {
        return new ItemStack(ModItems.SPELL_PAGE.get());
    }

    @Override
    @Nonnull
    public ResourceLocation getId() {
        return id;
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

    /** The recipe has no data. */
    public static class Serializer implements RecipeSerializer<CloningRecipe> {
        @Override
        @Nonnull
        public CloningRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            return new CloningRecipe(id);
        }

        @Override
        @Nonnull
        public CloningRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            return new CloningRecipe(id);
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull CloningRecipe recipe) {
        }
    }
}
