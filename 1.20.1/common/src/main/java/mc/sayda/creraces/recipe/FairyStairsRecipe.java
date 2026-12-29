package mc.sayda.creraces.recipe;

import mc.sayda.creraces.block.FairyStairsBlock.Side;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * Four fairy stairs from five planks of one kind around any wooden stair, also mirrored. The result
 * uses those planks.
 */
public class FairyStairsRecipe extends CustomRecipe {
    // P: planks, S: wooden stairs
    private static final String[] PATTERN = {"P  ", "PS ", "PPP"};

    public FairyStairsRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return planksOf(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        Block planks = planksOf(input);
        return planks == null ? ItemStack.EMPTY : FairyStairsItem.create(planks, Side.RIGHT, 4);
    }

    /** Null if the grid doesn't match. */
    @Nullable
    private static Block planksOf(CraftingContainer input) {
        if (input.getWidth() != 3 || input.getHeight() != 3) {
            return null;
        }
        for (boolean mirrored : new boolean[] {false, true}) {
            ItemStack planks = null;
            boolean fits = true;
            for (int y = 0; y < 3 && fits; y++) {
                for (int x = 0; x < 3 && fits; x++) {
                    ItemStack stack = input.getItem(x + y * input.getWidth());
                    char wanted = PATTERN[y].charAt(mirrored ? 2 - x : x);
                    if (wanted == ' ') {
                        fits = stack.isEmpty();
                    } else if (wanted == 'S') {
                        fits = stack.is(ItemTags.WOODEN_STAIRS);
                    } else if (planks == null) {
                        fits = stack.is(ItemTags.PLANKS) && stack.getItem() instanceof BlockItem;
                        planks = stack;
                    } else {
                        fits = stack.is(planks.getItem());
                    }
                }
            }
            if (fits && planks != null) {
                return ((BlockItem) planks.getItem()).getBlock();
            }
        }
        return null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.FAIRY_STAIRS_SERIALIZER.get();
    }
}
