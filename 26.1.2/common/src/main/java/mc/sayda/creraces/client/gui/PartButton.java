package mc.sayda.creraces.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A button that uses the GUI parts. */
@SuppressWarnings("null")
public class PartButton extends Button {
    public PartButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        String part = !active ? GuiParts.BUTTON_DISABLED : isHoveredOrFocused() ? GuiParts.BUTTON_HOVER
                : GuiParts.BUTTON;
        GuiParts.draw(graphics, part, getX(), getY(), width, height);
        extractDefaultLabel(graphics.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE));
    }
}
