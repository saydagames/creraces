package mc.sayda.creraces.client.screen;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.ability.Ability;
import mc.sayda.creraces.ability.AbilityRegistry;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.client.AbilityIconRenderer;
import mc.sayda.creraces.client.ModKeyMappings;
import mc.sayda.creraces.mixin.GuiGraphicsExtractorAccessor;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.EquipAbilityPacket;
import mc.sayda.creraces.util.RemoteDocConfig;
import mc.sayda.creraces.util.RemoteDocFetcher;
import mc.sayda.creraces.util.WikiUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

import javax.annotation.Nullable;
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

    private Identifier hoveredAbility = null;

    public static void open() {
        Minecraft.getInstance().setScreen(new SkillWheelScreen());
    }

    public SkillWheelScreen() {
        super(Component.translatable("screen.creraces.skill_wheel"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int centerX = this.width / 2;
        this.hoveredAbility = null;

        DataUtils.getVariables(Minecraft.getInstance().player).ifPresent(vars -> {
            Set<Identifier> unlocked = vars.getUnlockedAbilities();
            if (unlocked.isEmpty()) {
                graphics.centeredText(this.font, Component.translatable("screen.creraces.no_abilities"), centerX,
                        this.height / 2, 0xFFFFFFFF);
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

            List<Identifier> abilities = new ArrayList<>(unlocked);
            double angleStep = 2 * Math.PI / abilities.size();
            for (int i = 0; i < abilities.size(); i++) {
                Identifier id = abilities.get(i);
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

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void renderAbility(GuiGraphicsExtractor graphics, IPlayerVariables vars, Identifier id, Ability ability,
            int x, int y, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX < x + ITEM_SIZE && mouseY >= y && mouseY < y + ITEM_SIZE;
        if (hovered) {
            this.hoveredAbility = id;
            graphics.fill(x - 2, y - 2, x + ITEM_SIZE + 2, y + ITEM_SIZE + 2, 0x80FFFFFF);
            graphics.setComponentTooltipForNextFrame(this.font, abilityTooltip(id, ability), mouseX, mouseY);
        }

        // One label per slot it is equipped in
        int labelY = y;
        for (AbilitySlot slot : AbilitySlot.values()) {
            if (id.equals(vars.getAbilityInSlot(slot))) {
                graphics.centeredText(this.font, keyFor(slot).getTranslatedKeyMessage().getString(),
                        x + ITEM_SIZE + 10, labelY, slotColor(slot));
                labelY += 10;
            }
        }

        AbilityIconRenderer.render(graphics, ability.icon(), x, y, ITEM_SIZE);
        AbilityIconRenderer.renderCooldown(graphics, x, y, ITEM_SIZE, vars.getCooldown(id), ability.cooldown());
    }

    private static List<Component> abilityTooltip(Identifier id, Ability ability) {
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
    private int renderLines(GuiGraphicsExtractor graphics, Component hint, int centerX, int y) {
        return renderLines(graphics, this.font.split(hint, this.width - 20), centerX, y);
    }

    private int renderLines(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int centerX, int y) {
        for (FormattedCharSequence line : lines) {
            graphics.centeredText(this.font, line, centerX, y, 0xFFFFFFFF);
            y += LINE_HEIGHT;
        }
        return y;
    }

    /** Drawn as thin quads, since filled GUI pixels look jagged. */
    private static void renderHoop(GuiGraphicsExtractor graphics, int centerX, int centerY) {
        Matrix3x2f pose = new Matrix3x2f(graphics.pose());
        int reach = (int) Math.ceil(WHEEL_RADIUS + HOOP_HALF_WIDTH);
        ScreenRectangle bounds = new ScreenRectangle(centerX - reach, centerY - reach, reach * 2, reach * 2)
                .transformMaxBounds(pose);
        ((GuiGraphicsExtractorAccessor) graphics).creraces$guiRenderState()
                .addGuiElement(new Hoop(pose, centerX, centerY, bounds));
    }

    /** Uses the same pipeline as a fill. */
    private record Hoop(Matrix3x2fc pose, int centerX, int centerY, ScreenRectangle bounds)
            implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer buffer) {
            float inner = WHEEL_RADIUS - HOOP_HALF_WIDTH;
            float outer = WHEEL_RADIUS + HOOP_HALF_WIDTH;
            for (int i = 0; i < HOOP_SEGMENTS; i++) {
                double angle = 2 * Math.PI * i / HOOP_SEGMENTS;
                double nextAngle = 2 * Math.PI * (i + 1) / HOOP_SEGMENTS;
                float cos = (float) Math.cos(angle);
                float sin = (float) Math.sin(angle);
                float nextCos = (float) Math.cos(nextAngle);
                float nextSin = (float) Math.sin(nextAngle);
                // Same order as a fill, or it is culled
                buffer.addVertexWith2DPose(pose, cos * outer + centerX, sin * outer + centerY).setColor(HOOP_COLOR);
                buffer.addVertexWith2DPose(pose, cos * inner + centerX, sin * inner + centerY).setColor(HOOP_COLOR);
                buffer.addVertexWith2DPose(pose, nextCos * inner + centerX, nextSin * inner + centerY)
                        .setColor(HOOP_COLOR);
                buffer.addVertexWith2DPose(pose, nextCos * outer + centerX, nextSin * outer + centerY)
                        .setColor(HOOP_COLOR);
            }
        }

        @Override
        public RenderPipeline pipeline() {
            return RenderPipelines.GUI;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Nullable
        @Override
        public ScreenRectangle scissorArea() {
            return null;
        }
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
            case A1 -> 0xFF55FF55; // green
            case A2 -> 0xFFFF5555; // red
            case A3 -> 0xFFFFFF55; // yellow
            case A4 -> 0xFF5555FF; // blue
            case A5 -> 0xFFFFAA00; // orange
        };
    }

    @Override
    @SuppressWarnings("null")
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && this.hoveredAbility != null
                && AbilityRegistry.getRemoteDoc(this.hoveredAbility) != null) {
            Ability ability = AbilityRegistry.get(this.hoveredAbility);
            if (ability != null) {
                ConfirmLinkScreen.confirmLinkNow(this, WikiUtils.getAbilityUrl(ability.name()), true);
                return true;
            }
        }
        // For mouse buttons used as ability keys. After the wiki link, which uses the left button
        if (bindHovered(key -> key.matchesMouse(event))) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (bindHovered(key -> key.matches(event))) {
            return true;
        }
        return super.keyPressed(event);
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
