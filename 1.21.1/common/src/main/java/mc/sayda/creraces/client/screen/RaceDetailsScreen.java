package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.client.ClientAccess;
import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.client.ModKeyMappings;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.GState;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.SetRacePacket;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRatings;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.util.DocCache;
import mc.sayda.creraces.util.RemoteDocFetcher;
import mc.sayda.creraces.util.WikiUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** A race's page with its description, passive and abilities, and the skill wheel behind the Traits button. */
@SuppressWarnings("null")
public class RaceDetailsScreen extends Screen {
    private static final ResourceLocation SELECTION_TITLE = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/selection_title.png");
    private static final ResourceLocation INFO_ICON = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/info.png");
    private static final ResourceLocation REFRESH_ICON = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/refresh.png");

    // A 100 pixel wheel in a 150 pixel frame
    private static final ResourceLocation WHEEL_BACKDROP = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/wheel_bg.png");
    private static final ResourceLocation WHEEL_BORDER = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/wheel_border.png");
    private static final ResourceLocation WHEEL_FACE = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/wheel_gui_bg.png");
    private static final ResourceLocation WHEEL_HUB = ResourceLocation.fromNamespaceAndPath("creraces",
            "textures/screens/wheel_gui.png");
    private static final int WHEEL_FRAME_X = 183;
    private static final int WHEEL_FRAME_Y = -31;
    private static final int WHEEL_FRAME_SIZE = 150;
    private static final int WHEEL_X = WHEEL_FRAME_X + 26;
    private static final int WHEEL_Y = WHEEL_FRAME_Y + 28;
    private static final int WHEEL_SIZE = 100;

    // Pages: description, passive, then the abilities
    private static final int DESCRIPTION_PAGE = 0;
    private static final int PASSIVE_PAGE = 1;
    private static final int FIRST_ABILITY_PAGE = 2;
    private static final int INFO_PANEL_LEFT = -140;
    private static final int INFO_PANEL_WIDTH = 110;
    private static final int INFO_PANEL_HEIGHT = 170;
    private static final int SCROLL_SPEED = 12;
    // < and > with the page number between them
    private static final int PAGER_Y = 175;
    private static final int PAGER_BUTTON_SIZE = 20;

    private final Screen parent;
    private final Race race;
    private int leftPos;
    private int topPos;
    private int infoPage = 0;
    private int infoPageCount = 1;
    private double scrollAmount = 0;
    /** Static, to stay open between races. */
    private static boolean skillWheelShown;
    private Button previousPage;
    private Button nextPage;

    public RaceDetailsScreen(Screen parent, Race race) {
        super(race != null ? race.name() : Component.translatable("gui.creraces.race_info.unknown_race"));
        this.parent = parent;
        this.race = race;
    }

