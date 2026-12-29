package mc.sayda.creraces.client.screen;

import com.google.gson.JsonParseException;
import mc.sayda.creraces.client.ChalkGuide;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.ForgetSpellPacket;
import mc.sayda.creraces.network.SpendSpellPointPacket;
import mc.sayda.creraces.spellcraft.RegistryKind;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellBook;
import mc.sayda.creraces.spellcraft.SpellCost;
import mc.sayda.creraces.spellcraft.SpellPool;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The spellbook, with the known spells, the spellcasting level and its pools. Can also show a
 * gesture, or lay out a ritual as a chalk guide. Forgetting a spell takes two clicks.
 */
@SuppressWarnings("null")
public class SpellbookScreen extends Screen {
    private static final int WIDTH = 320;
    private static final int HEIGHT = 210;
    private static final int LIST_WIDTH = 110;
    private static final int ROW_HEIGHT = 14;
    // As many as fit above the pools
    private static final int LIST_ROWS = 8;
    private static final int LIST_TOP = 34;
    private static final int LIST_BAR_WIDTH = 4;
    private static final int TEXT = 0x404040;
    private static final int MUTED = 0x707070;
    private static final int BAD = 0xA02020;
    private static final int READY = 0x1E7A1E;
    private static final int GESTURE_BOX_WIDTH = 98;
    private static final int GESTURE_PAD = 6;
    private static final int STROKE = 0xFFF2F2F2;
    private static final int START = 0xFF7CFF7C;

    @Nullable
    private UUID selected;
    private boolean confirmingForget;
    private boolean showingGesture;
    private int listScroll;
    private String shownState = "";
    private int left;
    private int top;

