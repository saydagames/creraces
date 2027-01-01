package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.network.BoundaryHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineLabel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Asks whether to follow the player who offered an Omamori. Closing it without an answer lets the
 * offer run out. Laid out like GStateWarningScreen.
 */
@SuppressWarnings("null")
public class FollowOfferScreen extends Screen {
    private static final ResourceLocation POPUP = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/popup.png");
    // In pixels of popup.png
    private static final int WIDTH = 240;
    private static final int HEIGHT = 100;
    private static final int TEXT_TOP = 8;
    private static final int TEXT_BOTTOM = 69;
    private static final int TEXT_WIDTH = 212;
    private static final int BUTTON_Y = 74;
    private static final int BUTTON_WIDTH = 110;
    private static final int BUTTON_HEIGHT = 20;
    private static final float Z_ABOVE = 400.0F;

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
            this.parent.init(this.minecraft, this.width, this.height);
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
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Without hover effects
        if (this.parent != null) {
            this.parent.render(graphics, -1, -1, partialTick);
        }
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

    // Drawn in render(), or it would blur the popup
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
