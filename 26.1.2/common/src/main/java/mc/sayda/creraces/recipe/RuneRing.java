package mc.sayda.creraces.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Eight slots around a centre, for Runic Altar and Runic Ritual recipes. Shaped recipes use a 3x3
 * pattern with a space in the middle, shapeless ones 1 to 8 ingredients in any slot.
 */
public final class RuneRing {
    public static final int SPOTS = 8;
    /** {column, row} of each slot in the pattern, clockwise from the top middle. */
    public static final int[][] LAYOUT = {{1, 0}, {2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {0, 1}, {0, 0}};

    /** Any single character except a space. */
    public static final Codec<Character> SYMBOL = Codec.STRING.comapFlatMap(
            text -> text.length() == 1 && text.charAt(0) != ' '
                    ? DataResult.success(text.charAt(0))
                    : DataResult.error(() -> "A key symbol must be one character other than a space, not '"
                            + text + "'"),
            String::valueOf);
    public static final Codec<Map<Character, Ingredient>> KEY_CODEC =
            Codec.unboundedMap(SYMBOL, Ingredient.CODEC);
    public static final StreamCodec<RegistryFriendlyByteBuf, Map<Character, Ingredient>> KEY_STREAM_CODEC =
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8.map(text -> text.charAt(0), String::valueOf),
                    Ingredient.CONTENTS_STREAM_CODEC)
            .map(key -> key, HashMap::new);
    /** 1 to 8 ingredients. */
    public static final Codec<List<Ingredient>> SHAPELESS_CODEC =
            Ingredient.CODEC.listOf().validate(RuneRing::validateShapeless);
    public static final StreamCodec<RegistryFriendlyByteBuf, List<Ingredient>> INGREDIENTS_STREAM_CODEC =
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list());

    private RuneRing() {
    }

    /** One ingredient per slot. All empty if the pattern is invalid, see problemWith(). */
    public static List<Optional<Ingredient>> ringOf(List<String> pattern, Map<Character, Ingredient> key) {
        List<Optional<Ingredient>> ring = new ArrayList<>(Collections.nCopies(SPOTS, Optional.empty()));
        if (hasRingShape(pattern)) {
            for (int spot = 0; spot < SPOTS; spot++) {
                char symbol = pattern.get(LAYOUT[spot][1]).charAt(LAYOUT[spot][0]);
                ring.set(spot, symbol == ' ' ? Optional.empty() : Optional.ofNullable(key.get(symbol)));
            }
        }
        return List.copyOf(ring);
    }

    private static boolean hasRingShape(List<String> pattern) {
        return pattern.size() == 3 && pattern.stream().allMatch(row -> row.length() == 3);
    }

    /** Returns an error message for an invalid pattern or key, or null. */
    @Nullable
    public static String problemWith(List<String> pattern, Map<Character, Ingredient> key) {
        if (!hasRingShape(pattern)) {
            return "A ring pattern is three rows of three symbols, not " + pattern;
        }
        if (pattern.get(1).charAt(1) != ' ') {
            return "The middle of a ring pattern stays empty, so it must be a space";
        }
        Set<Character> used = new HashSet<>();
        for (String row : pattern) {
            for (char symbol : row.toCharArray()) {
                if (symbol == ' ') {
                    continue;
                }
                if (!key.containsKey(symbol)) {
                    return "The pattern uses '" + symbol + "', which the key doesn't define";
                }
                used.add(symbol);
            }
        }
        if (!used.containsAll(key.keySet())) {
            return "The key defines symbols the pattern doesn't use";
        }
        return null;
    }

    private static DataResult<List<Ingredient>> validateShapeless(List<Ingredient> ingredients) {
        if (ingredients.isEmpty() || ingredients.size() > SPOTS) {
            return DataResult.error(() -> "A shapeless ring recipe takes 1 to " + SPOTS + " ingredients, not "
                    + ingredients.size());
        }
        return DataResult.success(ingredients);
    }

    /** Slots without an ingredient have to be empty. */
    public static boolean matchesShaped(List<Optional<Ingredient>> ring, List<ItemStack> stacks) {
        for (int spot = 0; spot < SPOTS; spot++) {
            if (!Ingredient.testOptionalIngredient(ring.get(spot), stacks.get(spot))) {
                return false;
            }
        }
        return true;
    }

    /** Each ingredient exactly once, in any slot. */
    public static boolean matchesShapeless(List<Ingredient> ingredients, List<ItemStack> stacks) {
        List<ItemStack> filled = stacks.stream().filter(stack -> !stack.isEmpty()).toList();
        return filled.size() == ingredients.size() && assign(ingredients, filled, 0, new boolean[ingredients.size()]);
    }

    /**
     * Finds an ingredient for each stack from {@code index} on. Backtracks, since an item can match
     * several of them.
     */
    private static boolean assign(List<Ingredient> ingredients, List<ItemStack> stacks, int index, boolean[] taken) {
        if (index == stacks.size()) {
            return true;
        }
        for (int i = 0; i < ingredients.size(); i++) {
            if (!taken[i] && ingredients.get(i).test(stacks.get(index))) {
                taken[i] = true;
                if (assign(ingredients, stacks, index + 1, taken)) {
                    return true;
                }
                taken[i] = false;
            }
        }
        return false;
    }
}
