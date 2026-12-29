package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.block.entity.LevitationStoneBlockEntity;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.world.inventory.LevitationStoneMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("null")
public class LevitationStoneScreen extends AbstractContainerScreen<LevitationStoneMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = LevitationStoneMenu.INVENTORY_Y + 58 + 18 + 7;
    private static final int HEIGHT_ROW_Y = 50;
    private static final int STEP_BUTTON_WIDTH = 20;
    private static final int INFO_Y = 76;
    private static final int INFO_LINES = 3;
    private static final int LABEL_COLOR = 0x404040;
    private static final int PROBLEM_COLOR = 0xB3261E;

    public LevitationStoneScreen(LevitationStoneMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        inventoryLabelY = LevitationStoneMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(new PartButton(leftPos + 8, topPos + HEIGHT_ROW_Y, STEP_BUTTON_WIDTH, 18,
                Component.literal("-"), b -> press(LevitationStoneMenu.LOWER_BUTTON)));
        addRenderableWidget(new PartButton(leftPos + WIDTH - 8 - STEP_BUTTON_WIDTH, topPos + HEIGHT_ROW_Y,
                STEP_BUTTON_WIDTH, 18, Component.literal("+"), b -> press(LevitationStoneMenu.RAISE_BUTTON)));
    }

    /** Clicks a menu button on the server. */
    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("gui.creraces.levitation_stone.arcane"),
                LevitationStoneMenu.ARCANE_X + 22, LevitationStoneMenu.SLOTS_Y + 4, LABEL_COLOR, false);
        graphics.drawString(font, Component.translatable("gui.creraces.levitation_stone.air"),
                LevitationStoneMenu.AIR_X + 22, LevitationStoneMenu.SLOTS_Y + 4, LABEL_COLOR, false);

        Component height = Component.translatable("gui.creraces.levitation_stone.height", menu.height());
        graphics.drawString(font, height, (WIDTH - font.width(height)) / 2, HEIGHT_ROW_Y + 5, LABEL_COLOR, false);

        Component reach = menu.reach() < menu.height()
                ? Component.translatable("gui.creraces.levitation_stone.cut_short", menu.reach())
                : Component.translatable("gui.creraces.levitation_stone.reach", menu.reach());
        // The reach, then in red what is missing
        List<FormattedCharSequence> lines = new ArrayList<>(font.split(reach, WIDTH - 16));
        int reachLines = lines.size();
        if (menu.switchedOff()) {
            lines.addAll(font.split(Component.translatable("gui.creraces.levitation_stone.powered"), WIDTH - 16));
        }
        if (!menu.fuelled()) {
            lines.addAll(font.split(Component.translatable("gui.creraces.levitation_stone.no_fuel"), WIDTH - 16));
        }
        for (int i = 0; i < Math.min(INFO_LINES, lines.size()); i++) {
            int color = i < reachLines ? LABEL_COLOR : PROBLEM_COLOR;
            graphics.drawString(font, lines.get(i), 8, INFO_Y + i * (font.lineHeight + 1), color, false);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
        fuelBar(graphics, LevitationStoneBlockEntity.ARCANE_SLOT, LevitationStoneMenu.ARCANE_X);
        fuelBar(graphics, LevitationStoneBlockEntity.AIR_SLOT, LevitationStoneMenu.AIR_X);
        GuiParts.draw(graphics, GuiParts.DIVIDER, leftPos + 8, topPos + HEIGHT_ROW_Y - 6, WIDTH - 16, 2);
    }

    /** What is left of the bottle's current use. */
    private void fuelBar(GuiGraphics graphics, int slot, int slotX) {
        GuiParts.bar(graphics, leftPos + slotX - 1, topPos + LevitationStoneMenu.SLOTS_Y + 18, 18, 4,
                menu.chargeLeft(slot));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Also draws the background since 1.21
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
