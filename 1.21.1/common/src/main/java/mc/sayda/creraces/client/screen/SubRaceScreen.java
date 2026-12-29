package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/** The sub-races of a parent race, in the same grid as RaceSelectionScreen. Sub-races can have their own. */
public class SubRaceScreen extends Screen {
    private final Screen parent;
    private final List<Race> subRaces;
    private int page = 0;
    private int leftPos;
    private int topPos;

    public SubRaceScreen(Screen parent, Component groupName, List<Race> subRaces) {
        super(groupName);
        this.parent = parent;
        this.subRaces = subRaces.stream()
                .sorted(Comparator.comparing(Race::index).thenComparing(r -> r.name().getString()))
                .toList();
    }

    @Override
    protected void init() {
        this.leftPos = RaceMenuArt.panelLeft(this.width);
        this.topPos = RaceMenuArt.panelTop(this.height);
        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();

        int firstIndex = page * RaceMenuArt.GRID_SLOTS;
        for (int slot = 0; slot < RaceMenuArt.GRID_SLOTS && firstIndex + slot < subRaces.size(); slot++) {
            Race race = subRaces.get(firstIndex + slot);
            this.addRenderableWidget(RaceMenuArt.selectButton(this.leftPos, this.topPos, slot,
                    btn -> onRaceSelected(race)));
        }

        this.addRenderableWidget(RaceMenuArt.backArrow(this.leftPos, this.topPos, btn -> {
            if (page > 0) {
                page--;
                rebuildButtons();
            } else if (this.minecraft != null) {
                this.minecraft.setScreen(parent);
            }
        }));
        if (pageCount() > 1) {
            this.addRenderableWidget(RaceMenuArt.nextArrow(this.leftPos, this.topPos, btn -> {
                if (page + 1 < pageCount()) {
                    page++;
                    rebuildButtons();
                }
            }));
        }
    }

    private void onRaceSelected(Race race) {
        if (this.minecraft == null) {
            return;
        }
        List<Race> nested = RaceRegistry.getSubRaces(race.id());
        if (!nested.isEmpty()) {
            this.minecraft.setScreen(new SubRaceScreen(this, race.name(), nested));
        } else {
            this.minecraft.setScreen(new RaceDetailsScreen(this, race));
        }
    }

    private int pageCount() {
        return Math.max(1, (subRaces.size() + RaceMenuArt.GRID_SLOTS - 1) / RaceMenuArt.GRID_SLOTS);
    }

    @Override
    public void render(@Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        renderPanel(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        Component stateTooltip = hoveredStateTooltip(mouseX, mouseY);
        if (stateTooltip != null) {
            graphics.renderTooltip(this.font, stateTooltip, mouseX, mouseY);
        }

        RenderSystem.disableBlend();

        if (pageCount() > 1) {
            Component pageCounter = Component.translatable("gui.creraces.selection.page", page + 1, pageCount());
            graphics.drawString(this.font, pageCounter, this.leftPos + 73, this.topPos + 205, -1, false);
        }
    }

    private void renderPanel(GuiGraphics graphics) {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();

        RaceMenuArt.drawPanel(graphics, this.leftPos, this.topPos);

        int firstIndex = page * RaceMenuArt.GRID_SLOTS;
        for (int slot = 0; slot < RaceMenuArt.GRID_SLOTS; slot++) {
            int x = RaceMenuArt.portraitX(this.leftPos, slot);
            int y = RaceMenuArt.portraitY(this.topPos, slot);
            if (firstIndex + slot < subRaces.size()) {
                Race race = subRaces.get(firstIndex + slot);
                RaceMenuArt.drawPortrait(graphics, race.portrait(), race.state(), x, y);
            } else {
                RaceMenuArt.drawEmptySlot(graphics, x, y);
            }
        }

        RaceMenuArt.drawSeasonalDecoration(graphics, this.leftPos + 11, this.topPos - 56);
    }

    @Nullable
    private Component hoveredStateTooltip(int mouseX, int mouseY) {
        int firstIndex = page * RaceMenuArt.GRID_SLOTS;
        for (int slot = 0; slot < RaceMenuArt.GRID_SLOTS && firstIndex + slot < subRaces.size(); slot++) {
            Component tooltip = RaceMenuArt.stateTooltip(subRaces.get(firstIndex + slot).state(),
                    RaceMenuArt.portraitX(this.leftPos, slot), RaceMenuArt.portraitY(this.topPos, slot),
                    mouseX, mouseY);
            if (tooltip != null) {
                return tooltip;
            }
        }
        return null;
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
