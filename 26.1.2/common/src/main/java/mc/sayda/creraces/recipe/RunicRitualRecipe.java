package mc.sayda.creraces.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
 *     "L": "creraces:life_essence_shard",   // or a tag, "#namespace:path"
 *     "A": "creraces:air_essence_shard"
 *   },
 *   "relic": "minecraft:nether_star",       // optional
 *   "race": "creraces:elves"
 * }
 * </pre>
 *
 * "creraces:runic_ritual_shapeless" has a list of 1 to 8 "ingredients" instead, for any of the
 * enhancers.
 */
@SuppressWarnings("null")
public class RunicRitualRecipe implements SpecialRecipe<RunicRitualRecipe.Input> {
    public static final TagKey<Item> RELICS = TagKey.create(Registries.ITEM, CreRaces.id("runic_relics"));

    public static final MapCodec<RunicRitualRecipe> SHAPED_CODEC = RecordCodecBuilder.<RunicRitualRecipe>mapCodec(
            instance -> instance.group(
                    Codec.STRING.listOf().fieldOf("pattern").forGetter(recipe -> recipe.pattern),
                    RuneRing.KEY_CODEC.fieldOf("key").forGetter(recipe -> recipe.key),
                    Ingredient.CODEC.optionalFieldOf("relic").forGetter(recipe -> recipe.relic),
                    Identifier.CODEC.fieldOf("race").forGetter(recipe -> recipe.race)
            ).apply(instance, RunicRitualRecipe::shaped))
            .validate(RunicRitualRecipe::validate);
    public static final MapCodec<RunicRitualRecipe> SHAPELESS_CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    RuneRing.SHAPELESS_CODEC.fieldOf("ingredients").forGetter(recipe -> recipe.ingredients),
                    Ingredient.CODEC.optionalFieldOf("relic").forGetter(recipe -> recipe.relic),
                    Identifier.CODEC.fieldOf("race").forGetter(recipe -> recipe.race)
            ).apply(instance, RunicRitualRecipe::shapeless));

    public static final StreamCodec<RegistryFriendlyByteBuf, RunicRitualRecipe> SHAPED_STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), recipe -> recipe.pattern,
                    RuneRing.KEY_STREAM_CODEC, recipe -> recipe.key,
                    Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, recipe -> recipe.relic,
                    Identifier.STREAM_CODEC, recipe -> recipe.race,
                    RunicRitualRecipe::shaped);
    public static final StreamCodec<RegistryFriendlyByteBuf, RunicRitualRecipe> SHAPELESS_STREAM_CODEC =
            StreamCodec.composite(
                    RuneRing.INGREDIENTS_STREAM_CODEC, recipe -> recipe.ingredients,
                    Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC, recipe -> recipe.relic,
                    Identifier.STREAM_CODEC, recipe -> recipe.race,
                    RunicRitualRecipe::shapeless);

    private final boolean shaped;
    // Only for shaped recipes. The pattern and key are for writing it, {@code ring} is in RuneRing order
    private final List<String> pattern;
    private final Map<Character, Ingredient> key;
    private final List<Optional<Ingredient>> ring;
    /** Only for shapeless recipes. */
    private final List<Ingredient> ingredients;
    private final Optional<Ingredient> relic;
    private final Identifier race;

    private RunicRitualRecipe(boolean shaped, List<String> pattern, Map<Character, Ingredient> key,
            List<Optional<Ingredient>> ring, List<Ingredient> ingredients, Optional<Ingredient> relic,
            Identifier race) {
        this.shaped = shaped;
        this.pattern = List.copyOf(pattern);
        this.key = Map.copyOf(key);
        this.ring = ring;
        this.ingredients = List.copyOf(ingredients);
        this.relic = relic;
        this.race = race;
    }

    /** Invalid patterns are caught by validate(). */
    private static RunicRitualRecipe shaped(List<String> pattern, Map<Character, Ingredient> key,
            Optional<Ingredient> relic, Identifier race) {
        return new RunicRitualRecipe(true, pattern, key, RuneRing.ringOf(pattern, key), List.of(), relic, race);
    }

    private static RunicRitualRecipe shapeless(List<Ingredient> ingredients, Optional<Ingredient> relic,
            Identifier race) {
        return new RunicRitualRecipe(false, List.of(), Map.of(), List.of(), ingredients, relic, race);
    }

    private static DataResult<RunicRitualRecipe> validate(RunicRitualRecipe recipe) {
        String problem = RuneRing.problemWith(recipe.pattern, recipe.key);
        return problem == null ? DataResult.success(recipe) : DataResult.error(() -> problem);
    }

    /** The race the player becomes. */
    public Identifier race() {
        return race;
    }

    /** The recipe's "relic", or anything in #creraces:runic_relics. */
    public Ingredient relic() {
        return relic.orElseGet(() -> Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(RELICS)));
    }

    public boolean shaped() {
        return shaped;
    }

    /** Shaped recipes have an entry per enhancer in RuneRing order, shapeless ones just list their ingredients. */
    public List<Optional<Ingredient>> ring() {
        return shaped ? ring : ingredients.stream().map(Optional::of).toList();
    }

    /** Checks the stacks of the eight enhancers, in RuneRing order. */
    public boolean matches(List<ItemStack> towers) {
        return shaped ? RuneRing.matchesShaped(ring, towers) : RuneRing.matchesShapeless(ingredients, towers);
    }

    @Override
    public boolean matches(@Nonnull Input input, @Nonnull Level level) {
        return matches(input.towers());
    }

    /** Rituals have no item result. */
    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Input input) {
        return ItemStack.EMPTY;
    }

    @Override
    @Nonnull
    public RecipeSerializer<RunicRitualRecipe> getSerializer() {
        return shaped ? ModRecipes.RUNIC_RITUAL_SHAPED_SERIALIZER.get()
                : ModRecipes.RUNIC_RITUAL_SHAPELESS_SERIALIZER.get();
    }

    @Override
    @Nonnull
    public RecipeType<RunicRitualRecipe> getType() {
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
}
