package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartField;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** A searchable list of ids for the spell composer. */
@SuppressWarnings("null")
final class RegistryPicker {
    static final int WIDTH = 170;
    private static final int ROWS = 9;
    private static final int ROW_HEIGHT = 11;
    private static final int PADDING = 5;
    private static final int SEARCH_HEIGHT = 16;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int TEXT = 0xFFFFFF;
    private static final int HOVER = 0x50FFFFFF;

    record Option(ResourceLocation id, Component name) {
    }

    private final Font font;
    private final List<Option> options;
    private final Consumer<ResourceLocation> onPick;
    private final PartField search;
    private final int x;
    private final int y;
    private List<Option> shown;
    private int scroll;
    private boolean draggingThumb;

    RegistryPicker(Font font, List<Option> options, int x, int y, Consumer<ResourceLocation> onPick) {
        this.font = font;
        this.options = options;
        this.onPick = onPick;
        this.x = x;
        this.y = y;
        this.search = new PartField(font, x + PADDING, y + PADDING, WIDTH - 2 * PADDING, SEARCH_HEIGHT,
                Component.translatable("gui.creraces.composer.search"));
        this.search.setResponder(text -> filter());
        this.shown = options;
    }

    PartField searchBox() {
        return search;
    }

    int height() {
        return listTop() - y + ROWS * ROW_HEIGHT + 2 + PADDING;
    }

    private int listTop() {
        return y + PADDING + SEARCH_HEIGHT + 4;
    }

    private static int listHeight() {
        return ROWS * ROW_HEIGHT + 2;
    }

    private static int listWidth() {
        return WIDTH - 2 * PADDING - SCROLLBAR_WIDTH - 2;
    }

    private int barX() {
        return x + WIDTH - PADDING - SCROLLBAR_WIDTH;
    }

    /** How far the list can scroll. */
    private int hiddenRows() {
        return Math.max(0, shown.size() - ROWS);
    }

    private int thumbHeight() {
        return hiddenRows() == 0 ? listHeight() : Math.max(8, listHeight() * ROWS / shown.size());
    }

    private void filter() {
        String query = search.getValue().toLowerCase(Locale.ROOT).strip();
        List<Option> matches = new ArrayList<>();
        for (Option option : options) {
            if (query.isEmpty() || option.id().toString().contains(query)
                    || option.name().getString().toLowerCase(Locale.ROOT).contains(query)) {
                matches.add(option);
            }
        }
        shown = matches;
        scroll = 0;
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.PANEL, x, y, WIDTH, height());
        int top = listTop();
        int listWidth = listWidth();
        int listHeight = listHeight();
        GuiParts.draw(graphics, GuiParts.INSET, x + PADDING, top, listWidth, listHeight);
        for (int row = 0; row < ROWS && scroll + row < shown.size(); row++) {
            Option option = shown.get(scroll + row);
            int rowY = top + 1 + row * ROW_HEIGHT;
            boolean hovered = mouseX >= x + PADDING && mouseX < x + PADDING + listWidth && mouseY >= rowY
                    && mouseY < rowY + ROW_HEIGHT;
            if (hovered) {
                graphics.fill(x + PADDING + 1, rowY, x + PADDING + listWidth - 1, rowY + ROW_HEIGHT, HOVER);
            }
            String label = font.plainSubstrByWidth(option.name().getString(), listWidth - 6);
            graphics.drawString(font, label, x + PADDING + 3, rowY + 2, TEXT, true);
        }
        if (shown.isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.creraces.composer.no_matches")
                    .withStyle(ChatFormatting.GRAY), x + PADDING + 3, top + 3, TEXT, false);
        }

        GuiParts.draw(graphics, GuiParts.SCROLLBAR, barX(), top, SCROLLBAR_WIDTH, listHeight);
        int hidden = hiddenRows();
        int thumbY = hidden == 0 ? top : top + (listHeight - thumbHeight()) * scroll / hidden;
        GuiParts.draw(graphics, GuiParts.SCROLL_THUMB, barX(), thumbY, SCROLLBAR_WIDTH, thumbHeight());
    }

    /** Returns whether the click was on the picker. */
    boolean mouseClicked(double mouseX, double mouseY) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        int top = listTop() + 1;
        if (mouseX >= barX() && mouseY >= listTop() && mouseY < listTop() + listHeight()) {
            draggingThumb = true;
            scrollTo(mouseY);
            return true;
        }
        int row = (int) ((mouseY - top) / ROW_HEIGHT);
        boolean inList = mouseX >= x + PADDING && mouseX < x + PADDING + listWidth() && mouseY >= top;
        if (inList && row >= 0 && row < ROWS && scroll + row < shown.size()) {
            onPick.accept(shown.get(scroll + row).id());
        }
        return true;
    }

    /** Returns whether the scrollbar is being dragged. */
    boolean mouseDragged(double mouseY) {
        if (draggingThumb) {
            scrollTo(mouseY);
        }
        return draggingThumb;
    }

    void mouseReleased() {
        draggingThumb = false;
    }

    /** Centres the thumb on the mouse. */
    private void scrollTo(double mouseY) {
        int hidden = hiddenRows();
        int travel = listHeight() - thumbHeight();
        if (hidden == 0 || travel <= 0) {
            return;
        }
        double along = (mouseY - listTop() - thumbHeight() / 2.0) / travel;
        scroll = (int) Math.round(Math.max(0, Math.min(1, along)) * hidden);
    }

    boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (!contains(mouseX, mouseY)) {
            return false;
        }
        scroll = Math.max(0, Math.min(hiddenRows(), scroll - (int) Math.signum(amount)));
        return true;
    }

    boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + WIDTH && mouseY >= y && mouseY < y + height();
    }
}
