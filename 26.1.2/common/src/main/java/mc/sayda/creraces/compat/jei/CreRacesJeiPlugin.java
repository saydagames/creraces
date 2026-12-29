package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.HexRecipe;
import mc.sayda.creraces.ability.HexRecipeManager;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.recipe.FairySourceRecipe;
import mc.sayda.creraces.recipe.RunicAltarRecipe;
import mc.sayda.creraces.recipe.RunicRitualRecipe;
import mc.sayda.creraces.recipe.SyncedRecipes;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.registry.ModRecipes;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.world.inventory.RunicAltarMenu;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adds the mod's recipes to JEI.
 * <p>Only JEI may load this class (by annotation on NeoForge, by the jei_mod_plugin entrypoint on
 * Fabric). Using it or other JEI classes from anywhere else crashes the game without JEI.
 */
@JeiPlugin
public class CreRacesJeiPlugin implements IModPlugin {
    private static final Identifier UID = CreRaces.id("jei_plugin");

    @Nullable
    private static IJeiRuntime runtime;
    /** What JEI lists now, to only add and hide the difference. */
    private static List<HexRecipe> shown = List.of();
    // The block recipes JEI lists now
    private static List<RunicAltarRecipe> shownAltar = List.of();
    private static List<RunicRitualRecipe> shownRitual = List.of();
    private static List<FairySourceRecipe> shownSource = List.of();

    static {
        HexRecipeManager.addSyncListener(CreRacesJeiPlugin::showSyncedRecipes);
        SyncedRecipes.addSyncListener(CreRacesJeiPlugin::showSyncedBlockRecipes);
    }

    @Override
    public Identifier getPluginUid() {
        return UID;
    }

    /**
     * Tells apart scrolls and glyphs by what is written on them, fairy stairs by planks and side,
     * umbrellas by colour and the rest by their data.
     */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        registration.registerSubtypeInterpreter(ModItems.ABILITY_SCROLL.get(), WrittenSubtype.INSTANCE);
        registration.registerSubtypeInterpreter(ModItems.SPELL_GLYPH.get(), WrittenSubtype.INSTANCE);
        registration.registerSubtypeInterpreter(ModItems.FAIRY_STAIRS.get(), FairyStairsSubtype.INSTANCE);
        registration.registerSubtypeInterpreter(ModItems.UMBRELLA.get(), UmbrellaSubtype.INSTANCE);
        registration.registerFromDataComponentTypes(ModItems.ESSENCE_BUCKET.get(), DataComponents.CUSTOM_DATA);
        registration.registerFromDataComponentTypes(ModItems.SPELL_PAGE.get(), DataComponents.CUSTOM_DATA);
        registration.registerFromDataComponentTypes(
                ModItems.DRYAD_LEAVES_FLOWERING_ITEM.get(), DataComponents.BLOCK_STATE);
        registration.registerFromDataComponentTypes(
                ModItems.VEIL_WILLOW_DRAPE_FLOWERING_ITEM.get(), DataComponents.BLOCK_STATE);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new ResearchRecipeCategory(gui), new RunicAltarRecipeCategory(gui),
                new RunicRitualRecipeCategory(gui), new RunicStructureCategory(gui),
                new FairySourceRecipeCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        shown = HexRecipeManager.recipes();
        registration.addRecipes(ResearchRecipeCategory.TYPE, shown);
        registration.addRecipes(RecipeTypes.CRAFTING, FairyStairsRecipes.all(registration.getVanillaRecipeFactory()));
        registration.addRecipes(RecipeTypes.CRAFTING, UmbrellaRecipes.all(registration.getVanillaRecipeFactory()));
        registration.addRecipes(RunicStructureCategory.TYPE, RunicStructureCategory.all());

