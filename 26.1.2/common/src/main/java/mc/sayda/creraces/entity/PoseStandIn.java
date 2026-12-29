package mc.sayda.creraces.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;

import javax.annotation.Nullable;

/**
 * Shows an entity in another pose while it's drawn, without changing its real one and thereby its
 * hitbox. BodyRenderer uses this to not copy the owner's pose. Applied by EntityMixin.
 */
public final class PoseStandIn {
    @Nullable
    private static Entity entity;
    @Nullable
    private static Pose pose;

    private PoseStandIn() {
    }

    public static void set(Entity standingIn, Pose shownPose) {
        entity = standingIn;
        pose = shownPose;
    }

    public static void clear() {
        entity = null;
        pose = null;
    }

    /** Null for the entity's own pose. */
    @Nullable
    public static Pose of(Entity candidate) {
        return candidate == entity ? pose : null;
    }
}
