package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.ability.HexPos;
import mc.sayda.creraces.ability.HexRecipe;
import mc.sayda.creraces.ability.HexRecipeManager;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.CraftScrollPacket;
import mc.sayda.creraces.network.PlaceEssencePacket;
import mc.sayda.creraces.network.RemoveEssencePacket;
import mc.sayda.creraces.util.EssenceBeltHelper;
import mc.sayda.creraces.world.inventory.ResearchTableMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Where scrolls are researched by placing essences on a hex grid. Read-only for finished scrolls and without ink. */
public class ResearchTableScreen extends AbstractContainerScreen<ResearchTableMenu> {

    private static final Identifier BG =
            Identifier.fromNamespaceAndPath("creraces", "textures/screens/gui_research.png");
    private static final Identifier SCROLL_OVERLAY =
            Identifier.fromNamespaceAndPath("creraces", "textures/screens/gui_research_scroll.png");
    private static final Identifier SLOT_BORDER_TEX =
            Identifier.fromNamespaceAndPath("creraces", "textures/essence/slot_border.png");
    // The texture has the table in rows 2 to 205 and the full inventory below it, down to row 299
    private static final int TEXTURE_SIZE = 378;
    private static final int TABLE_LEFT = 1;
    private static final int TABLE_WIDTH = 340;
    private static final int TOP_ROW = 2;
    private static final int TABLE_BOTTOM_ROW = 205;
    private static final int INVENTORY_BOTTOM_ROW = 299;

    // The small layout: one row of slots below the table, with page buttons if they don't fit
    private static final int ROW_PANEL_Y = TABLE_BOTTOM_ROW + 2;
    private static final int ROW_PANEL_HEIGHT = 26;
    private static final int ROW_SLOTS = 18;
    private static final int ROW_Y = ROW_PANEL_Y + 5;
    private static final int PAGE_Y = ROW_PANEL_Y + ROW_PANEL_HEIGHT + 2;
    private static final int PAGE_BUTTON_W = 14;
    private static final int PAGE_BUTTON_H = 10;
    // For the "2/3" label
    private static final int PAGE_LABEL_W = 30;
    private static final int COMPACT_BOTTOM_ROW = PAGE_Y + PAGE_BUTTON_H - 1;

    private static final int INK_SLOT = 0;
    private static final int SCROLL_SLOT = 1;

    // From the centre to a tip
    private static final int HEX_SIZE = 14;
    private static final int GRID_RADIUS = HexPos.GRID_RADIUS;

    // Relative to leftPos and topPos
    private static final int GRID_CX = 235;
    private static final int GRID_CY = 93;

    private static final int SIDEBAR_X = 12;
    private static final int SIDEBAR_Y = 30;
    private static final int ESSENCE_ICON_SIZE = HEX_SIZE * 2;
    private static final int ESSENCE_COLS = 4;

    // The buttons along the bottom of the table
    private static final int BUTTON_Y = 181;
    private static final int BUTTON_H = 18;
    private static final int INVENTORY_BTN_X = 8;
    private static final int INVENTORY_BTN_W = 122;
    private static final int CRAFT_BTN_X = 135;
    private static final int CRAFT_BTN_W = 199;

    private final Map<HexPos, EssenceType> localGrid = new HashMap<>();
    /** The essence being dragged. */
    @Nullable private EssenceType heldEssence = null;
    /** The essence picked in draw mode. */
    @Nullable private EssenceType selectedEssence = null;
    @Nullable private HexPos hoveredHex = null;
    private BlockPos tablePos = BlockPos.ZERO;
    @Nullable private Button craftButton = null;
    @Nullable private Button previousPageButton = null;
    @Nullable private Button nextPageButton = null;
    /** Remembered until the game closes. */
    private static boolean fullInventoryWanted = false;
    /** Needs a tall enough screen. */
    private boolean fullInventory = false;
    private int page = 0;
    private int pageCount = 1;
    // Cells on the current page
    private int rowCells = 0;
    // The inventory's bottom, or the page buttons
    private int bottomRow = INVENTORY_BOTTOM_ROW;

