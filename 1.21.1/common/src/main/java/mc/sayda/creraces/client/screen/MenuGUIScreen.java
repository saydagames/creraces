package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.client.ModKeyMappings;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.util.WikiUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** The race menu's first page, with the appearance sidebar. */
@SuppressWarnings("null")
public class MenuGUIScreen extends Screen {
    private static final ResourceLocation WELCOME_LOGO = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/welcome_logo.png");

    // Typing this opens BadAppleScreen
    private static final String BADAPPLE_TRIGGER = "badapple";
    private final StringBuilder typedBuffer = new StringBuilder();

    private int leftPos;
    private int topPos;

    // The sidebar's grid in pixels from the panel's corner. Automatic and "Prefers" are in the first column
    private static final int SIDEBAR_RIGHT = -24;
    private static final int CHOICE_ROW_Y = 0;
    private static final int PREFERENCE_ROW_Y = 24;
    private static final int LETTER_WIDTH = 20;
    private static final int BUTTON_HEIGHT = 20;
    private static final int GAP = 2;
    private static final Component PREFERS = Component.translatable("gui.creraces.menu_gui.label_gstate_prefers");

    /** By GState value. */
    private final Map<Integer, Button> choiceButtons = new HashMap<>();
    /** By GState value. */
    private final Map<Integer, Button> preferenceButtons = new HashMap<>();
    /** From the panel's left edge. */
    private int sidebarLeft;

    public static void open() {
        Minecraft.getInstance().setScreen(new MenuGUIScreen());
    }

    public MenuGUIScreen() {
        super(Component.translatable("gui.creraces.menu_gui"));
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        typedBuffer.append(Character.toLowerCase(codePoint));
        if (typedBuffer.length() > BADAPPLE_TRIGGER.length()) {
            typedBuffer.delete(0, typedBuffer.length() - BADAPPLE_TRIGGER.length());
        }
        if (typedBuffer.toString().equals(BADAPPLE_TRIGGER)) {
            typedBuffer.setLength(0);
            if (this.minecraft != null) {
                this.minecraft.setScreen(new BadAppleScreen(this));
            }
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    protected void init() {
        super.init();
        this.leftPos = RaceMenuArt.panelLeft(this.width);
        this.topPos = RaceMenuArt.panelTop(this.height);

        addScreenButton("gui.creraces.menu_gui.button_start_your_adventure1", RaceSelectionScreen::new,
                21, 97, 133, 20);
        addScreenButton("gui.creraces.menu_gui.button_debug", DebugScreen::new, 21, 124, 63, 20);
        addMirrorButton(93, 124, 61, 20);

        Component wikiLabel = Component.translatable("gui.creraces.menu_gui.button_wiki");
        this.addRenderableWidget(Button.builder(wikiLabel,
                b -> ConfirmLinkScreen.confirmLinkNow(this, WikiUtils.getBaseWikiUrl(), true))
                .bounds(this.leftPos + 21, this.topPos + 148, 133, 10).build());

        // init runs again after a resize
        this.choiceButtons.clear();
        this.preferenceButtons.clear();
        if (CreRacesConfig.GSTATE_ENABLED.get()) {
            DataUtils.getVariables(this.minecraft.player).ifPresent(this::addAppearanceButtons);
        }
    }

    private void addScreenButton(String labelKey, Supplier<Screen> target, int x, int y, int width, int height) {
        Component label = Component.translatable(labelKey);
        this.addRenderableWidget(Button.builder(label, b -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(target.get());
            }
        }).bounds(this.leftPos + x, this.topPos + y, width, height).build());
    }

    /** Opened by the server, which knows if the colours are locked. */
    private void addMirrorButton(int x, int y, int width, int height) {
        this.addRenderableWidget(Button.builder(Component.translatable("gui.creraces.menu_gui.button_extras"),
                b -> BoundaryHandler.sendRequestMirror(false))
                .bounds(this.leftPos + x, this.topPos + y, width, height).build());
    }

