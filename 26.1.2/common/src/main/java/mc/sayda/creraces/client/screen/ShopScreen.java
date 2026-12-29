package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.ShopBuyPacket;
import mc.sayda.creraces.shop.ShopOfferView;
import mc.sayda.creraces.world.inventory.ShopMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;

/** A shop with its offers on the left and the selected one on the right. Prices and stock come from the server. */
@SuppressWarnings("null")
public class ShopScreen extends AbstractContainerScreen<ShopMenu> {
    private static final int WIDTH = 280;
    private static final int PAD = 8;
    private static final int LIST_TOP = 22;
    private static final int ROWS = 7;
    private static final int ROW_HEIGHT = 20;
    private static final int LIST_WIDTH = 116;
    private static final int LIST_HEIGHT = ROWS * ROW_HEIGHT + 2;
    private static final int SCROLLBAR_WIDTH = 6;
    private static final int HEIGHT = LIST_TOP + LIST_HEIGHT + PAD;
    private static final int DETAIL_X = PAD + LIST_WIDTH + SCROLLBAR_WIDTH + 6;
    private static final int DETAIL_WIDTH = WIDTH - DETAIL_X - PAD;
    private static final int BUTTON_WIDTH = 60;
    private static final int BUTTON_HEIGHT = 16;
    private static final int LINE = 10;
    private static final int DESCRIPTION_LINES = 4;

    private static final int TEXT = 0xFF404040;
    private static final int MUTED = 0xFF707070;
    private static final int GOLD = 0xFFB8860B;
    private static final int GOOD = 0xFF2E7D32;
    private static final int BAD = 0xFFB3261E;
    private static final int HOVER = 0x30FFFFFF;
    private static final int SELECTED = 0x50FFFFFF;

    private Button buyButton;
    private int selectedIndex = -1;
    private int scroll;
    private boolean draggingThumb;

    public ShopScreen(ShopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
    }

    @Override
    protected void init() {
        super.init();
        buyButton = addRenderableWidget(new PartButton(leftPos + WIDTH - PAD - BUTTON_WIDTH,
                topPos + LIST_TOP + LIST_HEIGHT - BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT,
                Component.translatable("gui.creraces.shop.buy"), b -> buySelected()));
        updateButton();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        scroll = Math.min(scroll, hiddenRows());
        updateButton();
    }

    private List<ShopOfferView> offers() {
        return menu.getOffers();
    }

    /** The first offer by default. */
    @Nullable
    private ShopOfferView selected() {
        for (ShopOfferView offer : offers()) {
            if (offer.index() == selectedIndex) {
                return offer;
            }
        }
        return offers().isEmpty() ? null : offers().get(0);
    }

    private void updateButton() {
        ShopOfferView offer = selected();
        buyButton.visible = offer != null;
        buyButton.active = offer != null && offer.affordable() && offer.stockLeft() != 0;
    }

    private void buySelected() {
        ShopOfferView offer = selected();
        if (offer != null) {
            BoundaryHandler.sendShopBuy(new ShopBuyPacket(menu.containerId, offer.index()));
        }
    }

    private int listX() {
        return leftPos + PAD;
    }

    private int listY() {
        return topPos + LIST_TOP;
    }

    private int barX() {
        return listX() + LIST_WIDTH + 2;
    }

    private int hiddenRows() {
        return Math.max(0, offers().size() - ROWS);
    }

