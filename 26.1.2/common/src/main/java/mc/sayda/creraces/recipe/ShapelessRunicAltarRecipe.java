package mc.sayda.creraces.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/**
 * A Runic Altar recipe with 1 to 8 ingredients in any slot.
 *
 * <pre>
 * {
 *   "type": "creraces:runic_altar_shapeless",
 *   "ingredients": [ "creraces:rune_clear", "#minecraft:coals" ],
 *   "fuel": "minecraft:lapis_lazuli",   // optional, per pillar
 *   "result": { "id": "creraces:rune_fire", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class ShapelessRunicAltarRecipe extends RunicAltarRecipe {
    public static final MapCodec<ShapelessRunicAltarRecipe> CODEC =
            RecordCodecBuilder.mapCodec(instance -> instance.group(
            RuneRing.SHAPELESS_CODEC.fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
            Ingredient.CODEC.optionalFieldOf("fuel").forGetter(recipe -> recipe.fuel),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
    ).apply(instance, ShapelessRunicAltarRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShapelessRunicAltarRecipe> STREAM_CODEC =
            StreamCodec.composite(
            RuneRing.INGREDIENTS_STREAM_CODEC, recipe -> recipe.ingredients,
            Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, recipe -> recipe.fuel,
            ItemStackTemplate.STREAM_CODEC, recipe -> recipe.result,
            ShapelessRunicAltarRecipe::new);

    private final List<Ingredient> ingredients;

    public ShapelessRunicAltarRecipe(List<Ingredient> ingredients, Optional<Ingredient> fuel,
            ItemStackTemplate result) {
        super(fuel, result);
        this.ingredients = List.copyOf(ingredients);
    }

    @Override
    public boolean matches(List<ItemStack> ring) {
        return RuneRing.matchesShapeless(ingredients, ring);
    }

    @Override
    public List<Optional<Ingredient>> ring() {
        return ingredients.stream().map(Optional::of).toList();
    }

    @Override
    @Nonnull
    public RecipeSerializer<ShapelessRunicAltarRecipe> getSerializer() {
        return ModRecipes.RUNIC_ALTAR_SHAPELESS_SERIALIZER.get();
    }
}
