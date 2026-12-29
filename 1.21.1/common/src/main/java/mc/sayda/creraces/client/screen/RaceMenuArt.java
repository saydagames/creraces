package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.client.AbilityIconRenderer;
import mc.sayda.creraces.race.Race;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Calendar;
import java.util.Locale;

/** Textures and layout shared by the race menu screens. Positions are relative to the panel. */
@SuppressWarnings("null")
final class RaceMenuArt {
    static final int PANEL_WIDTH = 176;
    static final int PANEL_HEIGHT = 166;

    static final ResourceLocation ARROW_LEFT = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/atlas/arrow_left.png");
    static final ResourceLocation ARROW_RIGHT = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/atlas/arrow_right.png");
    static final ResourceLocation MALE_ICON = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/m.png");
    static final ResourceLocation FEMALE_ICON = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/f.png");
    static final ResourceLocation BOTH_ICON = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/mf.png");

    private static final ResourceLocation SELECTION_BG = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/selection_bg.png");
    private static final ResourceLocation SELECTION_BORDER = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/selection_border.png");
    private static final ResourceLocation EMPTY_SLOT = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/race.png");
    private static final ResourceLocation BADGE_NEW = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/portrait_info.png");
    private static final ResourceLocation BADGE_EXPERIMENTAL = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/portrait_error.png");
    private static final ResourceLocation BADGE_UNFINISHED = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/portrait_warning.png");
    private static final ResourceLocation DECO_CHRISTMAS = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/christmas_decoration.png");
    private static final ResourceLocation DECO_HALLOWEEN = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/halloween_decoration.png");
    private static final ResourceLocation DECO_MIDSUMMER = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/midsummer_decoration.png");

    // Three by three
    static final int GRID_SLOTS = 9;
    private static final int GRID_COLUMNS = 3;
    private static final int[] PORTRAIT_COLUMNS = { 8, 67, 124 };
    private static final int[] PORTRAIT_ROWS = { -20, 49, 119 };
    private static final int[] BUTTON_COLUMNS = { 5, 63, 120 };
    private static final int[] BUTTON_ROWS = { -19, 50, 120 };
    private static final int PORTRAIT_SIZE = 43;
    // Twice the normal size
    private static final int ITEM_PORTRAIT_SIZE = 32;
    private static final int ITEM_PORTRAIT_INSET = (PORTRAIT_SIZE - ITEM_PORTRAIT_SIZE) / 2;

    private RaceMenuArt() {
    }

    static int panelLeft(int screenWidth) {
        return (screenWidth - PANEL_WIDTH) / 2;
    }

    static int panelTop(int screenHeight) {
        return (screenHeight - PANEL_HEIGHT) / 2;
    }

    static void drawPanel(GuiGraphics graphics, int left, int top) {
        drawBackdrop(graphics, SELECTION_BG, left, top);
        drawBorder(graphics, left, top);
    }

    static void drawBackdrop(GuiGraphics graphics, ResourceLocation texture, int left, int top) {
        graphics.blit(texture, left - 4, top - 26, 0, 0, 181, 220, 181, 220);
    }

    static void drawBorder(GuiGraphics graphics, int left, int top) {
        graphics.blit(SELECTION_BORDER, left - 25, top - 47, 0, 0, 225, 264, 225, 264);
    }

    /** Christmas, Halloween and midsummer. */
    static void drawSeasonalDecoration(GuiGraphics graphics, int x, int y) {
        ResourceLocation decoration = seasonalDecoration();
        if (decoration != null) {
            withBlending();
            graphics.blit(decoration, x, y, 0, 0, 151, 42, 151, 42);
        }
    }

    @Nullable
    private static ResourceLocation seasonalDecoration() {
        Calendar now = Calendar.getInstance();
        int month = now.get(Calendar.MONTH);
        int day = now.get(Calendar.DAY_OF_MONTH);
        if (month == Calendar.DECEMBER) {
            return DECO_CHRISTMAS;
        }
        if (month == Calendar.OCTOBER) {
            return DECO_HALLOWEEN;
        }
        // Midsummer week in the Nordic countries
        if (month == Calendar.JUNE && day >= 19 && day <= 26) {
            return DECO_MIDSUMMER;
        }
        return null;
    }

