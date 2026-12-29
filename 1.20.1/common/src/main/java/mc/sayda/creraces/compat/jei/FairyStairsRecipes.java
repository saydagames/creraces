package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.FairyStairsBlock.Side;
import mc.sayda.creraces.item.FairyStairsItem;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI can't show the custom recipes of fairy stairs, so these are normal crafting recipes that look
 * the same. Each kind of planks has the stairs and the flips between the two sides.
 */
final class FairyStairsRecipes {
    private static final String[] PATTERN = {"P  ", "PS ", "PPP"};

    private FairyStairsRecipes() {
    }

    static List<CraftingRecipe> all() {
        List<CraftingRecipe> recipes = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.PLANKS)) {
            if (!(holder.value() instanceof BlockItem planks)) {
                continue;
            }
            String name = BuiltInRegistries.ITEM.getKey(planks).toString().replace(':', '/');
            ItemStack right = FairyStairsItem.create(planks.getBlock(), Side.RIGHT, 1);
            ItemStack left = FairyStairsItem.create(planks.getBlock(), Side.LEFT, 1);

            Ingredient plank = Ingredient.of(planks);
            Ingredient stair = Ingredient.of(ItemTags.WOODEN_STAIRS);
            NonNullList<Ingredient> grid = NonNullList.withSize(9, Ingredient.EMPTY);
            for (int i = 0; i < 9; i++) {
                char key = PATTERN[i / 3].charAt(i % 3);
                grid.set(i, key == 'P' ? plank : key == 'S' ? stair : Ingredient.EMPTY);
            }
            recipes.add(new ShapedRecipe(CreRaces.id("jei/fairy_stairs/" + name), "", CraftingBookCategory.BUILDING,
                    3, 3, grid, right.copyWithCount(4)));
            recipes.add(flip("fairy_stairs_to_left/" + name, right, left));
            recipes.add(flip("fairy_stairs_to_right/" + name, left, right));
        }
        return recipes;
    }

    private static CraftingRecipe flip(String path, ItemStack from, ItemStack to) {
        return new ShapelessRecipe(CreRaces.id("jei/" + path), "", CraftingBookCategory.BUILDING, to,
                NonNullList.of(Ingredient.EMPTY, Ingredient.of(from)));
    }
}
