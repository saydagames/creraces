package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.recipe.UmbrellaRecipe;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * JEI can't show the umbrella's custom recipe, so these are normal crafting recipes that look the
 * same, one for each colour of wool.
 */
final class UmbrellaRecipes {
    private UmbrellaRecipes() {
    }

    static List<RecipeHolder<CraftingRecipe>> all() {
        UmbrellaItem umbrella = (UmbrellaItem) ModItems.UMBRELLA.get();
        return Arrays.stream(DyeColor.values()).map(dye -> {
            ShapedRecipePattern pattern = ShapedRecipePattern.of(Map.of(
                    'W', Ingredient.of(UmbrellaRecipe.wool(dye)),
                    'N', Ingredient.of(Items.IRON_NUGGET),
                    'S', Ingredient.of(Items.STICK)), UmbrellaRecipe.PATTERN);
            CraftingRecipe recipe = new ShapedRecipe("", CraftingBookCategory.EQUIPMENT, pattern,
                    umbrella.inColor(dye));
            return new RecipeHolder<>(CreRaces.id("jei/umbrella/" + dye.getName()), recipe);
        }).toList();
    }
}
