package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;

import javax.annotation.Nullable;

/** A crafting recipe for this race only, in the format of a datapack recipe with an optional "id". See RaceCrafting. */
public class RecipeTrait implements TraitRegistry.RaceTrait {
    private final JsonObject recipeJson;
    private final Identifier id;
    private String traitId = "";
    private boolean read;
    @Nullable
    private CraftingRecipe recipe;

    RecipeTrait(JsonObject json) {
        JsonObject written = json.getAsJsonObject("recipe");
        if (written == null) {
            throw new IllegalArgumentException("needs a \"recipe\"");
        }
        this.recipeJson = currentFormat(written);
        String name = GsonHelper.getAsString(written, "id", GsonHelper.getAsString(json, "id", "race_recipe"));
        Identifier named = IdRef.parse(name);
        this.id = named != null ? named : CreRaces.id("race_recipe");
    }

    /** Converts recipes for 1.20.1 and 1.21.1: the result's "item" becomes "id", and ingredients become "x" or "#x". */
    private static JsonObject currentFormat(JsonObject recipeJson) {
        JsonObject copy = new JsonObject();
        recipeJson.entrySet().forEach(entry -> copy.add(entry.getKey(), entry.getKey().equals("result")
                ? entry.getValue().deepCopy() : flattenIngredients(entry.getValue())));
        if (copy.get("result") instanceof JsonObject result && !result.has("id") && result.has("item")) {
            result.add("id", result.remove("item"));
        }
        return copy;
    }

    private static JsonElement flattenIngredients(JsonElement node) {
        if (node instanceof JsonObject object) {
            if (object.size() == 1 && object.get("item") instanceof JsonPrimitive item) {
                return item;
            }
            if (object.size() == 1 && object.get("tag") instanceof JsonPrimitive tag) {
                return new JsonPrimitive("#" + tag.getAsString());
            }
            JsonObject flat = new JsonObject();
            object.entrySet().forEach(entry -> flat.add(entry.getKey(), flattenIngredients(entry.getValue())));
            return flat;
        }
        if (node instanceof JsonArray array) {
            JsonArray flat = new JsonArray();
            array.forEach(each -> flat.add(flattenIngredients(each)));
            return flat;
        }
        return node;
    }

    /** Parsed on first use, since item tags aren't available earlier. Null if it's invalid, which is logged once. */
    @Nullable
    public CraftingRecipe recipe(HolderLookup.Provider registries) {
        if (!read) {
            recipe = parse(registries);
            read = true;
        }
        return recipe;
    }

    @Nullable
    private CraftingRecipe parse(HolderLookup.Provider registries) {
        DataResult<Recipe<?>> parsed = Recipe.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE),
                recipeJson);
        if (parsed.error().isPresent()) {
            CreRaces.LOGGER.error("Race recipe {} doesn't parse: {}", id, parsed.error().get().message());
            return null;
        }
        if (!(parsed.getOrThrow() instanceof CraftingRecipe crafting)) {
            CreRaces.LOGGER.error("Race recipe {} isn't a crafting recipe, so it's never used", id);
            return null;
        }
        return crafting;
    }

    public Identifier id() {
        return id;
    }

    @Override
    public void setTraitId(String id) {
        this.traitId = id;
    }

    @Override
    public String getTraitId() {
        return traitId;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("recipe"), RecipeTrait::new);
    }
}
