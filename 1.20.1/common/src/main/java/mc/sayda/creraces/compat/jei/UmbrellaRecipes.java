package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.recipe.UmbrellaRecipe;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.Arrays;
import java.util.List;

/**
 * JEI can't show the umbrella's custom recipe, so these are normal crafting recipes that look the
 * same, one for each colour of wool.
 */
final class UmbrellaRecipes {
    private UmbrellaRecipes() {
    }

    static List<CraftingRecipe> all() {
        UmbrellaItem umbrella = (UmbrellaItem) ModItems.UMBRELLA.get();
        return Arrays.stream(DyeColor.values()).<CraftingRecipe>map(dye -> {
            Ingredient wool = Ingredient.of(UmbrellaRecipe.wool(dye));
            NonNullList<Ingredient> grid = NonNullList.withSize(9, Ingredient.EMPTY);
            for (int i = 0; i < 9; i++) {
                grid.set(i, switch (UmbrellaRecipe.PATTERN[i / 3].charAt(i % 3)) {
                    case 'W' -> wool;
                    case 'N' -> Ingredient.of(Items.IRON_NUGGET);
                    case 'S' -> Ingredient.of(Items.STICK);
                    default -> Ingredient.EMPTY;
                });
            }
            return new ShapedRecipe(CreRaces.id("jei/umbrella/" + dye.getName()), "",
                    CraftingBookCategory.EQUIPMENT, 3, 3, grid, umbrella.inColor(dye));
        }).toList();
    }
}
