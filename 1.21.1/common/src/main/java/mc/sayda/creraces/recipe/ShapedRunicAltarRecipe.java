package mc.sayda.creraces.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;

/**
 * A Runic Altar recipe with fixed slots. The pattern looks like the altar, with a space for empty
 * slots and in the middle.
 *
 * <pre>
 * {
 *   "type": "creraces:runic_altar_shaped",
 *   "pattern": ["MCM", "L L", "MBM"],
 *   "key": {
 *     "M": { "item": "minecraft:mossy_cobblestone" },   // or a tag
 *     ...
 *   },
 *   "fuel": { "item": "minecraft:lapis_lazuli" },       // optional, per pillar
 *   "result": { "id": "creraces:rune_clear", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class ShapedRunicAltarRecipe extends RunicAltarRecipe {
    public static final MapCodec<ShapedRunicAltarRecipe> CODEC = RecordCodecBuilder.<ShapedRunicAltarRecipe>mapCodec(
            instance -> instance.group(
                    Codec.STRING.listOf().fieldOf("pattern").forGetter(recipe -> recipe.pattern),
                    RuneRing.KEY_CODEC.fieldOf("key").forGetter(recipe -> recipe.key),
                    Ingredient.CODEC_NONEMPTY.optionalFieldOf("fuel", anyFuel()).forGetter(recipe -> recipe.fuel),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
            ).apply(instance, ShapedRunicAltarRecipe::new))
            .validate(ShapedRunicAltarRecipe::validate);

    public static final StreamCodec<RegistryFriendlyByteBuf, ShapedRunicAltarRecipe> STREAM_CODEC =
            StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), recipe -> recipe.pattern,
            RuneRing.KEY_STREAM_CODEC, recipe -> recipe.key,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.fuel,
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            ShapedRunicAltarRecipe::new);

    private final List<String> pattern;
    private final Map<Character, Ingredient> key;
    /** One ingredient per slot, Ingredient.EMPTY for empty ones. */
    private final NonNullList<Ingredient> ring;

    public ShapedRunicAltarRecipe(List<String> pattern, Map<Character, Ingredient> key, Ingredient fuel,
            ItemStack result) {
        super(fuel, result);
        this.pattern = List.copyOf(pattern);
        this.key = Map.copyOf(key);
        // Invalid patterns are caught by validate().
        this.ring = RuneRing.ringOf(pattern, key);
    }

    private static DataResult<ShapedRunicAltarRecipe> validate(ShapedRunicAltarRecipe recipe) {
        String problem = RuneRing.problemWith(recipe.pattern, recipe.key);
        return problem == null ? DataResult.success(recipe) : DataResult.error(() -> problem);
    }

    @Override
    public boolean matches(List<ItemStack> stacks) {
        return RuneRing.matchesShaped(ring, stacks);
    }

    /** One ingredient per slot, Ingredient.EMPTY for empty ones. */
    @Override
    @Nonnull
    public NonNullList<Ingredient> getIngredients() {
        return ring;
    }

    @Override
    @Nonnull
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.RUNIC_ALTAR_SHAPED_SERIALIZER.get();
    }

    public static class Serializer implements RecipeSerializer<ShapedRunicAltarRecipe> {
        @Override
        @Nonnull
        public MapCodec<ShapedRunicAltarRecipe> codec() {
            return CODEC;
        }

        @Override
        @Nonnull
        public StreamCodec<RegistryFriendlyByteBuf, ShapedRunicAltarRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
