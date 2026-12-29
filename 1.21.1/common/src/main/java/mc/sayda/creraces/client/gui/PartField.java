package mc.sayda.creraces.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

/** A text box that uses the GUI parts. Turns off the vanilla border and pads the text instead. */
public class PartField extends EditBox {
    private static final int PADDING = 4;

    public PartField(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        setBordered(false);
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        GuiParts.draw(graphics, isFocused() ? GuiParts.FIELD_FOCUSED : GuiParts.FIELD, getX(), getY(), width, height);
        int textTop = (height - 8) / 2;
        graphics.pose().pushPose();
        graphics.pose().translate(PADDING, textTop, 0);
        super.renderWidget(graphics, mouseX - PADDING, mouseY - textTop, partialTick);
        graphics.pose().popPose();
    }

    @Override
    public int getInnerWidth() {
        return width - 2 * PADDING;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        super.onClick(mouseX - PADDING, mouseY);
    }
}
