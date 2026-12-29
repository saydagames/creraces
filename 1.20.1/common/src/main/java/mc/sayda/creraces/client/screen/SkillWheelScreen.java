package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.AbilityIconRenderer;
import mc.sayda.creraces.client.ModKeyMappings;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.EquipAbilityPacket;
import mc.sayda.creraces.util.RemoteDocConfig;
import mc.sayda.creraces.util.RemoteDocFetcher;
import mc.sayda.creraces.util.WikiUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The player's abilities in a ring. Pressing an ability key over one equips it, and a left click
 * opens its wiki page.
 */
public class SkillWheelScreen extends Screen {
    private static final int WHEEL_RADIUS = 80;
    private static final int ITEM_SIZE = 24;
    // The faint ring behind the icons
    private static final float HOOP_HALF_WIDTH = ITEM_SIZE / 2f + 2;
    private static final int HOOP_COLOR = 0x30000000;
    private static final int HOOP_SEGMENTS = 128;
    private static final int LINE_HEIGHT = 12;
    private static final int EDGE_MARGIN = 10;
    // Without the line spacing
    private static final int TEXT_HEIGHT = 8;

    private ResourceLocation hoveredAbility = null;

    public static void open() {
        Minecraft.getInstance().setScreen(new SkillWheelScreen());
    }

