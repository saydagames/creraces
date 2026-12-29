package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.recipe.RunicAltarRecipe;
import mc.sayda.creraces.recipe.ShapelessRunicAltarRecipe;
import mc.sayda.creraces.registry.ModBlocks;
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

/** Runic Altar recipes: the ingredients in a ring around the result, and the pillars' fuel in the corners. */
public class RunicAltarRecipeCategory implements IRecipeCategory<RunicAltarRecipe> {
    public static final RecipeType<RunicAltarRecipe> TYPE =
            RecipeType.create(CreRaces.MODID, "runic_altar", RunicAltarRecipe.class);

    /** From the result, in slot order: clockwise from the top. */
    private static final int[][] RING_OFFSETS = {
            {0, -27}, {22, -22}, {27, 0}, {22, 22}, {0, 27}, {-22, 22}, {-27, 0}, {-22, -22}};
    private static final int WIDTH = 150;
    private static final int RESULT_X = (WIDTH - 16) / 2;
    private static final int RESULT_Y = 28;
    /** In line with the top and bottom of the ring. */
    private static final int[][] FUEL_POSITIONS = {
            {1, RESULT_Y - 27}, {WIDTH - 17, RESULT_Y - 27}, {1, RESULT_Y + 27}, {WIDTH - 17, RESULT_Y + 27}};
    private static final int NOTE_Y = RESULT_Y + 27 + 22;
    private static final int HEIGHT = NOTE_Y + 9;
    private static final int TEXT_COLOR = 0xFF808080;

    private final IDrawable background;
    private final IDrawable slot;
    private final IDrawable icon;

    public RunicAltarRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.slot = guiHelper.getSlotDrawable();
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.RUNIC_ALTAR_ITEM.get()));
    }

    @Override
    public RecipeType<RunicAltarRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(ModBlocks.RUNIC_ALTAR.get().getDescriptionId());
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
    public void setRecipe(IRecipeLayoutBuilder builder, RunicAltarRecipe recipe, IFocusGroup focuses) {
        // Shapeless recipes fill the ring in order
        List<Ingredient> ingredients = recipe.getIngredients();
        for (int i = 0; i < RunicAltarRecipe.SLOTS; i++) {
            int[] offset = RING_OFFSETS[i];
            var input = builder.addSlot(RecipeIngredientRole.INPUT, RESULT_X + offset[0], RESULT_Y + offset[1])
                    .setBackground(slot, -1, -1);
            if (i < ingredients.size()) {
                input.addIngredients(ingredients.get(i));
            }
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, RESULT_X, RESULT_Y)
                .setBackground(slot, -1, -1)
                .addItemStack(recipe.getResultItem(Minecraft.getInstance().level.registryAccess()));
        for (int[] position : FUEL_POSITIONS) {
            // Not an input, or Move Items would put it in the altar
            builder.addSlot(RecipeIngredientRole.CATALYST, position[0], position[1])
                    .setBackground(slot, -1, -1)
                    .addIngredients(recipe.fuel());
        }
        if (recipe instanceof ShapelessRunicAltarRecipe) {
            // The default corner has a fuel slot
            builder.setShapeless(WIDTH - 11, RESULT_Y + 4);
        }
    }

    @Override
    public void draw(RunicAltarRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        Component note = Component.translatable("gui.creraces.runic_altar.jei_pillars");
        g.drawString(font, note, (WIDTH - font.width(note)) / 2, NOTE_Y, TEXT_COLOR, false);
    }
}
