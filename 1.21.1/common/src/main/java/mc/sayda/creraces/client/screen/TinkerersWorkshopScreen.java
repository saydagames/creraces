package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.entity.TinkerersWorkshopBlockEntity;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.world.inventory.TinkerersWorkshopMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Tinkerer's Workshop screen, with the input and fuel on the left, a progress arrow, and the
 * salvaged parts on the right.
 */
@SuppressWarnings("null")
public class TinkerersWorkshopScreen extends AbstractContainerScreen<TinkerersWorkshopMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = TinkerersWorkshopMenu.INVENTORY_Y + 58 + 18 + 7;
    // In line with the grid's middle row
    private static final int ARROW_X = 72;
    private static final int ARROW_Y = TinkerersWorkshopMenu.OUTPUT_Y + 18;
    private static final int ARROW_WIDTH = 24;
    private static final int ARROW_HEIGHT = 16;
    private static final int STATUS_Y = TinkerersWorkshopMenu.FUEL_Y + 22;
    private static final int PROBLEM_COLOR = 0xB3261E;
    // Fades the bottle shown in an empty fuel slot
    private static final int GHOST_WASH = 0xA08B8B8B;

    private final ItemStack arcaneGhost = new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get());
    private final ItemStack voidGhost = new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.VOID).get());

    public TinkerersWorkshopScreen(TinkerersWorkshopMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        inventoryLabelY = TinkerersWorkshopMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        TinkerersWorkshopBlockEntity.Status status = menu.status();
        if (status == TinkerersWorkshopBlockEntity.Status.IDLE
                || status == TinkerersWorkshopBlockEntity.Status.WORKING) {
            return;
        }
        Component line = Component.translatable(status.translationKey(), menu.needed());
        graphics.drawString(font, line, (WIDTH - font.width(line)) / 2, STATUS_Y, PROBLEM_COLOR, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
        GuiParts.progress(graphics, leftPos + ARROW_X, topPos + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, menu.progress());
        ghost(graphics, TinkerersWorkshopBlockEntity.ARCANE_SLOT, arcaneGhost);
        ghost(graphics, TinkerersWorkshopBlockEntity.VOID_SLOT, voidGhost);
    }

    private void ghost(GuiGraphics graphics, int index, ItemStack bottle) {
        Slot slot = menu.slots.get(index);
        if (!slot.hasItem()) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.renderFakeItem(bottle, x, y);
            graphics.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, GHOST_WASH);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Also draws the background since 1.21
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        // Name the bottle that goes in an empty fuel slot
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()
                && (hoveredSlot.index == TinkerersWorkshopBlockEntity.ARCANE_SLOT
                        || hoveredSlot.index == TinkerersWorkshopBlockEntity.VOID_SLOT)) {
            String fuel = hoveredSlot.index == TinkerersWorkshopBlockEntity.ARCANE_SLOT ? "arcane" : "void";
            graphics.renderTooltip(font, Component.translatable("gui.creraces.tinkerers_workshop." + fuel),
                    mouseX, mouseY);
        }
    }
}
