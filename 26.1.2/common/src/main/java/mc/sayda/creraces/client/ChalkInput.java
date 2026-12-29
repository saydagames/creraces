package mc.sayda.creraces.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.client.render.ChalkStrokeRenderer;
import mc.sayda.creraces.entity.ChalkStrokeEntity;
import mc.sayda.creraces.item.ChalkItem;
import mc.sayda.creraces.item.EraserItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.ChalkActionPacket;
import mc.sayda.creraces.network.ChalkStrokePacket;
import mc.sayda.creraces.spellcraft.ChalkDrawing;
import mc.sayda.creraces.spellcraft.Spell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Mouse input for chalk drawings. Right-click with chalk draws, left-click with chalk or an eraser
 * rubs out. Candles are placed on lines with a right-click and lit with flint and steel or a fire
 * charge.
 */
public final class ChalkInput {
    // Ticks between erasing while the button is held
    private static final int ERASE_INTERVAL = 3;
    private static final double MIN_SPACING = 0.08;

    // Relative to the first point, which stays precise far from the origin
    private static final List<Spell.Point> LINE = new ArrayList<>();
    private static boolean drawing;
    private static int floor;
    private static double startX;
    private static double startZ;
    // Set when a click was used up, until the button is released. Otherwise it would start a line or use the item
    private static boolean claimed;
    // Same for the left button, or it would break the floor
    private static boolean attackClaimed;

    private ChalkInput() {
    }

    /** Called on right-click, before the item is used. Returns true if the click was used for a drawing. */
    public static boolean onUse(Minecraft minecraft) {
        if (drawing || claimed) {
            return true;
        }
        LocalPlayer player = minecraft.player;
        BlockHitResult hit = floorUnderCrosshair(minecraft);
        if (player == null || hit == null || minecraft.screen != null) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        boolean chalk = held.getItem() instanceof ChalkItem;
        ChalkDrawing.Action action = actionFor(minecraft, held, hit);
        if (chalk && ChalkGuide.wantsPin()) {
            ChalkGuide.pin(player, hit);
            claimed = true;
        } else if (chalk && player.isShiftKeyDown()) {
            send(ChalkDrawing.Action.ERASE, hit);
            claimed = true;
        } else if (action != null) {
            send(action, hit);
            claimed = true;
        }
        // Drawing itself happens in tick
        return chalk || claimed;
    }

    /** Left-click takes candles off and rubs out lines. */
    public static boolean onAttack(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        BlockHitResult hit = floorUnderCrosshair(minecraft);
        if (player == null || hit == null || minecraft.screen != null) {
            return false;
        }
        Item held = player.getMainHandItem().getItem();
        boolean chalk = held instanceof ChalkItem || held instanceof EraserItem;
        if (!chalk && !candleNear(minecraft, hit)) {
            return false;
        }
        send(ChalkDrawing.Action.ERASE, hit);
        player.swing(InteractionHand.MAIN_HAND);
        attackClaimed = true;
        return true;
    }

    public static boolean holdsAttack() {
        return attackClaimed;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        boolean useDown = player != null && minecraft.screen == null && minecraft.options.keyUse.isDown();
        if (!useDown) {
            claimed = false;
        }
        if (!minecraft.options.keyAttack.isDown()) {
            attackClaimed = false;
        }
        if (player == null) {
            drawing = false;
            return;
        }
        // Keep erasing while the button is held
        if (attackClaimed && minecraft.screen == null && player.getMainHandItem().getItem() instanceof EraserItem
                && player.tickCount % ERASE_INTERVAL == 0) {
            BlockHitResult erasing = floorUnderCrosshair(minecraft);
            if (erasing != null) {
                send(ChalkDrawing.Action.ERASE, erasing);
            }
        }
        boolean chalk = player.getMainHandItem().getItem() instanceof ChalkItem;
        BlockHitResult hit = floorUnderCrosshair(minecraft);
        boolean drawHeld = useDown && chalk && !claimed;
        if (!drawing && drawHeld && hit != null) {
            drawing = true;
            floor = hit.getBlockPos().getY() + 1;
            startX = hit.getLocation().x;
            startZ = hit.getLocation().z;
            LINE.clear();
            sample(minecraft);
        } else if (drawing && !drawHeld) {
            drawing = false;
            if (LINE.size() >= 2) {
                BoundaryHandler.sendChalkStroke(new ChalkStrokePacket(startX, floor, startZ, List.copyOf(LINE),
                        ChalkGuide.pinnedSpell()));
            }
            LINE.clear();
        }
    }

