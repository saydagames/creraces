package mc.sayda.creraces.util;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.item.UmbrellaItem;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Making doorways, checking for rain, and picking entities. */
public class WorldUtils {
    /** Margin around hitboxes for ProjectileUtil.getEntityHitResult. */
    public static final float LOOK_MARGIN = 0.3f;

    /** Cached, see {@link #downfall}. */
    private static final Map<Biome, Float> DOWNFALL = Collections.synchronizedMap(new WeakHashMap<>());

    /** From 0 to 1. Biome only has it as a private field, so read it from the network codec. */
    public static float downfall(Level level, Biome biome) {
        return DOWNFALL.computeIfAbsent(biome, unread -> Biome.NETWORK_CODEC
                .encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), unread)
                .result()
                .filter(JsonElement::isJsonObject)
                .map(json -> (float) GsonHelper.getAsDouble(json.getAsJsonObject(), "downfall", 0))
                .orElse(0.0f));
    }

    /**
     * Breaks a {@code width} by {@code height} doorway around the panel at {@code origin}, going
     * {@code depth} blocks into the wall, and then the panel.
     */
    @SuppressWarnings("null")
    public static void removeDoor(LevelAccessor world, @Nonnull BlockPos origin, @Nonnull Direction panelFacing,
            int width, int height, int depth) {
        int halfW = width / 2;
        int halfH = height / 2;
        Direction intoWall = panelFacing.getOpposite();

        for (int d = 0; d < depth; d++) {
            BlockPos layerOrigin = origin.relative(intoWall, d);
            for (int w = -halfW; w <= halfW; w++) {
                for (int h = -halfH; h <= halfH; h++) {
                    // On floors and ceilings the height is along Z
                    BlockPos pos;
                    Direction.Axis axis = panelFacing.getAxis();
                    if (axis == Direction.Axis.X) {
                        pos = layerOrigin.offset(0, h, w);
                    } else if (axis == Direction.Axis.Z) {
                        pos = layerOrigin.offset(w, h, 0);
                    } else {
                        pos = layerOrigin.offset(w, 0, h);
                    }
                    if (!pos.equals(origin) && !world.getBlockState(pos).isAir()) {
                        world.destroyBlock(pos, false);
                    }
                }
            }
        }
        world.destroyBlock(origin, false);
    }

    /** Mini blocks above the entity also count as a roof. */
    @SuppressWarnings("null")
    public static boolean isExposedToRain(LivingEntity entity) {
        Level level = entity.level();
        BlockPos pos = entity.blockPosition();

        // Umbrellas also protect from rain
        if (!level.isRainingAt(pos) || UmbrellaItem.shelters(entity)) {
            return false;
        }

        // Look for a filled slot up to 16 blocks above
        for (int dy = 0; dy <= 16; dy++) {
            BlockPos overheadPos = pos.above(dy);
            BlockState state = level.getBlockState(overheadPos);

            if (state.is(ModBlocks.MINI_BLOCK.get())) {
                if (level.getBlockEntity(overheadPos) instanceof MiniBlockEntity mini) {
                    int playerSlotY = -1;
                    if (dy == 0) {
                        double yOffset = entity.getY() - pos.getY();
                        playerSlotY = (int) (yOffset * 4);
                    }

                    int sx = (int) (((entity.getX() - overheadPos.getX()) % 1.0 + 1.0) % 1.0 * 4);
                    int sz = (int) (((entity.getZ() - overheadPos.getZ()) % 1.0 + 1.0) % 1.0 * 4);
                    sx = Math.max(0, Math.min(3, sx));
                    sz = Math.max(0, Math.min(3, sz));

                    for (int sy = playerSlotY + 1; sy < 4; sy++) {
                        if (!mini.getSlot(sx, sy, sz).isAir()) {
                            return false;
                        }
                    }
                }
            } else if (dy > 0 && state.isSolidRender()) {
                // Normally already checked by isRainingAt
                return false;
            }
        }

        return true;
    }
}