    public SpellbookScreen() {
        super(Component.translatable("gui.creraces.spellbook.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Nullable
    private SpellBook book() {
        Player player = minecraft != null ? minecraft.player : null;
        return player != null ? Spellcasting.book(player) : null;
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        SpellBook book = book();
        if (book == null) {
            return;
        }
        shownState = stateOf(book);
        List<SpellBook.Entry> spells = book.spells();
        if (selected == null || book.find(selected) == null) {
            selected = spells.isEmpty() ? null : spells.get(0).id();
            confirmingForget = false;
        }

        listScroll = Math.max(0, Math.min(listScroll, hiddenRows(book)));
        for (int row = 0; row < LIST_ROWS && listScroll + row < spells.size(); row++) {
            SpellBook.Entry entry = spells.get(listScroll + row);
            Button button = addRenderableWidget(new PartButton(left + 8, top + LIST_TOP + row * ROW_HEIGHT, LIST_WIDTH,
                    ROW_HEIGHT - 1, Component.literal(entry.name()), b -> {
                        selected = entry.id();
                        confirmingForget = false;
                        showingGesture = false;
                        rebuildWidgets();
                    }));
            button.active = !entry.id().equals(selected);
        }

        if (selected != null) {
            Component forget = Component.translatable(confirmingForget ? "gui.creraces.spellbook.forget_confirm"
                    : "gui.creraces.spellbook.forget");
            addRenderableWidget(new PartButton(left + WIDTH - 88, top + 128, 80, 18, forget, b -> {
                if (confirmingForget) {
                    BoundaryHandler.sendForgetSpell(new ForgetSpellPacket(selected));
                    confirmingForget = false;
                } else {
                    confirmingForget = true;
                    rebuildWidgets();
                }
            }));
            Spell.Trigger trigger = triggerOf(book.find(selected));
            if (trigger instanceof Spell.Ritual ritual) {
                UUID id = selected;
                Component guide = Component.translatable(ChalkGuide.isShowing(id) ? "gui.creraces.spellbook.guide_hide"
                        : "gui.creraces.spellbook.guide");
                addRenderableWidget(new PartButton(left + WIDTH - 88, top + 106, 80, 18, guide, b -> {
                    ChalkGuide.toggle(id, ritual);
                    rebuildWidgets();
                }));
            } else if (trigger instanceof Spell.Gesture) {
                Component view = Component.translatable(showingGesture ? "gui.creraces.spellbook.gesture_hide"
                        : "gui.creraces.spellbook.gesture");
                addRenderableWidget(new PartButton(left + WIDTH - 88, top + 106, 80, 18, view, b -> {
                    showingGesture = !showingGesture;
                    rebuildWidgets();
                }));
            }
        }

        SpellPool[] pools = SpellPool.values();
        for (int i = 0; i < pools.length; i++) {
            SpellPool pool = pools[i];
            int x = left + 8 + (i % 3) * 104;
            int y = top + 168 + (i / 3) * 18;
            Button plus = addRenderableWidget(new PartButton(x + 88, y, 12, 14, Component.literal("+"),
                    b -> BoundaryHandler.sendSpendSpellPoint(new SpendSpellPointPacket(pool))));
            plus.active = book.unspentPoints() > 0;
        }
    }

    /** Null if the spell's JSON can't be read. */
    @Nullable
    private static Spell.Trigger triggerOf(@Nullable SpellBook.Entry entry) {
        if (entry == null) {
            return null;
        }
        try {
            return entry.spell(SpellcraftingData.current()).trigger();
        } catch (JsonParseException | IllegalStateException e) {
            return null;
        }
    }

    /** Everything the buttons depend on. The screen is rebuilt when it changes. */
    private static String stateOf(SpellBook book) {
        StringBuilder state = new StringBuilder();
        book.spells().forEach(entry -> state.append(entry.id()).append(';'));
        return state.append(book.unspentPoints()).toString();
    }

    /** How far the list can scroll. */
    private static int hiddenRows(SpellBook book) {
        return Math.max(0, book.spells().size() - LIST_ROWS);
    }

    private boolean overList(double mouseX, double mouseY) {
        return mouseX >= left + 8 && mouseX < left + 10 + LIST_WIDTH + LIST_BAR_WIDTH
                && mouseY >= top + LIST_TOP && mouseY < top + LIST_TOP + LIST_ROWS * ROW_HEIGHT;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        SpellBook book = book();
        if (book != null && hiddenRows(book) > 0 && overList(mouseX, mouseY)) {
            listScroll = Math.max(0, Math.min(hiddenRows(book), listScroll - (int) Math.signum(delta)));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void tick() {
        SpellBook book = book();
        if (book != null && !stateOf(book).equals(shownState)) {
            rebuildWidgets();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        renderPanel(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderPanel(GuiGraphics graphics) {
        GuiParts.draw(graphics, GuiParts.PANEL, left, top, WIDTH, HEIGHT);
        GuiParts.draw(graphics, GuiParts.DIVIDER, left + 8, top + 29, WIDTH - 16, 2);
        GuiParts.draw(graphics, GuiParts.DIVIDER, left + 8, top + 151, WIDTH - 16, 2);
        SpellBook book = book();
        if (book == null) {
            return;
        }
        renderHeader(graphics, book);
        renderListBar(graphics, book);
        if (book.spells().isEmpty()) {
            graphics.drawWordWrap(font, Component.translatable("gui.creraces.spellbook.empty"), left + 8, top + 36,
                    WIDTH - 16, MUTED);
        } else if (selected != null && book.find(selected) != null) {
            renderDetails(graphics, Objects.requireNonNull(book.find(selected)));
        }
        renderPools(graphics, book);
    }

    private void renderHeader(GuiGraphics graphics, SpellBook book) {
        graphics.drawString(font, title, left + 8, top + 8, TEXT, false);
        Component level = Component.translatable("gui.creraces.spellbook.level", book.level());
        graphics.drawString(font, level, left + WIDTH - 8 - font.width(level), top + 8, TEXT, false);
        int barX = left + 8;
        int barY = top + 20;
        int barWidth = WIDTH - 16;
        double progress = Math.min(1, book.xp() / Spellcasting.xpForNextLevel(book.level()));
        GuiParts.bar(graphics, barX, barY, barWidth, 5, (float) progress);
    }

    /** Only drawn if the list can scroll. */
    private void renderListBar(GuiGraphics graphics, SpellBook book) {
        int hidden = hiddenRows(book);
        if (hidden == 0) {
            return;
        }
        int x = left + 10 + LIST_WIDTH;
        int y = top + LIST_TOP;
        int height = LIST_ROWS * ROW_HEIGHT - 1;
        int thumb = Math.max(8, height * LIST_ROWS / book.spells().size());
        GuiParts.draw(graphics, GuiParts.SCROLLBAR, x, y, LIST_BAR_WIDTH, height);
        GuiParts.draw(graphics, GuiParts.SCROLL_THUMB, x, y + (height - thumb) * listScroll / hidden,
                LIST_BAR_WIDTH, thumb);
    }

    private void renderDetails(GuiGraphics graphics, SpellBook.Entry entry) {
        int x = left + LIST_WIDTH + 18;
        int y = top + 34;
        int width = WIDTH - LIST_WIDTH - 26;
        graphics.drawString(font, entry.name(), x, y, TEXT, false);
        y += 14;
        if (showingGesture && triggerOf(entry) instanceof Spell.Gesture gesture) {
            renderGesture(graphics, gesture.points(), x, y, GESTURE_BOX_WIDTH, top + 146 - y);
            return;
        }
        SpellcraftingData data = SpellcraftingData.current();
        Spell spell;
        try {
            spell = entry.spell(data);
        } catch (JsonParseException | IllegalStateException e) {
            graphics.drawWordWrap(font, Component.translatable("msg.creraces.spell_broken", entry.name()), x,
                    y, width, BAD);
            return;
        }
        graphics.drawString(font, Component.translatable("tooltip.creraces.spell_trigger",
                Component.translatable("spellcraft.creraces.trigger." + spell.trigger().type())), x, y, MUTED, false);
        y += 11;
        if (spell.trigger() instanceof Spell.Vocal vocal) {
            Component phrase = Component.translatable("gui.creraces.spellbook.phrase", vocal.phrase());
            graphics.drawString(font, phrase, x, y, MUTED, false);
            y += 11;
        }
        if (!(spell.trigger() instanceof Spell.Ritual)) {
            Component conduit = spell.conduit() == null ? Component.translatable("msg.creraces.spell_empty_hand")
                    : SpellCost.entryName(RegistryKind.ITEMS, spell.conduit());
            graphics.drawString(font, Component.translatable("tooltip.creraces.spell_conduit", conduit), x, y,
                    MUTED, false);
            y += 11;
        }
        graphics.drawString(font, Component.translatable("gui.creraces.spellbook.costs", (int) spell.mana(),
                format(spell.time())), x, y, MUTED, false);
        y += 11;

        Player player = minecraft != null ? minecraft.player : null;
        if (player == null) {
            return;
        }
        SpellCost.Result result = SpellCost.evaluate(spell, data, Spellcasting.limits(player));
        if (!result.problems().isEmpty()) {
            graphics.drawWordWrap(font, result.problems().get(0), x, y + 4, width, BAD);
        } else if (!result.castable()) {
            graphics.drawWordWrap(font, Component.translatable("msg.creraces.spell_too_complex", spell.name(),
                    format(result.total())), x, y + 4, width, BAD);
        }
    }

    /** Fits a gesture into a box, with a green dot at its start. */
    private static void renderGesture(GuiGraphics graphics, List<Spell.Point> points, int x, int y,
            int width, int height) {
        GuiParts.draw(graphics, GuiParts.FIELD, x, y, width, height);
        if (points.size() < 2) {
            return;
        }
        float minX = Float.MAX_VALUE;
        float minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float maxY = -Float.MAX_VALUE;
        for (Spell.Point point : points) {
            minX = Math.min(minX, point.x());
            minY = Math.min(minY, point.y());
            maxX = Math.max(maxX, point.x());
            maxY = Math.max(maxY, point.y());
        }
        double scale = Math.min((width - 2.0 * GESTURE_PAD) / Math.max(1, maxX - minX),
                (height - 2.0 * GESTURE_PAD) / Math.max(1, maxY - minY));
        double centreX = x + width / 2.0 - (minX + maxX) / 2 * scale;
        double centreY = y + height / 2.0 - (minY + maxY) / 2 * scale;
        for (int i = 1; i < points.size(); i++) {
            Spell.Point from = points.get(i - 1);
            Spell.Point to = points.get(i);
            AreaSketch.line(graphics, (int) Math.round(centreX + from.x() * scale),
                    (int) Math.round(centreY + from.y() * scale),
                    (int) Math.round(centreX + to.x() * scale), (int) Math.round(centreY + to.y() * scale), STROKE);
        }
        int startX = (int) Math.round(centreX + points.get(0).x() * scale);
        int startY = (int) Math.round(centreY + points.get(0).y() * scale);
        graphics.fill(startX - 2, startY - 2, startX + 2, startY + 2, START);
    }

    private void renderPools(GuiGraphics graphics, SpellBook book) {
        Component points = Component.translatable("gui.creraces.spellbook.points", book.unspentPoints());
        graphics.drawString(font, points, left + 8, top + 156, book.unspentPoints() > 0 ? READY : MUTED, false);
        SpellPool[] pools = SpellPool.values();
        for (int i = 0; i < pools.length; i++) {
            SpellPool pool = pools[i];
            int x = left + 8 + (i % 3) * 104;
            int y = top + 171 + (i / 3) * 18;
            graphics.drawString(font, Component.translatable("spellcraft.creraces.pool." + pool.key()), x, y,
                    MUTED, false);
            String value = String.valueOf(Spellcasting.poolPoints(book, pool));
            graphics.drawString(font, value, x + 84 - font.width(value), y, TEXT, false);
        }
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format("%.1f", value);
    }
}
