package mc.sayda.creraces.block.scaled;

import net.minecraft.world.entity.Entity;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleTypes;

/** Everything that calls Pehkui. Only use it when SlotView.PEHKUI is true. */
public final class PehkuiSlots {
    private PehkuiSlots() {
    }

    static void resize(Entity entity, float scale) {
        ScaleData data = ScaleTypes.BASE.getScaleData(entity);
        // The target too, or it would change size over a few ticks
        data.setScale(scale);
        data.setTargetScale(scale);
    }

    /** As a factor of the normal width. */
    public static float drawnWidth(Entity entity) {
        return ScaleTypes.MODEL_WIDTH.getScaleData(entity).getScale();
    }
}