    public SkillWheelScreen() {
        super(Component.translatable("screen.creraces.skill_wheel"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);

        int centerX = this.width / 2;
        this.hoveredAbility = null;

        DataUtils.getVariables(Minecraft.getInstance().player).ifPresent(vars -> {
            Set<ResourceLocation> unlocked = vars.getUnlockedAbilities();
            if (unlocked.isEmpty()) {
                graphics.drawCenteredString(this.font, Component.translatable("screen.creraces.no_abilities"), centerX,
                        this.height / 2, 0xFFFFFF);
                return;
            }

            // Hints go above and below, with the wheel centred in between
            int topEnd = renderLines(graphics, Component.translatable("screen.creraces.skill_wheel.bind_hint"),
                    centerX, EDGE_MARGIN);
            topEnd = renderLines(graphics, boundKeys(), centerX, topEnd);
            List<FormattedCharSequence> keysHint = this.font.split(
                    Component.translatable("screen.creraces.skill_wheel.keys_hint").withStyle(ChatFormatting.GRAY),
                    this.width - 20);
            int bottomStart = this.height - EDGE_MARGIN - TEXT_HEIGHT - (keysHint.size() - 1) * LINE_HEIGHT;
            renderLines(graphics, keysHint, centerX, bottomStart);
            int centerY = (topEnd + bottomStart) / 2;

            renderHoop(graphics, centerX, centerY);

            List<ResourceLocation> abilities = new ArrayList<>(unlocked);
            double angleStep = 2 * Math.PI / abilities.size();
            for (int i = 0; i < abilities.size(); i++) {
                ResourceLocation id = abilities.get(i);
                Ability ability = AbilityRegistry.get(id);
                if (ability == null) {
                    continue;
                }

                double angle = i * angleStep - Math.PI / 2; // from the top
                int x = centerX + (int) (WHEEL_RADIUS * Math.cos(angle)) - ITEM_SIZE / 2;
                int y = centerY + (int) (WHEEL_RADIUS * Math.sin(angle)) - ITEM_SIZE / 2;
                renderAbility(graphics, vars, id, ability, x, y, mouseX, mouseY);
            }
        });

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderAbility(GuiGraphics graphics, IPlayerVariables vars, ResourceLocation id, Ability ability,
            int x, int y, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + ITEM_SIZE && mouseY >= y && mouseY < y + ITEM_SIZE;
        if (hovered) {
            this.hoveredAbility = id;
            graphics.fill(x - 2, y - 2, x + ITEM_SIZE + 2, y + ITEM_SIZE + 2, 0x80FFFFFF);
            graphics.renderComponentTooltip(this.font, abilityTooltip(id, ability), mouseX, mouseY);
        }

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

        // One label per slot it is equipped in
        int labelY = y;
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (id.equals(vars.getAbilityInSlot(slot))) {
                graphics.drawCenteredString(this.font, keyFor(slot).getTranslatedKeyMessage().getString(),
                        x + ITEM_SIZE + 10, labelY, slotColor(slot));
                labelY += 10;
            }
        }

        AbilityIconRenderer.render(graphics, ability.icon(), x, y, ITEM_SIZE);
        AbilityIconRenderer.renderCooldown(graphics, x, y, ITEM_SIZE, vars.getCooldown(id), ability.cooldown());
    }

    private static List<Component> abilityTooltip(ResourceLocation id, Ability ability) {
        RemoteDocConfig config = AbilityRegistry.getRemoteDoc(id);
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(ability.name());
        tooltip.add(RemoteDocFetcher.getRemoteDescription(id, config, ability.description()));
        if (config != null) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.translatable("screen.creraces.click_for_wiki")
                    .withStyle(ChatFormatting.BLUE, ChatFormatting.ITALIC));
        }
        return tooltip;
    }

    /** Returns the y below the text. Long key names wrap. */
    private int renderLines(GuiGraphics graphics, Component hint, int centerX, int y) {
        return renderLines(graphics, this.font.split(hint, this.width - 20), centerX, y);
    }

    private int renderLines(GuiGraphics graphics, List<FormattedCharSequence> lines, int centerX, int y) {
        for (FormattedCharSequence line : lines) {
            graphics.drawCenteredString(this.font, line, centerX, y, 0xFFFFFF);
            y += LINE_HEIGHT;
        }
        return y;
    }

    /** Drawn as thin quads, since filled GUI pixels look jagged. */
    private static void renderHoop(GuiGraphics graphics, int centerX, int centerY) {
        Matrix4f matrix = graphics.pose().last().pose();
        VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
        float inner = WHEEL_RADIUS - HOOP_HALF_WIDTH;
        float outer = WHEEL_RADIUS + HOOP_HALF_WIDTH;
        float alpha = (HOOP_COLOR >>> 24) / 255f;
        float red = (HOOP_COLOR >> 16 & 0xFF) / 255f;
        float green = (HOOP_COLOR >> 8 & 0xFF) / 255f;
        float blue = (HOOP_COLOR & 0xFF) / 255f;
        for (int i = 0; i < HOOP_SEGMENTS; i++) {
            double angle = 2 * Math.PI * i / HOOP_SEGMENTS;
            double nextAngle = 2 * Math.PI * (i + 1) / HOOP_SEGMENTS;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            float nextCos = (float) Math.cos(nextAngle);
            float nextSin = (float) Math.sin(nextAngle);
            // Same order as GuiGraphics.fill, or it is culled
            buffer.vertex(matrix, cos * outer + centerX, sin * outer + centerY, 0)
                    .color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, cos * inner + centerX, sin * inner + centerY, 0)
                    .color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, nextCos * inner + centerX, nextSin * inner + centerY, 0)
                    .color(red, green, blue, alpha).endVertex();
            buffer.vertex(matrix, nextCos * outer + centerX, nextSin * outer + centerY, 0)
                    .color(red, green, blue, alpha).endVertex();
        }
        graphics.flush();
    }

    private static Component boundKeys() {
        MutableComponent keys = Component.empty();
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (slot.ordinal() > 0) {
                keys.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
            }
            keys.append(keyFor(slot).getTranslatedKeyMessage().copy()
                    .withStyle(style -> style.withColor(slotColor(slot))));
        }
        return keys;
    }

    private static KeyMapping keyFor(AbilitySlot slot) {
        return switch (slot) {
            case A1 -> ModKeyMappings.ABILITY_A1;
            case A2 -> ModKeyMappings.ABILITY_A2;
            case A3 -> ModKeyMappings.ABILITY_A3;
            case A4 -> ModKeyMappings.ABILITY_A4;
            case A5 -> ModKeyMappings.ABILITY_A5;
        };
    }

    private static int slotColor(AbilitySlot slot) {
        return switch (slot) {
            case A1 -> 0x55FF55; // green
            case A2 -> 0xFF5555; // red
            case A3 -> 0xFFFF55; // yellow
            case A4 -> 0x5555FF; // blue
            case A5 -> 0xFFAA00; // orange
        };
    }

    @Override
    @SuppressWarnings("null")
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && this.hoveredAbility != null
                && AbilityRegistry.getRemoteDoc(this.hoveredAbility) != null) {
            Ability ability = AbilityRegistry.get(this.hoveredAbility);
            if (ability != null) {
                ConfirmLinkScreen.confirmLinkNow(WikiUtils.getAbilityUrl(ability.name()), this, true);
                return true;
            }
        }
        // For mouse buttons used as ability keys. After the wiki link, which uses the left button
        if (bindHovered(key -> key.matchesMouse(button))) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindHovered(key -> key.matches(keyCode, scanCode))) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Equips the hovered ability in the slot of the pressed key. */
    private boolean bindHovered(Predicate<KeyMapping> pressed) {
        if (this.hoveredAbility == null) {
            return false;
        }
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (pressed.test(keyFor(slot))) {
                BoundaryHandler.sendEquipAbility(new EquipAbilityPacket(slot, this.hoveredAbility));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