    /** Samples the crosshair every frame to keep fast strokes smooth, and draws the line so far. */
    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!drawing || minecraft.level == null) {
            return;
        }
        sample(minecraft);
        if (LINE.size() < 2) {
            return;
        }
        Vec3 eye = camera.pos;
        int light = LevelRenderer.getLightCoords(minecraft.level, BlockPos.containing(startX, floor, startZ));
        int color = minecraft.player == null
                ? ChalkStrokeEntity.WHITE : ChalkItem.lineColor(minecraft.player.getMainHandItem());
        poseStack.pushPose();
        poseStack.translate(startX - eye.x, floor - eye.y, startZ - eye.z);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(ChalkStrokeRenderer.TEXTURE),
                (pose, consumer) -> ChalkStrokeRenderer.drawLine(pose, consumer, LINE, 0, light, color));
        poseStack.popPose();
    }

    /** Null if it isn't on a solid block's top. */
    @Nullable
    static BlockHitResult floorUnderCrosshair(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null || minecraft.player.isSpectator()
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK || hit.getDirection() != Direction.UP) {
            return null;
        }
        BlockPos pos = hit.getBlockPos();
        return minecraft.level.getBlockState(pos).isFaceSturdy(minecraft.level, pos, Direction.UP) ? hit : null;
    }

    /**
     * What a right-click does to a drawing here. Lit candles count too, or flint and steel would
     * set the floor on fire.
     */
    @Nullable
    private static ChalkDrawing.Action actionFor(Minecraft minecraft, ItemStack held, BlockHitResult hit) {
        if (ChalkStrokeEntity.candleBlockOf(held) != null) {
            return linesNear(minecraft, hit).isEmpty() ? null : ChalkDrawing.Action.CANDLE;
        }
        if (held.is(Items.FLINT_AND_STEEL) || held.is(Items.FIRE_CHARGE)) {
            return candleNear(minecraft, hit) ? ChalkDrawing.Action.LIGHT : null;
        }
        return null;
    }

    private static List<ChalkStrokeEntity> linesNear(Minecraft minecraft, BlockHitResult hit) {
        if (minecraft.level == null) {
            return List.of();
        }
        Vec3 at = hit.getLocation();
        double top = hit.getBlockPos().getY() + 1;
        AABB search = new AABB(at, at).inflate(ChalkItem.MAX_SPAN, 0.2, ChalkItem.MAX_SPAN);
        return minecraft.level.getEntitiesOfClass(ChalkStrokeEntity.class, search,
                line -> Math.abs(line.getY() - top) < 0.01 && line.passesNear(at.x, at.z, ChalkDrawing.TOUCH_REACH));
    }

    private static boolean candleNear(Minecraft minecraft, BlockHitResult hit) {
        Vec3 at = hit.getLocation();
        for (ChalkStrokeEntity line : linesNear(minecraft, hit)) {
            for (ChalkStrokeEntity.LineCandle standing : line.candles()) {
                double distance = Math.hypot(line.getX() + standing.at().x() - at.x,
                        line.getZ() + standing.at().y() - at.z);
                if (distance <= ChalkDrawing.TOUCH_REACH) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void send(ChalkDrawing.Action action, BlockHitResult hit) {
        Vec3 at = hit.getLocation();
        BoundaryHandler.sendChalkAction(new ChalkActionPacket(action, at.x, hit.getBlockPos().getY() + 1, at.z));
    }

    private static void sample(Minecraft minecraft) {
        BlockHitResult hit = floorUnderCrosshair(minecraft);
        if (hit == null || hit.getBlockPos().getY() + 1 != floor || LINE.size() >= ChalkStrokeEntity.MAX_POINTS) {
            return;
        }
        Spell.Point point = new Spell.Point((float) (hit.getLocation().x - startX),
                (float) (hit.getLocation().z - startZ));
        if (!LINE.isEmpty()) {
            Spell.Point start = LINE.get(0);
            Spell.Point last = LINE.get(LINE.size() - 1);
            if (Math.hypot(point.x() - last.x(), point.y() - last.y()) < MIN_SPACING
                    || Math.hypot(point.x() - start.x(), point.y() - start.y()) > ChalkItem.MAX_SPAN) {
                return;
            }
        }
        LINE.add(point);
    }
}