    @Override
    protected void init() {
        this.leftPos = RaceMenuArt.panelLeft(this.width);
        this.topPos = RaceMenuArt.panelTop(this.height);
        int abilityPages = race != null && race.startingAbilities() != null ? race.startingAbilities().size() : 0;
        this.infoPageCount = FIRST_ABILITY_PAGE + abilityPages;

        this.addRenderableWidget(RaceMenuArt.backArrow(this.leftPos, this.topPos, btn -> {
            if (this.minecraft != null) {
                this.minecraft.setScreen(parent);
            }
        }));

        DataUtils.getVariables(this.minecraft.player).ifPresent(vars -> {
            if (!vars.hasChosenRace()) {
                this.addRenderableWidget(new GenericRaceButton(this.leftPos - 41, this.topPos - 35, 48, 20,
                        Component.translatable("gui.creraces.button.select"), btn -> {
                            ClientAccess.isWaitingForRaceSelection = true;
                            vars.setHasChosenRace(true); // Before the server confirms it
                            BoundaryHandler.sendSetRace(new SetRacePacket(race.id(),
                                    ModKeyMappings.boundAbilitySlots()));
                            if (this.minecraft != null && this.minecraft.player != null) {
                                this.minecraft.player.closeContainer();
                                this.minecraft.setScreen(null);
                            }
                        }));
            }
        });

        if (race != null && !race.ratings().isEmpty()) {
            this.addRenderableWidget(new GenericRaceButton(this.leftPos + 165, this.topPos - 35, 48, 20,
                    Component.translatable("gui.creraces.button.traits"), btn -> skillWheelShown = !skillWheelShown));
        }

        int pagerLeft = this.leftPos + INFO_PANEL_LEFT;
        int pagerTop = this.topPos + PAGER_Y;
        this.previousPage = this.addRenderableWidget(Button.builder(Component.literal("<"), btn -> turnInfoPage(-1))
                .bounds(pagerLeft, pagerTop, PAGER_BUTTON_SIZE, PAGER_BUTTON_SIZE).build());
        this.nextPage = this.addRenderableWidget(Button.builder(Component.literal(">"), btn -> turnInfoPage(1))
                .bounds(pagerLeft + INFO_PANEL_WIDTH - PAGER_BUTTON_SIZE, pagerTop, PAGER_BUTTON_SIZE,
                        PAGER_BUTTON_SIZE).build());
        updatePagerButtons();

        // Only for races with a wiki page
        if (race != null && RaceRegistry.getRemoteDoc(race.id()) != null) {
            this.addRenderableWidget(RaceMenuArt.textureButton(this.leftPos + 2, this.topPos - 2, 16, 16, 0, 0, 16,
                    INFO_ICON, 16, 32, btn -> ConfirmLinkScreen.confirmLinkNow(this, currentPageWikiUrl(), true)));
            this.addRenderableWidget(RaceMenuArt.textureButton(this.leftPos + 2, this.topPos + 16, 16, 16, 16, 0, 16,
                    REFRESH_ICON, 16, 32, btn -> {
                        DocCache.clear();
                        RemoteDocFetcher.clearCache();
                    }));
        }
    }

    private void turnInfoPage(int delta) {
        int next = infoPage + delta;
        if (next >= 0 && next < infoPageCount) {
            infoPage = next;
            scrollAmount = 0;
            updatePagerButtons();
        }
    }

    /** Disables < on the first page and > on the last. */
    private void updatePagerButtons() {
        this.previousPage.active = infoPage > 0;
        this.nextPage.active = infoPage < infoPageCount - 1;
    }

