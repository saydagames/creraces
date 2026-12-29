package mc.sayda.creraces.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A text box that uses the GUI parts. Turns off the vanilla border and pads the text instead. */
public class PartField extends FilteredEditBox {
    private static final int PADDING = 4;

    public PartField(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        setBordered(false);
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        GuiParts.draw(graphics, isFocused() ? GuiParts.FIELD_FOCUSED : GuiParts.FIELD, getX(), getY(), width, height);
        int textTop = (height - 8) / 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate(PADDING, textTop);
        super.extractWidgetRenderState(graphics, mouseX - PADDING, mouseY - textTop, partialTick);
        graphics.pose().popMatrix();
    }

    @Override
    public int getInnerWidth() {
        return width - 2 * PADDING;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        super.onClick(shiftedIn(event), doubleClick);
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        super.onDrag(shiftedIn(event), dragX, dragY);
    }

    /** Moves the mouse by the padding, for the vanilla text box. */
    private static MouseButtonEvent shiftedIn(MouseButtonEvent event) {
        return new MouseButtonEvent(event.x() - PADDING, event.y(), event.buttonInfo());
    }
}
