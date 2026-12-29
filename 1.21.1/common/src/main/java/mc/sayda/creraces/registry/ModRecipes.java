package mc.sayda.creraces.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.recipe.CloningRecipe;
import mc.sayda.creraces.recipe.FairySourceRecipe;
import mc.sayda.creraces.recipe.FairyStairsFlipRecipe;
import mc.sayda.creraces.recipe.FairyStairsRecipe;
import mc.sayda.creraces.recipe.RunicAltarRecipe;
import mc.sayda.creraces.recipe.RunicRitualRecipe;
import mc.sayda.creraces.recipe.ShapedRunicAltarRecipe;
import mc.sayda.creraces.recipe.ShapelessRunicAltarRecipe;
import mc.sayda.creraces.recipe.UmbrellaRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

public class ModRecipes {

    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(CreRaces.MODID, Registries.RECIPE_TYPE);

    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(CreRaces.MODID, Registries.RECIPE_SERIALIZER);

    public static final RegistrySupplier<RecipeType<FairySourceRecipe>> FAIRY_SOURCE_TYPE =
            TYPES.register("fairy_source", () -> new RecipeType<FairySourceRecipe>() {
                @Override public String toString() { return CreRaces.MODID + ":fairy_source"; }
            });

    public static final RegistrySupplier<RecipeSerializer<FairySourceRecipe>> FAIRY_SOURCE_SERIALIZER =
            SERIALIZERS.register("fairy_source", FairySourceRecipe.Serializer::new);

    // Smithing recipes, so no type of their own
    public static final RegistrySupplier<RecipeSerializer<CloningRecipe>> CLONING_SERIALIZER =
            SERIALIZERS.register("cloning", CloningRecipe.Serializer::new);

    // One type for shaped and shapeless, like crafting recipes
    public static final RegistrySupplier<RecipeType<RunicAltarRecipe>> RUNIC_ALTAR_TYPE =
            TYPES.register("runic_altar", () -> new RecipeType<RunicAltarRecipe>() {
                @Override public String toString() { return CreRaces.MODID + ":runic_altar"; }
            });

    public static final RegistrySupplier<RecipeSerializer<ShapedRunicAltarRecipe>> RUNIC_ALTAR_SHAPED_SERIALIZER =
            SERIALIZERS.register("runic_altar_shaped", ShapedRunicAltarRecipe.Serializer::new);

    public static final RegistrySupplier<RecipeSerializer<ShapelessRunicAltarRecipe>> RUNIC_ALTAR_SHAPELESS_SERIALIZER =
            SERIALIZERS.register("runic_altar_shapeless", ShapelessRunicAltarRecipe.Serializer::new);

    // One type for shaped and shapeless here too
    public static final RegistrySupplier<RecipeType<RunicRitualRecipe>> RUNIC_RITUAL_TYPE =
            TYPES.register("runic_ritual", () -> new RecipeType<RunicRitualRecipe>() {
                @Override public String toString() { return CreRaces.MODID + ":runic_ritual"; }
            });

    public static final RegistrySupplier<RecipeSerializer<RunicRitualRecipe>> RUNIC_RITUAL_SHAPED_SERIALIZER =
            SERIALIZERS.register("runic_ritual_shaped", () -> new RunicRitualRecipe.Serializer(true));

    public static final RegistrySupplier<RecipeSerializer<RunicRitualRecipe>> RUNIC_RITUAL_SHAPELESS_SERIALIZER =
            SERIALIZERS.register("runic_ritual_shapeless", () -> new RunicRitualRecipe.Serializer(false));

    public static final RegistrySupplier<RecipeSerializer<FairyStairsRecipe>> FAIRY_STAIRS_SERIALIZER =
            SERIALIZERS.register("fairy_stairs", () -> new SimpleCraftingRecipeSerializer<>(FairyStairsRecipe::new));

    public static final RegistrySupplier<RecipeSerializer<FairyStairsFlipRecipe>> FAIRY_STAIRS_FLIP_SERIALIZER =
            SERIALIZERS.register("fairy_stairs_flip",
                    () -> new SimpleCraftingRecipeSerializer<>(FairyStairsFlipRecipe::new));

    public static final RegistrySupplier<RecipeSerializer<UmbrellaRecipe>> UMBRELLA_SERIALIZER =
            SERIALIZERS.register("umbrella", () -> new SimpleCraftingRecipeSerializer<>(UmbrellaRecipe::new));

    public static void register() {
        TYPES.register();
        SERIALIZERS.register();
    }
}
