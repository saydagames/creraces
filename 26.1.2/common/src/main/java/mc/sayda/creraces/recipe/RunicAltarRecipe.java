package mc.sayda.creraces.recipe;

import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/**
 * A recipe for the Runic Altar's eight slots, either shaped (ShapedRunicAltarRecipe) or shapeless
 * (ShapelessRunicAltarRecipe). Needs a Runic Pillar with fuel on each of the four diagonals, and
 * uses one fuel from each. By default that's anything in #creraces:runic_fuel. A recipe's own
 * "fuel" should be in that tag too, since pillars don't accept anything else.
 */
@SuppressWarnings("null")
public abstract class RunicAltarRecipe implements SpecialRecipe<RunicAltarRecipe.Input> {
    public static final int SLOTS = RuneRing.SPOTS;
    /** Pillars per altar, one on each diagonal. */
    public static final int PILLARS = 4;
    /** Positions of the slots around the result. */
    public static final int[][] RING = RuneRing.LAYOUT;

    protected final Optional<Ingredient> fuel;
    protected final ItemStackTemplate result;

    protected RunicAltarRecipe(Optional<Ingredient> fuel, ItemStackTemplate result) {
        this.fuel = fuel;
        this.result = result;
    }

    /** The recipe's "fuel", or the default. */
    public Ingredient fuel() {
        return fuel.orElseGet(() -> Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(RunicPillarBlockEntity.FUEL)));
    }

    public ItemStackTemplate result() {
        return result;
    }

    /** Shaped recipes have an entry per slot, shapeless ones just list their ingredients. */
    public abstract List<Optional<Ingredient>> ring();

    /** Checks the eight slots, not the fuel. */
    public abstract boolean matches(List<ItemStack> ring);

    /** Checks the slots and the fuel in every pillar. */
    public boolean matches(List<ItemStack> ring, List<ItemStack> pillarFuel) {
        return pillarFuel.size() == PILLARS && pillarFuel.stream().allMatch(fuel()) && matches(ring);
    }

    @Override
    public boolean matches(@Nonnull Input input, @Nonnull Level level) {
        return matches(input.ring(), input.pillarFuel());
    }

    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Input input) {
        return result.create();
    }

    @Override
    @Nonnull
    public RecipeType<RunicAltarRecipe> getType() {
        return ModRecipes.RUNIC_ALTAR_TYPE.get();
    }

    /** The altar's eight slots, and the items in its pillars (empty for missing ones). */
    public record Input(List<ItemStack> ring, List<ItemStack> pillarFuel) implements RecipeInput {
        @Override
        @Nonnull
        public ItemStack getItem(int slot) {
            return ring.get(slot);
        }

        @Override
        public int size() {
            return ring.size();
        }
    }
}
