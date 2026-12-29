package mc.sayda.creraces.client;

import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.power.ItemPowerRegistry;
import mc.sayda.creraces.power.ItemPowers;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.race.ResourceType;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.spellcraft.Spellcasting;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public class RaceOverlay {
    private static final int NO_BORDER = 0;
    private static final int BORDER_RED = 0x88FF0000;
    private static final int BORDER_GREEN = 0x8800FF00;
    private static final int BORDER_GRAY = 0x88AAAAAA;

    private static final Identifier UI_BG = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_bg.png");
    private static final Identifier UI_BG2 = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_bg2.png");
    private static final Identifier UI_FRAME = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui.png");
    private static final Identifier UI_LVL = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_lvl.png");
    private static final Identifier UI_RDY = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_rdy.png");
    private static final Identifier UI_RDY_LIT = Identifier.fromNamespaceAndPath("creraces",
            "textures/screens/ui_rdy_lit.png");
    private static final Identifier UI_FG_FRAME = Identifier.fromNamespaceAndPath("creraces",
            "textures/screens/ui_fg.png");
    private static final Identifier UI_FG_BG = Identifier.fromNamespaceAndPath("creraces",
            "textures/screens/ui_fg_bg.png");
    private static final Identifier UI_M = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_m.png");
    private static final Identifier UI_R = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_r.png");
    private static final Identifier UI_E = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_e.png");
    private static final Identifier UI_G = Identifier.fromNamespaceAndPath("creraces", "textures/screens/ui_g.png");

    /** 0 for resources without a getter. */
    private static double resourceValue(IPlayerVariables vars, ResourceType type) {
        return switch (type) {
            case MANA -> vars.getMana();
            case RAGE -> vars.getRage();
            case ENERGY -> vars.getEnergy();
            case GRIT -> vars.getGrit();
            case SOUL -> vars.getSoul();
            default -> 0;
        };
    }

    public static void render(@Nonnull GuiGraphicsExtractor graphics, float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui)
            return;

        graphics.pose().pushMatrix();
        DataUtils.getVariables(player).ifPresent(vars -> {
            Identifier raceId = vars.getRace();
            Race race = raceId.equals(RaceRegistry.NONE) ? null : RaceRegistry.get(raceId);
            if (race == null && !TraitDispatch.reachesPlayersWithoutRace())
                return;

            // From the HUD editor
            int globalX = CreRacesConfig.HUD_ANCHOR_X.get();
            int globalY = CreRacesConfig.HUD_ANCHOR_Y.get();
            int basePosX = globalX + CreRacesConfig.HUD_PORTRAIT_X.get();
            int basePosY = globalY + CreRacesConfig.HUD_PORTRAIT_Y.get();

            float scale = CreRacesConfig.HUD_SCALE.get().floatValue();
            if (scale != 1.0f) {
                graphics.pose().translate(globalX, globalY);
                graphics.pose().scale(scale, scale);
                graphics.pose().translate(-globalX, -globalY);
            }

            if (race == null) {
                // Item powers can have bars without a race
                renderOverlayBars(graphics, vars, null, globalX + CreRacesConfig.HUD_BARS_X.get(),
                        globalY + CreRacesConfig.HUD_BARS_Y.get());
                return;
            }

            // The portrait textures are 80x80, drawn at half size
            graphics.blit(RenderPipelines.GUI_TEXTURED, UI_BG, basePosX, basePosY, 0, 0, 40, 40, 40, 40);
            graphics.blit(RenderPipelines.GUI_TEXTURED, UI_BG2, basePosX, basePosY, 0, 0, 40, 40, 40, 40);

            // The race icon, 29x29 in the 40x40 frame
            AbilityIconRenderer.render(graphics, race.icon(), basePosX + 5, basePosY + 2, 29);

            // Below the frame
            Identifier resourceTex = UI_M;
            double currentRes = vars.getMana();
            double maxRes = player.getAttributeValue(ModAttributes.MAX_MANA);

            switch (race.resourceType()) {
                case RAGE:
                    resourceTex = UI_R;
                    currentRes = vars.getRage();
                    maxRes = player.getAttributeValue(ModAttributes.MAX_RAGE);
                    break;
                case ENERGY:
                    resourceTex = UI_E;
                    currentRes = vars.getEnergy();
                    maxRes = player.getAttributeValue(ModAttributes.MAX_ENERGY);
                    break;
                case GRIT:
                    resourceTex = UI_G;
                    currentRes = vars.getGrit();
                    maxRes = player.getAttributeValue(ModAttributes.MAX_GRIT);
                    break;
                case MANA:
                default:
                    break;
            }
            if (race.resourceType() != ResourceType.NONE) {
                renderSteppedBar(graphics, resourceTex, basePosX + 4, basePosY + 33, currentRes, maxRes, 3, -1);
            }

            // Drawn after the icon to stay on top
            graphics.blit(RenderPipelines.GUI_TEXTURED, UI_FRAME, basePosX, basePosY, 0, 0, 40, 40, 40, 40);
            graphics.blit(RenderPipelines.GUI_TEXTURED, UI_LVL, basePosX, basePosY, 0, 0, 40, 40, 40, 40);
            // The gem shows that the player can cast, and lights up with a point to spend
            if (Spellcasting.canUseMagic(player)) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, UI_RDY, basePosX, basePosY, 0, 0, 40, 40, 40, 40);
                if (vars.getSpellBook().unspentPoints() > 0) {
                    graphics.blit(RenderPipelines.GUI_TEXTURED, UI_RDY_LIT, basePosX, basePosY, 0, 0, 40, 40, 40, 40);
                }
            }

            int barStartX = globalX + CreRacesConfig.HUD_BARS_X.get();
            int barStartY = globalY + CreRacesConfig.HUD_BARS_Y.get();
            renderOverlayBars(graphics, vars, race, barStartX, barStartY);

            int slotX = globalX + CreRacesConfig.HUD_ABILITIES_X.get();
            int slotY = globalY + CreRacesConfig.HUD_ABILITIES_Y.get();

            boolean abilitiesVertical = CreRacesConfig.HUD_ABILITIES_VERTICAL.get();
            String labelOrientation = CreRacesConfig.HUD_SLOT_LABEL_SIDE.get();
            int verticalStep = switch (labelOrientation) {
                case "side", "left" -> 25;
                case "none" -> 22;
                default -> 30;
            };
            for (AbilitySlot slot : AbilitySlot.values()) {
                if (!ModKeyMappings.forSlot(slot).isUnbound()) {
                    renderAbilitySlot(graphics, vars, slot, slotX, slotY, labelOrientation);
                    if (abilitiesVertical) slotY += verticalStep;
                    else slotX += 25;
                }
            }
        });

        graphics.pose().popMatrix();
    }

    /** A placeholder bar for the HUD editor. */
    public static void renderExampleBar(@Nonnull GuiGraphicsExtractor graphics, int x, int y) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, UI_FG_BG, x - 1, y - 11, 0, 0, 35, 7, 35, 7);
        renderSteppedBar(graphics, UI_G, x + 2, y - 9, 70, 100, 3, -1);
        graphics.blit(RenderPipelines.GUI_TEXTURED, UI_FG_FRAME, x - 1, y - 11, 0, 0, 35, 7, 35, 7);
        graphics.text(Minecraft.getInstance().font, "Example: 70", x + 37, y - 11, 0xFFAAAAAA, true);
    }

    /** Bars from the race, its abilities and item powers. Duplicates are drawn once. */
    private static void renderOverlayBars(@Nonnull GuiGraphicsExtractor graphics,
            @Nonnull IPlayerVariables vars,
            @Nullable Race race, int x, int startY) {
        var font = Minecraft.getInstance().font;
        boolean growUp = CreRacesConfig.HUD_BARS_GROW_UP.get();
        List<OverlayBar> bars = new ArrayList<>();

        if (race != null) {
            bars.addAll(race.overlayBars());
            for (Ability ability : AbilityRegistry.getAll()) {
                if (!ability.allowedRaces().isEmpty()
                        && ability.allowedRaces().stream()
                                .noneMatch(wanted -> RaceUtils.matchesRace(race.id(), wanted)))
                    continue;
                bars.addAll(ability.overlayBars());
            }
        }
        LocalPlayer player = Minecraft.getInstance().player;
        for (ItemPowerRegistry.ItemPower power : ItemPowerRegistry.all()) {
            if (!power.overlayBars().isEmpty() && player != null && ItemPowers.grants(player, power.id())) {
                bars.addAll(power.overlayBars());
            }
        }

        int barY = startY;
        for (OverlayBar bar : new LinkedHashSet<>(bars)) {
            barY = renderBar(graphics, font, vars, bar, x, barY, growUp);
        }
    }

    private static int renderBar(@Nonnull GuiGraphicsExtractor graphics, Font font,
            @Nonnull IPlayerVariables vars,
            @Nonnull OverlayBar bar, int x, int barY, boolean growUp) {
        LocalPlayer player = Minecraft.getInstance().player;
        double value = player != null ? bar.getValue(player, vars) : 0;
        if (value <= 0) return barY;

        // Bars grow down from the anchor, or up with growUp. The +4 puts the bottom of the background at barY
        int drawY = growUp ? barY + 4 : barY;

        graphics.blit(RenderPipelines.GUI_TEXTURED, UI_FG_BG, x - 1, drawY - 11, 0, 0, 35, 7, 35, 7);

        renderSteppedBar(graphics, UI_G, x + 2, drawY - 9, value, bar.max(), 3, bar.color());

        graphics.blit(RenderPipelines.GUI_TEXTURED, UI_FG_FRAME, x - 1, drawY - 11, 0, 0, 35, 7, 35, 7);

        String valueStr = bar.kind() == OverlayBar.Kind.COOLDOWN && CreRacesConfig.BAR_SHOW_SECONDS.get()
                ? Math.max(1, (int) value / 20) + "s"
                : String.valueOf((int) value);
        String labelText = switch (CreRacesConfig.BAR_LABEL_MODE.get()) {
            case "name" -> Component.translatable(bar.name()).getString();
            case "value" -> valueStr;
            case "hidden" -> null;
            default -> Component.translatable(bar.name()).getString() + ": " + valueStr;
        };
        if (labelText != null) {
            graphics.text(font, labelText, x + 37, drawY - 11, 0xFFAAAAAA, true);
        }

        return growUp ? barY - 9 : barY + 9;
    }

    /** The texture has 31 frames, from empty to full. */
    private static void renderSteppedBar(@Nonnull GuiGraphicsExtractor graphics, Identifier texture, int x, int y,
            double current, double max, int frameHeight, int color) {
        if (max <= 0)
            return;
        int step = (int) (Math.max(0, max - current) * 30 / max);
        step = Math.min(30, step);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0, step * frameHeight, 30, frameHeight,
                30, 31 * frameHeight, color);
    }

    private static void renderAbilitySlot(@Nonnull GuiGraphicsExtractor graphics,
            @Nonnull IPlayerVariables vars,
            @Nonnull AbilitySlot slot, int x, int y, String labelOrientation) {
        Identifier abilityId = vars.getAbilityInSlot(slot);

        graphics.fill(x - 1, y - 1, x + 19, y + 19, 0x44000000);

        var font = Minecraft.getInstance().font;
        if (abilityId != null && !abilityId.toString().equals("creraces:none")) {
            Ability ability = AbilityRegistry.get(abilityId);
            if (ability != null) {
                AbilityIconRenderer.render(graphics, ability.icon(), x + 1, y + 1, 16);
                AbilityIconRenderer.renderCooldown(graphics, x + 1, y + 1, 16, vars.getCooldown(abilityId),
                        ability.cooldown());

                // Drawn after the icon to stay on top
                int border = stateBorder(vars, ability, abilityId, slot);
                if (border != NO_BORDER) {
                    drawBorder(graphics, x - 1, y - 1, 20, 20, border);
                }

                int level = vars.getAbilityLevel(abilityId);
                if (level > 0) {
                    AbilityIconRenderer.renderLevel(graphics, level, x + 1, y + 1, 16);
                }
            }
        }

        if (!labelOrientation.equals("none")) {
            var label = Component.translatable("gui.creraces.hud.slot." + slot.name().toLowerCase(Locale.ROOT));
            switch (labelOrientation) {
                case "side" -> graphics.text(font, label, x + 21, y + 6, 0xFFAAAAAA, false);
                case "top" -> graphics.centeredText(font, label, x + 9, y - 10, 0xFFAAAAAA);
                case "left" -> graphics.text(font, label, x - font.width(label) - 3, y + 6, 0xFFAAAAAA, false);
                default -> graphics.centeredText(font, label, x + 9, y + 20, 0xFFAAAAAA);
            }
        }
    }

    private static void drawBorder(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /** Gray for innates and inactive passives, green while active, red if the player can't afford it. */
    private static int stateBorder(IPlayerVariables vars, Ability ability, Identifier abilityId,
            AbilitySlot slot) {
        return switch (ability.type()) {
            case INNATE -> BORDER_GRAY;
            case PASSIVE -> {
                Player player = Minecraft.getInstance().player;
                yield player != null && ability.condition().evaluate(player, null, slot, null)
                        ? BORDER_GREEN : BORDER_GRAY;
            }
            default -> !isUsable(vars, ability) ? BORDER_RED
                    : vars.getPersistentState(abilityId) > 0 ? BORDER_GREEN : NO_BORDER;
        };
    }

    private static boolean isUsable(IPlayerVariables vars, Ability ability) {
        if (ability.cost() <= 0)
            return true;

        Race race = RaceRegistry.get(vars.getRace());
        if (race == null || race.resourceType() == ResourceType.NONE)
            return true;
        return resourceValue(vars, race.resourceType()) >= ability.cost();
    }
}
