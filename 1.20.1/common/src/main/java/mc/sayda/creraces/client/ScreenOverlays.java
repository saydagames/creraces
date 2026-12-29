package mc.sayda.creraces.client;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.ScreenOverlayTrait;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

/** Draws the player's creraces:screen_overlay traits below our HUD. */
public final class ScreenOverlays {
    private ScreenOverlays() {
    }

    public static void render(GuiGraphics graphics) {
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
            int color = overlay.color();
            if (overlay.texture() == null) {
                graphics.fill(0, 0, width, height, Math.round(strength * 255) << 24 | color);
                continue;
            }
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor((color >> 16 & 0xFF) / 255f, (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f,
                    strength);
            graphics.blit(overlay.texture(), 0, 0, 0, 0, width, height, width, height);
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }
}
