package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.world.inventory.RunicAltarMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Classic's Runic Altar screen. */
@SuppressWarnings("null")
public class RunicAltarScreen extends AbstractContainerScreen<RunicAltarMenu> {
    private static final Identifier TEXTURE = CreRaces.id("textures/screens/runic_altar_gui.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 230;

    public RunicAltarScreen(RunicAltarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFF404040, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        // Explain why there is no result
        Slot result = menu.getSlot(RunicAltarMenu.RESULT_SLOT);
        if (!menu.isActive() && !result.hasItem() && isHovering(result.x, result.y, 16, 16, mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("gui.creraces.runic_altar.needs_pillars"),
                    mouseX, mouseY);
        }
    }
}
