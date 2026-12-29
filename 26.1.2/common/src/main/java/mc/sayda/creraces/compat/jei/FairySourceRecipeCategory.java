package mc.sayda.creraces.compat.jei;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.recipe.FairySourceRecipe;
import mc.sayda.creraces.registry.ModItems;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Fairy Source recipes: an item, a bucket of fairy source and the result. */
public class FairySourceRecipeCategory implements IRecipeCategory<FairySourceRecipe> {
    public static final IRecipeType<FairySourceRecipe> TYPE =
            IRecipeType.create(CreRaces.id("fairy_source"), FairySourceRecipe.class);

    // For the empty arrow
    private static final Identifier FURNACE = Identifier.fromNamespaceAndPath("minecraft",
            "textures/gui/container/furnace.png");
    private static final int ARROW_WIDTH = 24;
    private static final int ROW_Y = 1;
    private static final int INPUT_X = 1;
    private static final int FIRST_ARROW_X = INPUT_X + 20;
    private static final int SOURCE_X = FIRST_ARROW_X + ARROW_WIDTH + 4;
    private static final int SECOND_ARROW_X = SOURCE_X + 20;
    private static final int OUTPUT_X = SECOND_ARROW_X + ARROW_WIDTH + 4;
    private static final int WIDTH = OUTPUT_X + 17;
    private static final int NOTE_Y = ROW_Y + 22;
    private static final int HEIGHT = NOTE_Y + 9;
    private static final int TEXT_COLOR = 0xFF808080;

    private final IDrawable slot;
    private final IDrawable arrow;
    private final IDrawable icon;

    public FairySourceRecipeCategory(IGuiHelper guiHelper) {
        this.slot = guiHelper.getSlotDrawable();
        this.arrow = guiHelper.createDrawable(FURNACE, 79, 35, ARROW_WIDTH, 16);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.FAIRY_BUCKET.get()));
    }

    @Override
    public IRecipeType<FairySourceRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("gui.creraces.fairy_source.jei_title");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FairySourceRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, ROW_Y).setBackground(slot, -1, -1)
                .add(recipe.getIngredient());
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, SOURCE_X, ROW_Y).setBackground(slot, -1, -1)
                .add(new ItemStack(ModItems.FAIRY_BUCKET.get()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, ROW_Y).setBackground(slot, -1, -1)
                .add(recipe.result());
    }

    @Override
    public void draw(FairySourceRecipe recipe, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX,
            double mouseY) {
        arrow.draw(g, FIRST_ARROW_X, ROW_Y);
        arrow.draw(g, SECOND_ARROW_X, ROW_Y);
        Font font = Minecraft.getInstance().font;
        Component note = Component.translatable("gui.creraces.fairy_source.jei_note");
        g.text(font, note, (WIDTH - font.width(note)) / 2, NOTE_Y, TEXT_COLOR, false);
    }
}
