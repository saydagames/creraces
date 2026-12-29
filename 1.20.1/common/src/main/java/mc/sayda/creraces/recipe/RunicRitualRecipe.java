package mc.sayda.creraces.recipe;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * What the eight Runic Enhancers have to hold for a ritual that changes the player on the stepping
 * stone to {@code race}. The pattern is seen from the Runic Control Panel, so its bottom row is
 * next to it. The panel also needs a relic, which can be anything in #creraces:runic_relics by
 * default, and arcane and soul fuel.
 *
 * <pre>
 * {
 *   "type": "creraces:runic_ritual_shaped",
 *   "pattern": ["LAL", "A A", "LAL"],
 *   "key": {
 *     "L": { "item": "creraces:life_essence_shard" },   // or a tag
 *     "A": { "item": "creraces:air_essence_shard" }
 *   },
 *   "relic": { "item": "minecraft:nether_star" },       // optional
 *   "race": "creraces:elves"
 * }
 * </pre>
 *
 * "creraces:runic_ritual_shapeless" has a list of 1 to 8 "ingredients" instead, for any of the
 * enhancers.
 */
@SuppressWarnings("null")
public class RunicRitualRecipe implements Recipe<Container> {
    public static final TagKey<Item> RELICS = TagKey.create(Registries.ITEM, CreRaces.id("runic_relics"));

    private final ResourceLocation id;
    private final boolean shaped;
    /** Shaped recipes have an entry per enhancer in RuneRing order, shapeless ones just their ingredients. */
    private final NonNullList<Ingredient> ring;
    private final Ingredient relic;
    private final ResourceLocation race;

    public RunicRitualRecipe(ResourceLocation id, boolean shaped, NonNullList<Ingredient> ring, Ingredient relic,
            ResourceLocation race) {
        this.id = id;
        this.shaped = shaped;
        this.ring = ring;
        this.relic = relic;
        this.race = race;
    }

    /** The race the player becomes. */
    public ResourceLocation race() {
        return race;
    }

    /** For the panel's relic slot. */
    public Ingredient relic() {
        return relic;
    }

    public boolean shaped() {
        return shaped;
    }

    /** Checks the stacks of the eight enhancers, in RuneRing order. */
    public boolean matches(List<ItemStack> towers) {
        return shaped ? RuneRing.matchesShaped(ring, towers) : RuneRing.matchesShapeless(ring, towers);
    }

    /** {@code towers} has the stacks of the eight enhancers in RuneRing order. */
    @Override
    public boolean matches(@Nonnull Container towers, @Nonnull Level level) {
        List<ItemStack> stacks = new ArrayList<>(RuneRing.SPOTS);
        for (int spot = 0; spot < RuneRing.SPOTS; spot++) {
            stacks.add(spot < towers.getContainerSize() ? towers.getItem(spot) : ItemStack.EMPTY);
        }
        return matches(stacks);
    }

    /** Rituals have no item result. */
    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Container towers, @Nonnull RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    @Nonnull
    public ItemStack getResultItem(@Nonnull RegistryAccess registries) {
        return ItemStack.EMPTY;
    }

    /** Keeps it out of the recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    /**
     * Shaped recipes have an entry per enhancer (Ingredient.EMPTY for empty ones), shapeless ones
     * just their ingredients.
     */
    @Override
    @Nonnull
    public NonNullList<Ingredient> getIngredients() {
        return ring;
    }

    @Override
    @Nonnull
    public ResourceLocation getId() {
        return id;
    }

    @Override
    @Nonnull
    public RecipeSerializer<?> getSerializer() {
        return shaped ? ModRecipes.RUNIC_RITUAL_SHAPED_SERIALIZER.get()
                : ModRecipes.RUNIC_RITUAL_SHAPELESS_SERIALIZER.get();
    }

    @Override
    @Nonnull
    public RecipeType<?> getType() {
        return ModRecipes.RUNIC_RITUAL_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<RunicRitualRecipe> {
        private final boolean shaped;

        public Serializer(boolean shaped) {
            this.shaped = shaped;
        }

        @Override
        @Nonnull
        public RunicRitualRecipe fromJson(@Nonnull ResourceLocation id, @Nonnull JsonObject json) {
            NonNullList<Ingredient> ring = shaped ? RuneRing.readShaped(json) : RuneRing.readShapeless(json);
            Ingredient relic = json.has("relic")
                    ? Ingredient.fromJson(json.get("relic"), false) : Ingredient.of(RELICS);
            ResourceLocation race = new ResourceLocation(GsonHelper.getAsString(json, "race"));
            return new RunicRitualRecipe(id, shaped, ring, relic, race);
        }

        @Override
        @Nonnull
        public RunicRitualRecipe fromNetwork(@Nonnull ResourceLocation id, @Nonnull FriendlyByteBuf buf) {
            return new RunicRitualRecipe(id, shaped, RuneRing.read(buf), Ingredient.fromNetwork(buf),
                    buf.readResourceLocation());
        }

        @Override
        public void toNetwork(@Nonnull FriendlyByteBuf buf, @Nonnull RunicRitualRecipe recipe) {
            RuneRing.write(buf, recipe.ring);
            recipe.relic.toNetwork(buf);
            buf.writeResourceLocation(recipe.race);
        }
    }
}
