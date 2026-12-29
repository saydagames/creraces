package mc.sayda.creraces.recipe;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.Optional;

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
        return input.template().is(ModItems.CLONING_TEMPLATE.get())
                && isCloneable(input.base()) && !isEmpty(input.base())
                && isCloneable(input.addition()) && isEmpty(input.addition())
                && input.addition().is(input.base().getItem());
    }

    @Override
    @Nonnull
    public ItemStack assemble(SmithingRecipeInput input) {
        return input.base().copyWithCount(1);
    }

    // For what the smithing table allows in each slot

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.of(Ingredient.of(ModItems.CLONING_TEMPLATE.get()));
    }

    @Override
    public Ingredient baseIngredient() {
        return cloneables();
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.of(cloneables());
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    @Nonnull
    public String group() {
        return "";
    }

    @Override
    @Nonnull
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    @Nonnull
    public RecipeSerializer<CloningRecipe> getSerializer() {
        return ModRecipes.CLONING_SERIALIZER.get();
    }

    private static Ingredient cloneables() {
        return Ingredient.of(ModItems.ABILITY_SCROLL.get(), ModItems.SPELL_PAGE.get(), ModItems.SPELL_GLYPH.get());
    }

    private static boolean isCloneable(ItemStack stack) {
        return stack.is(ModItems.ABILITY_SCROLL.get()) || stack.is(ModItems.SPELL_PAGE.get())
                || stack.is(ModItems.SPELL_GLYPH.get());
    }

    private static boolean isEmpty(ItemStack stack) {
        return ScrollItem.isEmptyScroll(stack) || SpellPageItem.isEmptyPage(stack)
                || SpellGlyphItem.isEmptyGlyph(stack);
    }
}
