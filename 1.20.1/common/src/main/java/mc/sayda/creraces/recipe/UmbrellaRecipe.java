package mc.sayda.creraces.recipe;

import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * An umbrella from three wool, two iron nuggets and two sticks. Its canopy gets the wool's colour,
 * or gray for wool from other mods.
 */
public class UmbrellaRecipe extends CustomRecipe {
    // W: wool, N: iron nugget, S: stick
    public static final String[] PATTERN = {"WWW", "NSN", " S "};

    public UmbrellaRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return woolOf(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        ItemStack wool = woolOf(input);
        if (wool == null) {
            return ItemStack.EMPTY;
        }
        DyeColor dye = woolColor(wool);
        return ((UmbrellaItem) ModItems.UMBRELLA.get()).inColor(dye == null ? DyeColor.GRAY : dye);
    }

    /** Null if the grid doesn't match. */
    @Nullable
    private static ItemStack woolOf(CraftingContainer input) {
        if (input.getWidth() != 3 || input.getHeight() != 3) {
            return null;
        }
        ItemStack wool = null;
        for (int y = 0; y < 3; y++) {
            for (int x = 0; x < 3; x++) {
                ItemStack stack = input.getItem(x + y * input.getWidth());
                char wanted = PATTERN[y].charAt(x);
                if (wanted == 'W' && wool == null && stack.is(ItemTags.WOOL)) {
                    wool = stack;
                    continue;
                }
                boolean fits = switch (wanted) {
                    case 'W' -> wool != null && stack.is(wool.getItem());
                    case 'N' -> stack.is(Items.IRON_NUGGET);
                    case 'S' -> stack.is(Items.STICK);
                    default -> stack.isEmpty();
                };
                if (!fits) {
                    return null;
                }
            }
        }
        return wool;
    }

    public static Item wool(DyeColor dye) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(dye.getName() + "_wool"));
    }

    /** Null for anything but vanilla wool. */
    @Nullable
    private static DyeColor woolColor(ItemStack stack) {
        for (DyeColor dye : DyeColor.values()) {
            if (stack.is(wool(dye))) {
                return dye;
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
        return ModRecipes.UMBRELLA_SERIALIZER.get();
    }
}
