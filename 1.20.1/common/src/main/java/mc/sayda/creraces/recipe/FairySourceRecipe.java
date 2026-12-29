package mc.sayda.creraces.recipe;

import com.google.gson.JsonObject;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * Turns items dropped into fairy source into something else, the whole stack at once.
 *
 * <pre>
 * {
 *   "type": "creraces:fairy_source",
 *   "ingredient": { "item": "minecraft:sugar" },   // or a tag
 *   "result": { "item": "creraces:fairy_dust", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class FairySourceRecipe implements Recipe<Container> {

    private final ResourceLocation id;
    private final Ingredient ingredient;
    private final ItemStack result;

    public FairySourceRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result) {
        this.id = id;
        this.ingredient = ingredient;
        this.result = result;
    }

    public Ingredient getIngredient() { return ingredient; }

    /** Multiplied by the input's count, so it can be more than a full stack. */
    public ItemStack craft(ItemStack input) {
        ItemStack out = result.copy();
        out.setCount(result.getCount() * input.getCount());
        return out;
    }

    // FairySourceBlock does the conversion, the methods below are for the recipe manager and viewers

    @Override public boolean matches(@Nonnull Container container, @Nonnull Level level) {
        return container.getContainerSize() > 0 && ingredient.test(container.getItem(0));
    }

    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Container c, @Nonnull RegistryAccess r) { return result.copy(); }

    @Override public boolean canCraftInDimensions(int w, int h) { return true; }

    /** Keeps it out of the recipe book. */
    @Override public boolean isSpecial() { return true; }

    @Override
    @Nonnull
    public ItemStack getResultItem(@Nonnull RegistryAccess r) { return result.copy(); }

    @Override
    @Nonnull
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    @Override @Nonnull public ResourceLocation getId() { return id; }
    @Override @Nonnull public RecipeSerializer<?> getSerializer() { return ModRecipes.FAIRY_SOURCE_SERIALIZER.get(); }
    @Override @Nonnull public RecipeType<?> getType() { return ModRecipes.FAIRY_SOURCE_TYPE.get(); }

    public static class Serializer implements RecipeSerializer<FairySourceRecipe> {

        @Override
        @Nonnull
        public FairySourceRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            Ingredient ingredient = Ingredient.fromJson(GsonHelper.getNonNull(json, "ingredient"));
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return new FairySourceRecipe(id, ingredient, result);
        }

        @Override
        @Nonnull
        public FairySourceRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            Ingredient ingredient = Ingredient.fromNetwork(buf);
            ItemStack result = buf.readItem();
            return new FairySourceRecipe(id, ingredient, result);
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull FairySourceRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
        }
    }
}
