package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.IdRef;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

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
        String name = GsonHelper.getAsString(recipeJson, "id", GsonHelper.getAsString(json, "id", "race_recipe"));
        ResourceLocation named = IdRef.parse(name);
        this.id = named != null ? named : CreRaces.id("race_recipe");
        Recipe<?> parsed = RecipeManager.fromJson(this.id, recipeJson);
        if (!(parsed instanceof CraftingRecipe crafting)) {
            throw new IllegalArgumentException("only crafting recipes can be race recipes");
        }
        this.recipe = crafting;
    }

    /** Renames the result's "id" to "item", to accept recipes for 1.21.1. */
    private static JsonObject withResultKey(JsonObject recipeJson) {
        JsonObject result = recipeJson.has("result") && recipeJson.get("result").isJsonObject()
                ? recipeJson.getAsJsonObject("result") : null;
        if (result == null || result.has("item") || !result.has("id")) {
            return recipeJson;
        }
        JsonObject copy = recipeJson.deepCopy();
        JsonObject fixed = copy.getAsJsonObject("result");
        fixed.add("item", fixed.remove("id"));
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
