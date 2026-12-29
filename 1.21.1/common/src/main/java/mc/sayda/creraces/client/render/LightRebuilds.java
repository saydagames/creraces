package mc.sayda.creraces.client.render;

import mc.sayda.creraces.block.entity.SlotHolderEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Spreads light-only rebuilds over several frames, since a torch in a mini build changes every
 * holder around it. The nearest ones go first. Changed blocks are still drawn right away. Render
 * thread only.
 */
public final class LightRebuilds {
    // Per frame, in nanoseconds
    private static final long REBUILD_TIME = 2_000_000L;
    // Holders with old light and how to rebuild them
    private static final Map<SlotHolderEntity, Runnable> WAITING = new HashMap<>();

    private LightRebuilds() {
    }

    public static void waitFor(SlotHolderEntity holder, Runnable rebuild) {
        WAITING.put(holder, rebuild);
    }

    /** Rebuilds the nearest waiting holders, at least one per frame. */
    public static void frameStarted(Vec3 camera) {
        if (WAITING.isEmpty()) {
            return;
        }
        List<SlotHolderEntity> nearest = new ArrayList<>(WAITING.keySet());
        nearest.sort(Comparator.comparingDouble(holder -> holder.getBlockPos().distToCenterSqr(camera)));
        long until = System.nanoTime() + REBUILD_TIME;
        for (SlotHolderEntity holder : nearest) {
            if (!holder.isRemoved()) {
                WAITING.get(holder).run();
            }
            if (System.nanoTime() >= until) {
                break;
            }
        }
        // The rest is added again when drawn
        WAITING.clear();
    }

    /** Called when leaving a world. */
    public static void clear() {
        WAITING.clear();
    }
}
