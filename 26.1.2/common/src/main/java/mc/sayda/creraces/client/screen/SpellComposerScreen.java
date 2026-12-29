package mc.sayda.creraces.client.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.SpellcraftingTableBlockEntity;
import mc.sayda.creraces.client.gui.GuiParts;
import mc.sayda.creraces.client.gui.PartButton;
import mc.sayda.creraces.client.gui.PartField;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.WriteSpellPacket;
import mc.sayda.creraces.spellcraft.AreaDefinition;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.spellcraft.FunctionDefinition;
import mc.sayda.creraces.spellcraft.RegistryKind;
import mc.sayda.creraces.spellcraft.Spell;
import mc.sayda.creraces.spellcraft.SpellBook;
import mc.sayda.creraces.spellcraft.SpellCost;
import mc.sayda.creraces.spellcraft.SpellPool;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.spellcraft.SpellcraftingData;
import mc.sayda.creraces.spellcraft.StepRange;
import mc.sayda.creraces.world.inventory.SpellcraftingTableMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/**
 * The spellcrafting table's screen. The first two tabs hold slots for area and function glyphs with
 * their settings, the other tabs hold the rest. The column on the right shows the price as the
 * spell changes.
 */
@SuppressWarnings("null")
public class SpellComposerScreen extends AbstractContainerScreen<SpellcraftingTableMenu> {
    private static final int WIDTH = 340;
    private static final int HEIGHT = 248;
    private static final int CONTENT_RIGHT = 236;
    private static final int SIDE_X = 244;
    private static final int SIDE_WIDTH = 88;
    // The price column, scrolls when it is too long
    private static final int PRICE_TOP = 30;
    private static final int PRICE_BOTTOM = SpellcraftingTableMenu.MATERIALS_Y - 14;
    private static final int PRICE_LINE = 10;
    private static final int PRICE_BAR_WIDTH = 5;
    // Tabs like on the creative inventory
    private static final int TAB_WIDTH = 26;
    private static final int TAB_HEIGHT = 32;
    private static final int TAB_OVERLAP = 4;
    private static final int TAB_GAP = 1;
    // Below the open tab's name
    private static final int CONTENT_TOP = SpellcraftingTableMenu.COMPONENT_Y;
    private static final int ROW_X = 34;
    // Shared by area and function rows: an entry picker, then the stepper
    private static final int ENTRY_X = 104;
    private static final int STEPPER_X = 172;
    private static final int TOGGLE_STEP = 14;
    private static final int DESTINATION_ROW = 22;
    private static final String[] AXES = { "X", "Y", "Z" };
    private static final int PREVIEW_Y = 114;
    private static final int PREVIEW_WIDTH = 108;
    private static final int PREVIEW_HEIGHT = 38;
    private static final int PREVIEW_PAD = 4;
    // Upper limit in pixels per block, for small areas
    private static final double PREVIEW_MAX_SCALE = 10;
    // Room around an area's origin for dragging it, in blocks
    private static final double DRAG_ROOM = 2;
    private static final double CASTER_HEIGHT = 1.8;
    private static final double CASTER_EYES = 1.6;
    private static final int PREVIEW_GRID = 0x18FFFFFF;
    private static final int PREVIEW_GROUND = 0x40A07850;
    private static final int AIM_LINE = 0x90FFE066;
    private static final int PAD_X = 12;
    private static final int PAD_Y = 66;
    private static final int PAD_WIDTH = 180;
    private static final int PAD_HEIGHT = 84;
    // Has to stay within what SpellCost accepts
    private static final int MAX_PAD_POINTS = 256;
    // Rituals have no conduit row, so their pad starts higher
    private static final int RITUAL_PAD_Y = 40;
    private static final int RITUAL_TOOLS_X = PAD_X + RitualPad.WIDTH + 6;
    private static final int HEALTH_LIMIT = 19;
    private static final int HUNGER_LIMIT = 20;
    private static final int EXPERIENCE_LIMIT = 30;
    // Particles and sounds side by side, six rows each
    private static final int DESIGN_COLUMN = 112;
    private static final int DESIGN_BUTTON_WIDTH = 92;
    private static final int TEXT = 0xFF404040;
    private static final int MUTED = 0xFF707070;
    private static final int GOOD = 0xFF1E7A1E;
    private static final int BAD = 0xFFA02020;
    private static final int CHALK = 0xFFF2F2F2;

    // Static, to keep the spell when the screen closes
    @Nullable
    private static SpellDraft lastDraft;

    private enum Tab {
        AREAS("circle"), FUNCTIONS("cog"), TIMING("hourglass"), SACRIFICE("heart"), DESIGN("palette"), TRIGGER("wand");

        private final Identifier icon;

        Tab(String icon) {
            this.icon = CreRaces.id("textures/gui/icons/" + icon + ".png");
        }

        Component title() {
            return Component.translatable("gui.creraces.composer.tab." + name().toLowerCase(Locale.ROOT));
        }
    }

    private record Label(int x, int y, int width, Supplier<Component> text, int color) {
        Label(int x, int y, int width, Supplier<Component> text) {
            this(x, y, width, text, TEXT);
        }
    }

    /** A stepper's number, centred between its buttons. */
    private record Value(int x, int y, int width, Supplier<String> text) {
    }

    private final SpellcraftingData data = SpellcraftingData.current();
    private final SpellDraft draft;
    private final RitualPad ritualPad;
    private final List<Label> labels = new ArrayList<>();
    private final List<Value> values = new ArrayList<>();
    private Tab tab = Tab.AREAS;
    private int previewRow;
    private String slotSignature = "";
    @Nullable
    private RegistryPicker picker;
    @Nullable
    private SpellCost.Result result;
    private boolean unreadable;
    @Nullable
    private Button writeButton;
    private boolean drawingGesture;
    private boolean draggingTopView;
    private boolean draggingSideView;
    @Nullable
    private PreviewView heldView;
    // One per area row, null where there is no choice of placement
    private final Button[] placementButtons = new Button[SpellDraft.SLOTS];
    private int priceScroll;
    private int priceHeight;
    private boolean priceScrolls;
    private boolean draggingPriceBar;

