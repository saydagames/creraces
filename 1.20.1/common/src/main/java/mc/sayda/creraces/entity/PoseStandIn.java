package mc.sayda.creraces.entity;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;

import javax.annotation.Nullable;

/**
 * Shows one entity in another pose while it is being drawn, without touching its synced pose,
 * which would also resize its hitbox. BodyRenderer uses it so a body doesn't crouch or swim just
 * because its owner does. Entity.getPose answers with the stand-in (see EntityMixin).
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

    /** The pose to show for this entity, or null for its own. */
    @Nullable
    public static Pose of(Entity candidate) {
        return candidate == entity ? pose : null;
    }
}
