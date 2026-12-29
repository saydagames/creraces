package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.block.entity.SpellStoneBlockEntity.Status;
import mc.sayda.creraces.block.entity.SpellStoneBlockEntity.Trigger;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.world.inventory.SpellStoneMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** A Spell Stone's settings: its page and fuel, what triggers it and who may use it. */
@SuppressWarnings("null")
public class SpellStoneScreen extends AbstractContainerScreen<SpellStoneMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = SpellStoneMenu.INVENTORY_Y + 58 + 18 + 7;
    private static final int TEXT_X = 30;
    private static final int STATUS_Y = 42;
    private static final int STATUS_LINES = 2;
    private static final int BUTTONS_Y = 68;
    private static final int BUTTON_WIDTH = 78;
    private static final int BUTTON_HEIGHT = 18;
    private static final int ROW = 22;
    private static final int LABEL_COLOR = 0x404040;
    private static final int READY_COLOR = 0x2E7D32;
    private static final int PROBLEM_COLOR = 0xB3261E;

    private final Map<Trigger, Button> triggerButtons = new EnumMap<>(Trigger.class);
    private Button accessButton;

    public SpellStoneScreen(SpellStoneMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        inventoryLabelY = SpellStoneMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        triggerButtons.clear();
        Trigger[] triggers = Trigger.values();
        for (int i = 0; i < triggers.length; i++) {
            Trigger trigger = triggers[i];
            int x = leftPos + 8 + (i % 2) * (BUTTON_WIDTH + 4);
            int y = topPos + BUTTONS_Y + (i / 2) * ROW;
            triggerButtons.put(trigger, addRenderableWidget(new PartButton(x, y, BUTTON_WIDTH, BUTTON_HEIGHT,
                    triggerLabel(trigger), b -> press(trigger.ordinal()))));
        }
        int accessY = topPos + BUTTONS_Y + (triggers.length + 1) / 2 * ROW;
        accessButton = addRenderableWidget(new PartButton(leftPos + 8, accessY, 2 * BUTTON_WIDTH + 4, BUTTON_HEIGHT,
                accessLabel(), b -> press(SpellStoneMenu.ACCESS_BUTTON)));
    }

    /** Clicks a menu button on the server. The labels update with the next sync. */
    private void press(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        triggerButtons.forEach((trigger, button) -> button.setMessage(triggerLabel(trigger)));
        accessButton.setMessage(accessLabel());
    }

    private Component triggerLabel(Trigger trigger) {
        String state = menu.isOn(trigger) ? "gui.creraces.spell_stone.on" : "gui.creraces.spell_stone.off";
        return Component.translatable("gui.creraces.spell_stone.switch", Component.translatable(trigger.key()),
                Component.translatable(state));
    }

    private Component accessLabel() {
        return Component.translatable("gui.creraces.spell_stone.used_by", Component.translatable(menu.access().key()));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        ItemStack page = menu.page();
        Component spell = page.isEmpty() ? Component.translatable("gui.creraces.spell_stone.no_spell")
                : page.getHoverName();
        graphics.drawString(font, font.plainSubstrByWidth(spell.getString(), SpellStoneMenu.FUEL_X - TEXT_X - 6),
                TEXT_X, SpellStoneMenu.SLOTS_Y + 4, LABEL_COLOR, false);

        Status status = menu.status();
        int color = status == Status.READY ? READY_COLOR : PROBLEM_COLOR;
        List<FormattedCharSequence> lines = font.split(Component.translatable(status.key(), menu.usesPerCast()),
                WIDTH - 16);
        for (int i = 0; i < Math.min(STATUS_LINES, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), 8, STATUS_Y + i * (font.lineHeight + 1), color, false);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
        GuiParts.draw(graphics, GuiParts.DIVIDER, leftPos + 8, topPos + BUTTONS_Y - 6, WIDTH - 16, 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Also draws the background since 1.21
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
