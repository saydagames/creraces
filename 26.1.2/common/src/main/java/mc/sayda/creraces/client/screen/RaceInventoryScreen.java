package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.world.inventory.RaceInventoryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** A race inventory with any number of rows. */
public class RaceInventoryScreen extends AbstractContainerScreen<RaceInventoryMenu> {

    public RaceInventoryScreen(RaceInventoryMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, panelHeight(menu.rows()));
        this.inventoryLabelY = RaceInventoryMenu.inventoryTop(menu.rows()) - 11;
    }

    /** The race's rows, three rows, the hotbar and the panel's edge. */
    private static int panelHeight(int rows) {
        return RaceInventoryMenu.inventoryTop(rows) + 3 * 18 + 4 + 18 + 7;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
    }
}
