package mc.sayda.creraces.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** A button that uses the GUI parts. */
@SuppressWarnings("null")
public class PartButton extends Button {
    private static final int TEXT = 0xFFFFFF;
    private static final int TEXT_DISABLED = 0xA0A0A0;

    public PartButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        String part = !active ? GuiParts.BUTTON_DISABLED : isHoveredOrFocused() ? GuiParts.BUTTON_HOVER
                : GuiParts.BUTTON;
        GuiParts.draw(graphics, part, getX(), getY(), width, height);
        int color = active ? TEXT : TEXT_DISABLED;
        renderString(graphics, Minecraft.getInstance().font, color | Mth.ceil(alpha * 255.0F) << 24);
    }
}