    private void addAppearanceButtons(IPlayerVariables vars) {
        Component automatic = Component.translatable("gui.creraces.menu_gui.button_gstate_automatic");
        int firstColumnWidth = Math.max(this.font.width(automatic) + 12, this.font.width(PREFERS) + 4);
        int feminineX = SIDEBAR_RIGHT - LETTER_WIDTH;
        int masculineX = feminineX - GAP - LETTER_WIDTH;
        this.sidebarLeft = masculineX - GAP - firstColumnWidth;
        addChoiceButton(vars, GState.AUTOMATIC, automatic, this.sidebarLeft, firstColumnWidth,
                "gui.creraces.menu_gui.tooltip_gstate_automatic");
        addChoiceButton(vars, GState.MASCULINE, appearanceLetter(GState.MASCULINE), masculineX, LETTER_WIDTH,
                "gui.creraces.menu_gui.tooltip_gstate_masculine");
        addChoiceButton(vars, GState.FEMININE, appearanceLetter(GState.FEMININE), feminineX, LETTER_WIDTH,
                "gui.creraces.menu_gui.tooltip_gstate_feminine");

        addPreferenceButton(vars, GState.MASCULINE, masculineX);
        addPreferenceButton(vars, GState.FEMININE, feminineX);
        updateAppearanceButtons(vars);
    }

    private void addChoiceButton(IPlayerVariables vars, int choice, Component label, int x, int width,
            String tooltipKey) {
        Button button = Button.builder(label, b -> pickChoice(vars, choice))
                .bounds(this.leftPos + x, this.topPos + CHOICE_ROW_Y, width, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(Component.translatable(tooltipKey))).build();
        this.choiceButtons.put(choice, this.addRenderableWidget(button));
    }

    private void addPreferenceButton(IPlayerVariables vars, int appearance, int x) {
        Component tooltip = Component.translatable("gui.creraces.menu_gui.tooltip_gstate_preference",
                appearanceName(appearance));
        Button button = Button.builder(appearanceLetter(appearance),
                        b -> setAppearance(vars, GState.AUTOMATIC, appearance))
                .bounds(this.leftPos + x, this.topPos + PREFERENCE_ROW_Y, LETTER_WIDTH, BUTTON_HEIGHT)
                .tooltip(Tooltip.create(tooltip)).build();
        this.preferenceButtons.put(appearance, this.addRenderableWidget(button));
    }

    /** Runs every frame, since a sync can change the values. */
    private void updateAppearanceButtons(IPlayerVariables vars) {
        boolean automatic = !GState.isAppearance(vars.getGState());
        int choice = automatic ? GState.AUTOMATIC : vars.getGState();
        int preference = vars.getGStatePreference() == GState.FEMININE ? GState.FEMININE : GState.MASCULINE;
        // Inactive while selected
        this.choiceButtons.forEach((value, button) -> button.active = value != choice);
        this.preferenceButtons.forEach((value, button) -> {
            button.visible = automatic;
            button.active = value != preference;
        });
    }

    /** Asks first when leaving Automatic. */
    private void pickChoice(IPlayerVariables vars, int choice) {
        int preference = vars.getGStatePreference();
        if (!GState.isAppearance(vars.getGState()) && choice != GState.AUTOMATIC) {
            this.minecraft.setScreen(new GStateWarningScreen(this, () -> setAppearance(vars, choice, preference)));
        } else {
            setAppearance(vars, choice, preference);
        }
    }

    private static void setAppearance(IPlayerVariables vars, int choice, int preference) {
        vars.setGState(choice);
        vars.setGStatePreference(preference);
        BoundaryHandler.sendGStateUpdate(choice, preference);
    }

    /** M in blue or F in pink. */
    private static Component appearanceLetter(int appearance) {
        return appearance == GState.FEMININE
                ? Component.translatable("gui.creraces.menu_gui.button_gstate_feminine")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
                : Component.translatable("gui.creraces.menu_gui.button_gstate_masculine")
                        .withStyle(ChatFormatting.BLUE);
    }

    /** Masculine in blue or Feminine in pink. */
    private static Component appearanceName(int appearance) {
        return appearance == GState.FEMININE
                ? Component.translatable("gui.creraces.menu_gui.gstate_feminine").withStyle(ChatFormatting.LIGHT_PURPLE)
                : Component.translatable("gui.creraces.menu_gui.gstate_masculine").withStyle(ChatFormatting.BLUE);
    }

