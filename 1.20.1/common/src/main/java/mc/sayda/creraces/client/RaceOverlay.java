package mc.sayda.creraces.client;

import com.mojang.blaze3d.systems.RenderSystem;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.ability.OverlayBar;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceRegistry;
import mc.sayda.creraces.race.ResourceType;
import mc.sayda.creraces.registry.ModAttributes;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nonnull;
import java.util.Objects;

public class RaceOverlay {
    private static final int NO_BORDER = 0;
    private static final int BORDER_RED = 0x88FF0000;
    private static final int BORDER_GREEN = 0x8800FF00;
    private static final int BORDER_GRAY = 0x88AAAAAA;

    private static final ResourceLocation UI_BG = new ResourceLocation("creraces", "textures/screens/ui_bg.png");
    private static final ResourceLocation UI_BG2 = new ResourceLocation("creraces", "textures/screens/ui_bg2.png");
    private static final ResourceLocation UI_FRAME = new ResourceLocation("creraces", "textures/screens/ui.png");
    private static final ResourceLocation UI_LVL = new ResourceLocation("creraces", "textures/screens/ui_lvl.png");
    private static final ResourceLocation UI_RDY = new ResourceLocation("creraces", "textures/screens/ui_rdy.png");
    private static final ResourceLocation UI_FG_FRAME = new ResourceLocation("creraces", "textures/screens/ui_fg.png");
    private static final ResourceLocation UI_FG_BG = new ResourceLocation("creraces", "textures/screens/ui_fg_bg.png");
    private static final ResourceLocation UI_M = new ResourceLocation("creraces", "textures/screens/ui_m.png");
    private static final ResourceLocation UI_R = new ResourceLocation("creraces", "textures/screens/ui_r.png");
    private static final ResourceLocation UI_E = new ResourceLocation("creraces", "textures/screens/ui_e.png");
    private static final ResourceLocation UI_G = new ResourceLocation("creraces", "textures/screens/ui_g.png");

    /** Current value of a resource type that has a dedicated PlayerVariables getter, 0 for any other. */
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

    public static void render(@Nonnull GuiGraphics graphics, float tickDelta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui)
            return;

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.pose().pushPose();
        DataUtils.getVariables(player).ifPresent(vars -> {
            ResourceLocation raceId = vars.getRace();
            if (raceId.equals(RaceRegistry.NONE))
                return;

            Race race = RaceRegistry.get(raceId);
            if (race == null)
                return;

            // Group positions driven by HUD editor config
            int globalX = CreRacesConfig.HUD_ANCHOR_X.get();
            int globalY = CreRacesConfig.HUD_ANCHOR_Y.get();
            int basePosX = globalX + CreRacesConfig.HUD_PORTRAIT_X.get();
            int basePosY = globalY + CreRacesConfig.HUD_PORTRAIT_Y.get();

            // Scale around the global anchor
            float scale = CreRacesConfig.HUD_SCALE.get().floatValue();
            if (scale != 1.0f) {
                graphics.pose().translate(globalX, globalY, 0);
                graphics.pose().scale(scale, scale, 1.0f);
                graphics.pose().translate(-globalX, -globalY, 0);
            }

            // All portrait assets are 80x80, displayed at half-scale = 40x40
            graphics.blit(UI_BG,  basePosX, basePosY, 0, 0, 40, 40, 40, 40);
            graphics.blit(UI_BG2, basePosX, basePosY, 0, 0, 40, 40, 40, 40);

            // Race Icon (29x29) within the 40x40 canvas
            graphics.blit(race.icon(), basePosX + 5, basePosY + 2, 0, 0, 29, 29, 29, 29);

            // The resource bar sits under the frame, so it is drawn first.
            ResourceLocation resourceTex = UI_M;
            double currentRes = vars.getMana();
            var maxManaAttr = ModAttributes.MAX_MANA.get();
            double maxRes = maxManaAttr != null ? player.getAttributeValue(maxManaAttr) : 0.0;

            switch (race.resourceType()) {
                case RAGE:
                    resourceTex = UI_R;
                    currentRes = resourceValue(vars, ResourceType.RAGE);
                    var maxRageAttr = ModAttributes.MAX_RAGE.get();
                    maxRes = maxRageAttr != null ? player.getAttributeValue(maxRageAttr) : 0.0;
                    break;
                case ENERGY:
                    resourceTex = UI_E;
                    currentRes = resourceValue(vars, ResourceType.ENERGY);
                    var maxEnergyAttr = ModAttributes.MAX_ENERGY.get();
                    maxRes = maxEnergyAttr != null ? player.getAttributeValue(maxEnergyAttr) : 0.0;
                    break;
                case GRIT:
                    resourceTex = UI_G;
                    currentRes = resourceValue(vars, ResourceType.GRIT);
                    var maxGritAttr = ModAttributes.MAX_GRIT.get();
                    maxRes = maxGritAttr != null ? player.getAttributeValue(maxGritAttr) : 0.0;
                    break;
                case MANA:
                default:
                    break;
            }
            if (race.resourceType() != ResourceType.NONE) {
                renderSteppedBar(graphics, resourceTex, basePosX + 4, basePosY + 33, currentRes, maxRes, 3);
            }

            // Frame overlays: same 80x80 canvas, displayed at 40x40, same origin as BG
            graphics.blit(UI_FRAME, basePosX, basePosY, 0, 0, 40, 40, 40, 40);
            graphics.blit(UI_LVL,   basePosX, basePosY, 0, 0, 40, 40, 40, 40);
            graphics.blit(UI_RDY,   basePosX, basePosY, 0, 0, 40, 40, 40, 40);

            // Overlay Bars - config-driven position
            int barStartX = globalX + CreRacesConfig.HUD_BARS_X.get();
            int barStartY = globalY + CreRacesConfig.HUD_BARS_Y.get();
            renderOverlayBars(graphics, vars, race, barStartX, barStartY);

            // Ability Slots - config-driven position
            int slotX = globalX + CreRacesConfig.HUD_ABILITIES_X.get();
            int slotY = globalY + CreRacesConfig.HUD_ABILITIES_Y.get();

            boolean abilitiesVertical = CreRacesConfig.HUD_ABILITIES_VERTICAL.get();
            String labelOrientation = CreRacesConfig.HUD_SLOT_LABEL_SIDE.get();
            int verticalStep = switch (labelOrientation) {
                case "side", "left" -> 25;
                case "none"         -> 22;
                default             -> 30;
            };
            for (AbilitySlot slot : AbilitySlot.values()) {
                KeyMapping keyMapping = ModKeyMappings.forSlot(slot);
                if (keyMapping != null && !keyMapping.isUnbound()) {
                    renderAbilitySlot(graphics, vars, slot, slotX, slotY, labelOrientation);
                    if (abilitiesVertical) slotY += verticalStep;
                    else                   slotX += 25;
                }
            }
        });

