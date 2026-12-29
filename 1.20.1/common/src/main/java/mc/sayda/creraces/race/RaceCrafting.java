package mc.sayda.creraces.race;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.CraftingTrait;
import mc.sayda.creraces.engine.traits.RecipeTrait;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;

/** creraces:recipe and creraces:crafting, for crafting grids. */
public final class RaceCrafting {
    private RaceCrafting() {
    }

    /** A race recipe if there is no vanilla one, then applies crafting changes. */
    public static ItemStack result(Player player, CraftingContainer grid, Level level, ItemStack crafted,
            @Nullable ResourceLocation recipeUsed) {
        ItemStack result = crafted;
        ResourceLocation recipe = recipeUsed;
        if (result.isEmpty()) {
            RecipeTrait raceRecipe = matching(player, grid, level);
            if (raceRecipe != null) {
                result = raceRecipe.recipe().assemble(grid, level.registryAccess());
                recipe = raceRecipe.id();
            }
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof CraftingTrait crafting && crafting.applies(player, recipe, result)) {
                result = crafting.result(result);
            }
        }
        return result;
    }

    /** Items left after crafting a race recipe, null for others. */
    @Nullable
    public static NonNullList<ItemStack> remaining(Player player, Container container, Level level) {
        if (!(container instanceof CraftingContainer grid)
                || level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).isPresent()) {
            return null;
        }
        RecipeTrait raceRecipe = matching(player, grid, level);
        return raceRecipe != null ? raceRecipe.recipe().getRemainingItems(grid) : null;
    }

    /**
     * Runs the actions of matching crafting changes. Checks the grid, since the taken stack is
     * already changed, or empty after a shift-click.
     */
    public static void onCrafted(Player player, CraftingContainer grid, Level level) {
        ItemStack crafted = ItemStack.EMPTY;
        ResourceLocation recipe = null;
        Optional<CraftingRecipe> vanilla = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        if (vanilla.isPresent()) {
            crafted = vanilla.get().assemble(grid, level.registryAccess());
            recipe = vanilla.get().getId();
        } else {
            RecipeTrait raceRecipe = matching(player, grid, level);
            if (raceRecipe != null) {
                crafted = raceRecipe.recipe().assemble(grid, level.registryAccess());
                recipe = raceRecipe.id();
            }
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof CraftingTrait crafting && crafting.applies(player, recipe, crafted)) {
                crafting.onCrafted(player);
            }
        }
    }

    @Nullable
    private static RecipeTrait matching(Player player, CraftingContainer grid, Level level) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof RecipeTrait recipe && recipe.recipe().matches(grid, level)) {
                return recipe;
            }
        }
        return null;
    }
}