    private int thumbHeight() {
        return hiddenRows() == 0 ? LIST_HEIGHT : Math.max(8, LIST_HEIGHT * ROWS / offers().size());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, imageWidth, imageHeight);
        renderList(graphics, mouseX, mouseY);
        GuiParts.draw(graphics, GuiParts.INSET, leftPos + DETAIL_X - 2, listY(), DETAIL_WIDTH + 4, LIST_HEIGHT);
        ShopOfferView offer = selected();
        if (offer != null) {
            renderDetail(graphics, offer);
        }
    }

    private void renderList(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        GuiParts.draw(graphics, GuiParts.INSET, listX(), listY(), LIST_WIDTH, LIST_HEIGHT);
        ShopOfferView chosen = selected();
        for (int row = 0; row < ROWS && scroll + row < offers().size(); row++) {
            ShopOfferView offer = offers().get(scroll + row);
            int x = listX() + 1;
            int y = listY() + 1 + row * ROW_HEIGHT;
            if (offer == chosen) {
                graphics.fill(x, y, x + LIST_WIDTH - 2, y + ROW_HEIGHT, SELECTED);
            } else if (mouseX >= x && mouseX < x + LIST_WIDTH - 2 && mouseY >= y && mouseY < y + ROW_HEIGHT) {
                graphics.fill(x, y, x + LIST_WIDTH - 2, y + ROW_HEIGHT, HOVER);
            }
            graphics.item(offer.icon(), x + 2, y + 2);
            graphics.itemDecorations(font, offer.icon(), x + 2, y + 2);
            int textX = x + 22;
            int textWidth = LIST_WIDTH - 26;
            graphics.text(font, font.plainSubstrByWidth(offer.name().getString(), textWidth), textX, y + 2,
                    TEXT, false);
            Component price = offer.stockLeft() == 0 ? Component.translatable("gui.creraces.shop.sold_out")
                    : priceSummary(offer);
            int priceColor = offer.stockLeft() == 0 || !offer.affordable() ? BAD : GOLD;
            graphics.text(font, font.plainSubstrByWidth(price.getString(), textWidth), textX, y + 11,
                    priceColor, false);
        }
        if (offers().isEmpty()) {
            graphics.text(font, Component.translatable("gui.creraces.shop.empty"), listX() + 4, listY() + 4,
                    MUTED, false);
        }

        GuiParts.draw(graphics, GuiParts.SCROLLBAR, barX(), listY(), SCROLLBAR_WIDTH, LIST_HEIGHT);
        int hidden = hiddenRows();
        int thumbY = hidden == 0 ? listY() : listY() + (LIST_HEIGHT - thumbHeight()) * scroll / hidden;
        GuiParts.draw(graphics, GuiParts.SCROLL_THUMB, barX(), thumbY, SCROLLBAR_WIDTH, thumbHeight());
    }

    /** "20 coins", "20 coins + 2 items", "2 items" or "Free". */
    private static Component priceSummary(ShopOfferView offer) {
        if (offer.coins() > 0 && !offer.costs().isEmpty()) {
            return Component.translatable("gui.creraces.shop.coins_and_items", offer.coins(), offer.costs().size());
        }
        if (offer.coins() > 0) {
            return Component.translatable("gui.creraces.shop.coins", offer.coins());
        }
        if (!offer.costs().isEmpty()) {
            return Component.translatable("gui.creraces.shop.items", offer.costs().size());
        }
        return Component.translatable("gui.creraces.shop.free");
    }

    private void renderDetail(GuiGraphicsExtractor graphics, ShopOfferView offer) {
        int x = leftPos + DETAIL_X + 2;
        int y = listY() + 4;
        int width = DETAIL_WIDTH - 4;

        graphics.item(offer.icon(), x, y);
        graphics.itemDecorations(font, offer.icon(), x, y);
        List<FormattedCharSequence> name = font.split(offer.name(), width - 20);
        for (int i = 0; i < Math.min(2, name.size()); i++) {
            graphics.text(font, name.get(i), x + 20, y + (name.size() > 1 ? i * 9 : 4), TEXT, false);
        }
        y += 20;

        if (offer.description() != null) {
            List<FormattedCharSequence> lines = font.split(offer.description(), width);
            for (int i = 0; i < Math.min(DESCRIPTION_LINES, lines.size()); i++) {
                graphics.text(font, lines.get(i), x, y, MUTED, false);
                y += 9;
            }
            y += 3;
        }

        if (offer.coins() > 0 || offer.baseCoins() > 0) {
            MutableComponent coins = Component.translatable("gui.creraces.shop.coins", offer.coins());
            if (offer.coins() != offer.baseCoins()) {
                coins = Component.literal(String.valueOf(offer.baseCoins())).withStyle(ChatFormatting.STRIKETHROUGH)
                        .append(Component.literal(" ").withStyle(style -> style.withStrikethrough(false)))
                        .append(coins.withStyle(style -> style.withStrikethrough(false)));
            }
            graphics.text(font, coins, x, y, GOLD, false);
            y += LINE;
        }
        if (!offer.costs().isEmpty()) {
            int itemX = x;
            for (ShopOfferView.CostView cost : offer.costs()) {
                ItemStack shown = cycled(cost);
                graphics.item(shown, itemX, y);
                String count = (cost.enough() ? "" : ChatFormatting.RED.toString()) + cost.count();
                graphics.itemDecorations(font, shown, itemX, y, count);
                itemX += 18;
            }
            y += 18;
        }

        if (offer.percentOff() != 0) {
            Component haggle = offer.percentOff() > 0
                    ? Component.translatable("gui.creraces.shop.discount", offer.percentOff())
                    : Component.translatable("gui.creraces.shop.markup", -offer.percentOff());
            graphics.text(font, haggle, x, y, offer.percentOff() > 0 ? GOOD : BAD, false);
            y += 9;
            for (Component reason : offer.reasons()) {
                graphics.text(font, font.plainSubstrByWidth(reason.getString(), width), x, y, MUTED, false);
                y += 9;
            }
        }

        int bottom = listY() + LIST_HEIGHT - BUTTON_HEIGHT;
        if (offer.stockMax() > 0) {
            Component stock = Component.translatable("gui.creraces.shop.stock", offer.stockLeft(), offer.stockMax());
            int stockY = offer.restockIn() >= 0 ? bottom - 9 : bottom + 4;
            graphics.text(font, stock, x, stockY, offer.stockLeft() == 0 ? BAD : MUTED, false);
            if (offer.restockIn() >= 0) {
                graphics.text(font, Component.translatable("gui.creraces.shop.restocks_in",
                        restockTime(offer)), x, bottom + 4, MUTED, false);
            }
        }
    }

    /** Cycles through a tag's items every second. */
    private ItemStack cycled(ShopOfferView.CostView cost) {
        if (cost.displays().isEmpty()) {
            return ItemStack.EMPTY;
        }
        long second = minecraft.level == null ? 0 : minecraft.level.getGameTime() / 20;
        return cost.displays().get((int) (second % cost.displays().size()));
    }

    /** Counted down from when the server sent it. */
    private String restockTime(ShopOfferView offer) {
        long gameTime = minecraft.level == null ? menu.getOffersReceivedAt() : minecraft.level.getGameTime();
        long seconds = Math.max(0, offer.restockIn() - (gameTime - menu.getOffersReceivedAt())) / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, PAD, 8, TEXT, false);
        double coins = DataUtils.getVariables(minecraft.player).map(IPlayerVariables::getCoins).orElse(0.0);
        Component balance = Component.translatable("gui.creraces.shop.balance", (long) coins);
        graphics.text(font, balance, WIDTH - PAD - font.width(balance), 8, GOLD, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        ItemStack hovered = hoveredStack(mouseX, mouseY);
        if (!hovered.isEmpty()) {
            graphics.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
        }
    }

    private ItemStack hoveredStack(int mouseX, int mouseY) {
        int row = (mouseY - listY() - 1) / ROW_HEIGHT;
        int iconX = listX() + 3;
        if (mouseX >= iconX && mouseX < iconX + 16 && mouseY > listY() && row < ROWS && scroll + row < offers().size()
                && (mouseY - listY() - 1) % ROW_HEIGHT >= 2) {
            return offers().get(scroll + row).icon();
        }
        ShopOfferView offer = selected();
        if (offer == null) {
            return ItemStack.EMPTY;
        }
        int x = leftPos + DETAIL_X + 2;
        int y = listY() + 4;
        if (isOver(mouseX, mouseY, x, y)) {
            return offer.icon();
        }
        int costY = costRowY(offer);
        for (int i = 0; i < offer.costs().size(); i++) {
            if (isOver(mouseX, mouseY, x + i * 18, costY)) {
                return cycled(offer.costs().get(i));
            }
        }
        return ItemStack.EMPTY;
    }

    /** Must match renderDetail. */
    private int costRowY(ShopOfferView offer) {
        int y = listY() + 4 + 20;
        if (offer.description() != null) {
            y += Math.min(DESCRIPTION_LINES, font.split(offer.description(), DETAIL_WIDTH - 4).size()) * 9 + 3;
        }
        if (offer.coins() > 0 || offer.baseCoins() > 0) {
            y += LINE;
        }
        return y;
    }

    private static boolean isOver(int mouseX, int mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == 0 && mouseY >= listY() && mouseY < listY() + LIST_HEIGHT) {
            if (mouseX >= barX() && mouseX < barX() + SCROLLBAR_WIDTH) {
                draggingThumb = true;
                scrollTo(mouseY);
                return true;
            }
            int row = (int) ((mouseY - listY() - 1) / ROW_HEIGHT);
            if (mouseX >= listX() && mouseX < listX() + LIST_WIDTH && row < ROWS && scroll + row < offers().size()) {
                selectedIndex = offers().get(scroll + row).index();
                updateButton();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseY = event.y();
        if (draggingThumb) {
            scrollTo(mouseY);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingThumb = false;
        return super.mouseReleased(event);
    }

    /** Centres the thumb on the mouse. */
    private void scrollTo(double mouseY) {
        int hidden = hiddenRows();
        int travel = LIST_HEIGHT - thumbHeight();
        if (hidden == 0 || travel <= 0) {
            return;
        }
        double along = (mouseY - listY() - thumbHeight() / 2.0) / travel;
        scroll = (int) Math.round(Math.max(0, Math.min(1, along)) * hidden);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX >= listX() && mouseX < barX() + SCROLLBAR_WIDTH && mouseY >= listY()
                && mouseY < listY() + LIST_HEIGHT) {
            scroll = Math.max(0, Math.min(hiddenRows(), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
