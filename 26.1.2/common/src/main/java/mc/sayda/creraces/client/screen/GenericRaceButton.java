package mc.sayda.creraces.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;

/** The race menu's button texture with a label. */
public class GenericRaceButton extends TextureButton {
    private static final Identifier BUTTON_TEX = Identifier.fromNamespaceAndPath("creraces",
            "textures/screens/atlas/button.png");
    private final Component label;

    public GenericRaceButton(int x, int y, int width, int height, Component label, OnPress onPress) {
        super(x, y, width, height, 0, 0, height, BUTTON_TEX, width, height * 3, onPress);
        this.label = label;
    }

    @Override
    protected void extractContents(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractContents(graphics, mouseX, mouseY, partialTick);

        Minecraft mc = Minecraft.getInstance();
        int color = this.active ? (this.isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFE0E0E0) : 0xFFA0A0A0;
        graphics.centeredText(mc.font, this.label, this.getX() + this.width / 2,
                this.getY() + (this.height - 8) / 2, color);
    }
}
