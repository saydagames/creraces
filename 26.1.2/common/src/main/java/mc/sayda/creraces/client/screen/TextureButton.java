package mc.sayda.creraces.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;

/**
 * A button with its normal, hovered and disabled frames in one texture, {@code hoverVOffset} pixels
 * apart. Vanilla's ImageButton only takes GUI sprites.
 */
public class TextureButton extends Button {

    private final Identifier texture;
    private final int u;
    private final int v;
    private final int hoverVOffset;
    private final int textureWidth;
    private final int textureHeight;

    public TextureButton(int x, int y, int width, int height, int u, int v, int hoverVOffset,
            Identifier texture, int textureWidth, int textureHeight, OnPress onPress) {
        this(x, y, width, height, u, v, hoverVOffset, texture, textureWidth, textureHeight, onPress,
                CommonComponents.EMPTY);
    }

    public TextureButton(int x, int y, int width, int height, int u, int v, int hoverVOffset,
            Identifier texture, int textureWidth, int textureHeight, OnPress onPress,
            Component message) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.texture = texture;
        this.u = u;
        this.v = v;
        this.hoverVOffset = hoverVOffset;
        this.textureWidth = textureWidth;
        this.textureHeight = textureHeight;
    }

    @Override
    protected void extractContents(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int drawV = this.v;
        if (!this.isActive()) {
            drawV += this.hoverVOffset * 2;
        } else if (this.isHoveredOrFocused()) {
            drawV += this.hoverVOffset;
        }

        graphics.blit(RenderPipelines.GUI_TEXTURED, this.texture, this.getX(), this.getY(), this.u, drawV,
                this.width, this.height, this.textureWidth, this.textureHeight);
    }
}
