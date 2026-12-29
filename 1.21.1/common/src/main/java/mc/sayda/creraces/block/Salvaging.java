package mc.sayda.creraces.block;

import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.util.ItemUtils;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Takes a crafted item apart by running its crafting recipe backwards. Items in
 * {@code SALVAGE_BLACKLIST} are left alone, and so are recipes that would give something for free:
 * <ul>
 *   <li>ingredients that leave something behind, such as milk buckets</li>
 *   <li>recipes that take their own result, such as dyeing wool</li>
 *   <li>special recipes, such as fireworks and map copies</li>
 * </ul>
 */
@SuppressWarnings("null")
public final class Salvaging {
    /** Components an item may have and still be salvaged. Others, like a box's contents, would be lost. */
    private static final Set<DataComponentType<?>> PLAIN_COMPONENTS = Set.of(DataComponents.DAMAGE,
            DataComponents.REPAIR_COST, DataComponents.ENCHANTMENTS, DataComponents.CUSTOM_NAME, DataComponents.LORE,
            DataComponents.DYED_COLOR);

    /** {@code count} items give one of each part. */
    public record Salvage(ResourceLocation recipe, int count, List<ItemStack> parts) {
    }

    private Salvaging() {
    }

    /** Null if {@code stack} can't be salvaged. With several recipes the first by id is used. */
    @Nullable
    public static Salvage of(Level level, ItemStack stack) {
        if (stack.isEmpty() || !plain(stack) || blacklisted(stack)) {
            return null;
        }
        RegistryAccess registries = level.registryAccess();
        return level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .filter(holder -> !holder.value().isSpecial()
                        && holder.value().getResultItem(registries).is(stack.getItem()))
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .map(holder -> reverse(holder, registries))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    @Nullable
    private static Salvage reverse(RecipeHolder<CraftingRecipe> holder, RegistryAccess registries) {
        CraftingRecipe recipe = holder.value();
        ItemStack result = recipe.getResultItem(registries);
        List<ItemStack> parts = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] takes = ingredient.getItems();
            if (takes.length == 0) {
                // Empty spot in a shaped recipe
                continue;
            }
            ItemStack part = takes[0];
            if (part.getItem().hasCraftingRemainingItem() || ingredient.test(result)
                    || takesItsKind(ingredient, result)) {
                return null;
            }
            parts.add(part.copyWithCount(1));
        }
        return parts.isEmpty() ? null : new Salvage(holder.id(), result.getCount(), parts);
    }

    /** Whether the ingredient could be another version of the result, like any wool when dyeing. */
    private static boolean takesItsKind(Ingredient ingredient, ItemStack result) {
        ItemStack[] takes = ingredient.getItems();
        if (takes.length < 2) {
            return false;
        }
        List<TagKey<Item>> kinds = result.getTags().toList();
        for (ItemStack option : takes) {
            for (TagKey<Item> kind : kinds) {
                if (option.is(kind)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean plain(ItemStack stack) {
        return stack.getComponentsPatch().entrySet().stream()
                .allMatch(change -> PLAIN_COMPONENTS.contains(change.getKey()));
    }

    private static boolean blacklisted(ItemStack stack) {
        return CreRacesConfig.SALVAGE_BLACKLIST.get().stream().anyMatch(entry -> ItemUtils.matches(stack, entry));
    }

    /**
     * The parts for one salvage: {@code returnRate} of them, less for worn items. Fractions are
     * rounded up or down by chance.
     */
    public static List<ItemStack> partsFor(Salvage salvage, ItemStack stack, double returnRate,
            RandomSource random) {
        double left = stack.isDamageableItem() ? 1 - stack.getDamageValue() / (double) stack.getMaxDamage() : 1;
        double share = salvage.parts().size() * Mth.clamp(returnRate, 0, 1) * left;
        int kept = (int) share;
        if (random.nextDouble() < share - kept) {
            kept++;
        }
        List<ItemStack> pool = new ArrayList<>(salvage.parts());
        List<ItemStack> parts = new ArrayList<>(kept);
        for (int i = 0; i < kept; i++) {
            parts.add(pool.remove(random.nextInt(pool.size())).copy());
        }
        return parts;
    }
}
