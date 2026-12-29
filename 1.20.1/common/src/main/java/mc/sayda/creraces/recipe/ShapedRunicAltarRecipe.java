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
 *   "result": { "item": "creraces:rune_clear", "count": 1 }
 * }
 * </pre>
 */
@SuppressWarnings("null")
public class ShapedRunicAltarRecipe extends RunicAltarRecipe {
    /** One ingredient per slot, Ingredient.EMPTY for empty ones. */
    private final NonNullList<Ingredient> ring;

    public ShapedRunicAltarRecipe(ResourceLocation id, NonNullList<Ingredient> ring, Ingredient fuel,
            ItemStack result) {
        super(id, fuel, result);
        this.ring = ring;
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
        public ShapedRunicAltarRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
            return new ShapedRunicAltarRecipe(id, RuneRing.readShaped(json), fuelFromJson(json), result);
        }

        @Override
        @Nonnull
        public ShapedRunicAltarRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            return new ShapedRunicAltarRecipe(id, RuneRing.read(buf), Ingredient.fromNetwork(buf), buf.readItem());
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull ShapedRunicAltarRecipe recipe) {
            RuneRing.write(buf, recipe.ring);
            recipe.fuel.toNetwork(buf);
            buf.writeItem(recipe.result);
        }
    }
}