    public SpellComposerScreen(SpellcraftingTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, WIDTH, HEIGHT);
        if (lastDraft == null) {
            lastDraft = SpellDraft.start(data);
        }
        draft = lastDraft;
        ritualPad = new RitualPad(draft, this::refresh);
    }

    @Override
    protected void init() {
        super.init();
        // Leave room for the tabs on short screens
        topPos = Math.max(topPos, Math.min(TAB_HEIGHT - TAB_OVERLAP, height - HEIGHT));
        labels.clear();
        values.clear();
        Arrays.fill(placementButtons, null);
        menu.showComponents(tab == Tab.AREAS ? ComponentKind.AREA
                : tab == Tab.FUNCTIONS ? ComponentKind.FUNCTION : null);
        draft.follow(data, slots(ComponentKind.AREA), slots(ComponentKind.FUNCTION));
        slotSignature = signature();

        PartField name = new PartField(font, leftPos + SIDE_X, topPos + 8, SIDE_WIDTH, 16,
                Component.translatable("gui.creraces.composer.name"));
        name.setMaxLength(Spell.MAX_NAME_LENGTH);
        name.setHint(Component.translatable("gui.creraces.composer.name").withStyle(ChatFormatting.DARK_GRAY));
        name.setValue(draft.name);
        name.setResponder(value -> {
            draft.name = value;
            refresh();
        });
        addRenderableWidget(name);
        writeButton = addRenderableWidget(new PartButton(leftPos + SIDE_X, topPos + 212, SIDE_WIDTH, 20,
                Component.translatable("gui.creraces.composer.write"), b -> write()));

        int x = leftPos + 12;
        int y = topPos + CONTENT_TOP;
        switch (tab) {
            case AREAS -> initAreas(y);
            case FUNCTIONS -> initFunctions(y);
            case TIMING -> initTiming(x, y);
            case SACRIFICE -> initSacrifice(x, y);
            case DESIGN -> initDesign(x, y);
            case TRIGGER -> initTrigger(x, y - 2);
        }
        if (picker != null) {
            // Only for typing, the picker draws it
            addWidget(picker.searchBox());
            setFocused(picker.searchBox());
        }
        refresh();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        // The slots changed
        if (!signature().equals(slotSignature)) {
            rebuildWidgets();
        }
    }

    /** Null for empty and locked slots. */
    private Identifier[] slots(ComponentKind kind) {
        Identifier[] ids = new Identifier[SpellDraft.SLOTS];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = menu.componentIn(kind, i);
        }
        return ids;
    }

    private String signature() {
        return Arrays.toString(slots(ComponentKind.AREA)) + Arrays.toString(slots(ComponentKind.FUNCTION));
    }

    private void switchTab(Tab target) {
        tab = target;
        picker = null;
        rebuildWidgets();
    }

    private void initAreas(int y) {
        Identifier[] areas = slots(ComponentKind.AREA);
        if (areas[previewRow] == null) {
            previewRow = firstFilled(areas);
        }
        for (int i = 0; i < SpellDraft.SLOTS; i++) {
            AreaDefinition area = areas[i] == null ? null : data.area(areas[i]);
            int rowY = y + i * SpellcraftingTableMenu.COMPONENT_ROW;
            if (area == null) {
                continue;
            }
            int index = i;
            SpellDraft.AreaRow row = draft.areas[i];
            labels.add(new Label(leftPos + ROW_X, rowY + 4, ENTRY_X - ROW_X - 4,
                    () -> Component.translatable(area.name())));
            if (area.relative() && area.aimed()) {
                placementButtons[i] = addRenderableWidget(new PartButton(leftPos + ENTRY_X, rowY - 1, 64, 18,
                        placementName(row, area), b -> {
                            row.aimed = !row.aimed;
                            previewRow = index;
                            refresh();
                        }));
            } else {
                labels.add(new Label(leftPos + ENTRY_X + 4, rowY + 4, 60, () -> placementName(row, area), MUTED));
            }
            if (!area.size().isFixed()) {
                stepper(leftPos + STEPPER_X, rowY - 1, area.size(), () -> row.size, value -> row.size = value);
            }
        }
    }

    /** On the caster, around them, or aimed and how far. */
    private static Component placementName(SpellDraft.AreaRow row, AreaDefinition area) {
        if (!area.movable()) {
            return Component.translatable("gui.creraces.composer.placement.caster");
        }
        return row.aimed ? Component.translatable("gui.creraces.composer.placement.aimed", format(row.aim))
                : Component.translatable("gui.creraces.composer.placement.relative");
    }

    /** The first filled slot, or 0 if all are empty. */
    private static int firstFilled(Identifier[] ids) {
        for (int i = 0; i < ids.length; i++) {
            if (ids[i] != null) {
                return i;
            }
        }
        return 0;
    }

    private void initFunctions(int y) {
        Identifier[] functions = slots(ComponentKind.FUNCTION);
        for (int i = 0; i < SpellDraft.SLOTS; i++) {
            FunctionDefinition function = functions[i] == null ? null : data.function(functions[i]);
            int rowY = y + i * SpellcraftingTableMenu.COMPONENT_ROW;
            if (function == null) {
                continue;
            }
            SpellDraft.FunctionRow row = draft.functions[i];
            // Toggles go left of the strength stepper
            int togglesX = STEPPER_X - function.toggles().size() * TOGGLE_STEP;
            int nameWidth = (function.registry() != null ? ENTRY_X : togglesX) - ROW_X - 4;
            labels.add(new Label(leftPos + ROW_X, rowY + 4, nameWidth, () -> Component.translatable(function.name())));
            if (function.registry() != null) {
                RegistryKind registry = function.registry();
                Component entry = row.entry != null ? SpellCost.entryName(registry, row.entry)
                        : Component.translatable("gui.creraces.composer.pick");
                int pickerY = rowY + 18;
                int pickerWidth = Math.min(64, togglesX - 4 - ENTRY_X);
                addRenderableWidget(new PartButton(leftPos + ENTRY_X, rowY - 1, pickerWidth, 18, entry,
                        b -> openPicker(registry, leftPos + ENTRY_X, pickerY, id -> row.entry = id)));
            }
            for (int t = 0; t < function.toggles().size(); t++) {
                toggleButton(leftPos + togglesX + t * TOGGLE_STEP, rowY - 1, row, function.toggles().get(t));
            }
            if (!function.strength().isFixed()) {
                stepper(leftPos + STEPPER_X, rowY - 1, function.strength(), () -> row.strength,
                        value -> row.strength = value);
            }
        }
        // Below the rows, a line for each function with a destination
        int lineY = y + SpellDraft.SLOTS * SpellcraftingTableMenu.COMPONENT_ROW + 4;
        for (int i = 0; i < SpellDraft.SLOTS; i++) {
            FunctionDefinition function = functions[i] == null ? null : data.function(functions[i]);
            if (function != null && function.coordinates()) {
                destinationRow(leftPos + 12, lineY, draft.functions[i], function);
                lineY += DESTINATION_ROW;
            }
        }
    }

    /** Fields for x, y and z, and a button that fills in the player's position. */
    private void destinationRow(int x, int y, SpellDraft.FunctionRow row, FunctionDefinition function) {
        labels.add(new Label(x, y + 4, 56, () -> Component.translatable(function.name())));
        for (int axis = 0; axis < AXES.length; axis++) {
            int index = axis;
            PartField field = new PartField(font, x + 58 + axis * 42, y, 40, 16, Component.literal(AXES[axis]));
            field.setMaxLength(9);
            field.setFilter(text -> text.matches("-?\\d*"));
            field.setHint(Component.literal(AXES[axis]).withStyle(ChatFormatting.DARK_GRAY));
            field.setValue(row.destination[index]);
            field.setResponder(text -> {
                row.destination[index] = text;
                refresh();
            });
            addRenderableWidget(field);
        }
        PartButton here = addRenderableWidget(new PartButton(x + 186, y, 36, 16,
                Component.translatable("gui.creraces.composer.here"), b -> {
                    BlockPos at = minecraft.player.blockPosition();
                    row.destination[0] = String.valueOf(at.getX());
                    row.destination[1] = String.valueOf(at.getY());
                    row.destination[2] = String.valueOf(at.getZ());
                    refresh();
                    rebuildWidgets();
                }));
        here.setTooltip(Tooltip.create(Component.translatable("gui.creraces.composer.here_tip")));
    }

    /** Turns one of a function's toggles on or off. */
    private void toggleButton(int x, int y, SpellDraft.FunctionRow row, FunctionDefinition.Toggle toggle) {
        boolean on = row.toggles.contains(toggle.id());
        ChatFormatting color = on ? ChatFormatting.YELLOW : ChatFormatting.DARK_GRAY;
        Component label = Component.literal(toggle.label()).withStyle(color);
        PartButton button = addRenderableWidget(new PartButton(x, y, 12, 16, label, b -> {
            if (on) {
                row.toggles.remove(toggle.id());
            } else {
                row.toggles.add(toggle.id());
                toggle.excludes().forEach(row.toggles::remove);
            }
            refresh();
            rebuildWidgets();
        }));
        button.setTooltip(Tooltip.create(Component.translatable(toggle.name())));
    }

    private void initTiming(int x, int y) {
        durationRow(x, y);
        settingRow(x, y + 24, "time", SpellPool.TIME, () -> draft.time, value -> draft.time = value);
        settingRow(x, y + 48, "mana", SpellPool.MANA, () -> draft.mana, value -> draft.mana = value);
    }

    /** The duration stepper, or ∞ for spells that last forever, and a button to switch. */
    private void durationRow(int x, int y) {
        boolean forever = draft.duration == Spell.FOREVER;
        labels.add(new Label(x, y + 5, 100, () -> Component.translatable("gui.creraces.composer.duration")));
        if (forever) {
            stepperValue(x + 110, y, () -> "∞");
        } else {
            stepper(x + 110, y, data.steps(SpellPool.DURATION), () -> draft.duration, value -> draft.duration = value);
        }
        PartButton toggle = addRenderableWidget(new PartButton(x + 174, y, 12, 16, Component.literal("∞"), b -> {
            draft.duration = forever ? data.steps(SpellPool.DURATION).defaultValue() : Spell.FOREVER;
            refresh();
            rebuildWidgets();
        }));
        toggle.setTooltip(Tooltip.create(forever ? Component.translatable("gui.creraces.composer.timed")
                : Component.translatable("gui.creraces.composer.forever", Spellcasting.poolCap(SpellPool.DURATION))));
    }

    private void settingRow(int x, int y, String key, SpellPool pool, DoubleSupplier get, DoubleConsumer set) {
        labels.add(new Label(x, y + 5, 100, () -> Component.translatable("gui.creraces.composer." + key)));
        stepper(x + 110, y, data.steps(pool), get, set);
    }

    private void initSacrifice(int x, int y) {
        labels.add(new Label(x, y + 5, 100, () -> Component.translatable("gui.creraces.composer.health")));
        stepper(x + 110, y, new StepRange(0, 1, 0, HEALTH_LIMIT), () -> draft.healthSacrifice,
                value -> draft.healthSacrifice = (int) value);
        labels.add(new Label(x, y + 29, 100, () -> Component.translatable("gui.creraces.composer.hunger")));
        stepper(x + 110, y + 24, new StepRange(0, 1, 0, HUNGER_LIMIT), () -> draft.hungerSacrifice,
                value -> draft.hungerSacrifice = (int) value);
        labels.add(new Label(x, y + 53, 100, () -> Component.translatable("gui.creraces.composer.experience")));
        stepper(x + 110, y + 48, new StepRange(0, 1, 0, EXPERIENCE_LIMIT), () -> draft.experienceSacrifice,
                value -> draft.experienceSacrifice = (int) value);

        int itemY = y + 72;
        labels.add(new Label(x, itemY + 5, 100, () -> Component.translatable("gui.creraces.composer.item")));
        Component item = draft.itemSacrifice != null ? SpellCost.entryName(RegistryKind.ITEMS, draft.itemSacrifice)
                : Component.translatable("gui.creraces.composer.none");
        addRenderableWidget(new PartButton(x + 110, itemY, 64, 18, item,
                b -> openPicker(RegistryKind.ITEMS, x + 60, itemY + 20, id -> draft.itemSacrifice = id)));
        if (draft.itemSacrifice != null) {
            stepper(x + 110, itemY + 20, new StepRange(1, 1, 1, 64), () -> draft.itemCount,
                    value -> draft.itemCount = (int) value);
            clearButton(x + 178, itemY + 1, () -> draft.itemSacrifice = null);
        }

        int tamedY = itemY + (draft.itemSacrifice != null ? 44 : 24);
        labels.add(new Label(x, tamedY + 5, 100, () -> Component.translatable("gui.creraces.composer.tamed")));
        Component tamed = draft.tamedSacrifice != null
                ? SpellCost.entryName(RegistryKind.ENTITIES, draft.tamedSacrifice)
                : Component.translatable("gui.creraces.composer.none");
        addRenderableWidget(new PartButton(x + 110, tamedY, 64, 18, tamed,
                b -> openPicker(RegistryKind.ENTITIES, x + 60, tamedY + 20, id -> draft.tamedSacrifice = id)));
        if (draft.tamedSacrifice != null) {
            clearButton(x + 178, tamedY + 1, () -> draft.tamedSacrifice = null);
        }
    }

    private void initDesign(int x, int y) {
        designList(x, y, "particles", draft.particles, CreRacesConfig.SPELL_MAX_PARTICLES.get(),
                RegistryKind.PARTICLES);
        designList(x + DESIGN_COLUMN, y, "sounds", draft.sounds, CreRacesConfig.SPELL_MAX_SOUNDS.get(),
                RegistryKind.SOUNDS);
    }

    /** A titled column of ids, each with a picker, and an add button below. */
    private void designList(int x, int y, String key, List<Identifier> ids, int max, RegistryKind kind) {
        labels.add(new Label(x, y + 2, DESIGN_COLUMN - 4, () ->
                Component.translatable("gui.creraces.composer." + key)));
        int rowY = y + 14;
        for (int i = 0; i < ids.size(); i++) {
            int index = i;
            int pickerY = rowY + 20;
            addRenderableWidget(new PartButton(x, rowY, DESIGN_BUTTON_WIDTH, 18,
                    Component.literal(ids.get(i).toString()),
                    b -> openPicker(kind, x, pickerY, id -> ids.set(index, id))));
            clearButton(x + DESIGN_BUTTON_WIDTH + 4, rowY + 1, () -> ids.remove(index));
            rowY += 20;
        }
        if (ids.size() < max) {
            int pickerY = rowY + 20;
            addRenderableWidget(new PartButton(x, rowY, 60, 18, Component.translatable("gui.creraces.composer.add"),
                    b -> openPicker(kind, x, pickerY, ids::add)));
        }
    }

    private void initTrigger(int x, int y) {
        String[] types = {"gesture", "vocal", "ritual"};
        for (int i = 0; i < types.length; i++) {
            String type = types[i];
            Button button = addRenderableWidget(new PartButton(x + i * 72, y, 70, 18,
                    Component.translatable("spellcraft.creraces.trigger." + type), b -> {
                        draft.trigger = type;
                        rebuildWidgets();
                    }));
            button.active = !draft.trigger.equals(type);
        }

        int conduitY = y + 24;
        if (!draft.trigger.equals("ritual")) {
            labels.add(new Label(x, conduitY + 5, 60, () -> Component.translatable("gui.creraces.composer.conduit")));
            Component conduit = draft.conduit != null ? SpellCost.entryName(RegistryKind.ITEMS, draft.conduit)
                    : Component.translatable("gui.creraces.composer.empty_hand");
            addRenderableWidget(new PartButton(x + 62, conduitY, 100, 18, conduit,
                    b -> openPicker(RegistryKind.ITEMS, x + 40, conduitY + 20, id -> draft.conduit = id)));
            if (draft.conduit != null) {
                clearButton(x + 166, conduitY + 1, () -> draft.conduit = null);
            }
        }

        int padY = topPos + PAD_Y;
        switch (draft.trigger) {
            case "gesture" -> addRenderableWidget(new PartButton(leftPos + PAD_X + PAD_WIDTH + 6, padY, 38, 18,
                    Component.translatable("gui.creraces.composer.clear"), b -> {
                        draft.gesture.clear();
                        refresh();
                    }));
            case "ritual" -> ritualPad.addWidgets(this::addRenderableWidget, leftPos + PAD_X, leftPos + RITUAL_TOOLS_X,
                    topPos + RITUAL_PAD_Y, this::rebuildWidgets);
            default -> {
                PartField phrase = new PartField(font, x, padY, 220, 18,
                        Component.translatable("gui.creraces.composer.phrase"));
                phrase.setMaxLength(64);
                phrase.setHint(Component.translatable("gui.creraces.composer.phrase")
                        .withStyle(ChatFormatting.DARK_GRAY));
                phrase.setValue(draft.phrase);
                phrase.setResponder(value -> {
                    draft.phrase = value;
                    refresh();
                });
                addRenderableWidget(phrase);
            }
        }
    }

    private void small(String text, int x, int y, Runnable action) {
        addRenderableWidget(new PartButton(x, y, 12, 16, Component.literal(text), b -> action.run()));
    }

    private void clearButton(int x, int y, Runnable action) {
        small("x", x, y, () -> {
            action.run();
            rebuildWidgets();
        });
    }

    /** "-" and "+" buttons around a value. */
    private void stepper(int x, int y, StepRange range, DoubleSupplier get, DoubleConsumer set) {
        small("-", x, y, () -> nudge(range, get, set, -1));
        stepperValue(x, y, () -> format(get.getAsDouble()));
        small("+", x + 48, y, () -> nudge(range, get, set, 1));
    }

    private void stepperValue(int x, int y, Supplier<String> text) {
        values.add(new Value(x + 12, y + 4, 36, text));
    }

    private void nudge(StepRange range, DoubleSupplier get, DoubleConsumer set, int direction) {
        double next = range.valueAt(range.steps(get.getAsDouble()) + direction);
        if (next >= range.min() - 1e-6 && next <= range.max() + 1e-6) {
            set.accept(next);
            refresh();
        }
    }

    private void openPicker(RegistryKind kind, int x, int y, Consumer<Identifier> onPick) {
        int pickerX = Math.min(x, leftPos + WIDTH - RegistryPicker.WIDTH - 4);
        int pickerY = Math.min(y, topPos + HEIGHT - 130);
        picker = new RegistryPicker(font, options(kind), pickerX, pickerY, id -> {
            onPick.accept(id);
            picker = null;
            rebuildWidgets();
        });
        rebuildWidgets();
    }

    private List<RegistryPicker.Option> options(RegistryKind kind) {
        List<RegistryPicker.Option> options = new ArrayList<>();
        switch (kind) {
            case EFFECTS -> BuiltInRegistries.MOB_EFFECT.keySet().forEach(id -> options.add(option(kind, id)));
            case ENTITIES -> BuiltInRegistries.ENTITY_TYPE.keySet().stream()
                    .filter(id -> BuiltInRegistries.ENTITY_TYPE.getValue(id).getCategory() != MobCategory.MISC)
                    .forEach(id -> options.add(option(kind, id)));
            case ITEMS -> BuiltInRegistries.ITEM.keySet().stream()
                    .filter(id -> BuiltInRegistries.ITEM.getValue(id) != Items.AIR)
                    .forEach(id -> options.add(option(kind, id)));
            case PARTICLES -> BuiltInRegistries.PARTICLE_TYPE.keySet().stream()
                    .filter(id -> BuiltInRegistries.PARTICLE_TYPE.getValue(id) instanceof SimpleParticleType)
                    .forEach(id -> options.add(new RegistryPicker.Option(id, Component.literal(id.toString()))));
            case SOUNDS -> BuiltInRegistries.SOUND_EVENT.keySet()
                    .forEach(id -> options.add(new RegistryPicker.Option(id, Component.literal(id.toString()))));
            case BLOCKS -> BuiltInRegistries.BLOCK.keySet().forEach(id -> options.add(option(kind, id)));
        }
        options.removeIf(option -> data.blacklist().denies(kind.section(), option.id()));
        options.sort(Comparator.comparing(option -> option.name().getString()));
        return options;
    }

    private static RegistryPicker.Option option(RegistryKind kind, Identifier id) {
        return new RegistryPicker.Option(id, SpellCost.entryName(kind, id));
    }

    private void refresh() {
        result = null;
        unreadable = false;
        try {
            Spell spell = Spell.fromJson(draftJson(), data);
            if (minecraft != null && minecraft.player != null) {
                result = SpellCost.evaluate(spell, data, Spellcasting.limits(minecraft.player));
            }
        } catch (JsonParseException | IllegalStateException e) {
            unreadable = true;
        }
        if (writeButton != null) {
            writeButton.active = result != null && result.castable();
        }
        for (int i = 0; i < placementButtons.length; i++) {
            SpellDraft.AreaRow row = draft.areas[i];
            AreaDefinition area = row.area == null ? null : data.area(row.area);
            if (placementButtons[i] != null && area != null) {
                placementButtons[i].setMessage(placementName(row, area));
                placementButtons[i].setTooltip(Tooltip.create(Component.translatable(row.aimed
                        ? "gui.creraces.composer.placement.aimed_hint"
                        : "gui.creraces.composer.placement.relative_hint")));
            }
        }
    }

    private JsonObject draftJson() {
        return draft.toJson(slots(ComponentKind.AREA), slots(ComponentKind.FUNCTION));
    }

    private void write() {
        BoundaryHandler.sendWriteSpell(new WriteSpellPacket(menu.tablePos(), draftJson().toString()));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // Don't hover slots and buttons behind the picker
        boolean overPicker = picker != null && picker.contains(mouseX, mouseY);
        super.extractRenderState(graphics, overPicker ? -1 : mouseX, overPicker ? -1 : mouseY, partialTick);
        renderPrices(graphics);
        if (picker != null) {
            // Above the items in the slots
            graphics.nextStratum();
            picker.render(graphics, mouseX, mouseY);
            picker.searchBox().extractRenderState(graphics, mouseX, mouseY, partialTick);
        } else {
            Tab hovered = tabAt(mouseX, mouseY);
            if (hovered != null) {
                graphics.setTooltipForNextFrame(font, hovered.title(), mouseX, mouseY);
            }
            boolean overPreview = inPreview(mouseX, mouseY, 0) || inPreview(mouseX, mouseY, 1);
            Component hint = previewHint();
            if (tab == Tab.AREAS && overPreview && hint != null && !draggingTopView && !draggingSideView) {
                graphics.setTooltipForNextFrame(font, hint, mouseX, mouseY);
            }
        }
    }

    /** No slot tooltips while the picker is open. */
    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (picker == null) {
            super.extractTooltip(graphics, mouseX, mouseY);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        // No title or inventory label, the rows need the space
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        // Closed tabs go behind the panel, the open one in front
        int tabTop = topPos - TAB_HEIGHT + TAB_OVERLAP;
        for (Tab other : Tab.values()) {
            if (other != tab) {
                GuiParts.draw(graphics, GuiParts.TAB, tabX(other), tabTop, TAB_WIDTH, TAB_HEIGHT);
            }
        }
        GuiParts.draw(graphics, GuiParts.PANEL, leftPos, topPos, WIDTH, HEIGHT);
        // The first tab sits on the panel's corner and has its own part
        String open = tabX(tab) == leftPos ? GuiParts.TAB_SELECTED_FIRST : GuiParts.TAB_SELECTED;
        GuiParts.draw(graphics, open, tabX(tab), tabTop, TAB_WIDTH, TAB_HEIGHT);
        for (Tab each : Tab.values()) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, each.icon, tabX(each) + (TAB_WIDTH - 16) / 2, tabTop + 8, 0, 0,
                    16, 16, 16, 16);
        }
        graphics.text(font, tab.title(), leftPos + 8, topPos + 6, TEXT, false);

        GuiParts.draw(graphics, GuiParts.DIVIDER, leftPos + 8, topPos + 155, CONTENT_RIGHT - 8, 2);
        GuiParts.draw(graphics, GuiParts.DIVIDER_VERTICAL, leftPos + SIDE_X - 6, topPos + 8, 2, HEIGHT - 16);
        // renderComponentRows draws the area and function slots
        for (Slot slot : menu.slots) {
            boolean componentSlot = slot.index >= SpellcraftingTableBlockEntity.FIRST_AREA_SLOT
                    && slot.index < SpellcraftingTableBlockEntity.SIZE;
            if (slot.isActive() && !componentSlot) {
                GuiParts.slot(graphics, leftPos + slot.x, topPos + slot.y, false);
            }
        }
        graphics.text(font, Component.translatable("gui.creraces.composer.materials"), leftPos + SIDE_X,
                topPos + SpellcraftingTableMenu.MATERIALS_Y - 11, MUTED, false);
        switch (tab) {
            case AREAS -> renderComponentRows(graphics, ComponentKind.AREA);
            case FUNCTIONS -> renderComponentRows(graphics, ComponentKind.FUNCTION);
            case TRIGGER -> renderTriggerBody(graphics);
            default -> {
            }
        }
        for (Label label : labels) {
            String text = font.plainSubstrByWidth(label.text().get().getString(), label.width());
            graphics.text(font, text, label.x(), label.y(), label.color(), false);
        }
        for (Value value : values) {
            String text = value.text().get();
            graphics.text(font, text, value.x() + (value.width() - font.width(text)) / 2, value.y(), TEXT, false);
        }
        if (tab == Tab.AREAS) {
            renderPreviews(graphics);
        }
    }

    private int tabX(Tab tab) {
        return leftPos + tab.ordinal() * (TAB_WIDTH + TAB_GAP);
    }

    /** Slot backgrounds, with a lock on locked slots and a hint in empty ones. */
    private void renderComponentRows(GuiGraphicsExtractor graphics, ComponentKind kind) {
        int unlocked = menu.unlockedSlots();
        for (int i = 0; i < SpellDraft.SLOTS; i++) {
            int slotX = leftPos + SpellcraftingTableMenu.COMPONENT_X;
            int slotY = topPos + SpellcraftingTableMenu.COMPONENT_Y + i * SpellcraftingTableMenu.COMPONENT_ROW;
            if (kind == ComponentKind.AREA && i == previewRow && menu.componentIn(kind, i) != null) {
                graphics.fill(slotX - 3, slotY - 3, leftPos + CONTENT_RIGHT, slotY + 19, 0x30FFFFFF);
            }
            boolean locked = i >= unlocked;
            GuiParts.slot(graphics, slotX, slotY, locked);
            Component note = null;
            if (locked) {
                note = opensAt(i);
            } else if (menu.componentIn(kind, i) == null) {
                note = Component.translatable("gui.creraces.composer.place_" + kind.id());
            }
            if (note != null) {
                graphics.text(font, font.plainSubstrByWidth(note.getString(), CONTENT_RIGHT - ROW_X - 4),
                        leftPos + ROW_X, slotY + 4, MUTED, false);
            }
        }
    }

    /** The spellcasting level that opens a slot, or never. */
    private Component opensAt(int slot) {
        boolean leveling = CreRacesConfig.SPELL_LEVELING_ENABLED.get();
        if (!leveling || slot >= CreRacesConfig.SPELL_MAX_COMPONENTS.get()) {
            return Component.translatable("gui.creraces.composer.slot_closed");
        }
        return Component.translatable("gui.creraces.composer.slot_opens",
                slot * CreRacesConfig.SPELL_PRESTIGE_INTERVAL.get());
    }

    /** A line of the price column, with an optional number on the right. */
    private record PriceLine(FormattedCharSequence text, int color, String value, int valueColor) {
    }

    /** The total, the reasons the spell can't be written, each cost, and the points taken from each pool. */
    private void renderPrices(GuiGraphicsExtractor graphics) {
        int x = leftPos + SIDE_X;
        int top = topPos + PRICE_TOP;
        int height = PRICE_BOTTOM - PRICE_TOP;
        int width = SIDE_WIDTH;
        List<PriceLine> lines = priceLines(width);
        priceScrolls = lines.size() * PRICE_LINE > height;
        if (priceScrolls) {
            width = SIDE_WIDTH - PRICE_BAR_WIDTH - 2;
            lines = priceLines(width);
        }
        priceHeight = lines.size() * PRICE_LINE;
        priceScroll = Math.max(0, Math.min(priceScroll, priceHeight - height));
        graphics.enableScissor(x, top, x + width, top + height);
        for (int i = 0; i < lines.size(); i++) {
            int y = top + i * PRICE_LINE - priceScroll;
            if (y + PRICE_LINE <= top || y >= top + height) {
                continue;
            }
            PriceLine line = lines.get(i);
            graphics.text(font, line.text(), x, y, line.color(), false);
            if (!line.value().isEmpty()) {
                graphics.text(font, line.value(), x + width - font.width(line.value()), y, line.valueColor(), false);
            }
        }
        graphics.disableScissor();
        if (priceScrolls) {
            int barX = x + SIDE_WIDTH - PRICE_BAR_WIDTH;
            GuiParts.draw(graphics, GuiParts.SCROLLBAR, barX, top, PRICE_BAR_WIDTH, height);
            GuiParts.draw(graphics, GuiParts.SCROLL_THUMB, barX, priceThumbY(), PRICE_BAR_WIDTH, priceThumbHeight());
        }
    }

    private List<PriceLine> priceLines(int width) {
        List<PriceLine> lines = new ArrayList<>();
        if (unreadable) {
            wrap(lines, Component.translatable("gui.creraces.composer.unfinished"), width, BAD);
            return lines;
        }
        if (result == null) {
            return lines;
        }
        wrap(lines, Component.translatable("gui.creraces.composer.total", format(result.total())), width,
                result.castable() ? GOOD : BAD);
        for (Component problem : result.problems()) {
            wrap(lines, problem, width, BAD);
        }
        for (SpellCost.Line line : result.lines()) {
            priced(lines, line.label().getString(), format(line.value()), width, TEXT);
        }
        if (minecraft == null || minecraft.player == null) {
            return lines;
        }
        SpellBook book = Spellcasting.book(minecraft.player);
        boolean heading = false;
        for (SpellPool pool : SpellPool.values()) {
            int used = result.poolUse().getOrDefault(pool, 0);
            if (used <= 0) {
                continue;
            }
            if (!heading) {
                lines.add(new PriceLine(FormattedCharSequence.EMPTY, MUTED, "", 0));
                wrap(lines, Component.translatable("gui.creraces.composer.points"), width, TEXT);
                heading = true;
            }
            int available = Spellcasting.poolPoints(book, pool);
            priced(lines, Component.translatable("spellcraft.creraces.pool." + pool.key()).getString(),
                    used + "/" + available, width, used > available ? BAD : TEXT);
        }
        return lines;
    }

    /** Puts the number on its own line if the name is too long. */
    private void priced(List<PriceLine> lines, String label, String value, int width, int valueColor) {
        if (font.width(label) + 4 + font.width(value) > width) {
            lines.add(new PriceLine(plain(font.plainSubstrByWidth(label, width)), MUTED, "", 0));
            lines.add(new PriceLine(FormattedCharSequence.EMPTY, MUTED, value, valueColor));
        } else {
            lines.add(new PriceLine(plain(label), MUTED, value, valueColor));
        }
    }

    private void wrap(List<PriceLine> lines, Component text, int width, int color) {
        font.split(text, width).forEach(line -> lines.add(new PriceLine(line, color, "", 0)));
    }

    private static FormattedCharSequence plain(String text) {
        return FormattedCharSequence.forward(text, Style.EMPTY);
    }

    private int priceThumbHeight() {
        int height = PRICE_BOTTOM - PRICE_TOP;
        return Math.max(8, height * height / Math.max(1, priceHeight));
    }

    private int priceThumbY() {
        int height = PRICE_BOTTOM - PRICE_TOP;
        int hidden = priceHeight - height;
        return topPos + PRICE_TOP + (hidden <= 0 ? 0 : (height - priceThumbHeight()) * priceScroll / hidden);
    }

    /** Centres the scrollbar's thumb on the mouse. */
    private void scrollPricesTo(double mouseY) {
        int height = PRICE_BOTTOM - PRICE_TOP;
        int hidden = priceHeight - height;
        int travel = height - priceThumbHeight();
        if (hidden > 0 && travel > 0) {
            double along = (mouseY - topPos - PRICE_TOP - priceThumbHeight() / 2.0) / travel;
            priceScroll = (int) Math.round(Math.max(0, Math.min(1, along)) * hidden);
        }
    }

    private boolean inPrices(double mouseX, double mouseY) {
        return mouseX >= leftPos + SIDE_X && mouseX < leftPos + SIDE_X + SIDE_WIDTH
                && mouseY >= topPos + PRICE_TOP && mouseY < topPos + PRICE_BOTTOM;
    }

    private boolean onPriceBar(double mouseX, double mouseY) {
        return priceScrolls && inPrices(mouseX, mouseY) && mouseX >= leftPos + SIDE_X + SIDE_WIDTH
                - PRICE_BAR_WIDTH - 1;
    }

    /** Where the caster stands in a preview, and its pixels per block. */
    private record PreviewView(int casterX, int casterY, double scale) {
    }

    private void renderPreviews(GuiGraphicsExtractor graphics) {
        Identifier id = menu.componentIn(ComponentKind.AREA, previewRow);
        AreaDefinition area = id == null ? null : data.area(id);
        if (area == null) {
            return;
        }
        SpellDraft.AreaRow row = draft.areas[previewRow];
        int boxY = topPos + PREVIEW_Y;
        for (boolean above : new boolean[] {true, false}) {
            int boxX = previewX(above);
            PreviewView view = previewView(row, area, above);
            GuiParts.draw(graphics, GuiParts.FIELD, boxX, boxY, PREVIEW_WIDTH, PREVIEW_HEIGHT);
            graphics.enableScissor(boxX + 1, boxY + 1, boxX + PREVIEW_WIDTH - 1, boxY + PREVIEW_HEIGHT - 1);
            previewGrid(graphics, view, boxX, boxY);
            if (!above) {
                graphics.fill(boxX + 1, view.casterY(), boxX + PREVIEW_WIDTH - 1, boxY + PREVIEW_HEIGHT - 1,
                        PREVIEW_GROUND);
                graphics.fill(boxX + 1, view.casterY(), boxX + PREVIEW_WIDTH - 1, view.casterY() + 1, 0x80FFFFFF);
            }
            Spot spot = spot(row, area);
            int originX = view.casterX() + (int) Math.round(spot.forward() * view.scale());
            int originY = view.casterY() + (int) Math.round((above ? spot.right() : -spot.up()) * view.scale());
            AreaSketch.draw(graphics, area.preview(), originX, originY, row.size, view.scale(), above);
            if (area.movable()) {
                if (row.aimed) {
                    reach(graphics, view, row.aim, above);
                }
                int eyesY = above ? view.casterY() : view.casterY() - (int) Math.round(CASTER_EYES * view.scale());
                dotted(graphics, view.casterX(), eyesY, originX, originY);
            }
            caster(graphics, view, above);
            if (area.movable()) {
                dot(graphics, originX, originY);
            }
            graphics.disableScissor();
            // A dark patch keeps the name readable
            Component name = Component.translatable(above ? "gui.creraces.composer.from_above"
                    : "gui.creraces.composer.from_the_side");
            graphics.fill(boxX + 1, boxY + 1, boxX + font.width(name) + 4, boxY + 11, 0xA0000000);
            graphics.text(font, name, boxX + 3, boxY + 2, 0xFFA0A0A0, false);
        }
    }

    /** An area's origin in blocks: forward, right and up from the caster. */
    private record Spot(double forward, double right, double up) {
    }

    private static Spot spot(SpellDraft.AreaRow row, AreaDefinition area) {
        if (!area.movable()) {
            return new Spot(0, 0, area.originHeight());
        }
        // Aimed areas are drawn at their full range, on the ground ahead
        if (row.aimed) {
            return new Spot(row.aim, 0, area.aimHeight());
        }
        return new Spot(row.forward, row.right, row.up + area.originHeight());
    }

    /** Null if the area can't be moved. */
    @Nullable
    private Component previewHint() {
        SpellDraft.AreaRow row = draft.areas[previewRow];
        AreaDefinition area = row.area == null ? null : data.area(row.area);
        if (area == null || !area.movable()) {
            return null;
        }
        return Component.translatable(row.aimed ? "gui.creraces.composer.drag_aim"
                : "gui.creraces.composer.drag_origin");
    }

    private int previewX(boolean above) {
        return leftPos + 8 + (above ? 0 : PREVIEW_WIDTH + 8);
    }

    /**
     * Fits the caster, the area and some room around its origin into the box. Dragging the origin
     * keeps the view it started with.
     */
    private PreviewView previewView(SpellDraft.AreaRow row, AreaDefinition area, boolean above) {
        if (heldView != null && (above ? draggingTopView : draggingSideView)) {
            return heldView;
        }
        AreaSketch.Extent shape = AreaSketch.extent(area.preview(), row.size, above);
        Spot spot = spot(row, area);
        double forward = spot.forward();
        double across = above ? spot.right() : spot.up();
        double room = area.movable() ? DRAG_ROOM : 0;
        double back = Math.min(-1, Math.min(forward - room, forward + shape.back()));
        double ahead = Math.max(1, Math.max(forward + room, forward + shape.ahead()));
        double low = Math.min(above ? -1 : 0, Math.min(across - room, across + shape.low()));
        double high = Math.max(above ? 1 : CASTER_HEIGHT, Math.max(across + room, across + shape.high()));
        int width = PREVIEW_WIDTH - 2 * PREVIEW_PAD;
        int height = PREVIEW_HEIGHT - 2 * PREVIEW_PAD;
        double scale = Math.min(PREVIEW_MAX_SCALE, Math.min(width / (ahead - back), height / (high - low)));
        int casterX = previewX(above) + PREVIEW_PAD
                + (int) Math.round((width - (ahead - back) * scale) / 2 - back * scale);
        int top = topPos + PREVIEW_Y + PREVIEW_PAD + (int) Math.round((height - (high - low) * scale) / 2);
        // Right is down in the top view, up is up in the side view
        int casterY = above ? top - (int) Math.round(low * scale) : top + (int) Math.round(high * scale);
        return new PreviewView(casterX, casterY, scale);
    }

    /** Grid lines at least four pixels apart, aligned to the caster. */
    private static void previewGrid(GuiGraphicsExtractor graphics, PreviewView view, int boxX, int boxY) {
        int blocks = 1;
        while (blocks * view.scale() < 4) {
            blocks = blocks == 1 ? 2 : blocks == 2 ? 5 : blocks * 2;
        }
        double spacing = blocks * view.scale();
        double firstX = view.casterX() + Math.ceil((boxX - view.casterX()) / spacing) * spacing;
        for (double x = firstX; x < boxX + PREVIEW_WIDTH; x += spacing) {
            graphics.fill((int) Math.round(x), boxY + 1, (int) Math.round(x) + 1, boxY + PREVIEW_HEIGHT - 1,
                    PREVIEW_GRID);
        }
        double firstY = view.casterY() + Math.ceil((boxY - view.casterY()) / spacing) * spacing;
        for (double y = firstY; y < boxY + PREVIEW_HEIGHT; y += spacing) {
            graphics.fill(boxX + 1, (int) Math.round(y), boxX + PREVIEW_WIDTH - 1, (int) Math.round(y) + 1,
                    PREVIEW_GRID);
        }
    }

    /** A head with a tick for forward in the top view, a standing figure in the side view. */
    private static void caster(GuiGraphicsExtractor graphics, PreviewView view, boolean above) {
        int x = view.casterX();
        int y = view.casterY();
        int half = Math.max(1, (int) Math.round(0.3 * view.scale()));
        if (above) {
            graphics.fill(x - half, y - half, x + half + 1, y + half + 1, 0xFFFFFFFF);
            int tip = x + half + Math.max(3, (int) Math.round(0.6 * view.scale()));
            graphics.fill(x + half + 1, y, tip + 1, y + 1, 0xFFFFFFFF);
        } else {
            int height = Math.max(6, (int) Math.round(CASTER_HEIGHT * view.scale()));
            graphics.fill(x - half, y - height, x + half + 1, y, 0xFFFFFFFF);
        }
    }

    /** A dotted circle at the range of an aimed area. Only the upper half in the side view. */
    private static void reach(GuiGraphicsExtractor graphics, PreviewView view, double blocks, boolean above) {
        double radius = blocks * view.scale();
        int dots = Math.max(12, (int) (2 * Math.PI * radius / 3));
        for (int i = 0; i < dots; i++) {
            double angle = 2 * Math.PI * i / dots;
            int x = view.casterX() + (int) Math.round(Math.cos(angle) * radius);
            int y = view.casterY() + (int) Math.round(Math.sin(angle) * radius);
            if (above || y <= view.casterY()) {
                graphics.fill(x, y, x + 1, y + 1, AIM_LINE);
            }
        }
    }

    /** A dotted line from the caster to the area's origin. */
    private static void dotted(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i += 2) {
            int px = x0 + Math.round((float) (x1 - x0) * i / Math.max(1, steps));
            int py = y0 + Math.round((float) (y1 - y0) * i / Math.max(1, steps));
            graphics.fill(px, py, px + 1, py + 1, AIM_LINE);
        }
    }

    private void renderTriggerBody(GuiGraphicsExtractor graphics) {
        int x = leftPos + PAD_X;
        int y = topPos + PAD_Y;
        switch (draft.trigger) {
            case "gesture" -> {
                GuiParts.draw(graphics, GuiParts.FIELD, x, y, PAD_WIDTH, PAD_HEIGHT);
                if (draft.gesture.isEmpty()) {
                    graphics.centeredText(font, Component.translatable("gui.creraces.composer.draw_here"),
                            x + PAD_WIDTH / 2, y + PAD_HEIGHT / 2 - 4, 0xFFA0A0A0);
                }
                stroke(graphics, x, y, draft.gesture);
                if (!draft.gesture.isEmpty()) {
                    Spell.Point start = draft.gesture.get(0);
                    graphics.fill(x + (int) start.x() - 2, y + (int) start.y() - 2, x + (int) start.x() + 2,
                            y + (int) start.y() + 2, 0xFF7CFF7C);
                }
            }
            case "ritual" -> {
                ritualPad.render(graphics, x, topPos + RITUAL_PAD_Y);
                ritualPad.renderSettings(graphics, font, leftPos + RITUAL_TOOLS_X, topPos + RITUAL_PAD_Y);
            }
            default -> graphics.textWithWordWrap(font, Component.translatable("gui.creraces.composer.vocal_hint"), x,
                    y + 26, 220, MUTED);
        }
    }

    private static void stroke(GuiGraphicsExtractor graphics, int x, int y, List<Spell.Point> points) {
        for (int i = 1; i < points.size(); i++) {
            Spell.Point from = points.get(i - 1);
            Spell.Point to = points.get(i);
            AreaSketch.line(graphics, x + (int) from.x(), y + (int) from.y(), x + (int) to.x(),
                    y + (int) to.y(), CHALK);
        }
    }

    private static void dot(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x - 2, y - 2, x + 3, y + 3, 0xFF000000);
        graphics.fill(x - 1, y - 1, x + 2, y + 2, 0xFFFFE066);
    }

    private static String format(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.format("%.1f", value);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        // Typing shouldn't close the screen or swap hotbar items
        if (key != GLFW.GLFW_KEY_ESCAPE && getFocused() instanceof EditBox field && field.canConsumeInput()) {
            field.keyPressed(event);
            return true;
        }
        boolean deleting = key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE;
        if (deleting && tab == Tab.TRIGGER && draft.trigger.equals("ritual")) {
            ritualPad.deletePicked();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (picker != null) {
            if (picker.contains(mouseX, mouseY)) {
                if (picker.searchBox().isMouseOver(mouseX, mouseY)) {
                    setFocused(picker.searchBox());
                    return picker.searchBox().mouseClicked(event, doubleClick);
                }
                return picker.mouseClicked(mouseX, mouseY);
            }
            picker = null;
            rebuildWidgets();
            return true;
        }
        Tab clickedTab = tabAt(mouseX, mouseY);
        if (clickedTab != null) {
            if (clickedTab != tab) {
                switchTab(clickedTab);
            }
            return true;
        }
        if (onPriceBar(mouseX, mouseY)) {
            draggingPriceBar = true;
            scrollPricesTo(mouseY);
            return true;
        }
        if (tab == Tab.AREAS) {
            if (inPreview(mouseX, mouseY, 0) || inPreview(mouseX, mouseY, 1)) {
                startOriginDrag(mouseX, mouseY, inPreview(mouseX, mouseY, 0));
                return true;
            }
            int row = areaRowAt(mouseX, mouseY);
            if (row >= 0 && row != previewRow && menu.componentIn(ComponentKind.AREA, row) != null
                    && !hoveringWidget(mouseX, mouseY)) {
                previewRow = row;
            }
        }
        if (tab == Tab.TRIGGER && draft.trigger.equals("gesture") && inPad(mouseX, mouseY) && button == 0) {
            draft.gesture.clear();
            drawingGesture = true;
            addPoint(draft.gesture, mouseX, mouseY, MAX_PAD_POINTS);
            return true;
        }
        if (tab == Tab.TRIGGER && draft.trigger.equals("ritual") && inRitualPad(mouseX, mouseY)) {
            return ritualPad.mouseClicked((float) (mouseX - leftPos - PAD_X),
                    (float) (mouseY - topPos - RITUAL_PAD_Y), button);
        }
        boolean handled = super.mouseClicked(event, doubleClick);
        if (picker != null) {
            // The clicked button takes the focus after this, so give it back to the search box
            setFocused(picker.searchBox());
        }
        return handled;
    }

    private boolean hoveringWidget(double mouseX, double mouseY) {
        return children().stream().anyMatch(child -> child.isMouseOver(mouseX, mouseY));
    }

    @Nullable
    private Tab tabAt(double mouseX, double mouseY) {
        int tabTop = topPos - TAB_HEIGHT + TAB_OVERLAP;
        if (mouseY < tabTop || mouseY >= topPos) {
            return null;
        }
        for (Tab candidate : Tab.values()) {
            int x = tabX(candidate);
            if (mouseX >= x && mouseX < x + TAB_WIDTH) {
                return candidate;
            }
        }
        return null;
    }

    private int areaRowAt(double mouseX, double mouseY) {
        int first = topPos + SpellcraftingTableMenu.COMPONENT_Y - 3;
        if (mouseX < leftPos + ROW_X || mouseX >= leftPos + CONTENT_RIGHT || mouseY < first) {
            return -1;
        }
        int row = (int) ((mouseY - first) / SpellcraftingTableMenu.COMPONENT_ROW);
        return row < SpellDraft.SLOTS ? row : -1;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (picker != null && picker.mouseDragged(mouseY)) {
            return true;
        }
        if (draggingPriceBar) {
            scrollPricesTo(mouseY);
            return true;
        }
        if (drawingGesture) {
            addPoint(draft.gesture, mouseX, mouseY, MAX_PAD_POINTS);
            return true;
        }
        if (tab == Tab.TRIGGER && draft.trigger.equals("ritual")) {
            ritualPad.mouseDragged((float) (mouseX - leftPos - PAD_X), (float) (mouseY - topPos - RITUAL_PAD_Y));
        }
        if (draggingTopView || draggingSideView) {
            moveOrigin(mouseX, mouseY, draggingTopView);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        ritualPad.mouseReleased();
        if (picker != null) {
            picker.mouseReleased();
        }
        if (drawingGesture) {
            drawingGesture = false;
            refresh();
        }
        draggingTopView = false;
        draggingSideView = false;
        draggingPriceBar = false;
        heldView = null;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (picker != null && picker.mouseScrolled(mouseX, mouseY, scrollY)) {
            return true;
        }
        if (priceScrolls && inPrices(mouseX, mouseY)) {
            int height = PRICE_BOTTOM - PRICE_TOP;
            priceScroll = Math.max(0, Math.min(priceHeight - height,
                    priceScroll - (int) Math.signum(scrollY) * 2 * PRICE_LINE));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    /** Whether the mouse is over a preview: 0 is the top view, 1 the side view. */
    private boolean inPreview(double mouseX, double mouseY, int box) {
        int x = leftPos + 8 + box * (PREVIEW_WIDTH + 8);
        int y = topPos + PREVIEW_Y;
        return menu.componentIn(ComponentKind.AREA, previewRow) != null && mouseX >= x && mouseX < x + PREVIEW_WIDTH
                && mouseY >= y && mouseY < y + PREVIEW_HEIGHT;
    }

    private void moveOrigin(double mouseX, double mouseY, boolean above) {
        SpellDraft.AreaRow row = draft.areas[previewRow];
        AreaDefinition area = row.area == null ? null : data.area(row.area);
        if (area == null || !area.movable()) {
            return;
        }
        PreviewView view = previewView(row, area, above);
        double forward = (mouseX - view.casterX()) / view.scale();
        double across = (mouseY - view.casterY()) / view.scale();
        if (row.aimed) {
            setAim(row, Math.hypot(forward, across));
        } else if (above) {
            setOrigin(row, forward, row.up, across);
        } else {
            setOrigin(row, forward, -across - area.originHeight(), row.right);
        }
    }

    private void startOriginDrag(double mouseX, double mouseY, boolean above) {
        SpellDraft.AreaRow row = draft.areas[previewRow];
        AreaDefinition area = row.area == null ? null : data.area(row.area);
        if (area != null && area.movable()) {
            heldView = previewView(row, area, above);
            draggingTopView = above;
            draggingSideView = !above;
            moveOrigin(mouseX, mouseY, above);
        }
    }

    /** Rounded to whole steps, at least one. */
    private void setAim(SpellDraft.AreaRow row, double distance) {
        StepRange range = data.steps(SpellPool.ORIGIN);
        double aim = Math.max(range.step(), Math.min(range.max(), Math.round(distance / range.step()) * range.step()));
        if (aim != row.aim) {
            row.aim = aim;
            refresh();
        }
    }

    /** Rounded to whole steps and kept within range. */
    private void setOrigin(SpellDraft.AreaRow row, double forward, double up, double right) {
        StepRange range = data.steps(SpellPool.ORIGIN);
        double step = range.step();
        forward = Math.round(forward / step) * step;
        up = Math.round(up / step) * step;
        right = Math.round(right / step) * step;
        while (Math.abs(forward) + Math.abs(up) + Math.abs(right) > range.max() + 1e-6) {
            if (Math.abs(forward) >= Math.abs(up) && Math.abs(forward) >= Math.abs(right)) {
                forward -= Math.signum(forward) * step;
            } else if (Math.abs(up) >= Math.abs(right)) {
                up -= Math.signum(up) * step;
            } else {
                right -= Math.signum(right) * step;
            }
        }
        if (forward != row.forward || up != row.up || right != row.right) {
            row.forward = forward;
            row.up = up;
            row.right = right;
            refresh();
        }
    }

    private boolean inPad(double mouseX, double mouseY) {
        int x = leftPos + PAD_X;
        int y = topPos + PAD_Y;
        return mouseX >= x && mouseX < x + PAD_WIDTH && mouseY >= y && mouseY < y + PAD_HEIGHT;
    }

    private void addPoint(List<Spell.Point> points, double mouseX, double mouseY, int limit) {
        float x = (float) Math.max(0, Math.min(PAD_WIDTH, mouseX - (leftPos + PAD_X)));
        float y = (float) Math.max(0, Math.min(PAD_HEIGHT, mouseY - (topPos + PAD_Y)));
        if (!points.isEmpty()) {
            Spell.Point last = points.get(points.size() - 1);
            // Skip points that barely moved
            if (Math.hypot(x - last.x(), y - last.y()) < 3) {
                return;
            }
        }
        if (points.size() < limit) {
            points.add(new Spell.Point(x, y));
        }
    }

    private boolean inRitualPad(double mouseX, double mouseY) {
        int x = leftPos + PAD_X;
        int y = topPos + RITUAL_PAD_Y;
        return mouseX >= x && mouseX < x + RitualPad.WIDTH && mouseY >= y && mouseY < y + RitualPad.HEIGHT;
    }
}
