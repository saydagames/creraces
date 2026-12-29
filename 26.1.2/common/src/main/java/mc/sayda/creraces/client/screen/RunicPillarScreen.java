package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.world.inventory.RunicPillarMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/** Classic's Runic Pillar screen. */
@SuppressWarnings("null")
public class RunicPillarScreen extends AbstractContainerScreen<RunicPillarMenu> {
    private static final Identifier TEXTURE = CreRaces.id("textures/screens/runic_pillar_gui.png");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 120;

    public RunicPillarScreen(RunicPillarMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFF3C3C3C, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
    }
}