        graphics.pose().popPose();
    }

    /** Draws one placeholder bar at a HUD-space position, so the HUD editor's bars zone isn't empty when no real bar has a nonzero value. */
    public static void renderExampleBar(@Nonnull GuiGraphics graphics, int x, int y) {
        var font = Minecraft.getInstance().font;

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(UI_FG_BG, x - 1, y - 11, 0, 0, 35, 7, 35, 7);
        renderSteppedBar(graphics, UI_G, x + 2, y - 9, 70, 100, 3);
        graphics.blit(UI_FG_FRAME, x - 1, y - 11, 0, 0, 35, 7, 35, 7);

        if (font != null) {
            graphics.drawString(font, "Example: 70", x + 37, y - 11, 0xAAAAAA, true);
        }
    }

    private static void renderOverlayBars(@Nonnull GuiGraphics graphics,
            @Nonnull IPlayerVariables vars,
            @Nonnull Race race, int x, int startY) {
        var font = Minecraft.getInstance().font;
        boolean growUp = CreRacesConfig.HUD_BARS_GROW_UP.get();
        int barY = startY;

        for (OverlayBar bar : race.overlayBars()) {
            barY = renderBar(graphics, font, vars, bar, x, barY, growUp);
        }

        for (Ability ability : AbilityRegistry.getAll()) {
            if (!ability.allowedRaces().isEmpty()
                    && ability.allowedRaces().stream().noneMatch(wanted -> RaceUtils.matchesRace(race.id(), wanted)))
                continue;
            for (OverlayBar bar : ability.overlayBars()) {
                barY = renderBar(graphics, font, vars, bar, x, barY, growUp);
            }
        }
    }

    private static int renderBar(@Nonnull GuiGraphics graphics, Font font,
            @Nonnull IPlayerVariables vars,
            @Nonnull OverlayBar bar, int x, int barY, boolean growUp) {
        LocalPlayer player = Minecraft.getInstance().player;
        double value = player != null ? bar.getValue(player, vars) : 0;
        if (value <= 0) return barY;

        // growUp=false: anchor is top of stack, bars go down.
        // growUp=true:  anchor is bottom of stack; drawY+4 places BG bottom exactly at barY.
        int drawY = growUp ? barY + 4 : barY;

        graphics.blit(UI_FG_BG, x - 1, drawY - 11, 0, 0, 35, 7, 35, 7);

        float r = ((bar.color() >> 16) & 0xFF) / 255f;
        float g = ((bar.color() >> 8) & 0xFF) / 255f;
        float b = (bar.color() & 0xFF) / 255f;
        float a = ((bar.color() >> 24) & 0xFF) / 255f;
        // Re-enable blend each bar: previous bar's frame blit teardown disables it
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(r, g, b, a);
        renderSteppedBar(graphics, UI_G, x + 2, drawY - 9, value, bar.max(), 3);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);

        graphics.blit(UI_FG_FRAME, x - 1, drawY - 11, 0, 0, 35, 7, 35, 7);

        if (font != null) {
            String valueStr = bar.kind() == OverlayBar.Kind.COOLDOWN && CreRacesConfig.BAR_SHOW_SECONDS.get()
                    ? Math.max(1, (int) value / 20) + "s"
                    : String.valueOf((int) value);
            String labelText = switch (CreRacesConfig.BAR_LABEL_MODE.get()) {
                case "name"   -> Component.translatable(bar.name()).getString();
                case "value"  -> valueStr;
                case "hidden" -> null;
                default       -> Component.translatable(bar.name()).getString() + ": " + valueStr;
            };
            if (labelText != null) {
                graphics.drawString(font, labelText, x + 37, drawY - 11, 0xAAAAAA, true);
            }
        }

        return growUp ? barY - 9 : barY + 9;
    }

    private static void renderSteppedBar(@Nonnull GuiGraphics graphics, ResourceLocation texture, int x, int y,
            double current, double max, int frameHeight) {
        if (max <= 0)
            return;
        int step = (int) (Math.max(0, max - current) * 30 / max);
        step = Math.min(30, step);
        graphics.blit(texture, x, y, 0, step * frameHeight, 30, frameHeight, 30, 31 * frameHeight);
    }

    private static void renderAbilitySlot(@Nonnull GuiGraphics graphics,
            @Nonnull IPlayerVariables vars,
            @Nonnull AbilitySlot slot, int x, int y, String labelOrientation) {
        ResourceLocation abilityId = vars.getAbilityInSlot(slot);

        // Draw Slot Background
        graphics.fill(x - 1, y - 1, x + 19, y + 19, 0x44000000);

        if (abilityId != null && !abilityId.toString().equals("creraces:none")) {
            Ability ability = AbilityRegistry.get(abilityId);
            if (ability != null) {                AbilityIconRenderer.render(graphics, ability.icon(), x + 1, y + 1, 16);

                // Push Z so overlays render above 3D block icons
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);

                // Draw Cooldown
                int cooldown = vars.getCooldown(abilityId);
                if (cooldown > 0) {
                    // Clamp percent between 0 and 1 regardless of cooldown definition
                    float cooldownPercent = ability.cooldown() > 0
                            ? Math.min(1f, (float) cooldown / (float) ability.cooldown())
                            : 1f;
                    graphics.fill(x + 1, y + 1 + (int) (16 * (1 - cooldownPercent)), x + 17, y + 17, 0x80000000);
                    String cooldownText = Objects.requireNonNull(String.valueOf(Math.max(1, cooldown / 20)));
                    var font = Minecraft.getInstance().font;
                    if (font != null) {
                        graphics.drawCenteredString(font, cooldownText, x + 9, y + 5, 0xFFFFFF);
                    }
                }

                int border = stateBorder(vars, ability, abilityId, slot);
                if (border != NO_BORDER) {
                    drawBorder(graphics, x - 1, y - 1, 20, 20, border);
                }

                graphics.pose().popPose();

                // Draw Level Overlay
                int level = vars.getAbilityLevel(abilityId);
                if (level > 0) {
                    AbilityIconRenderer.renderLevel(graphics, level, x + 1, y + 1, 16);
                }
            }
        }

        // Draw Keybind Label
        var font = Minecraft.getInstance().font;
        if (font != null && !labelOrientation.equals("none")) {
            var label = Component.translatable("gui.creraces.hud.slot." + slot.name().toLowerCase());
            switch (labelOrientation) {
                case "side" -> graphics.drawString(font, label, x + 21, y + 6, 0xAAAAAA, false);
                case "top"  -> graphics.drawCenteredString(font, label, x + 9, y - 10, 0xAAAAAA);
                case "left" -> graphics.drawString(font, label, x - font.width(label) - 3, y + 6, 0xAAAAAA, false);
                default     -> graphics.drawCenteredString(font, label, x + 9, y + 20, 0xAAAAAA);
            }
        }
    }

    private static void drawBorder(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + 1, color);
        graphics.fill(x, y + height - 1, x + width, y + height, color);
        graphics.fill(x, y + 1, x + 1, y + height - 1, color);
        graphics.fill(x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    /**
     * An innate is always on, so always gray. A passive is green while its condition holds and gray
     * otherwise. Anything else is red when the player can't afford it and green while toggled on.
     */
    private static int stateBorder(IPlayerVariables vars, Ability ability, ResourceLocation abilityId,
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

        ResourceLocation raceId = vars.getRace();
        Race race = RaceRegistry.get(raceId);
        if (race == null)
            return true;

        if (race.resourceType() == ResourceType.NONE) {
            return true;
        }
        double currentRes = resourceValue(vars, race.resourceType());
        return currentRes >= ability.cost();
    }

}
