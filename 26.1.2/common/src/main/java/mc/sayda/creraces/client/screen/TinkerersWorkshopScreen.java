package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.entity.TinkerersWorkshopBlockEntity;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.world.inventory.TinkerersWorkshopMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
    private static final int PROBLEM_COLOR = 0xFFB3261E;
    // Fades the bottle shown in an empty fuel slot
    private static final int GHOST_WASH = 0xA08B8B8B;

    private final ItemStack arcaneGhost = new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get());
    private final ItemStack voidGhost = new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.VOID).get());

    public TinkerersWorkshopScreen(TinkerersWorkshopMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, WIDTH, HEIGHT);
        inventoryLabelY = TinkerersWorkshopMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        TinkerersWorkshopBlockEntity.Status status = menu.status();
        if (status == TinkerersWorkshopBlockEntity.Status.IDLE
                || status == TinkerersWorkshopBlockEntity.Status.WORKING) {
            return;
        }
        Component line = Component.translatable(status.translationKey(), menu.needed());
        graphics.text(font, line, (WIDTH - font.width(line)) / 2, STATUS_Y, PROBLEM_COLOR, false);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
        GuiParts.progress(graphics, leftPos + ARROW_X, topPos + ARROW_Y, ARROW_WIDTH, ARROW_HEIGHT, menu.progress());
        ghost(graphics, TinkerersWorkshopBlockEntity.ARCANE_SLOT, arcaneGhost);
        ghost(graphics, TinkerersWorkshopBlockEntity.VOID_SLOT, voidGhost);
    }

    private void ghost(GuiGraphicsExtractor graphics, int index, ItemStack bottle) {
        Slot slot = menu.slots.get(index);
        if (!slot.hasItem()) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.fakeItem(bottle, x, y);
            graphics.fill(x, y, x + 16, y + 16, GHOST_WASH);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        // Name the bottle that goes in an empty fuel slot
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()
                && (hoveredSlot.index == TinkerersWorkshopBlockEntity.ARCANE_SLOT
                        || hoveredSlot.index == TinkerersWorkshopBlockEntity.VOID_SLOT)) {
            String fuel = hoveredSlot.index == TinkerersWorkshopBlockEntity.ARCANE_SLOT ? "arcane" : "void";
            graphics.setTooltipForNextFrame(font, Component.translatable("gui.creraces.tinkerers_workshop." + fuel),
                    mouseX, mouseY);
        }
    }
}
