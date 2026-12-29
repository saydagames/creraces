package mc.sayda.creraces.race;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.CraftingTrait;
import mc.sayda.creraces.engine.traits.RecipeTrait;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;

/** creraces:recipe and creraces:crafting, for crafting grids. */
public final class RaceCrafting {
    private RaceCrafting() {
    }

    /** A race recipe if there is no vanilla one, then applies crafting changes. */
    public static ItemStack result(Player player, CraftingContainer grid, ServerLevel level, ItemStack crafted,
            @Nullable Identifier recipeUsed) {
        ItemStack result = crafted;
        Identifier recipe = recipeUsed;
        if (result.isEmpty()) {
            Match raceRecipe = matching(player, grid.asCraftInput(), level);
            if (raceRecipe != null) {
                result = raceRecipe.recipe().assemble(grid.asCraftInput());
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

    /** Items left after crafting a race recipe, null for others and on the client. */
    @Nullable
    public static NonNullList<ItemStack> remaining(Player player, CraftingInput input, Level level) {
        if (!(level instanceof ServerLevel serverLevel)
                || serverLevel.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, serverLevel).isPresent()) {
            return null;
        }
        Match raceRecipe = matching(player, input, level);
        return raceRecipe != null ? raceRecipe.recipe().getRemainingItems(input) : null;
    }

    /**
     * Runs the actions of matching crafting changes. Checks the grid, since the taken stack is
     * already changed, or empty after a shift-click.
     */
    public static void onCrafted(Player player, CraftingContainer grid, ServerLevel level) {
        CraftingInput input = grid.asCraftInput();
        ItemStack crafted = ItemStack.EMPTY;
        Identifier recipe = null;
        Optional<RecipeHolder<CraftingRecipe>> vanilla =
                level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (vanilla.isPresent()) {
            crafted = vanilla.get().value().assemble(input);
            recipe = vanilla.get().id().identifier();
        } else {
            Match raceRecipe = matching(player, input, level);
            if (raceRecipe != null) {
                crafted = raceRecipe.recipe().assemble(input);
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
    private static Match matching(Player player, CraftingInput input, Level level) {
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof RecipeTrait raceRecipe) {
                CraftingRecipe recipe = raceRecipe.recipe(level.registryAccess());
                if (recipe != null && recipe.matches(input, level)) {
                    return new Match(raceRecipe.id(), recipe);
                }
            }
        }
        return null;
    }

    /** A matching race recipe with its id, for creraces:crafting. */
    private record Match(Identifier id, CraftingRecipe recipe) {
    }
}
