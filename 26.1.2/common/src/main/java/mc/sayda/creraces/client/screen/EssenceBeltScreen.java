package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.world.inventory.EssenceBeltMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class EssenceBeltScreen extends AbstractContainerScreen<EssenceBeltMenu> {

    private static final Identifier BG =
            Identifier.fromNamespaceAndPath("creraces", "textures/screens/essence_belt.png");

    private static final int X_SIZE = 176;
    private static final int Y_SIZE = 133;

    public EssenceBeltScreen(EssenceBeltMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, X_SIZE, Y_SIZE);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BG, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }
}
