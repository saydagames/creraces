package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;

/**
 * Asked before a player leaves the Automatic appearance: addons made for one appearance may not
 * suit the other. Drawn on the popup art over the screen that asked, which it returns to.
 */
@SuppressWarnings("null")
public class GStateWarningScreen extends Screen {
    private static final ResourceLocation POPUP = ResourceLocation.fromNamespaceAndPath("creraces", "textures/screens/popup.png");
    // The popup art's size, its dark text panel and its button strip, in pixels of popup.png.
    private static final int WIDTH = 240;
    private static final int HEIGHT = 100;
    private static final int TEXT_TOP = 8;
    private static final int TEXT_BOTTOM = 69;
    private static final int TEXT_WIDTH = 212;
    private static final int BUTTON_Y = 74;
    private static final int BUTTON_WIDTH = 110;
    private static final int BUTTON_HEIGHT = 20;
    /** Above the screen behind, which is drawn first. */
    private static final float Z_ABOVE = 400.0F;

    private final Screen parent;
    private final Runnable onAcknowledge;
    private MultiLineLabel message = MultiLineLabel.EMPTY;
    private int leftPos;
    private int topPos;

    public GStateWarningScreen(Screen parent, Runnable onAcknowledge) {
        super(Component.translatable("gui.creraces.gstate_warning.title"));
        this.parent = parent;
        this.onAcknowledge = onAcknowledge;
    }

    @Override
    protected void init() {
        // The screen behind is drawn too, so it follows a resize as well.
        this.parent.init(this.minecraft, this.width, this.height);
        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = (this.height - HEIGHT) / 2;
        this.message = MultiLineLabel.create(this.font, Component.translatable("gui.creraces.gstate_warning.message"),
                TEXT_WIDTH);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.gstate_warning.acknowledge"), b -> {
            this.onAcknowledge.run();
            this.onClose();
        }).bounds(this.leftPos + 7, this.topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.gstate_warning.go_back"),
                b -> this.onClose())
                .bounds(this.leftPos + WIDTH - 7 - BUTTON_WIDTH, this.topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The screen behind, without hover effects, then everything here on top of it.
        this.parent.render(graphics, -1, -1, partialTick);
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, Z_ABOVE);
        graphics.fill(0, 0, this.width, this.height, 0x80000000);

        RenderSystem.enableBlend();
        graphics.blit(POPUP, this.leftPos, this.topPos, 0, 0, WIDTH, HEIGHT, 256, 256);
        RenderSystem.disableBlend();

        int textHeight = this.message.getLineCount() * this.font.lineHeight;
        int textY = this.topPos + TEXT_TOP + (TEXT_BOTTOM - TEXT_TOP - textHeight) / 2;
        this.message.renderCentered(graphics, this.leftPos + WIDTH / 2, textY);

        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    // Drawn in render() instead, after the screen behind, so nothing blurs over the popup.
    @Override
    public void renderBackground(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
