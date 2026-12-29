package mc.sayda.creraces.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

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
 *   "result": { "id": "creraces:rune_fire", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class ShapelessRunicAltarRecipe extends RunicAltarRecipe {
    public static final MapCodec<ShapelessRunicAltarRecipe> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
            RuneRing.SHAPELESS_CODEC.fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
            Ingredient.CODEC_NONEMPTY.optionalFieldOf("fuel", anyFuel()).forGetter(recipe -> recipe.fuel),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(instance, ShapelessRunicAltarRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShapelessRunicAltarRecipe> STREAM_CODEC =
            StreamCodec.composite(
            RuneRing.INGREDIENTS_STREAM_CODEC, recipe -> recipe.ingredients,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.fuel,
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            ShapelessRunicAltarRecipe::new);

    private final NonNullList<Ingredient> ingredients;

    public ShapelessRunicAltarRecipe(List<Ingredient> ingredients, Ingredient fuel, ItemStack result) {
        super(fuel, result);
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
        public MapCodec<ShapelessRunicAltarRecipe> codec() {
            return CODEC;
        }

        @Override
        @Nonnull
        public StreamCodec<RegistryFriendlyByteBuf, ShapelessRunicAltarRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
