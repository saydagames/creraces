package mc.sayda.creraces.recipe;

import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;

import javax.annotation.Nonnull;

/** A recipe for one of the mod's blocks. Not in the recipe book. */
public interface SpecialRecipe<T extends RecipeInput> extends Recipe<T> {
    @Override
    default boolean isSpecial() {
        return true;
    }

    @Override
    default boolean showNotification() {
        return false;
    }

    @Override
    @Nonnull
    default String group() {
        return "";
    }

    @Override
    @Nonnull
    default PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    /** Not used, since these recipes have no displays. */
    @Override
    @Nonnull
    default RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