        // showSyncedBlockRecipes adds any that arrive later
        shownAltar = received(ModRecipes.RUNIC_ALTAR_TYPE.get());
        shownRitual = received(ModRecipes.RUNIC_RITUAL_TYPE.get());
        shownSource = received(ModRecipes.FAIRY_SOURCE_TYPE.get());
        registration.addRecipes(RunicAltarRecipeCategory.TYPE, shownAltar);
        registration.addRecipes(RunicRitualRecipeCategory.TYPE, shownRitual);
        registration.addRecipes(FairySourceRecipeCategory.TYPE, shownSource);
    }

    private static <T extends Recipe<?>> List<T> received(RecipeType<T> type) {
        return SyncedRecipes.received(type).stream().map(RecipeHolder::value).toList();
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(ResearchRecipeCategory.TYPE, ModItems.RESEARCH_TABLE_ITEM.get());
        registration.addCraftingStation(RunicAltarRecipeCategory.TYPE, ModItems.RUNIC_ALTAR_ITEM.get(),
                ModItems.RUNIC_PILLAR_ITEM.get());
        registration.addCraftingStation(RunicRitualRecipeCategory.TYPE, ModItems.RUNIC_CONTROL_PANEL_ITEM.get(),
                ModItems.RUNIC_ENHANCER_ITEM.get());
        registration.addCraftingStation(FairySourceRecipeCategory.TYPE, ModItems.FAIRY_BUCKET.get());
    }

    /** JEI's Move Items button for the research table and Runic Altar. */
    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new ResearchTransferHandler(registration.getTransferHelper()),
                ResearchRecipeCategory.TYPE);
        registration.addRecipeTransferHandler(RunicAltarMenu.class, ModMenuTypes.RUNIC_ALTAR.get(),
                RunicAltarRecipeCategory.TYPE, 0, RunicAltarRecipe.SLOTS, RunicAltarMenu.RESULT_SLOT + 1, 36);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    /**
     * JEI usually starts before the server's research recipes arrive. This adds them, along with
     * the written scrolls and glyphs that weren't in the creative tabs yet.
     */
    private static void showSyncedRecipes() {
        IJeiRuntime jei = runtime;
        if (jei == null) {
            return;
        }
        List<HexRecipe> synced = HexRecipeManager.recipes();
        List<HexRecipe> gone = shown.stream().filter(recipe -> !synced.contains(recipe)).toList();
        List<HexRecipe> added = synced.stream().filter(recipe -> !shown.contains(recipe)).toList();
        shown = synced;

        IRecipeManager recipes = jei.getRecipeManager();
        recipes.hideRecipes(ResearchRecipeCategory.TYPE, gone);
        recipes.addRecipes(ResearchRecipeCategory.TYPE, added);

        IIngredientManager ingredients = jei.getIngredientManager();
        Set<String> listed = ingredients.getAllItemStacks().stream()
                .map(CreRacesJeiPlugin::writtenOn)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        List<ItemStack> missing = added.stream()
                .map(recipe -> recipe.result().create())
                .filter(stack -> !listed.contains(writtenOn(stack)))
                .toList();
        if (!missing.isEmpty()) {
            ingredients.addIngredientsAtRuntime(VanillaTypes.ITEM_STACK, missing);
        }
    }

    /** Replaces the block recipes JEI lists with the server's. */
    private static void showSyncedBlockRecipes() {
        IJeiRuntime jei = runtime;
        if (jei == null) {
            return;
        }
        IRecipeManager recipes = jei.getRecipeManager();
        shownAltar = replace(recipes, RunicAltarRecipeCategory.TYPE, shownAltar,
                received(ModRecipes.RUNIC_ALTAR_TYPE.get()));
        shownRitual = replace(recipes, RunicRitualRecipeCategory.TYPE, shownRitual,
                received(ModRecipes.RUNIC_RITUAL_TYPE.get()));
        shownSource = replace(recipes, FairySourceRecipeCategory.TYPE, shownSource,
                received(ModRecipes.FAIRY_SOURCE_TYPE.get()));
    }

    private static <T> List<T> replace(IRecipeManager recipes, IRecipeType<T> type, List<T> shown, List<T> synced) {
        recipes.hideRecipes(type, shown);
        recipes.addRecipes(type, synced);
        return synced;
    }

    /** The ability, area or function on a scroll or glyph. Null if blank. */
    @Nullable
    static String writtenOn(ItemStack stack) {
        if (stack.is(ModItems.ABILITY_SCROLL.get())) {
            Identifier ability = ScrollItem.abilityOf(stack);
            return ability == null ? null : ability.toString();
        }
        ComponentKind kind = SpellGlyphItem.kindOf(stack);
        return kind == null ? null : kind.id() + "/" + SpellGlyphItem.componentOf(stack);
    }

    private enum WrittenSubtype implements ISubtypeInterpreter<ItemStack> {
        INSTANCE;

        @Override
        @Nullable
        public Object getSubtypeData(ItemStack stack, UidContext context) {
            return writtenOn(stack);
        }
    }

    private enum FairyStairsSubtype implements ISubtypeInterpreter<ItemStack> {
        INSTANCE;

        @Override
        public Object getSubtypeData(ItemStack stack, UidContext context) {
            return fairyStairsKind(stack);
        }
    }

    private enum UmbrellaSubtype implements ISubtypeInterpreter<ItemStack> {
        INSTANCE;

        @Override
        public Object getSubtypeData(ItemStack stack, UidContext context) {
            return UmbrellaItem.getColor(stack);
        }
    }

    /** For example "minecraft:oak_planks/right". */
    private static String fairyStairsKind(ItemStack stack) {
        return BuiltInRegistries.BLOCK.getKey(FairyStairsItem.materialOf(stack)) + "/"
                + FairyStairsItem.sideOf(stack).getSerializedName();
    }
}
