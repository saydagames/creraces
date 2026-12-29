package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.FairyStairsBlock.Side;
import mc.sayda.creraces.item.FairyStairsItem;
import mezz.jei.api.recipe.vanilla.IJeiShapedRecipeBuilder;
import mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;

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

    static List<RecipeHolder<CraftingRecipe>> all(IVanillaRecipeFactory factory) {
        List<RecipeHolder<CraftingRecipe>> recipes = new ArrayList<>();
        Ingredient stairs = Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(ItemTags.WOODEN_STAIRS));
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.PLANKS)) {
            if (!(holder.value() instanceof BlockItem planks)) {
                continue;
            }
            String name = BuiltInRegistries.ITEM.getKey(planks).toString().replace(':', '/');
            ItemStack right = FairyStairsItem.create(planks.getBlock(), Side.RIGHT, 1);
            ItemStack left = FairyStairsItem.create(planks.getBlock(), Side.LEFT, 1);

            IJeiShapedRecipeBuilder builder = factory.createShapedRecipeBuilder(CraftingBookCategory.BUILDING,
                    display(right.copyWithCount(4)))
                    .define('P', Ingredient.of(planks))
                    .define('S', stairs);
            for (String row : PATTERN) {
                builder.pattern(row);
            }
            recipes.add(holder("fairy_stairs/" + name, builder.build()));
            recipes.add(holder("fairy_stairs_to_left/" + name, flip(factory, right, left)));
            recipes.add(holder("fairy_stairs_to_right/" + name, flip(factory, left, right)));
        }
        return recipes;
    }

    /** Ingredients can't hold the planks and side, so the slot shows them. */
    private static CraftingRecipe flip(IVanillaRecipeFactory factory, ItemStack from, ItemStack to) {
        return factory.createShapedRecipeBuilder(CraftingBookCategory.BUILDING, display(to))
                .define('F', Ingredient.of(from.getItem()), display(from))
                .pattern("F")
                .build();
    }

    private static SlotDisplay display(ItemStack stack) {
        return new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack));
    }

    private static RecipeHolder<CraftingRecipe> holder(String path, CraftingRecipe recipe) {
        return new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, CreRaces.id("jei/" + path)), recipe);
    }
}
