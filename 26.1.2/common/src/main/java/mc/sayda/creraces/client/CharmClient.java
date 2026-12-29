package mc.sayda.creraces.client;

import mc.sayda.creraces.effect.CharmedEffect;
import mc.sayda.creraces.mixin.ClientInputAccessor;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Charmed for the local player, whose view and movement the client controls. */
public final class CharmClient {
    /** A white edge glow, tinted pink. */
    private static final Identifier OUTLINE = Identifier.fromNamespaceAndPath("creraces",
            "textures/misc/charmed_outline.png");
    private static final float OUTLINE_RED = 0xFF / 255.0F;
    private static final float OUTLINE_GREEN = 0x69 / 255.0F;
    private static final float OUTLINE_BLUE = 0xB4 / 255.0F;
    private static final float OUTLINE_FADE_PER_TICK = 0.1F;

    @Nullable
    private static Entity cachedSource;
    private static float outlineStrength;
    private static int lastOutlineTick = -1;

    private CharmClient() {
    }

    public static void clear() {
        cachedSource = null;
    }

    /** Turns the view to the source. False if the player isn't charmed or the source isn't loaded. */
    public static boolean aimView(LocalPlayer player) {
        Entity source = findSource(player);
        if (source == null) {
            return false;
        }
        float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 offset = source.getEyePosition(partialTick).subtract(player.getEyePosition(partialTick));
        float wantedYaw = (float) Math.toDegrees(Math.atan2(offset.z, offset.x)) - 90.0F;
        float pitch = (float) -Math.toDegrees(Math.atan2(offset.y, offset.horizontalDistance()));

        // Yaw is never wrapped for players, so turn the short way from here
        float yaw = player.getYRot() + Mth.wrapDegrees(wantedYaw - player.getYRot());
        player.setYRot(yaw);
        player.setXRot(pitch);
        player.yRotO = yaw;
        player.xRotO = pitch;
        return true;
    }

    /** Only lets the player walk forward, towards the source. */
    public static void restrictMovement(LocalPlayer player, ClientInput input) {
        Entity source = findSource(player);
        if (source == null) {
            return;
        }
        float forward = Math.max(0.0F, input.getMoveVector().y);
        ((ClientInputAccessor) input).creraces$setMoveVector(new Vec2(0.0F, forward));
        if (player.getAbilities().flying) {
            boolean sourceIsAbove = source.getY() > player.getY();
            Input keys = input.keyPresses;
            input.keyPresses = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(),
                    keys.jump() && sourceIsAbove, keys.shift() && !sourceIsAbove, keys.sprint());
        }
    }

    /** A pulsing pink glow around the screen. */
    public static void renderOutline(GuiGraphicsExtractor graphics, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            outlineStrength = 0.0F;
            return;
        }
        if (player.tickCount != lastOutlineTick) {
            lastOutlineTick = player.tickCount;
            float target = CharmedEffect.isCharmed(player) ? 1.0F : 0.0F;
            outlineStrength = Mth.approach(outlineStrength, target, OUTLINE_FADE_PER_TICK);
        }

        float pulse = 0.75F + 0.25F * Mth.sin((player.tickCount + partialTick) * 0.12F);
        // Follows the Screen Effects slider, like nausea
        float alpha = outlineStrength * pulse * minecraft.options.screenEffectScale().get().floatValue();
        if (alpha <= 0.0F) {
            return;
        }

        // Same as vanilla's powder snow outline
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        graphics.blit(RenderPipelines.GUI_TEXTURED, OUTLINE, 0, 0, 0.0F, 0.0F, width, height, width, height,
                ARGB.colorFromFloat(alpha, OUTLINE_RED, OUTLINE_GREEN, OUTLINE_BLUE));
    }

    @Nullable
    private static Entity findSource(LocalPlayer player) {
        if (!CharmedEffect.isCharmed(player) || !(player instanceof IPersistentDataAccessor accessor)) {
            cachedSource = null;
            return null;
        }
        String uuid = accessor.creraces$getPersistentData().getStringOr(CharmedEffect.CHARM_SOURCE_KEY, "");
        if (cachedSource == null || cachedSource.isRemoved() || !cachedSource.getStringUUID().equals(uuid)) {
            cachedSource = null;
            for (Entity entity : ((ClientLevel) player.level()).entitiesForRendering()) {
                if (entity != player && entity.getStringUUID().equals(uuid)) {
                    cachedSource = entity;
                    break;
                }
            }
        }
        return cachedSource;
    }
}
