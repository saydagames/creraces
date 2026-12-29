package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.world.inventory.RaceInventoryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** A race inventory with any number of rows. */
public class RaceInventoryScreen extends AbstractContainerScreen<RaceInventoryMenu> {

    public RaceInventoryScreen(RaceInventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        int inventoryTop = RaceInventoryMenu.inventoryTop(menu.rows());
        this.imageWidth = 176;
        // Three rows, the hotbar and the panel's edge
        this.imageHeight = inventoryTop + 3 * 18 + 4 + 18 + 7;
        this.inventoryLabelY = inventoryTop - 11;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Also draws the background since 1.21
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
