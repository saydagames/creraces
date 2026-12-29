package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.network.AbandonQuestPacket;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.TakeQuestPacket;
import mc.sayda.creraces.quest.Quest;
import mc.sayda.creraces.quest.QuestBoardOffers;
import mc.sayda.creraces.quest.QuestRegistry;
import mc.sayda.creraces.world.inventory.QuestBoardMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nullable;
import java.util.List;

/** The quests on offer, with a tab for each tier. Quests on cooldown are grey and can't be taken. */
@SuppressWarnings("null")
public class QuestBoardScreen extends AbstractContainerScreen<QuestBoardMenu> {
    private static final int QUESTS = QuestBoardOffers.PER_TIER;
    private static final int TIERS = QuestBoardOffers.TIERS;

    private static final int WIDTH = 256;
    private static final int PAD = 8;
    private static final int FIRST_ROW_Y = 22;
    private static final int ROW_HEIGHT = 56;
    private static final int ROW_GAP = 10;
    private static final int HEIGHT = FIRST_ROW_Y + QUESTS * ROW_HEIGHT + (QUESTS - 1) * ROW_GAP + PAD;
    private static final int TEXT_WIDTH = WIDTH - 2 * PAD;
    private static final int LINE = 9;
    private static final int DESCRIPTION_Y = 11;
    private static final int DESCRIPTION_LINES = 2;
    private static final int OBJECTIVE_Y = DESCRIPTION_Y + DESCRIPTION_LINES * LINE + 2;
    private static final int BUTTON_WIDTH = 84;
    private static final int BUTTON_HEIGHT = 16;

    private static final int TAB_WIDTH = 42;
    private static final int TAB_HEIGHT = 28;
    private static final int TAB_OVERLAP = 4;
    private static final int TAB_GAP = 1;

    private static final int TEXT = 0xFF404040;
    private static final int MUTED = 0xFF707070;
    private static final int GOOD = 0xFF2E7D32;
    private static final int BAD = 0xFFB3261E;
    // Same colours as the ability slots in SkillWheelScreen
    private static final int[] TIER_COLORS = { 0xFF55FF55, 0xFFFF5555, 0xFFFFFF55, 0xFF5555FF, 0xFFFFAA00 };

    private final Button[] questButtons = new Button[QUESTS];
    private int currentTier = 1;

