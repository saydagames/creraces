package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.RunicRitual;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.world.inventory.RunicControlPanelMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Shows the ritual, its fuel slots and what is still missing. Slots that hold it up are red. */
@SuppressWarnings("null")
public class RunicControlPanelScreen extends AbstractContainerScreen<RunicControlPanelMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = RunicControlPanelMenu.INVENTORY_Y + 58 + 18 + 7;
    private static final int STATUS_X = 7;
    private static final int STATUS_Y = 17;
    private static final int STATUS_WIDTH = WIDTH - 2 * STATUS_X;
    private static final int STATUS_HEIGHT = 48;
    private static final int TEXT_X = STATUS_X + 5;
    private static final int TEXT_WIDTH = STATUS_WIDTH - 10;
    private static final int STATUS_LINES = 4;
    private static final int BEGIN_WIDTH = 60;
    private static final int TEXT_COLOR = 0x404040;
    private static final int READY_COLOR = 0x2E7D32;
    private static final int PROBLEM_COLOR = 0xB3261E;
    // Drawn over a slot, grey to fade its item and red for a problem
    private static final int GHOST_WASH = 0xA08B8B8B;
    private static final int PROBLEM_WASH = 0x60E03030;

    private final ItemStack relicGhost = new ItemStack(Items.NETHER_STAR);
    private final ItemStack arcaneGhost = new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.ARCANE).get());
    private final ItemStack soulGhost = new ItemStack(EssenceRegistry.BOTTLES.get(EssenceType.SOUL).get());
    private PartButton begin;
    private RunicRitual.Check check;

    public RunicControlPanelScreen(RunicControlPanelMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        inventoryLabelY = RunicControlPanelMenu.INVENTORY_Y - 11;
        check = menu.check();
    }

    @Override
    protected void init() {
        super.init();
        begin = addRenderableWidget(new PartButton(leftPos + WIDTH - 8 - BEGIN_WIDTH,
                topPos + RunicControlPanelMenu.SLOTS_Y - 1, BEGIN_WIDTH, 18,
                Component.translatable("gui.creraces.runic_control_panel.begin"), b -> pressBegin()));
    }

    /** Asks the server to start. */
    private void pressBegin() {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RunicControlPanelMenu.BEGIN_BUTTON);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        // Looks up the recipe, so not every frame
        check = menu.check();
        begin.active = !menu.running() && check.ready();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        List<FormattedCharSequence> lines = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        if (check.recipe() != null) {
            Race race = RaceRegistry.get(check.recipe().race());
            Component name = race != null ? race.name() : Component.literal(check.recipe().race().toString());
            addLine(lines, colors, Component.translatable("gui.creraces.runic_control_panel.becomes", name),
                    TEXT_COLOR);
        }
        if (menu.running()) {
            addLine(lines, colors, Component.translatable("gui.creraces.runic_control_panel.running"), TEXT_COLOR);
        } else if (check.ready()) {
            addLine(lines, colors, Component.translatable("gui.creraces.runic_control_panel.ready"), READY_COLOR);
        } else {
            for (RunicRitual.Problem problem : check.problems()) {
                addLine(lines, colors, Component.translatable(problem.translationKey()), PROBLEM_COLOR);
            }
        }
        for (int i = 0; i < Math.min(STATUS_LINES, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), TEXT_X, STATUS_Y + 4 + i * (font.lineHeight + 1), colors.get(i),
                    false);
        }
    }

    private void addLine(List<FormattedCharSequence> lines, List<Integer> colors, Component text, int color) {
        for (FormattedCharSequence line : font.split(text, TEXT_WIDTH)) {
            lines.add(line);
            colors.add(color);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        GuiParts.draw(graphics, GuiParts.INSET, leftPos + STATUS_X, topPos + STATUS_Y, STATUS_WIDTH, STATUS_HEIGHT);
        if (menu.running()) {
            GuiParts.bar(graphics, leftPos + TEXT_X, topPos + STATUS_Y + STATUS_HEIGHT - 9, TEXT_WIDTH, 4,
                    menu.progress());
        }
        for (Slot slot : menu.slots) {
            GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
        }
        Set<RunicRitual.Problem> problems = menu.running() ? Set.of() : check.problems();
        panelSlot(graphics, RunicRitual.RELIC_SLOT, relicGhost, problems.contains(RunicRitual.Problem.NO_RELIC));
        panelSlot(graphics, RunicRitual.ARCANE_SLOT, arcaneGhost, problems.contains(RunicRitual.Problem.NO_FUEL));
        panelSlot(graphics, RunicRitual.SOUL_SLOT, soulGhost, problems.contains(RunicRitual.Problem.NO_FUEL));
    }

    /** Empty slots show a faded picture of what goes in. */
    private void panelSlot(GuiGraphics graphics, int index, ItemStack ghost, boolean holdsUp) {
        Slot slot = menu.slots.get(index);
        int x = leftPos + slot.x;
        int y = topPos + slot.y;
        if (!slot.hasItem()) {
            graphics.renderFakeItem(ghost, x, y);
            graphics.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, GHOST_WASH);
        }
        if (holdsUp) {
            graphics.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, PROBLEM_WASH);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Also draws the background since 1.21
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        // Name what goes in an empty slot
        if (menu.getCarried().isEmpty() && hoveredSlot != null && !hoveredSlot.hasItem()
                && hoveredSlot.index < RunicRitual.PANEL_SLOTS) {
            String name = switch (hoveredSlot.index) {
                case RunicRitual.ARCANE_SLOT -> "arcane";
                case RunicRitual.SOUL_SLOT -> "soul";
                default -> "relic";
            };
            graphics.renderTooltip(font, Component.translatable("gui.creraces.runic_control_panel." + name),
                    mouseX, mouseY);
        }
    }
}
