package mc.sayda.creraces.util;

import dev.architectury.platform.Platform;
import net.minecraft.world.entity.Entity;
import virtuoel.pehkui.util.ScaleUtils;

/** Scales vanilla's movement values by an entity's size from Pehkui. */
public final class EntityScale {
    private static final boolean PEHKUI = Platform.isModLoaded("pehkui");

    private EntityScale() {
    }

    /** 0.25 for a quarter of the normal height, 1 without Pehkui. */
    public static float height(Entity entity) {
        return PEHKUI ? PehkuiScale.height(entity) : 1.0F;
    }

    // Separate, to only load Pehkui's classes if it's installed
    private static final class PehkuiScale {
        static float height(Entity entity) {
            return ScaleUtils.getBoundingBoxHeightScale(entity);
        }
    }
}