    /** Whether the sidebar is enabled and was built. */
    private boolean isGStateShown() {
        return !this.choiceButtons.isEmpty() && this.minecraft != null && this.minecraft.player != null;
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        renderPanel(graphics);
        if (isGStateShown()) {
            DataUtils.getVariables(this.minecraft.player).ifPresent(this::updateAppearanceButtons);
        }
        super.render(graphics, mouseX, mouseY, partialTick);

        // Labels are relative to the panel
        graphics.pose().pushPose();
        graphics.pose().translate(this.leftPos, this.topPos, 0.0F);
        renderLabels(graphics);
        graphics.pose().popPose();

        int centerX = this.leftPos + RaceMenuArt.PANEL_WIDTH / 2;
        graphics.drawCenteredString(this.font, Component.translatable("gui.creraces.menu_gui.label_welcome1"),
                centerX, this.topPos + 60, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.translatable("gui.creraces.menu_gui.label_welcome2"),
                centerX, this.topPos + 70, 0xFFFFFF);
        graphics.drawCenteredString(this.font, Component.translatable("gui.creraces.menu_gui.label_welcome3"),
                centerX, this.topPos + 80, 0xFFFFFF);
    }

    private void renderPanel(GuiGraphics graphics) {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        RaceMenuArt.drawPanel(graphics, this.leftPos, this.topPos);
        graphics.blit(WELCOME_LOGO, this.leftPos + 3, this.topPos - 18, 0, 0, 168, 73, 168, 73);
        RaceMenuArt.drawSeasonalDecoration(graphics, this.leftPos + 11, this.topPos - 56);

        if (isGStateShown()) {
            DataUtils.getVariables(this.minecraft.player).ifPresent(vars -> {
                ResourceLocation icon = switch (vars.getGState()) {
                    case GState.MASCULINE -> RaceMenuArt.MALE_ICON;
                    case GState.FEMININE -> RaceMenuArt.FEMALE_ICON;
                    default -> RaceMenuArt.BOTH_ICON;
                };
                // Left of the sidebar's header
                graphics.blit(icon, this.leftPos + this.sidebarLeft - 18, this.topPos - 20, 0, 0, 16, 16, 16, 16);
            });
        }

        RenderSystem.disableBlend();
    }

    private void renderLabels(GuiGraphics graphics) {
        drawKeybindHint(graphics, 161, "gui.creraces.menu_gui.label_keybind_hint1",
                ModKeyMappings.SKILL_WHEEL.getTranslatedKeyMessage());
        drawKeybindHint(graphics, 171, "gui.creraces.menu_gui.label_keybind_hint2",
                ModKeyMappings.ABILITY_A1.getTranslatedKeyMessage(),
                ModKeyMappings.ABILITY_A2.getTranslatedKeyMessage());
        drawKeybindHint(graphics, 181, "gui.creraces.menu_gui.label_keybind_hint3",
                ModKeyMappings.MENU_GUI.getTranslatedKeyMessage());

        if (isGStateShown()) {
            graphics.drawString(this.font, Component.translatable("gui.creraces.menu_gui.label_gstate_appearance"),
                    this.sidebarLeft, -16, -1, false);

            DataUtils.getVariables(this.minecraft.player).ifPresent(vars -> {
                // Only shown on Automatic
                if (!GState.isAppearance(vars.getGState())) {
                    graphics.drawString(this.font, PREFERS, this.sidebarLeft,
                            PREFERENCE_ROW_Y + (BUTTON_HEIGHT - 8) / 2, 0xAAAAAA, false);
                }
            });
        }
    }

    private void drawKeybindHint(GuiGraphics graphics, int y, String key, Object... keyNames) {
        Component hint = Component.translatable(key, keyNames);
        graphics.drawString(this.font, hint, 20, y, 0xb0b0b0);
    }

    // Opens the pause menu if a race still has to be picked
    @Override
    public void onClose() {
        CreRacesClient.closeRaceMenu(this.minecraft);
    }

    // Drawn in render(), or it would blur the panel
    @Override
    public void renderBackground(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