    public QuestBoardScreen(QuestBoardMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        // Centre the tabs and panel together
        topPos += (TAB_HEIGHT - TAB_OVERLAP) / 2;
        for (int row = 0; row < QUESTS; row++) {
            int pressed = row;
            questButtons[row] = addRenderableWidget(new PartButton(leftPos + WIDTH - PAD - BUTTON_WIDTH,
                    rowY(row) + ROW_HEIGHT - BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT, Component.empty(),
                    b -> onQuestButton(pressed)));
        }
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    /** Hidden without a quest, disabled on cooldown. */
    private void updateButtons() {
        for (int row = 0; row < QUESTS; row++) {
            int slot = slotFor(row);
            Button button = questButtons[row];
            button.visible = slot < menu.getSlotCount();
            if (button.visible) {
                button.active = !menu.isLocked(slot);
                button.setMessage(Component.translatable(menu.isTaken(slot)
                        ? "gui.creraces.quest_board.abandon" : "gui.creraces.quest_board.take"));
            }
        }
    }

    private void selectTier(int tier) {
        currentTier = tier;
        updateButtons();
    }

    private int slotFor(int row) {
        return (currentTier - 1) * QUESTS + row;
    }

    private int rowY(int row) {
        return topPos + FIRST_ROW_Y + row * (ROW_HEIGHT + ROW_GAP);
    }

    private int tabX(int tier) {
        return leftPos + (tier - 1) * (TAB_WIDTH + TAB_GAP);
    }

    private int tabTop() {
        return topPos - TAB_HEIGHT + TAB_OVERLAP;
    }

    private void onQuestButton(int row) {
        int slot = slotFor(row);
        if (slot >= menu.getSlotCount() || menu.isLocked(slot)) {
            return;
        }
        var questId = menu.getQuestId(slot);
        if (menu.isTaken(slot)) {
            BoundaryHandler.sendAbandonQuest(new AbandonQuestPacket(questId));
        } else {
            BoundaryHandler.sendTakeQuest(new TakeQuestPacket(menu.getBoardPos(), questId));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == 0 && mouseY >= tabTop() && mouseY < topPos) {
            for (int tier = 1; tier <= TIERS; tier++) {
                if (tier != currentTier && mouseX >= tabX(tier) && mouseX < tabX(tier) + TAB_WIDTH) {
                    selectTier(tier);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        // Closed tabs go behind the panel, the open one in front
        for (int tier = 1; tier <= TIERS; tier++) {
            if (tier != currentTier) {
                GuiParts.draw(graphics, GuiParts.TAB, tabX(tier), tabTop(), TAB_WIDTH, TAB_HEIGHT);
            }
        }
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        // The first tab sits on the panel's corner and has its own part
        String open = currentTier == 1 ? GuiParts.TAB_SELECTED_FIRST : GuiParts.TAB_SELECTED;
        GuiParts.draw(graphics, open, tabX(currentTier), tabTop(), TAB_WIDTH, TAB_HEIGHT);
        for (int tier = 1; tier <= TIERS; tier++) {
            renderTabLabel(graphics, tier);
        }

        GuiParts.draw(graphics, GuiParts.DIVIDER, leftPos + PAD, topPos + FIRST_ROW_Y - 6, TEXT_WIDTH, 2);
        for (int row = 0; row < QUESTS; row++) {
            if (row > 0) {
                int dividerY = rowY(row) - (ROW_GAP + 2) / 2;
                GuiParts.draw(graphics, GuiParts.DIVIDER, leftPos + PAD, dividerY, TEXT_WIDTH, 2);
            }
            if (slotFor(row) < menu.getSlotCount()) {
                renderQuest(graphics, row);
            }
        }
    }

    /** The name with a coloured stripe below. */
    private void renderTabLabel(GuiGraphicsExtractor graphics, int tier) {
        Component label = Component.translatable("gui.creraces.quest_board.tier", tier);
        int middle = tabX(tier) + TAB_WIDTH / 2;
        int top = tabTop() + 7;
        graphics.text(font, label, middle - font.width(label) / 2, top, TEXT, false);
        graphics.fill(middle - 10, top + LINE + 2, middle + 10, top + LINE + 4, tierColor(tier));
    }

    private void renderQuest(GuiGraphicsExtractor graphics, int row) {
        int slot = slotFor(row);
        int x = leftPos + PAD;
        int y = rowY(row);
        Quest quest = QuestRegistry.get(menu.getQuestId(slot));
        if (quest == null) {
            graphics.text(font, "?", x, y, BAD, false);
            return;
        }
        boolean locked = menu.isLocked(slot);
        int text = locked ? MUTED : TEXT;

        // On the right, the name gets the rest of the line
        Component status = locked ? Component.translatable("gui.creraces.quest_board.cooldown")
                : menu.isTaken(slot) ? Component.translatable("gui.creraces.quest_board.taken") : null;
        int nameWidth = TEXT_WIDTH;
        if (status != null) {
            int statusWidth = font.width(status);
            graphics.text(font, status, x + TEXT_WIDTH - statusWidth, y, locked ? BAD : GOOD, false);
            nameWidth -= statusWidth + 6;
        }
        graphics.text(font, font.plainSubstrByWidth(quest.name().getString(), nameWidth), x, y, text, false);

        List<FormattedCharSequence> description = font.split(quest.description(), TEXT_WIDTH);
        for (int i = 0; i < Math.min(DESCRIPTION_LINES, description.size()); i++) {
            graphics.text(font, description.get(i), x, y + DESCRIPTION_Y + i * LINE, MUTED, false);
        }

        Component objective = Component.translatable("gui.creraces.quest_board.objective",
                quest.objective().verb(), quest.objective().count(), quest.objective().targetName());
        graphics.text(font, font.plainSubstrByWidth(objective.getString(), TEXT_WIDTH), x, y + OBJECTIVE_Y,
                text, false);

        Component expires = Component.translatable("gui.creraces.quest_board.expires", quest.durationDays());
        int expiresY = y + ROW_HEIGHT - BUTTON_HEIGHT + (BUTTON_HEIGHT - font.lineHeight) / 2 + 1;
        graphics.text(font, expires, x, expiresY, MUTED, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, TEXT, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        List<FormattedCharSequence> fullDescription = cutDescription(mouseX, mouseY);
        if (fullDescription != null) {
            graphics.setTooltipForNextFrame(font, fullDescription, mouseX, mouseY);
        }
    }

    /** The full text of a shortened description under the mouse, or null. */
    @Nullable
    private List<FormattedCharSequence> cutDescription(int mouseX, int mouseY) {
        if (mouseX < leftPos + PAD || mouseX >= leftPos + PAD + TEXT_WIDTH) {
            return null;
        }
        for (int row = 0; row < QUESTS; row++) {
            int top = rowY(row) + DESCRIPTION_Y;
            int slot = slotFor(row);
            if (mouseY < top || mouseY >= top + DESCRIPTION_LINES * LINE || slot >= menu.getSlotCount()) {
                continue;
            }
            Quest quest = QuestRegistry.get(menu.getQuestId(slot));
            if (quest != null && font.split(quest.description(), TEXT_WIDTH).size() > DESCRIPTION_LINES) {
                return font.split(quest.description(), 200);
            }
        }
        return null;
    }

    private static int tierColor(int tier) {
        return TIER_COLORS[Math.max(1, Math.min(TIER_COLORS.length, tier)) - 1];
    }
}
