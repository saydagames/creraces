package mc.sayda.creraces.client;

import mc.sayda.creraces.CreRaces;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The toast of creraces:message, with a yellow title, a white description and an item icon. If
 * either is longer than one line they are shown one after the other.
 */
@SuppressWarnings("null")
public class MessageToast implements Toast {
    private static final Identifier BACKGROUND = CreRaces.id("textures/screens/message_toast.png");
    private static final int TITLE_COLOR = 0xFFFF00;
    private static final int DESCRIPTION_COLOR = 0xFFFFFF;
    private static final int TEXT_X = 30;
    private static final int TEXT_WIDTH = 124;
    // Lines that fit
    private static final int MAX_LINES = 2;
    private static final long FADE_MS = 300;

    private final List<FormattedCharSequence> title;
    private final List<FormattedCharSequence> description;
    private final ItemStack icon;
    private final long shownMs;
    private Visibility wantedVisibility = Visibility.HIDE;

    public MessageToast(Component title, Component description, ItemStack icon, int durationTicks) {
        Font font = Minecraft.getInstance().font;
        this.title = font.split(title, TEXT_WIDTH);
        this.description = description.getString().isEmpty() ? List.of() : font.split(description, TEXT_WIDTH);
        this.icon = icon;
        this.shownMs = durationTicks * 50L;
    }

    @Override
    public Visibility getWantedVisibility() {
        return wantedVisibility;
    }

    @Override
    public void update(ToastManager manager, long fullyVisibleForMs) {
        wantedVisibility = fullyVisibleForMs >= shownMs * manager.getNotificationDisplayTimeMultiplier()
                ? Visibility.HIDE : Visibility.SHOW;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long timeShown) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, 0, 0, width(), height(), width(), height());
        if (!icon.isEmpty()) {
            graphics.fakeItem(icon, 8, 8);
        }

        if (description.isEmpty()) {
            drawLines(graphics, font, title, TITLE_COLOR, 0xFF);
        } else if (title.size() == 1 && description.size() == 1) {
            graphics.text(font, title.get(0), TEXT_X, 7, TITLE_COLOR | 0xFF000000, false);
            graphics.text(font, description.get(0), TEXT_X, 18, DESCRIPTION_COLOR | 0xFF000000, false);
        } else {
            long switchAt = shownMs / 3;
            int alpha = (int) (Mth.clamp(Math.abs(switchAt - timeShown) / (float) FADE_MS, 0, 1) * 255);
            if (timeShown < switchAt) {
                drawLines(graphics, font, title, TITLE_COLOR, alpha);
            } else {
                drawLines(graphics, font, description, DESCRIPTION_COLOR, alpha);
            }
        }
    }

    private void drawLines(GuiGraphicsExtractor graphics, Font font, List<FormattedCharSequence> lines, int color,
            int alpha) {
        int shown = Math.min(lines.size(), MAX_LINES);
        int y = height() / 2 - shown * font.lineHeight / 2;
        int argb = ARGB.color(alpha, color);
        for (int i = 0; i < shown; i++) {
            graphics.text(font, lines.get(i), TEXT_X, y, argb, false);
            y += font.lineHeight;
        }
    }
}