    public ResearchTableScreen(ResearchTableMenu menu, Inventory inventory, Component title) {
        // No wider than needed, to leave room for JEI
        super(menu, inventory, title, TABLE_LEFT + TABLE_WIDTH, INVENTORY_BOTTOM_ROW + 1);
    }

    @Override
    protected void init() {
        boolean fullInventoryFits = this.height >= INVENTORY_BOTTOM_ROW - TOP_ROW + 1;
        fullInventory = fullInventoryWanted && fullInventoryFits;
        bottomRow = fullInventory ? INVENTORY_BOTTOM_ROW : COMPACT_BOTTOM_ROW;
        super.init();
        // Centred on the visible part, without moving when page buttons appear. Short screens cut
        // off the bottom, not the scroll slots
        this.leftPos = (this.width - TABLE_WIDTH) / 2 - TABLE_LEFT;
        this.topPos = Math.max(0, (this.height - (bottomRow - TOP_ROW + 1)) / 2) - TOP_ROW;
        this.tablePos = this.menu.getTablePos();

        Button inventoryButton = addRenderableWidget(Button.builder(
                Component.translatable(fullInventory
                        ? "gui.creraces.research.hide_inventory" : "gui.creraces.research.show_inventory"),
                b -> {
                    fullInventoryWanted = !fullInventory;
                    rebuildWidgets();
                })
            .bounds(leftPos + INVENTORY_BTN_X, topPos + BUTTON_Y, INVENTORY_BTN_W, BUTTON_H)
            .build());
        if (!fullInventoryFits) {
            inventoryButton.active = false;
            inventoryButton.setTooltip(Tooltip.create(Component.translatable("gui.creraces.research.inventory_too_tall")));
        }
        craftButton = addRenderableWidget(Button.builder(
                Component.translatable("gui.creraces.research"),
                b -> BoundaryHandler.sendCraftScroll(new CraftScrollPacket(this.tablePos)))
            .bounds(leftPos + CRAFT_BTN_X, topPos + BUTTON_Y, CRAFT_BTN_W, BUTTON_H)
            .build());

        previousPageButton = null;
        nextPageButton = null;
        if (!fullInventory) {
            int middle = leftPos + TABLE_LEFT + TABLE_WIDTH / 2;
            previousPageButton = addRenderableWidget(new PartButton(middle - PAGE_LABEL_W / 2 - PAGE_BUTTON_W,
                    topPos + PAGE_Y, PAGE_BUTTON_W, PAGE_BUTTON_H, Component.literal("<"), b -> page--));
            nextPageButton = addRenderableWidget(new PartButton(middle + PAGE_LABEL_W / 2,
                    topPos + PAGE_Y, PAGE_BUTTON_W, PAGE_BUTTON_H, Component.literal(">"), b -> page++));
        }
        layOutInventory();
    }

    /** Moves the inventory slots for the current layout. The small one shows items the table uses, then empty slots. */
    private void layOutInventory() {
        List<ResearchTableMenu.InventorySlot> slots = menu.getInventorySlots();
        if (fullInventory) {
            slots.forEach(ResearchTableMenu.InventorySlot::showAtHome);
            return;
        }
        // The hotbar comes first in the inventory's slot order
        List<ResearchTableMenu.InventorySlot> ordered = new ArrayList<>(slots);
        ordered.sort(Comparator.comparingInt(Slot::getContainerSlot));
        List<ResearchTableMenu.InventorySlot> entries = new ArrayList<>();
        List<ResearchTableMenu.InventorySlot> empty = new ArrayList<>();
        for (ResearchTableMenu.InventorySlot slot : ordered) {
            if (slot.getItem().is(ResearchTableMenu.SHOWN_ITEMS)) {
                entries.add(slot);
            } else if (slot.getItem().isEmpty()) {
                empty.add(slot);
            }
        }
        entries.addAll(empty);
        pageCount = Math.max(1, (entries.size() + ROW_SLOTS - 1) / ROW_SLOTS);
        page = Math.max(0, Math.min(page, pageCount - 1));

        List<ResearchTableMenu.InventorySlot> row =
                entries.subList(page * ROW_SLOTS, Math.min(entries.size(), (page + 1) * ROW_SLOTS));
        rowCells = row.size();
        slots.forEach(ResearchTableMenu.InventorySlot::hide);
        for (int i = 0; i < row.size(); i++) {
            row.get(i).showAt(rowX() + i * 18, ROW_Y);
        }

        if (previousPageButton != null && nextPageButton != null) {
            previousPageButton.visible = nextPageButton.visible = pageCount > 1;
            previousPageButton.active = page > 0;
            nextPageButton.active = page < pageCount - 1;
        }
    }

