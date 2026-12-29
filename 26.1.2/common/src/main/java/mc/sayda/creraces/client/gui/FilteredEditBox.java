package mc.sayda.creraces.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.function.Predicate;

/** A text box that restores the old text if the new one fails the filter. The responder is called for both. */
public class FilteredEditBox extends EditBox {
    private Predicate<String> filter = text -> true;

    public FilteredEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
    }

    public void setFilter(Predicate<String> filter) {
        this.filter = filter;
    }

    @Override
    public void insertText(String input) {
        String before = getValue();
        int cursor = getCursorPosition();
        super.insertText(input);
        if (!filter.test(getValue())) {
            setValue(before);
            moveCursorTo(cursor, false);
        }
    }
}
