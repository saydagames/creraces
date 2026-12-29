package mc.sayda.creraces.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Eight slots around a centre, for Runic Altar and Runic Ritual recipes. Shaped recipes use a 3x3
 * pattern with a space in the middle, shapeless ones 1 to 8 ingredients in any slot.
 */
public final class RuneRing {
    public static final int SPOTS = 8;
    /** {column, row} of each slot in the pattern, clockwise from the top middle. */
    public static final int[][] LAYOUT = {{1, 0}, {2, 0}, {2, 1}, {2, 2}, {1, 2}, {0, 2}, {0, 1}, {0, 0}};

    private RuneRing() {
    }

    /** Reads "pattern" and "key" into one ingredient per slot, Ingredient.EMPTY for empty ones. */
    public static NonNullList<Ingredient> readShaped(JsonObject json) {
        List<String> pattern = GsonHelper.getAsJsonArray(json, "pattern").asList().stream()
                .map(row -> GsonHelper.convertToString(row, "pattern row"))
                .toList();
        Map<Character, Ingredient> key = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
            String symbol = entry.getKey();
            if (symbol.length() != 1 || symbol.charAt(0) == ' ') {
                throw new JsonSyntaxException(
                        "A key symbol must be one character other than a space, not '" + symbol + "'");
            }
            key.put(symbol.charAt(0), Ingredient.fromJson(entry.getValue()));
        }
        return fromPattern(pattern, key);
    }

    private static NonNullList<Ingredient> fromPattern(List<String> pattern, Map<Character, Ingredient> key) {
        if (pattern.size() != 3 || !pattern.stream().allMatch(row -> row.length() == 3)) {
            throw new JsonSyntaxException("A ring pattern is three rows of three symbols, not " + pattern);
        }
        if (pattern.get(1).charAt(1) != ' ') {
            throw new JsonSyntaxException("The middle of a ring pattern stays empty, so it must be a space");
        }
        Set<Character> used = new HashSet<>();
        for (String row : pattern) {
            for (char symbol : row.toCharArray()) {
                if (symbol == ' ') {
                    continue;
                }
                if (!key.containsKey(symbol)) {
                    throw new JsonSyntaxException("The pattern uses '" + symbol + "', which the key doesn't define");
                }
                used.add(symbol);
            }
        }
        if (!used.containsAll(key.keySet())) {
            throw new JsonSyntaxException("The key defines symbols the pattern doesn't use");
        }

        NonNullList<Ingredient> ring = NonNullList.withSize(SPOTS, Ingredient.EMPTY);
        for (int spot = 0; spot < SPOTS; spot++) {
            char symbol = pattern.get(LAYOUT[spot][1]).charAt(LAYOUT[spot][0]);
            ring.set(spot, symbol == ' ' ? Ingredient.EMPTY : key.get(symbol));
        }
        return ring;
    }

    /** Reads the "ingredients" of a shapeless recipe. */
    public static NonNullList<Ingredient> readShapeless(JsonObject json) {
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (JsonElement entry : GsonHelper.getAsJsonArray(json, "ingredients")) {
            ingredients.add(Ingredient.fromJson(entry));
        }
        if (ingredients.isEmpty() || ingredients.size() > SPOTS) {
            throw new JsonSyntaxException("A shapeless ring recipe takes 1 to " + SPOTS + " ingredients, not "
                    + ingredients.size());
        }
        return ingredients;
    }

    /** Slots without an ingredient have to be empty. */
    public static boolean matchesShaped(List<Ingredient> ring, List<ItemStack> stacks) {
        for (int spot = 0; spot < SPOTS; spot++) {
            if (!ring.get(spot).test(stacks.get(spot))) {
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

    public static void write(FriendlyByteBuf buf, List<Ingredient> ingredients) {
        buf.writeVarInt(ingredients.size());
        ingredients.forEach(ingredient -> ingredient.toNetwork(buf));
    }

    public static NonNullList<Ingredient> read(FriendlyByteBuf buf) {
        NonNullList<Ingredient> ingredients = NonNullList.withSize(buf.readVarInt(), Ingredient.EMPTY);
        ingredients.replaceAll(ignored -> Ingredient.fromNetwork(buf));
        return ingredients;
    }
}
