package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.world.inventory.RunicPillarMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Classic's Runic Pillar screen. */
@SuppressWarnings("null")
public class RunicPillarScreen extends AbstractContainerScreen<RunicPillarMenu> {
    private static final ResourceLocation TEXTURE = CreRaces.id("textures/screens/runic_pillar_gui.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 120;

    public RunicPillarScreen(RunicPillarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x3C3C3C, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Also draws the background since 1.21
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
