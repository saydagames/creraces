package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SetCustomizationPacket;
import mc.sayda.creraces.race.CosmeticIncidents;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceCustomization;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Edits a race's customizations with a live preview. Done sends them to the server, Cancel restores
 * the old values. A forced Mirror can't be closed without Done (see MirrorAccess).
 */
@SuppressWarnings("null")
public class DynamicMirrorScreen extends Screen {
    private static final Identifier MIRROR_TEXTURE = Identifier.fromNamespaceAndPath("creraces",
            "textures/screens/mirror.png");
    private static final int MIRROR_WIDTH = 128;
    private static final int MIRROR_HEIGHT = 240;
    /** To the right of the centre, the options are on the left. */
    private static final int MIRROR_OFFSET_X = 60;
    private static final int OPTION_WIDTH = 140;
    /** Height of a label and its widget. */
    private static final int OPTION_SPACING = 40;
    private static final int SWATCH_SIZE = 20;

    /** A colour field with the button that opens its picker. */
    private record Swatch(Button button, EditBox box) {
    }

    private final Map<String, String> originalCustomizations = new HashMap<>();
    private final Map<String, String> tempCustomizations = new HashMap<>();
    private Race race;
    private float previewRotation = 0;
    private boolean saved = false;
    private boolean initializedRaceWidgets = false;
    private boolean originalsCaptured = false;
    /** Hides the tints, see MirrorAccess. */
    private final boolean colorsLocked;
    private final boolean forced;
    private final List<Swatch> swatches = new ArrayList<>();
    @Nullable
    private ColorPicker picker;
    @Nullable
    private Swatch pickerSwatch;

    public static void open(boolean colorsLocked, boolean forced) {
        Minecraft.getInstance().setScreen(new DynamicMirrorScreen(colorsLocked, forced));
    }

    public DynamicMirrorScreen(boolean colorsLocked, boolean forced) {
        super(Component.translatable("screen.creraces.mirror"));
        this.colorsLocked = colorsLocked;
        this.forced = forced;
    }

    @Override
    protected void init() {
        super.init();
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }

        this.initializedRaceWidgets = false;
        this.swatches.clear();
        closePicker();
        setupRaceWidgets();

        int arrowY = mirrorTop() + 160;
        addRenderableWidget(Button.builder(Component.literal("<-"), b -> previewRotation -= 90)
                .bounds(mirrorCenterX() - 45, arrowY, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal("->"), b -> previewRotation += 90)
                .bounds(mirrorCenterX() + 25, arrowY, 20, 20).build());