    public void receiveGridSync(Map<HexPos, EssenceType> grid) {
        localGrid.clear();
        localGrid.putAll(grid);
    }

    private boolean isViewOnly() {
        return menu.isScrollCrafted() || menu.getSlot(INK_SLOT).getItem().isEmpty();
    }

    /** Empty for a blank scroll. */
    private Map<HexPos, EssenceType> getScrollPattern() {
        return HexRecipeManager.findFor(menu.getSlot(SCROLL_SLOT).getItem())
                .map(HexRecipe::gridPattern)
                .orElse(Map.of());
    }

    private double hexScreenX(int q, int r) {
        return leftPos + GRID_CX + HEX_SIZE * (Math.sqrt(3) * q + Math.sqrt(3) / 2.0 * r);
    }

    private double hexScreenY(int q, int r) {
        return topPos + GRID_CY + HEX_SIZE * (1.5 * r);
    }

    @Nullable
    private HexPos hexAtMouse(double mx, double my) {
        HexPos best = null;
        double bestDist = HEX_SIZE * 0.95;
        for (int q = -GRID_RADIUS; q <= GRID_RADIUS; q++) {
            for (int r = -GRID_RADIUS; r <= GRID_RADIUS; r++) {
                HexPos pos = new HexPos(q, r);
                if (!pos.isOnGrid()) {
                    continue;
                }
                double dist = Math.hypot(mx - hexScreenX(q, r), my - hexScreenY(q, r));
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos;
                }
            }
        }
        return best;
    }

    private int sidebarEssenceX(int idx) {
        return leftPos + SIDEBAR_X + (idx % ESSENCE_COLS) * (ESSENCE_ICON_SIZE + 1);
    }

    private int sidebarEssenceY(int idx) {
        return topPos + SIDEBAR_Y + (idx / ESSENCE_COLS) * (ESSENCE_ICON_SIZE + 1);
    }

    @Nullable
    private EssenceType essenceAtMouse(double mx, double my) {
        EssenceType[] types = EssenceType.values();
        for (int i = 0; i < types.length; i++) {
            int ex = sidebarEssenceX(i);
            int ey = sidebarEssenceY(i);
            if (mx >= ex && mx < ex + ESSENCE_ICON_SIZE && my >= ey && my < ey + ESSENCE_ICON_SIZE) {
                return types[i];
            }
        }
        return null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        boolean editable = menu.hasScroll() && !isViewOnly();
        layOutInventory();
        hoveredHex = editable ? hexAtMouse(mouseX, mouseY) : null;
        if (craftButton != null) {
            craftButton.active = editable && !isMissingEssence();
        }
        super.extractRenderState(g, mouseX, mouseY, partialTick);

        if (heldEssence != null) {
            drawEssenceIcon(g, heldEssence, mouseX - ESSENCE_ICON_SIZE / 2, mouseY - ESSENCE_ICON_SIZE / 2,
                    ESSENCE_ICON_SIZE);
        } else {
            EssenceType hover = essenceAtMouse(mouseX, mouseY);
            if (hover != null) {
                g.setTooltipForNextFrame(this.font,
                        Component.translatable("essence.creraces." + hover.getSerializedName()),
                        mouseX, mouseY);
            }
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        // The small layout is drawn from GUI parts
        int drawnHeight = (fullInventory ? INVENTORY_BOTTOM_ROW : TABLE_BOTTOM_ROW) + 1;
        g.blit(RenderPipelines.GUI_TEXTURED, BG, leftPos, topPos, 0, 0, imageWidth, drawnHeight,
                TEXTURE_SIZE, TEXTURE_SIZE);
        if (menu.hasScroll()) {
            g.blit(RenderPipelines.GUI_TEXTURED, SCROLL_OVERLAY, leftPos, topPos, 0, 0, imageWidth, drawnHeight,
                    TEXTURE_SIZE, TEXTURE_SIZE);
        }
        if (!fullInventory) {
            renderItemRow(g);
        }

        renderEssenceSidebar(g);
        // Only with a scroll in the table
        if (menu.hasScroll()) {
            renderHexGrid(g);
        }
    }

    private void renderItemRow(GuiGraphicsExtractor g) {
        if (rowCells == 0) {
            return;
        }
        int panelWidth = panelWidth();
        GuiParts.draw(g, GuiParts.PANEL, leftPos + TABLE_LEFT + (TABLE_WIDTH - panelWidth) / 2, topPos + ROW_PANEL_Y,
                panelWidth, ROW_PANEL_HEIGHT);
        for (int i = 0; i < rowCells; i++) {
            GuiParts.slot(g, leftPos + rowX() + i * 18, topPos + ROW_Y, false);
        }
        if (pageCount > 1) {
            String label = (page + 1) + "/" + pageCount;
            int middle = leftPos + TABLE_LEFT + TABLE_WIDTH / 2;
            g.text(this.font, label, middle - this.font.width(label) / 2, topPos + PAGE_Y + 1, 0xFFFFFFFF, true);
        }
    }

    /** At least as wide as the table's margins need. */
    private int panelWidth() {
        return Math.min(TABLE_WIDTH, rowCells * 18 + 16);
    }

    private int rowX() {
        return TABLE_LEFT + (TABLE_WIDTH - rowCells * 18) / 2 + 1;
    }

    private void renderEssenceSidebar(GuiGraphicsExtractor g) {
        EssenceType[] types = EssenceType.values();
        for (int i = 0; i < types.length; i++) {
            EssenceType essenceType = types[i];
            int ex = sidebarEssenceX(i);
            int ey = sidebarEssenceY(i);
            boolean unlimited = hasUnlimitedEssence();
            int totalCount = getEssenceCount(essenceType);
            int effectiveCount = getEffectiveCount(essenceType);
            boolean depleted = !unlimited && effectiveCount <= 0;

            float shade = depleted ? 0.35f : 1.0f;
            blitScaled(g, essenceType.texture(), ex, ey, ESSENCE_ICON_SIZE,
                    ARGB.colorFromFloat(depleted ? 0.6f : 1.0f, shade, shade, shade));

            // Selected for draw mode
            if (essenceType == selectedEssence) {
                blitScaled(g, SLOT_BORDER_TEX, ex, ey, ESSENCE_ICON_SIZE, ARGB.colorFromFloat(1f, 1.0f, 0.82f, 0.15f));
            }

            drawCountBadge(g, ex, ey, unlimited, effectiveCount, totalCount);
        }
    }

    /**
     * Shows what is left after the placed essences. Negative numbers come from JEI recipes and show
     * what is missing.
     */
    private void drawCountBadge(GuiGraphicsExtractor g, int x, int y, boolean unlimited, int effectiveCount,
            int totalCount) {
        String countStr = unlimited ? "∞" : String.valueOf(effectiveCount);
        int textColor;
        if (unlimited || effectiveCount == totalCount) {
            textColor = 0xFFFFFFFF;
        } else if (effectiveCount < 0) {
            textColor = 0xFFFF2020;
        } else if (effectiveCount == 0) {
            textColor = 0xFFAA4444;
        } else {
            textColor = 0xFFFF6060;
        }
        g.pose().pushMatrix();
        g.pose().translate(x + ESSENCE_ICON_SIZE - 1, y + ESSENCE_ICON_SIZE - 5);
        g.pose().scale(0.6f, 0.6f);
        g.text(this.font, countStr, -this.font.width(countStr), 0, textColor, true);
        g.pose().popMatrix();
    }

    private void renderHexGrid(GuiGraphicsExtractor g) {
        boolean viewOnly = isViewOnly();
        // Ctrl shows the coordinates
        boolean debug = !viewOnly && this.minecraft.hasControlDown();
        Map<HexPos, EssenceType> displayGrid = viewOnly ? getScrollPattern() : localGrid;
        for (int q = -GRID_RADIUS; q <= GRID_RADIUS; q++) {
            for (int r = -GRID_RADIUS; r <= GRID_RADIUS; r++) {
                HexPos pos = new HexPos(q, r);
                if (!pos.isOnGrid()) {
                    continue;
                }
                boolean isHovered = !viewOnly && pos.equals(hoveredHex);
                drawHex(g, q, r, (int) hexScreenX(q, r), (int) hexScreenY(q, r), displayGrid.get(pos), isHovered,
                        debug, viewOnly);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        // No labels on this screen
    }

    private void drawHex(GuiGraphicsExtractor g, int q, int r, int cx, int cy, @Nullable EssenceType placed,
            boolean hovered, boolean debug, boolean viewOnly) {
        int cellSize = HEX_SIZE * 2;
        int cellX = cx - HEX_SIZE;
        int cellY = cy - HEX_SIZE;

        if (placed != null) {
            float dim = viewOnly ? 0.55f : 1f;
            blitScaled(g, placed.texture(), cellX, cellY, cellSize, ARGB.colorFromFloat(1f, dim, dim, dim));
        }

        // Brighter on hover
        float t = viewOnly ? 0.45f : (hovered ? 1f : 0.70f);
        blitScaled(g, SLOT_BORDER_TEX, cellX, cellY, cellSize, ARGB.colorFromFloat(1f, t, t, t));

        if (debug) {
            String label = q + ":" + r;
            g.pose().pushMatrix();
            g.pose().translate(cx, cy - 3);
            g.pose().scale(0.55f, 0.55f);
            g.text(this.font, label, -this.font.width(label) / 2, 0, 0xFFFFFFFF, false);
            g.pose().popMatrix();
        }
    }

    private void drawEssenceIcon(GuiGraphicsExtractor g, EssenceType essence, int x, int y, int size) {
        blitScaled(g, essence.texture(), x, y, size, -1);
    }

    /** From nearby storage and the belt. */
    private int getEssenceCount(EssenceType type) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0;
        }
        return menu.getStorageCount(type) + EssenceBeltHelper.getEssenceCount(player, type);
    }

    private static boolean hasUnlimitedEssence() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.isCreative();
    }

    private int getGridUsed(EssenceType type) {
        int count = 0;
        for (EssenceType t : localGrid.values()) {
            if (t == type) {
                count++;
            }
        }
        return count;
    }

    /** Only negative after a JEI recipe. */
    private int getEffectiveCount(EssenceType type) {
        return getEssenceCount(type) - getGridUsed(type);
    }

    private boolean hasEssenceLeft(EssenceType type) {
        return hasUnlimitedEssence() || getEffectiveCount(type) > 0;
    }

    /** After a JEI recipe the player can't afford. */
    private boolean isMissingEssence() {
        if (hasUnlimitedEssence()) {
            return false;
        }
        for (EssenceType type : EssenceType.values()) {
            if (getEffectiveCount(type) < 0) {
                return true;
            }
        }
        return false;
    }

    /** Scales a 256-pixel texture down. */
    private static void blitScaled(GuiGraphicsExtractor g, Identifier loc, int x, int y, int size, int color) {
        float s = size / 256f;
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        g.blit(RenderPipelines.GUI_TEXTURED, loc, 0, 0, 0f, 0f, 256, 256, 256, 256, color);
        g.pose().popMatrix();
    }

    private void placeEssence(HexPos pos, EssenceType essence) {
        localGrid.put(pos, essence);
        BoundaryHandler.sendPlaceEssence(new PlaceEssencePacket(tablePos, pos, essence));
    }

    private void removeEssence(HexPos pos) {
        localGrid.remove(pos);
        BoundaryHandler.sendRemoveEssence(new RemoveEssencePacket(tablePos, pos));
    }

    /** The screen is as tall as the full inventory, even if less is drawn. */
    @Override
    protected boolean hasClickedOutside(double mx, double my, int xo, int yo) {
        return super.hasClickedOutside(mx, my, xo, yo) || my > yo + bottomRow;
    }

    /** Applies the pattern from JEI's Move Items. */
    @Override
    protected void containerTick() {
        super.containerTick();
        Map<HexPos, EssenceType> pattern = menu.takeRequestedPattern();
        if (pattern == null) {
            return;
        }
        for (HexPos pos : List.copyOf(localGrid.keySet())) {
            if (!pattern.containsKey(pos)) {
                removeEssence(pos);
            }
        }
        pattern.forEach((pos, essence) -> {
            if (localGrid.get(pos) != essence) {
                placeEssence(pos, essence);
            }
        });
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        boolean viewOnly = isViewOnly();

        if (button == 0) {
            // Releasing decides between dragging and draw mode
            EssenceType picked = essenceAtMouse(mx, my);
            if (picked != null) {
                if (!viewOnly && hasEssenceLeft(picked)) {
                    heldEssence = picked;
                }
                return true;
            }

            if (!viewOnly) {
                HexPos hexUnder = hexAtMouse(mx, my);
                if (hexUnder != null) {
                    if (selectedEssence != null) {
                        // Painting over the same essence is free
                        if (localGrid.get(hexUnder) == selectedEssence || hasEssenceLeft(selectedEssence)) {
                            placeEssence(hexUnder, selectedEssence);
                        }
                        return true;
                    }
                    if (heldEssence == null && localGrid.containsKey(hexUnder)) {
                        // Picking an essence up ends draw mode
                        selectedEssence = null;
                        heldEssence = localGrid.get(hexUnder);
                        removeEssence(hexUnder);
                        return true;
                    }
                }
            }
        }

        if (button == 1 && !viewOnly) {
            HexPos hex = hexAtMouse(mx, my);
            if (hex != null && localGrid.containsKey(hex)) {
                removeEssence(hex);
                return true;
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!isViewOnly()) {
            if (event.button() == 0 && selectedEssence != null && heldEssence == null) {
                HexPos hex = hexAtMouse(event.x(), event.y());
                if (hex != null && localGrid.get(hex) != selectedEssence && hasEssenceLeft(selectedEssence)) {
                    placeEssence(hex, selectedEssence);
                }
                return true;
            }
            if (event.button() == 1) {
                HexPos hex = hexAtMouse(event.x(), event.y());
                if (hex != null && localGrid.containsKey(hex)) {
                    removeEssence(hex);
                }
                return true;
            }
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0 && heldEssence != null) {
            HexPos hex = hexAtMouse(event.x(), event.y());
            if (hex != null) {
                // Dropped on a cell
                selectedEssence = null;
                placeEssence(hex, heldEssence);
            } else {
                // Released on its icon: toggle draw mode. Anywhere else: cancel
                EssenceType released = essenceAtMouse(event.x(), event.y());
                if (released != null) {
                    selectedEssence = (released == selectedEssence) ? null : released;
                }
            }
            heldEssence = null;
            return true;
        }
        return super.mouseReleased(event);
    }
}
