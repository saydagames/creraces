package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.ScreenOverlayTrait;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.ARGB;

/** Draws the player's creraces:screen_overlay traits below our HUD. */
public final class ScreenOverlays {
    private ScreenOverlays() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui) {
            return;
        }
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (!(trait instanceof ScreenOverlayTrait overlay) || !overlay.holds(player)) {
                continue;
            }
            float strength = overlay.strength(player);
            if (strength <= 0) {
                continue;
            }
            int color = ARGB.color(strength, overlay.color());
            if (overlay.texture() == null) {
                graphics.fill(0, 0, width, height, color);
                continue;
            }
            graphics.blit(RenderPipelines.GUI_TEXTURED, overlay.texture(), 0, 0, 0, 0, width, height, width, height,
                    color);
        }
    }
}
