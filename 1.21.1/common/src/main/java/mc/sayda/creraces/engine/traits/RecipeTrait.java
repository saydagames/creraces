package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;

/** A crafting recipe for this race only, in the format of a datapack recipe with an optional "id". See RaceCrafting. */
public class RecipeTrait implements TraitRegistry.RaceTrait {
    private final CraftingRecipe recipe;
    private final ResourceLocation id;
    private String traitId = "";

    RecipeTrait(JsonObject json) {
        JsonObject recipeJson = json.getAsJsonObject("recipe");
        if (recipeJson == null) {
            throw new IllegalArgumentException("needs a \"recipe\"");
        }
        recipeJson = withResultKey(recipeJson);
        Recipe<?> parsed = Recipe.CODEC.parse(JsonOps.INSTANCE, recipeJson).getOrThrow(IllegalArgumentException::new);
        if (!(parsed instanceof CraftingRecipe crafting)) {
            throw new IllegalArgumentException("only crafting recipes can be race recipes");
        }
        this.recipe = crafting;
        String name = GsonHelper.getAsString(recipeJson, "id", GsonHelper.getAsString(json, "id", "race_recipe"));
        ResourceLocation named = IdRef.parse(name);
        this.id = named != null ? named : CreRaces.id("race_recipe");
    }

    /** Renames the result's "item" to "id", to accept recipes for 1.20.1. */
    private static JsonObject withResultKey(JsonObject recipeJson) {
        JsonObject result = recipeJson.has("result") && recipeJson.get("result").isJsonObject()
                ? recipeJson.getAsJsonObject("result") : null;
        if (result == null || result.has("id") || !result.has("item")) {
            return recipeJson;
        }
        JsonObject copy = recipeJson.deepCopy();
        JsonObject fixed = copy.getAsJsonObject("result");
        fixed.add("id", fixed.remove("item"));
        return copy;
    }

    public CraftingRecipe recipe() {
        return recipe;
    }

    public ResourceLocation id() {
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
