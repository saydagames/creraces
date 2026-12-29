package mc.sayda.creraces.recipe;

import com.google.gson.JsonObject;
import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import mc.sayda.creraces.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

/**
 * A recipe for the Runic Altar's eight slots, either shaped (ShapedRunicAltarRecipe) or shapeless
 * (ShapelessRunicAltarRecipe). Needs a Runic Pillar with fuel on each of the four diagonals, and
 * uses one fuel from each. By default that's anything in #creraces:runic_fuel. A recipe's own
 * "fuel" should be in that tag too, since pillars don't accept anything else.
 */
@SuppressWarnings("null")
public abstract class RunicAltarRecipe implements Recipe<Container> {
    public static final int SLOTS = RuneRing.SPOTS;
    /** Pillars per altar, one on each diagonal. */
    public static final int PILLARS = 4;
    /** Positions of the slots around the result. */
    public static final int[][] RING = RuneRing.LAYOUT;

    private final ResourceLocation id;
    protected final Ingredient fuel;
    protected final ItemStack result;

    protected RunicAltarRecipe(ResourceLocation id, Ingredient fuel, ItemStack result) {
        this.id = id;
        this.fuel = fuel;
        this.result = result;
    }

    /** Fuel for each of the four pillars. */
    public Ingredient fuel() {
        return fuel;
    }

    /** The default fuel. */
    public static Ingredient anyFuel() {
        return Ingredient.of(RunicPillarBlockEntity.FUEL);
    }

    /** "fuel", or anyFuel() without one. */
    protected static Ingredient fuelFromJson(JsonObject json) {
        return json.has("fuel") ? Ingredient.fromJson(json.get("fuel"), false) : anyFuel();
    }

    /** Checks the eight slots, not the fuel. */
    public abstract boolean matches(List<ItemStack> ring);

    /** Checks the slots and the fuel in every pillar. */
    public boolean matches(List<ItemStack> ring, List<ItemStack> pillarFuel) {
        return pillarFuel.size() == PILLARS && pillarFuel.stream().allMatch(fuel) && matches(ring);
    }

    /** Only checks the slots, the container doesn't have the fuel. The altar uses matches(ring, pillarFuel). */
    @Override
    public boolean matches(@Nonnull Container altar, @Nonnull Level level) {
        List<ItemStack> ring = new ArrayList<>(SLOTS);
        for (int slot = 0; slot < SLOTS; slot++) {
            ring.add(slot < altar.getContainerSize() ? altar.getItem(slot) : ItemStack.EMPTY);
        }
        return matches(ring);
    }

    @Override
    @Nonnull
    public ItemStack assemble(@Nonnull Container altar, @Nonnull RegistryAccess registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    @Nonnull
    public ItemStack getResultItem(@Nonnull RegistryAccess registries) {
        return result;
    }

    /** Keeps it out of the recipe book. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    @Nonnull
    public ResourceLocation getId() {
        return id;
    }

    @Override
    @Nonnull
    public RecipeType<?> getType() {
        return ModRecipes.RUNIC_ALTAR_TYPE.get();
    }
}
