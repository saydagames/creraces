package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.network.BoundaryHandler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Asks whether to follow the player who offered an Omamori. Closing it without an answer lets the
 * offer run out. Laid out like GStateWarningScreen.
 */
@SuppressWarnings("null")
public class FollowOfferScreen extends Screen {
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

    /** The screen that was open, null in game. */
    @Nullable
    private final Screen parent;
    private final UUID owner;
    private final String ownerName;
    private final String followingName;
    private MultiLineLabel message = MultiLineLabel.EMPTY;
    private int leftPos;
    private int topPos;

    public FollowOfferScreen(@Nullable Screen parent, UUID owner, String ownerName, String followingName) {
        super(Component.translatable("gui.creraces.follow_offer.title"));
        this.parent = parent;
        this.owner = owner;
        this.ownerName = ownerName;
        this.followingName = followingName;
    }

    @Nullable
    public Screen parent() {
        return this.parent;
    }

    @Override
    protected void init() {
        if (this.parent != null) {
            this.parent.init(this.width, this.height);
        }
        this.leftPos = (this.width - WIDTH) / 2;
        this.topPos = (this.height - HEIGHT) / 2;
        Component text = this.followingName.isEmpty()
                ? Component.translatable("gui.creraces.follow_offer.message", this.ownerName)
                : Component.translatable("gui.creraces.follow_offer.message_switch", this.ownerName,
                        this.followingName);
        this.message = MultiLineLabel.create(this.font, text, TEXT_WIDTH);

        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.follow_offer.follow"),
                b -> answer(true))
                .bounds(this.leftPos + 7, this.topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.follow_offer.decline"),
                b -> answer(false))
                .bounds(this.leftPos + WIDTH - 7 - BUTTON_WIDTH, this.topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT)
                .build());
    }

    private void answer(boolean accepted) {
        BoundaryHandler.sendFollowAnswer(this.owner, accepted);
        this.onClose();
    }

    @Override
    public void extractBackground(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.parent != null) {
            // Without hover effects
            this.parent.extractBackground(graphics, mouseX, mouseY, partialTick);
            graphics.nextStratum();
            this.parent.extractRenderState(graphics, -1, -1, partialTick);
            graphics.nextStratum();
        }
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
