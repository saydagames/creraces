package mc.sayda.creraces.client.screen;

import mc.sayda.creraces.client.CreRacesClient;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A grid of the root races. Parent races open their sub-races. */
public class RaceSelectionScreen extends Screen {
    private int leftPos;
    private int topPos;
    private int page = 0;
    private List<RaceEntry> raceEntries = new ArrayList<>();

    public static void open() {
        Minecraft.getInstance().setScreen(new RaceSelectionScreen());
    }

    public RaceSelectionScreen() {
        super(Component.translatable("screen.creraces.race_selection_grid"));
    }

    @Override
    protected void init() {
        this.leftPos = RaceMenuArt.panelLeft(this.width);
        this.topPos = RaceMenuArt.panelTop(this.height);

        raceEntries = RaceRegistry.getAll().stream()
                .filter(RaceRegistry::isSelectableRoot)
                .sorted(Comparator.comparing(Race::index).thenComparing(r -> r.name().getString()))
                .map(r -> new RaceEntry(r.id(), r.name(), r.portrait(), RaceRegistry.isParent(r.id()), r.state()))
                .toList();

        rebuildButtons();
    }

    private void rebuildButtons() {
        this.clearWidgets();

        int firstIndex = page * RaceMenuArt.GRID_SLOTS;
        for (int slot = 0; slot < RaceMenuArt.GRID_SLOTS && firstIndex + slot < raceEntries.size(); slot++) {
            RaceEntry entry = raceEntries.get(firstIndex + slot);
            this.addRenderableWidget(RaceMenuArt.selectButton(this.leftPos, this.topPos, slot,
                    btn -> onRaceSelected(entry)));
        }

        this.addRenderableWidget(RaceMenuArt.backArrow(this.leftPos, this.topPos, btn -> {
            if (page > 0) {
                page--;
                rebuildButtons();
            } else if (this.minecraft != null) {
                this.minecraft.setScreen(new MenuGUIScreen());
            }
        }));
        this.addRenderableWidget(RaceMenuArt.nextArrow(this.leftPos, this.topPos, btn -> {
            if ((page + 1) * RaceMenuArt.GRID_SLOTS < raceEntries.size()) {
                page++;
                rebuildButtons();
            }
        }));
    }

    private void onRaceSelected(RaceEntry entry) {
        if (this.minecraft == null) {
            return;
        }
        if (entry.isParentGroup()) {
            this.minecraft.setScreen(new SubRaceScreen(this, entry.name(), RaceRegistry.getSubRaces(entry.id())));
        } else {
            Race race = RaceRegistry.get(entry.id());
            if (race != null) {
                this.minecraft.setScreen(new RaceDetailsScreen(this, race));
            }
        }
    }

    @Override
    @SuppressWarnings("null")
    public void extractRenderState(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        renderPanel(graphics);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        Component stateTooltip = hoveredStateTooltip(mouseX, mouseY);
        if (stateTooltip != null) {
            graphics.setTooltipForNextFrame(this.font, stateTooltip, mouseX, mouseY);
        }

        int pageCount = (raceEntries.size() + RaceMenuArt.GRID_SLOTS - 1) / RaceMenuArt.GRID_SLOTS;
        Component pageCounter = Component.translatable("gui.creraces.selection.page", page + 1, pageCount);
        graphics.text(this.font, pageCounter, this.leftPos + 73, this.topPos + 205, -1, false);
    }

    private void renderPanel(GuiGraphicsExtractor graphics) {
        RaceMenuArt.drawPanel(graphics, this.leftPos, this.topPos);

        int firstIndex = page * RaceMenuArt.GRID_SLOTS;
        for (int slot = 0; slot < RaceMenuArt.GRID_SLOTS; slot++) {
            int x = RaceMenuArt.portraitX(this.leftPos, slot);
            int y = RaceMenuArt.portraitY(this.topPos, slot);
            if (firstIndex + slot < raceEntries.size()) {
                RaceEntry entry = raceEntries.get(firstIndex + slot);
                RaceMenuArt.drawPortrait(graphics, entry.portrait(), entry.state(), x, y);
            } else {
                RaceMenuArt.drawEmptySlot(graphics, x, y);
            }
        }

        RaceMenuArt.drawSeasonalDecoration(graphics, this.leftPos + 11, this.topPos - 56);
    }

    @Nullable
    private Component hoveredStateTooltip(int mouseX, int mouseY) {
        int firstIndex = page * RaceMenuArt.GRID_SLOTS;
        for (int slot = 0; slot < RaceMenuArt.GRID_SLOTS && firstIndex + slot < raceEntries.size(); slot++) {
            Component tooltip = RaceMenuArt.stateTooltip(raceEntries.get(firstIndex + slot).state(),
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

    private record RaceEntry(Identifier id, Component name, Identifier portrait, boolean isParentGroup,
            Race.RaceState state) {
    }
}
