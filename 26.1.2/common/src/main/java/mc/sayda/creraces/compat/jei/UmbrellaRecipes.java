package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.recipe.UmbrellaRecipe;
import mc.sayda.creraces.registry.ModItems;
import mezz.jei.api.recipe.vanilla.IJeiShapedRecipeBuilder;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI can't show the umbrella's custom recipe, so these are normal crafting recipes that look the
 * same, one for each colour of wool.
 */
final class UmbrellaRecipes {
    private UmbrellaRecipes() {
    }

    static List<RecipeHolder<CraftingRecipe>> all(IVanillaRecipeFactory factory) {
        UmbrellaItem umbrella = (UmbrellaItem) ModItems.UMBRELLA.get();
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (DyeColor dye : DyeColor.values()) {
            SlotDisplay result = new SlotDisplay.ItemStackSlotDisplay(
                    ItemStackTemplate.fromNonEmptyStack(umbrella.inColor(dye)));
            IJeiShapedRecipeBuilder builder = factory.createShapedRecipeBuilder(CraftingBookCategory.EQUIPMENT, result)
                    .define('W', Ingredient.of(UmbrellaRecipe.wool(dye)))
                    .define('N', Ingredient.of(Items.IRON_NUGGET))
                    .define('S', Ingredient.of(Items.STICK));
            for (String row : UmbrellaRecipe.PATTERN) {
                builder.pattern(row);
            }
            ResourceKey<Recipe<?>> id =
                    ResourceKey.create(Registries.RECIPE, CreRaces.id("jei/umbrella/" + dye.getName()));
            recipes.add(new RecipeHolder<>(id, builder.build()));
        }
        return recipes;
    }
}
