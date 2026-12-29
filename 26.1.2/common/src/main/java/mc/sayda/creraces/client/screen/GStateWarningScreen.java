package mc.sayda.creraces.client.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;

/** Asks before the player leaves the Automatic appearance, since addons may not suit the other one. */
@SuppressWarnings("null")
public class GStateWarningScreen extends Screen {
    private static final Identifier POPUP = Identifier.fromNamespaceAndPath("creraces", "textures/screens/popup.png");
    // In pixels of popup.png
    private static final int WIDTH = 240;
    private static final int HEIGHT = 100;
    private static final int TEXT_TOP = 8;
    private static final int TEXT_BOTTOM = 69;
    private static final int TEXT_WIDTH = 212;
    private static final int BUTTON_Y = 74;
    private static final int BUTTON_WIDTH = 110;
    private static final int BUTTON_HEIGHT = 20;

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
        // Resize the screen behind as well
        this.parent.init(this.width, this.height);
        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = (this.height - HEIGHT) / 2;
        this.message = MultiLineLabel.create(this.font, Component.translatable("gui.creraces.gstate_warning.message"),
                TEXT_WIDTH);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.gstate_warning.acknowledge"),
                b -> {
            this.onAcknowledge.run();
            this.onClose();
        }).bounds(this.leftPos + 7, this.topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.gstate_warning.go_back"),
                b -> this.onClose())
                .bounds(this.leftPos + WIDTH - 7 - BUTTON_WIDTH, this.topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
    }

    @Override
    public void extractBackground(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Without hover effects
        this.parent.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.nextStratum();
        this.parent.extractRenderState(graphics, -1, -1, partialTick);
        graphics.nextStratum();
        graphics.fill(0, 0, this.width, this.height, 0x80000000);
        graphics.blit(RenderPipelines.GUI_TEXTURED, POPUP, this.leftPos, this.topPos, 0, 0, WIDTH, HEIGHT, 256, 256);
    }

    @Override
    public void extractRenderState(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int textHeight = this.message.getLineCount() * this.font.lineHeight;
        int textY = this.topPos + TEXT_TOP + (TEXT_BOTTOM - TEXT_TOP - textHeight) / 2;
        this.message.visitLines(TextAlignment.CENTER, this.leftPos + WIDTH / 2, textY, this.font.lineHeight,
                graphics.textRenderer());
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
