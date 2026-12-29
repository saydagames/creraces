package mc.sayda.creraces.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

/**
 * Turns items dropped into fairy source into something else, the whole stack at once.
 *
 * <pre>
 * {
 *   "type": "creraces:fairy_source",
 *   "ingredient": "minecraft:sugar",   // or a tag, "#namespace:path"
 *   "result": { "id": "creraces:fairy_dust", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class FairySourceRecipe implements SpecialRecipe<SingleRecipeInput> {

    public static final MapCodec<FairySourceRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(r -> r.ingredient),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result)
    ).apply(instance, FairySourceRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FairySourceRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, r -> r.ingredient,
            ItemStackTemplate.STREAM_CODEC, r -> r.result,
            FairySourceRecipe::new);

    private final Ingredient ingredient;
    private final ItemStackTemplate result;

    public FairySourceRecipe(Ingredient ingredient, ItemStackTemplate result) {
        this.ingredient = ingredient;
        this.result = result;
    }

    public Ingredient getIngredient() { return ingredient; }

    /** The result for one item. */
    public ItemStackTemplate result() { return result; }

    /** Multiplied by the input's count, so it can be more than a full stack. */
    public ItemStack craft(ItemStack input) {
        ItemStack out = result.create();
        out.setCount(result.count() * input.getCount());
        return out;
    }

    // FairySourceBlock does the conversion, the methods below are for the recipe manager and viewers

    @Override public boolean matches(@Nonnull SingleRecipeInput input, @Nonnull Level level) {
        return ingredient.test(input.item());
    }

    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull SingleRecipeInput input) { return result.create(); }

    @Override
    @Nonnull
    public RecipeSerializer<FairySourceRecipe> getSerializer() { return ModRecipes.FAIRY_SOURCE_SERIALIZER.get(); }

    @Override
    @Nonnull
    public RecipeType<FairySourceRecipe> getType() { return ModRecipes.FAIRY_SOURCE_TYPE.get(); }
}
