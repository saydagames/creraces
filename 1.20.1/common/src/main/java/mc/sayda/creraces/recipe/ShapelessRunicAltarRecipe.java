package mc.sayda.creraces.recipe;

import com.google.gson.JsonObject;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * A Runic Altar recipe with 1 to 8 ingredients in any slot.
 *
 * <pre>
 * {
 *   "type": "creraces:runic_altar_shapeless",
 *   "ingredients": [ { "item": "creraces:rune_clear" }, { "tag": "minecraft:coals" } ],
 *   "fuel": { "item": "minecraft:lapis_lazuli" },   // optional, per pillar
 *   "result": { "item": "creraces:rune_fire", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class ShapelessRunicAltarRecipe extends RunicAltarRecipe {
    private final NonNullList<Ingredient> ingredients;

    public ShapelessRunicAltarRecipe(ResourceLocation id, List<Ingredient> ingredients, Ingredient fuel,
            ItemStack result) {
        super(id, fuel, result);
        this.ingredients = NonNullList.of(Ingredient.EMPTY, ingredients.toArray(Ingredient[]::new));
    }

    @Override
    public boolean matches(List<ItemStack> ring) {
        return RuneRing.matchesShapeless(ingredients, ring);
    }

    @Override
    @Nonnull
    public NonNullList<Ingredient> getIngredients() {
        return ingredients;
    }

    @Override
    @Nonnull
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.RUNIC_ALTAR_SHAPELESS_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<ShapelessRunicAltarRecipe> {
        @Override
        @Nonnull
        public ShapelessRunicAltarRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return new ShapelessRunicAltarRecipe(id, RuneRing.readShapeless(json), fuelFromJson(json), result);
        }

        @Override
        @Nonnull
        public ShapelessRunicAltarRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            return new ShapelessRunicAltarRecipe(id, RuneRing.read(buf), Ingredient.fromNetwork(buf), buf.readItem());
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull ShapelessRunicAltarRecipe recipe) {
            RuneRing.write(buf, recipe.ingredients);
            recipe.fuel.toNetwork(buf);
            buf.writeItem(recipe.result);
        }
    }
}
