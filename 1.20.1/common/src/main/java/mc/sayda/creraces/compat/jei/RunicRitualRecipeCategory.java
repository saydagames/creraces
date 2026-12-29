package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.recipe.RuneRing;
import mc.sayda.creraces.recipe.RunicRitualRecipe;
import mc.sayda.creraces.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * Runic Ritual recipes: the enhancers' items around the stepping stone, seen from the control
 * panel, with the relic and fuel in the corners and the race below.
 */
public class RunicRitualRecipeCategory implements IRecipeCategory<RunicRitualRecipe> {
    public static final RecipeType<RunicRitualRecipe> TYPE =
            RecipeType.create(CreRaces.MODID, "runic_ritual", RunicRitualRecipe.class);

    /** From the stepping stone, in RuneRing's order: clockwise from the top. */
    private static final int[][] RING_OFFSETS = {
            {0, -27}, {22, -22}, {27, 0}, {22, 22}, {0, 27}, {-22, 22}, {-27, 0}, {-22, -22}};
    private static final int WIDTH = 150;
    private static final int STONE_X = (WIDTH - 16) / 2;
    private static final int STONE_Y = 28;
    // Leaves the top right for JEI's shapeless icon
    private static final int[] RELIC_POSITION = {1, STONE_Y - 27};
    private static final int[] ARCANE_POSITION = {1, STONE_Y + 27};
    private static final int[] SOUL_POSITION = {WIDTH - 17, STONE_Y + 27};
    private static final int PANEL_NOTE_Y = STONE_Y + 27 + 22;
    private static final int RACE_Y = PANEL_NOTE_Y + 12;
    private static final int HEIGHT = RACE_Y + 9;
    private static final int TEXT_COLOR = 0xFF808080;
    private static final int RACE_COLOR = 0xFF404040;

    private final IDrawable background;
    private final IDrawable slot;
    private final IDrawable icon;

    public RunicRitualRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.slot = guiHelper.getSlotDrawable();
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.RUNIC_CONTROL_PANEL_ITEM.get()));
    }

    @Override
    public RecipeType<RunicRitualRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.creraces.runic_ritual");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RunicRitualRecipe recipe, IFocusGroup focuses) {
        // Shapeless recipes fill the ring in order
        List<Ingredient> ingredients = recipe.getIngredients();
        for (int i = 0; i < RuneRing.SPOTS; i++) {
            int[] offset = RING_OFFSETS[i];
            var input = builder.addSlot(RecipeIngredientRole.INPUT, STONE_X + offset[0], STONE_Y + offset[1])
                    .setBackground(slot, -1, -1);
            if (i < ingredients.size()) {
                input.addIngredients(ingredients.get(i));
            }
        }
        builder.addSlot(RecipeIngredientRole.RENDER_ONLY, STONE_X, STONE_Y)
                .addItemStack(new ItemStack(ModItems.RUNIC_STEPPING_STONE_ITEM.get()));
        builder.addSlot(RecipeIngredientRole.INPUT, RELIC_POSITION[0], RELIC_POSITION[1])
                .setBackground(slot, -1, -1)
                .addIngredients(recipe.relic());
        builder.addSlot(RecipeIngredientRole.INPUT, ARCANE_POSITION[0], ARCANE_POSITION[1])
                .setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get()));
        builder.addSlot(RecipeIngredientRole.INPUT, SOUL_POSITION[0], SOUL_POSITION[1])
                .setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.SOUL).get()));
        if (!recipe.shaped()) {
            builder.setShapeless();
        }
    }

    @Override
    public void draw(RunicRitualRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        Component note = Component.translatable("gui.creraces.runic_ritual.jei_panel");
        g.drawString(font, note, (WIDTH - font.width(note)) / 2, PANEL_NOTE_Y, TEXT_COLOR, false);
        Race race = RaceRegistry.get(recipe.race());
        Component makes = Component.translatable("gui.creraces.runic_ritual.jei_makes",
                race != null ? race.name() : Component.literal(recipe.race().toString()));
        g.drawString(font, makes, (WIDTH - font.width(makes)) / 2, RACE_Y, RACE_COLOR, false);
    }
}