    /** For Back and the previous page. */
    static Button backArrow(int left, int top, Button.OnPress onPress) {
        return textureButton(left - 24, top + 184, 86, 48, 0, 0, 48, ARROW_LEFT, 86, 144, onPress);
    }

    static Button nextArrow(int left, int top, Button.OnPress onPress) {
        return textureButton(left + 113, top + 184, 86, 48, 0, 0, 48, ARROW_RIGHT, 86, 144, onPress);
    }

    /** The texture has the normal, hovered and disabled frames below each other, {@code frameOffset} pixels apart. */
    static Button textureButton(int x, int y, int width, int height, int u, int v, int frameOffset,
            ResourceLocation texture, int textureWidth, int textureHeight, Button.OnPress onPress) {
        return new TextureButton(x, y, width, height, u, v, frameOffset, texture, textureWidth, textureHeight, onPress);
    }

    static int portraitX(int left, int slot) {
        return left + PORTRAIT_COLUMNS[slot % GRID_COLUMNS];
    }

    static int portraitY(int top, int slot) {
        return top + PORTRAIT_ROWS[slot / GRID_COLUMNS];
    }

    /** Below a grid slot's portrait. */
    static Button selectButton(int left, int top, int slot, Button.OnPress onPress) {
        int x = left + BUTTON_COLUMNS[slot % GRID_COLUMNS];
        int y = top + BUTTON_ROWS[slot / GRID_COLUMNS] + 44;
        return new GenericRaceButton(x, y, 50, 20, Component.translatable("gui.creraces.button.select"), onPress);
    }

    /** Draws a portrait, either a texture or an item, with the badge of its state. */
    static void drawPortrait(GuiGraphics graphics, ResourceLocation portrait, Race.RaceState state, int x, int y) {
        if (AbilityIconRenderer.isTexturePath(portrait)) {
            drawSquare(graphics, portrait, x, y);
        } else {
            drawSquare(graphics, EMPTY_SLOT, x, y);
            AbilityIconRenderer.render(graphics, portrait, x + ITEM_PORTRAIT_INSET, y + ITEM_PORTRAIT_INSET,
                    ITEM_PORTRAIT_SIZE);
        }
        ResourceLocation badge = stateBadge(state);
        if (badge != null) {
            // Items render at 150, the badge goes above
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            drawSquare(graphics, badge, x, y);
            graphics.pose().popPose();
        }
    }

    static void drawEmptySlot(GuiGraphics graphics, int x, int y) {
        drawSquare(graphics, EMPTY_SLOT, x, y);
    }

    /** Null if the mouse isn't over it. */
    @Nullable
    static Component stateTooltip(Race.RaceState state, int x, int y, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + PORTRAIT_SIZE && mouseY >= y && mouseY < y + PORTRAIT_SIZE;
        if (!hovered || stateBadge(state) == null) {
            return null;
        }
        return Component.translatable("gui.creraces.status." + state.name().toLowerCase(Locale.ROOT));
    }

    @Nullable
    private static ResourceLocation stateBadge(Race.RaceState state) {
        return switch (state) {
            case NEW -> BADGE_NEW;
            case EXPERIMENTAL -> BADGE_EXPERIMENTAL;
            case UNFINISHED -> BADGE_UNFINISHED;
            default -> null;
        };
    }

    private static void drawSquare(GuiGraphics graphics, ResourceLocation texture, int x, int y) {
        withBlending();
        graphics.blit(texture, x, y, 0, 0, PORTRAIT_SIZE, PORTRAIT_SIZE, PORTRAIT_SIZE, PORTRAIT_SIZE);
    }

    /** Text and items turn blending off, so call this before translucent art. */
    static void withBlending() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }
}
