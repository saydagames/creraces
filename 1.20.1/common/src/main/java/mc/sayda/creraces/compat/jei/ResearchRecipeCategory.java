package mc.sayda.creraces.compat.jei;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.ability.HexPos;
import mc.sayda.creraces.ability.HexRecipe;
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
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Research recipes: the pattern on a small grid, the quill and blank, the result and the essences needed. */
public class ResearchRecipeCategory implements IRecipeCategory<HexRecipe> {
    public static final RecipeType<HexRecipe> TYPE = RecipeType.create(CreRaces.MODID, "research", HexRecipe.class);

    private static final ResourceLocation SLOT_BORDER = CreRaces.id("textures/essence/slot_border.png");
    // For the empty arrow, this JEI has none
    private static final ResourceLocation FURNACE = new ResourceLocation("textures/gui/container/furnace.png");

    private static final int WIDTH = 174;
    private static final int HEIGHT = 92;

    // Pointy-top hexes, 8 pixels from centre to tip
    private static final int HEX_SIZE = 8;
    private static final int GRID_CX = 52;
    private static final int GRID_CY = 46;

    // Quill, blank and result, right of the grid
    private static final int SLOT_X = 110;
    private static final int QUILL_Y = 6;
    private static final int BLANK_Y = 28;
    private static final int ARROW_X = 131;
    private static final int RESULT_X = 156;

    // Two columns of essences below them
    private static final int COST_X = 110;
    private static final int COST_Y = 52;
    private static final int COST_COLUMN = 32;
    private static final int COST_ROW = 10;
    private static final int COST_ICON = 9;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slot;
    private final IDrawable arrow;

    public ResearchRecipeCategory(IGuiHelper guiHelper) {
        this.background = guiHelper.createBlankDrawable(WIDTH, HEIGHT);
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModItems.RESEARCH_TABLE_ITEM.get()));
        this.slot = guiHelper.getSlotDrawable();
        this.arrow = guiHelper.createDrawable(FURNACE, 79, 34, 24, 17);
    }

    @Override
    public RecipeType<HexRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(ModBlocks.RESEARCH_TABLE.get().getDescriptionId());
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
    public void setRecipe(IRecipeLayoutBuilder builder, HexRecipe recipe, IFocusGroup focuses) {
        // Inputs in the order of the table's slots, for Move Items. The quill only loses durability
        builder.addSlot(RecipeIngredientRole.INPUT, SLOT_X, QUILL_Y)
                .setBackground(slot, -1, -1)
                .addItemStack(new ItemStack(ModItems.INK_AND_QUILL.get()));
        builder.addSlot(RecipeIngredientRole.INPUT, SLOT_X, BLANK_Y)
                .setBackground(slot, -1, -1)
                .addItemStack(recipe.result().blank());
        builder.addSlot(RecipeIngredientRole.OUTPUT, RESULT_X, BLANK_Y)
                .setBackground(slot, -1, -1)
                .addItemStack(recipe.result().create());
    }

    @Override
    public void draw(HexRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        arrow.draw(g, ARROW_X, BLANK_Y);

        Map<HexPos, EssenceType> pattern = recipe.gridPattern();
        RenderSystem.enableBlend();
        for (HexPos pos : gridCells()) {
            EssenceType essence = pattern.get(pos);
            int x = hexX(pos) - HEX_SIZE;
            int y = hexY(pos) - HEX_SIZE;
            if (essence != null) {
                blitScaled(g, essence.texture(), x, y, HEX_SIZE * 2);
            }
            // Darken empty cells
            float shade = essence != null ? 0.85f : 0.45f;
            RenderSystem.setShaderColor(shade, shade, shade, 1f);
            blitScaled(g, SLOT_BORDER, x, y, HEX_SIZE * 2);
            RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        }

        List<Map.Entry<EssenceType, Integer>> cost = cost(pattern);
        for (int i = 0; i < cost.size(); i++) {
            int x = costX(i);
            int y = costY(i);
            blitScaled(g, cost.get(i).getKey().texture(), x, y, COST_ICON);
            g.drawString(Minecraft.getInstance().font, "×" + cost.get(i).getValue(), x + COST_ICON + 2, y + 1,
                    TEXT_COLOR, false);
        }
        RenderSystem.disableBlend();
    }

    @Override
    public List<Component> getTooltipStrings(HexRecipe recipe, IRecipeSlotsView slots, double mouseX, double mouseY) {
        EssenceType essence = essenceAt(recipe, mouseX, mouseY);
        return essence == null ? List.of()
                : List.of(Component.translatable("essence.creraces." + essence.getSerializedName()));
    }

    /** Null if there is none under the mouse. */
    @Nullable
    private static EssenceType essenceAt(HexRecipe recipe, double mouseX, double mouseY) {
        Map<HexPos, EssenceType> pattern = recipe.gridPattern();
        for (HexPos pos : gridCells()) {
            if (Math.hypot(mouseX - hexX(pos), mouseY - hexY(pos)) < HEX_SIZE * 0.95) {
                return pattern.get(pos);
            }
        }
        List<Map.Entry<EssenceType, Integer>> cost = cost(pattern);
        for (int i = 0; i < cost.size(); i++) {
            if (mouseX >= costX(i) && mouseX < costX(i) + COST_ICON && mouseY >= costY(i)
                    && mouseY < costY(i) + COST_ICON) {
                return cost.get(i).getKey();
            }
        }
        return null;
    }

    private static List<HexPos> gridCells() {
        List<HexPos> cells = new ArrayList<>();
        for (int q = -HexPos.GRID_RADIUS; q <= HexPos.GRID_RADIUS; q++) {
            for (int r = -HexPos.GRID_RADIUS; r <= HexPos.GRID_RADIUS; r++) {
                HexPos pos = new HexPos(q, r);
                if (pos.isOnGrid()) {
                    cells.add(pos);
                }
            }
        }
        return cells;
    }

    /** Essences needed for the pattern. */
    private static List<Map.Entry<EssenceType, Integer>> cost(Map<HexPos, EssenceType> pattern) {
        Map<EssenceType, Integer> counts = new EnumMap<>(EssenceType.class);
        for (EssenceType essence : pattern.values()) {
            counts.merge(essence, 1, Integer::sum);
        }
        return counts.entrySet().stream().map(entry -> Map.entry(entry.getKey(), entry.getValue())).toList();
    }

    private static int hexX(HexPos pos) {
        return (int) (GRID_CX + HEX_SIZE * (Math.sqrt(3) * pos.q() + Math.sqrt(3) / 2.0 * pos.r()));
    }

    private static int hexY(HexPos pos) {
        return (int) (GRID_CY + HEX_SIZE * 1.5 * pos.r());
    }

    private static int costX(int index) {
        return COST_X + (index % 2) * COST_COLUMN;
    }

    private static int costY(int index) {
        return COST_Y + (index / 2) * COST_ROW;
    }

    /** Draws a 256x256 texture at {@code size} pixels. */
    private static void blitScaled(GuiGraphics g, ResourceLocation texture, int x, int y, int size) {
        float scale = size / 256f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0f);
        g.pose().scale(scale, scale, 1f);
        g.blit(texture, 0, 0, 0f, 0f, 256, 256, 256, 256);
        g.pose().popPose();
    }
}