    /** The page of the race or the ability shown. */
    private String currentPageWikiUrl() {
        if (infoPage < FIRST_ABILITY_PAGE) {
            return WikiUtils.getRaceUrl(race.name());
        }
        Ability ability = AbilityRegistry.get(race.startingAbilities().get(infoPage - FIRST_ABILITY_PAGE));
        return ability != null ? WikiUtils.getAbilityUrl(ability.name()) : WikiUtils.getBaseWikiUrl();
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        if (this.race == null) {
            graphics.drawCenteredString(this.font, Component.translatable("gui.creraces.race_info.missing"),
                    this.width / 2, this.height / 2, 0xFF0000);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        renderRaceArt(graphics);
        RaceMenuArt.drawSeasonalDecoration(graphics, this.leftPos + 11, this.topPos - 65);
        if (CreRacesConfig.GSTATE_ENABLED.get()) {
            renderGenderIndicator(graphics, mouseX, mouseY);
        }
        renderInfoPanel(graphics);
        if (isSkillWheelShown()) {
            renderSkillWheel(graphics);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
        if (isSkillWheelShown()) {
            renderSkillWheelTooltip(graphics, mouseX, mouseY);
        }
        RenderSystem.disableBlend();
    }

    private void renderRaceArt(GuiGraphics graphics) {
        if (race.bgTexture() != null) {
            RaceMenuArt.drawBackdrop(graphics, race.bgTexture(), this.leftPos, this.topPos);
        }
        RaceMenuArt.drawBorder(graphics, this.leftPos, this.topPos);

        if (race.splash() != null) {
            graphics.blit(race.splash(), this.leftPos + race.splashX(), this.topPos + race.splashY(), 0, 0,
                    race.splashW(), race.splashH(), race.splashW(), race.splashH());
        }

        graphics.blit(SELECTION_TITLE, this.leftPos - 7, this.topPos - 54, 0, 0, 188, 60, 188, 60);
        if (race.nameTexture() != null) {
            graphics.blit(race.nameTexture(), this.leftPos + race.nameTexX(), this.topPos + race.nameTexY(), 0, 0,
                    race.nameTexW(), race.nameTexH(), race.nameTexW(), race.nameTexH());
        } else {
            graphics.drawCenteredString(this.font, race.name(), this.leftPos + 88, this.topPos - 30, 0xFFFFFF);
        }

        ResourceLocation difficulty = ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/difficulty_" + race.difficulty() + ".png");
        graphics.blit(difficulty, this.leftPos + 41, this.topPos + 179, 0, 0, 93, 12, 93, 12);
    }

    private boolean isSkillWheelShown() {
        return skillWheelShown && !race.ratings().isEmpty();
    }

    /** Green for the start, purple for the potential. */
    private void renderSkillWheel(GuiGraphics graphics) {
        // Text turns blending off
        RaceMenuArt.withBlending();
        int frameX = this.leftPos + WHEEL_FRAME_X;
        int frameY = this.topPos + WHEEL_FRAME_Y;
        for (ResourceLocation layer : List.of(WHEEL_BACKDROP, WHEEL_BORDER, WHEEL_FACE)) {
            graphics.blit(layer, frameX, frameY, 0, 0, WHEEL_FRAME_SIZE, WHEEL_FRAME_SIZE,
                    WHEEL_FRAME_SIZE, WHEEL_FRAME_SIZE);
        }

        drawWheelLayer(graphics, WHEEL_HUB);
        for (RaceRatings.Category category : RaceRatings.Category.values()) {
            RaceRatings.Rating rating = race.ratings().get(category);
            if (rating.grows()) {
                drawWheelLayer(graphics, sliceTexture(category, rating.potential(), true));
            }
            if (rating.base() > 0) {
                drawWheelLayer(graphics, sliceTexture(category, rating.base(), false));
            }
        }
    }

    private void drawWheelLayer(GuiGraphics graphics, ResourceLocation texture) {
        graphics.blit(texture, this.leftPos + WHEEL_X, this.topPos + WHEEL_Y, 0, 0, WHEEL_SIZE, WHEEL_SIZE,
                WHEEL_SIZE, WHEEL_SIZE);
    }

    /** For example wheel_gui_damage_2.png, with _2 for the potential. */
    private static ResourceLocation sliceTexture(RaceRatings.Category category, int rating, boolean potential) {
        String name = category == RaceRatings.Category.CROWD_CONTROL ? "cc" : category.key();
        return ResourceLocation.fromNamespaceAndPath("creraces",
                "textures/screens/wheel_gui_" + name + "_" + rating + (potential ? "_2" : "") + ".png");
    }

    private void renderSkillWheelTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.leftPos + WHEEL_X;
        int y = this.topPos + WHEEL_Y;
        if (mouseX < x || mouseX >= x + WHEEL_SIZE || mouseY < y || mouseY >= y + WHEEL_SIZE) {
            return;
        }

        List<Component> lines = new ArrayList<>();
        for (RaceRatings.Category category : RaceRatings.Category.values()) {
            RaceRatings.Rating rating = race.ratings().get(category);
            Component name = Component.translatable("gui.creraces.race_info.rating." + category.key());
            Component base = Component.literal(String.valueOf(rating.base())).withStyle(ChatFormatting.GREEN);
            Component potential = Component.literal(String.valueOf(rating.potential()))
                    .withStyle(ChatFormatting.LIGHT_PURPLE);
            lines.add(rating.grows()
                    ? Component.translatable("gui.creraces.race_info.rating_grows", name, base, potential)
                    : Component.translatable("gui.creraces.race_info.rating", name, base));
        }
        graphics.renderComponentTooltip(this.font, lines, mouseX, mouseY);
    }

    private void renderGenderIndicator(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = this.leftPos - 142;
        int y = this.topPos - 35;
        ResourceLocation icon = race.getGState() == GState.MALE ? RaceMenuArt.MALE_ICON
                : race.getGState() == GState.FEMALE ? RaceMenuArt.FEMALE_ICON
                : RaceMenuArt.BOTH_ICON;
        graphics.blit(icon, x, y, 0, 0, 16, 16, 16, 16);

        if (mouseX > x && mouseX < x + 16 && mouseY > y && mouseY < y + 16) {
            graphics.renderComponentTooltip(this.font, List.of(
                    Component.translatable("gui.creraces.menu_gui.tooltip_gender_star1"),
                    Component.translatable("gui.creraces.menu_gui.tooltip_gender_star2")), mouseX, mouseY);
        }
    }

    private void renderInfoPanel(GuiGraphics graphics) {
        int x = this.leftPos + INFO_PANEL_LEFT;
        int y = this.topPos;

        Component title;
        Component body = null;
        if (infoPage == DESCRIPTION_PAGE) {
            title = Component.translatable("gui.creraces.race_info.description");
            body = RemoteDocFetcher.getRemoteDescription(race.id(), RaceRegistry.getRemoteDoc(race.id()),
                    race.description());
        } else if (infoPage == PASSIVE_PAGE) {
            title = Component.translatable("gui.creraces.race_info.passive");
            Component ownPassive = race.passive() != null ? race.passive()
                    : Component.translatable("gui.creraces.race_info.no_passive");
            body = RemoteDocFetcher.getRemotePassive(race.id(), RaceRegistry.getRemotePassive(race.id()), ownPassive);
        } else {
            int abilityIndex = infoPage - FIRST_ABILITY_PAGE;
            List<ResourceLocation> abilities = race.startingAbilities();
            if (abilities == null || abilityIndex >= abilities.size()) {
                title = Component.translatable("gui.creraces.race_info.end");
            } else {
                ResourceLocation abilityId = abilities.get(abilityIndex);
                Ability ability = AbilityRegistry.get(abilityId);
                if (ability != null) {
                    title = ability.name();
                    body = abilityDescription(abilityId, ability);
                } else {
                    title = Component.translatable("gui.creraces.race_info.unknown_ability");
                }
            }
        }

        graphics.drawString(this.font, title, x, y - 15, 0xFFFFFF, true);
        renderScrollingBody(graphics, body, x, y);

        // In line with the buttons
        String counter = (infoPage + 1) + "/" + infoPageCount;
        graphics.drawCenteredString(this.font, counter, x + INFO_PANEL_WIDTH / 2,
                this.topPos + PAGER_Y + (PAGER_BUTTON_SIZE - 8) / 2, 0xFFFFFF);
    }

    /** The remote text if there is one. */
    private static Component abilityDescription(ResourceLocation abilityId, Ability ability) {
        var fullDoc = AbilityRegistry.getRemoteFullDoc(abilityId);
        if (fullDoc != null) {
            return RemoteDocFetcher.getRemoteFullDescription(abilityId, fullDoc, ability.description());
        }
        return RemoteDocFetcher.getRemoteDescription(abilityId, AbilityRegistry.getRemoteDoc(abilityId),
                ability.description());
    }

    private void renderScrollingBody(GuiGraphics graphics, @Nullable Component body, int x, int y) {
        int contentHeight = body != null ? this.font.wordWrapHeight(body, INFO_PANEL_WIDTH) + 5 : 0;
        int maxScroll = Math.max(0, contentHeight - INFO_PANEL_HEIGHT);
        this.scrollAmount = Mth.clamp(this.scrollAmount, 0, maxScroll);

        if (body != null) {
            graphics.enableScissor(x, y, x + INFO_PANEL_WIDTH, y + INFO_PANEL_HEIGHT);
            graphics.pose().pushPose();
            graphics.pose().translate(0, -this.scrollAmount, 0);
            graphics.drawWordWrap(this.font, body, x, y, INFO_PANEL_WIDTH, 0xCCCCCC);
            graphics.pose().popPose();
            graphics.disableScissor();
        }

        if (maxScroll > 0) {
            int scrollbarX = x + INFO_PANEL_WIDTH + 2;
            int barHeight = Math.max(10, INFO_PANEL_HEIGHT * INFO_PANEL_HEIGHT / contentHeight);
            int barTop = y + (int) ((INFO_PANEL_HEIGHT - barHeight) * (this.scrollAmount / maxScroll));
            graphics.fill(scrollbarX, barTop, scrollbarX + 2, barTop + barHeight, 0xAAFFFFFF);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        this.scrollAmount -= delta * SCROLL_SPEED;
        return true;
    }

    // Opens the pause menu if a race still has to be picked
    @Override
    public void onClose() {
        CreRacesClient.closeRaceMenu(this.minecraft);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    // Drawn in render(), or it would blur the panel
    @Override
    public void renderBackground(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