        int controlsY = this.height - 30;
        if (this.forced) {
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> save())
                    .bounds(this.width / 2 - 45, controlsY, 90, 20).build());
        } else {
            addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> save())
                    .bounds(this.width / 2 - 100, controlsY, 90, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                    .bounds(this.width / 2 + 10, controlsY, 90, 20).build());
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return !this.forced;
    }

    private int mirrorCenterX() {
        return this.width / 2 + MIRROR_OFFSET_X;
    }

    private int mirrorTop() {
        return this.height / 2 + 25 - MIRROR_HEIGHT / 2;
    }

    private int optionsLeft() {
        return mirrorCenterX() - MIRROR_WIDTH / 2 - 150;
    }

    /** extractRenderState() calls this again until the race data has arrived. */
    private void setupRaceWidgets() {
        if (this.initializedRaceWidgets || minecraft == null || minecraft.player == null) {
            return;
        }

        DataUtils.getVariables(minecraft.player).ifPresent(vars -> {
            this.race = RaceRegistry.get(vars.getRace());
            if (this.race == null || this.race.customization() == null || this.race.id().equals(RaceRegistry.NONE)) {
                return;
            }
            this.initializedRaceWidgets = true;

            // init also runs after a resize
            if (!this.originalsCaptured) {
                this.originalsCaptured = true;
                this.originalCustomizations.putAll(vars.getCustomizations());
                this.tempCustomizations.putAll(vars.getCustomizations());
            }

            int y = mirrorTop() + 10;
            for (RaceCustomization cust : this.race.customization()) {
                if (!isShown(cust)) {
                    continue;
                }
                if (!tempCustomizations.containsKey(cust.id())) {
                    tempCustomizations.put(cust.id(), cust.getDefaultValue(this.race.id()));
                }
                String value = tempCustomizations.get(cust.id());
                if (cust.type().equals("tint")) {
                    addColorField(vars, cust, value, optionsLeft(), y + 12);
                } else if (cust.options().isEmpty()) {
                    addRenderableWidget(optionTextBox(vars, cust, value, optionsLeft(), y + 12));
                } else {
                    addRenderableWidget(optionCycleButton(vars, cust, value, optionsLeft(), y + 12));
                }
                y += OPTION_SPACING;
            }
            applyPreview(minecraft.player);
        });
    }

    /** Hides customizations earned in play, and tints while colours are locked. */
    private boolean isShown(RaceCustomization cust) {
        return !cust.hidden() && !(this.colorsLocked && cust.type().equals("tint"));
    }

    /** For options without a fixed list. */
    private EditBox optionTextBox(IPlayerVariables vars, RaceCustomization cust, String value, int x, int y) {
        return optionTextBox(vars, cust, value, x, y, OPTION_WIDTH);
    }

    private EditBox optionTextBox(IPlayerVariables vars, RaceCustomization cust, String value, int x, int y,
            int width) {
        EditBox box = new EditBox(this.font, x, y, width, 20, Component.translatable("cust.creraces." + cust.id()));
        box.setValue(value);
        box.setResponder(newValue -> setOption(vars, cust.id(), newValue));
        return box;
    }

    private void addColorField(IPlayerVariables vars, RaceCustomization cust, String value, int x, int y) {
        EditBox box = addRenderableWidget(optionTextBox(vars, cust, value, x, y, OPTION_WIDTH - SWATCH_SIZE - 2));
        Swatch[] swatch = new Swatch[1];
        Button button = Button.builder(Component.empty(), b -> togglePicker(swatch[0]))
                .bounds(x + OPTION_WIDTH - SWATCH_SIZE, y, SWATCH_SIZE, SWATCH_SIZE)
                .tooltip(Tooltip.create(Component.translatable("gui.creraces.mirror.pick_color"))).build();
        swatch[0] = new Swatch(addRenderableWidget(button), box);
        this.swatches.add(swatch[0]);
    }

    private void togglePicker(Swatch swatch) {
        if (this.pickerSwatch == swatch) {
            closePicker();
            return;
        }
        EditBox box = swatch.box();
        // Below the field, kept on screen
        int x = Mth.clamp(box.getX(), 4, this.width - ColorPicker.WIDTH - 4);
        int y = Math.max(4, Math.min(box.getY() + box.getHeight() + 2, this.height - ColorPicker.HEIGHT - 4));
        this.picker = new ColorPicker(x, y, ColorPicker.parse(box.getValue(), 0xFFFFFF), box::setValue);
        this.pickerSwatch = swatch;
    }

    private void closePicker() {
        this.picker = null;
        this.pickerSwatch = null;
    }

    private CycleButton<String> optionCycleButton(IPlayerVariables vars, RaceCustomization cust, String value,
            int x, int y) {
        return CycleButton.builder((String option) -> Component.translatable(
                        "gui.creraces.mirror." + cust.id() + "." + option), value)
                .withValues(cust.options())
                .displayOnlyValue()
                .create(x, y, OPTION_WIDTH, 20, Component.empty(),
                        (button, newValue) -> setOption(vars, cust.id(), newValue));
    }

    private void setOption(IPlayerVariables vars, String id, String value) {
        tempCustomizations.put(id, value);
        vars.setCustomization(id, value);
        applyPreview(minecraft.player);
    }

    private void applyPreview(Player player) {
        if (this.race != null) {
            CosmeticIncidents.applyCustomizations(player, tempCustomizations, this.race);
        }
    }

    private void save() {
        this.saved = true;
        // The server ignores hidden ones
        Map<String, String> shown = new HashMap<>();
        if (this.race != null) {
            for (RaceCustomization cust : this.race.customization()) {
                if (isShown(cust) && tempCustomizations.containsKey(cust.id())) {
                    shown.put(cust.id(), tempCustomizations.get(cust.id()));
                }
            }
        }
        BoundaryHandler.sendSetCustomization(new SetCustomizationPacket(shown));
        onClose();
    }

    @Override
    public void onClose() {
        if (!saved && minecraft != null && minecraft.player != null) {
            // Cancelled, restore the old values
            DataUtils.getVariables(minecraft.player).ifPresent(vars -> {
                new ArrayList<>(vars.getCustomizations().keySet()).forEach(key -> vars.setCustomization(key, null));
                originalCustomizations.forEach(vars::setCustomization);
                if (this.race != null) {
                    CosmeticIncidents.applyCustomizations(minecraft.player, originalCustomizations, this.race);
                }
            });
        }
        super.onClose();
    }

    @Override
    public void extractRenderState(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!this.initializedRaceWidgets) {
            setupRaceWidgets();
        }

        int mirrorTop = mirrorTop();
        graphics.centeredText(this.font, this.title, this.width / 2, mirrorTop - 15, 0xFFFFFFFF);

        if (minecraft != null && minecraft.player != null) {
            int mirrorLeft = mirrorCenterX() - MIRROR_WIDTH / 2;
            graphics.blit(RenderPipelines.GUI_TEXTURED, MIRROR_TEXTURE, mirrorLeft, mirrorTop, 0, 0,
                    MIRROR_WIDTH, MIRROR_HEIGHT, 128, 240);
            renderPlayerPreview(graphics, minecraft.player, mouseX, mouseY);
            renderOptionLabels(graphics);
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        for (Swatch swatch : this.swatches) {
            Button b = swatch.button();
            int color = ColorPicker.parse(swatch.box().getValue(), 0xFFFFFF);
            graphics.fill(b.getX() + 4, b.getY() + 4, b.getX() + b.getWidth() - 4, b.getY() + b.getHeight() - 4,
                    0xFF000000 | color);
        }
        if (this.picker != null) {
            // Above the widgets
            graphics.nextStratum();
            this.picker.render(graphics, this.font);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.picker != null && this.pickerSwatch != null) {
            if (this.picker.mouseClicked(event.x(), event.y())) {
                return true;
            }
            // A click outside closes it, including one on its own swatch
            boolean onItsSwatch = this.pickerSwatch.button().isMouseOver(event.x(), event.y());
            closePicker();
            if (onItsSwatch) {
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.picker != null && this.picker.mouseDragged(event.x(), event.y())) {
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.picker != null) {
            this.picker.mouseReleased();
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.picker != null && event.key() == InputConstants.KEY_ESCAPE) {
            closePicker();
            return true;
        }
        return super.keyPressed(event);
    }

    /** The player leans a little towards the mouse. */
    private void renderPlayerPreview(GuiGraphicsExtractor graphics, Player player, int mouseX, int mouseY) {
        float scale = 55.0F;
        int x = mirrorCenterX();
        int y = mirrorTop() + 128;
        float mouseYawOffset = (float) Math.atan((x - mouseX) / 40.0F);
        float mousePitchOffset = (float) Math.atan((y - mouseY) / 40.0F);

        float oldYRot = player.getYRot();
        float oldXRot = player.getXRot();
        float oldYBodyRot = player.yBodyRot;
        float oldYHeadRot = player.yHeadRot;
        float oldYHeadRotO = player.yHeadRotO;

        player.yBodyRot = 180.0F + previewRotation + (mouseYawOffset * 20.0F);
        player.setYRot(180.0F + previewRotation + (mouseYawOffset * 40.0F));
        player.setXRot(-mousePitchOffset * 20.0F);
        player.yHeadRot = player.getYRot();
        player.yHeadRotO = player.getYRot();

        EntityRenderState state = minecraft.getEntityRenderDispatcher().getRenderer(player)
                .createRenderState(player, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;

        player.setYRot(oldYRot);
        player.setXRot(oldXRot);
        player.yBodyRot = oldYBodyRot;
        player.yHeadRot = oldYHeadRot;
        player.yHeadRotO = oldYHeadRotO;

        Quaternionf rotation = new Quaternionf().rotationZ((float) Math.PI);
        rotation.mul(new Quaternionf().rotationX((float) Math.toRadians(-10)));
        // The entity is drawn from its feet up, so centre those
        graphics.entity(state, scale, new Vector3f(), rotation, new Quaternionf(),
                x - MIRROR_WIDTH / 2, y - 128, x + MIRROR_WIDTH / 2, y + 128);
    }

    private void renderOptionLabels(GuiGraphicsExtractor graphics) {
        if (this.race == null || this.race.customization() == null) {
            return;
        }
        int y = mirrorTop() + 10;
        for (RaceCustomization cust : this.race.customization()) {
            if (!isShown(cust)) {
                continue;
            }
            graphics.text(this.font, Component.translatable("cust.creraces." + cust.id()), optionsLeft(), y,
                    0xFFAAAAAA);
            y += OPTION_SPACING;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
