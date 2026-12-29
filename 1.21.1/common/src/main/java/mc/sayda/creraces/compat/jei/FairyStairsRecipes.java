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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.item.crafting.ShapelessRecipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * JEI can't show the custom recipes of fairy stairs, so these are normal crafting recipes that look
 * the same. Each kind of planks has the stairs and the flips between the two sides.
 */
final class FairyStairsRecipes {
    private static final String[] PATTERN = {"P  ", "PS ", "PPP"};

    private FairyStairsRecipes() {
    }

    static List<RecipeHolder<CraftingRecipe>> all() {
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.PLANKS)) {
            if (!(holder.value() instanceof BlockItem planks)) {
                continue;
            }
            String name = BuiltInRegistries.ITEM.getKey(planks).toString().replace(':', '/');
            ItemStack right = FairyStairsItem.create(planks.getBlock(), Side.RIGHT, 1);
            ItemStack left = FairyStairsItem.create(planks.getBlock(), Side.LEFT, 1);

            ShapedRecipePattern pattern = ShapedRecipePattern.of(
                    Map.of('P', Ingredient.of(planks), 'S', Ingredient.of(ItemTags.WOODEN_STAIRS)), PATTERN);
            recipes.add(holder("fairy_stairs/" + name,
                    new ShapedRecipe("", CraftingBookCategory.BUILDING, pattern, right.copyWithCount(4))));
            recipes.add(holder("fairy_stairs_to_left/" + name, flip(right, left)));
            recipes.add(holder("fairy_stairs_to_right/" + name, flip(left, right)));
        }
        return recipes;
    }

    private static CraftingRecipe flip(ItemStack from, ItemStack to) {
        return new ShapelessRecipe("", CraftingBookCategory.BUILDING, to, NonNullList.of(Ingredient.EMPTY,
                Ingredient.of(from)));
    }

    private static RecipeHolder<CraftingRecipe> holder(String path, CraftingRecipe recipe) {
        return new RecipeHolder<>(CreRaces.id("jei/" + path), recipe);
    }
}
