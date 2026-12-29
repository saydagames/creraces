package mc.sayda.creraces.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;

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
public class RunicRitualRecipe implements Recipe<RunicRitualRecipe.Input> {
    public static final TagKey<Item> RELICS = TagKey.create(Registries.ITEM, CreRaces.id("runic_relics"));

    public static final MapCodec<RunicRitualRecipe> SHAPED_CODEC = RecordCodecBuilder.<RunicRitualRecipe>mapCodec(
            instance -> instance.group(
                    Codec.STRING.listOf().fieldOf("pattern").forGetter(recipe -> recipe.pattern),
                    RuneRing.KEY_CODEC.fieldOf("key").forGetter(recipe -> recipe.key),
                    Ingredient.CODEC_NONEMPTY.optionalFieldOf("relic", anyRelic()).forGetter(recipe -> recipe.relic),
                    ResourceLocation.CODEC.fieldOf("race").forGetter(recipe -> recipe.race)
            ).apply(instance, RunicRitualRecipe::shaped))
            .validate(RunicRitualRecipe::validate);
    public static final MapCodec<RunicRitualRecipe> SHAPELESS_CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    RuneRing.SHAPELESS_CODEC.fieldOf("ingredients").forGetter(recipe -> recipe.ring),
                    Ingredient.CODEC_NONEMPTY.optionalFieldOf("relic", anyRelic()).forGetter(recipe -> recipe.relic),
                    ResourceLocation.CODEC.fieldOf("race").forGetter(recipe -> recipe.race)
            ).apply(instance, RunicRitualRecipe::shapeless));

    public static final StreamCodec<RegistryFriendlyByteBuf, RunicRitualRecipe> SHAPED_STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), recipe -> recipe.pattern,
                    RuneRing.KEY_STREAM_CODEC, recipe -> recipe.key,
                    Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.relic,
                    ResourceLocation.STREAM_CODEC, recipe -> recipe.race,
                    RunicRitualRecipe::shaped);
    public static final StreamCodec<RegistryFriendlyByteBuf, RunicRitualRecipe> SHAPELESS_STREAM_CODEC =
            StreamCodec.composite(
                    RuneRing.INGREDIENTS_STREAM_CODEC, recipe -> recipe.ring,
                    Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.relic,
                    ResourceLocation.STREAM_CODEC, recipe -> recipe.race,
                    RunicRitualRecipe::shapeless);

    private final boolean shaped;
    // For writing a shaped recipe, empty for shapeless ones
    private final List<String> pattern;
    private final Map<Character, Ingredient> key;
    /** Shaped recipes have an entry per enhancer in RuneRing order, shapeless ones just their ingredients. */
    private final NonNullList<Ingredient> ring;
    private final Ingredient relic;
    private final ResourceLocation race;

    private RunicRitualRecipe(boolean shaped, List<String> pattern, Map<Character, Ingredient> key,
            NonNullList<Ingredient> ring, Ingredient relic, ResourceLocation race) {
        this.shaped = shaped;
        this.pattern = List.copyOf(pattern);
        this.key = Map.copyOf(key);
        this.ring = ring;
        this.relic = relic;
        this.race = race;
    }

    /** Invalid patterns are caught by validate(). */
    private static RunicRitualRecipe shaped(List<String> pattern, Map<Character, Ingredient> key, Ingredient relic,
            ResourceLocation race) {
        return new RunicRitualRecipe(true, pattern, key, RuneRing.ringOf(pattern, key), relic, race);
    }

    private static RunicRitualRecipe shapeless(List<Ingredient> ingredients, Ingredient relic, ResourceLocation race) {
        return new RunicRitualRecipe(false, List.of(), Map.of(),
                NonNullList.of(Ingredient.EMPTY, ingredients.toArray(Ingredient[]::new)), relic, race);
    }

    private static DataResult<RunicRitualRecipe> validate(RunicRitualRecipe recipe) {
        String problem = RuneRing.problemWith(recipe.pattern, recipe.key);
        return problem == null ? DataResult.success(recipe) : DataResult.error(() -> problem);
    }

    /** The default relic, anything in #creraces:runic_relics. */
    public static Ingredient anyRelic() {
        return Ingredient.of(RELICS);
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

    @Override
    public boolean matches(@Nonnull Input input, @Nonnull Level level) {
        return matches(input.towers());
    }

    /** Rituals have no item result. */
    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Input input, @Nonnull HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    @Nonnull
    public ItemStack getResultItem(@Nonnull HolderLookup.Provider registries) {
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
    public RecipeSerializer<?> getSerializer() {
        return shaped ? ModRecipes.RUNIC_RITUAL_SHAPED_SERIALIZER.get()
                : ModRecipes.RUNIC_RITUAL_SHAPELESS_SERIALIZER.get();
    }

    @Override
    @Nonnull
    public RecipeType<?> getType() {
        return ModRecipes.RUNIC_RITUAL_TYPE.get();
    }

    /** Stacks of the eight enhancers, in RuneRing order as seen from the panel. */
    public record Input(List<ItemStack> towers) implements RecipeInput {
        @Override
        @Nonnull
        public ItemStack getItem(int slot) {
            return towers.get(slot);
        }

        @Override
        public int size() {
            return towers.size();
        }
    }

    public static class Serializer implements RecipeSerializer<RunicRitualRecipe> {
        private final boolean shaped;

        public Serializer(boolean shaped) {
            this.shaped = shaped;
        }

        @Override
        @Nonnull
        public MapCodec<RunicRitualRecipe> codec() {
            return shaped ? SHAPED_CODEC : SHAPELESS_CODEC;
        }

        @Override
        @Nonnull
        public StreamCodec<RegistryFriendlyByteBuf, RunicRitualRecipe> streamCodec() {
            return shaped ? SHAPED_STREAM_CODEC : SHAPELESS_STREAM_CODEC;
        }
    }
}
