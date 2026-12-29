package mc.sayda.creraces.recipe;

import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** Mirrors a fairy stair in the crafting grid. */
public class FairyStairsFlipRecipe extends CustomRecipe {
    public FairyStairsFlipRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !onlyStair(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack stair = onlyStair(input);
        return stair.isEmpty() ? ItemStack.EMPTY
                : FairyStairsItem.create(FairyStairsItem.materialOf(stair), FairyStairsItem.sideOf(stair).other(), 1);
    }

    /** Empty if there is anything else in the grid. */
    private static ItemStack onlyStair(CraftingInput input) {
        ItemStack found = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!found.isEmpty() || !(stack.getItem() instanceof FairyStairsItem)) {
                return ItemStack.EMPTY;
            }
            found = stack;
        }
        return found;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.FAIRY_STAIRS_FLIP_SERIALIZER.get();
    }
}
