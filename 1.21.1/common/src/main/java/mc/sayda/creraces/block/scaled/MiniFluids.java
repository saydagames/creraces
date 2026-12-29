package mc.sayda.creraces.block.scaled;

import mc.sayda.creraces.block.entity.MiniBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Water and lava in mini blocks, as entities feel them. Vanilla only looks at real blocks, so
 * EntityMiniFluidsMixin adds this on top.
 */
public final class MiniFluids {
    /** Set by NeoForge, which tracks fluids by its own fluid types. */
    public static LoaderFluids loaderFluids = new LoaderFluids() {
    };

    private MiniFluids() {
    }

    public interface LoaderFluids {
        default void standingIn(Entity entity, TagKey<Fluid> fluid, double depth) {
        }

        default void eyesInWater(Entity entity) {
        }
    }

    /** The depth in blocks and the current. */
    public record Contact(double depth, Vec3 current) {
    }

    // Fluid height and flow in one slot
    private record Slice(float height, Vec3 flow) {
    }

    /** Same calculation as in Entity, for the slots the entity touches. */
    @Nullable
    public static Contact touching(Entity entity, TagKey<Fluid> kind) {
        Level level = entity.level();
        if (!SlotView.hasMiniBlocks(level)) {
            return null;
        }
        AABB box = entity.getBoundingBox().deflate(0.001);
        double depth = 0.0;
        Vec3 current = Vec3.ZERO;
        int currents = 0;
        for (BlockPos host : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ),
                Mth.ceil(box.maxX) - 1, Mth.ceil(box.maxY) - 1, Mth.ceil(box.maxZ) - 1)) {
            // Runs for every entity every tick, so the cheap check goes first
            if (!SlotView.hasCell(level, host) || !(level.getBlockEntity(host) instanceof MiniBlockEntity mini)) {
                continue;
            }
            for (int x = firstSlot(box.minX - host.getX()); x <= lastSlot(box.maxX - host.getX()); x++) {
                for (int y = firstSlot(box.minY - host.getY()); y <= lastSlot(box.maxY - host.getY()); y++) {
                    for (int z = firstSlot(box.minZ - host.getZ()); z <= lastSlot(box.maxZ - host.getZ()); z++) {
                        FluidState fluid = mini.getSlot(x, y, z).getFluidState();
                        if (!fluid.is(kind)) {
                            continue;
                        }
                        // Through SlotView, for the slots around it
                        Slice slice = SlotView.run(level, host, x, y, z,
                                pos -> new Slice(fluid.getHeight(level, pos), fluid.getFlow(level, pos)));
                        double top = host.getY() + (y + slice.height()) / MiniBlockEntity.SIZE;
                        if (top < box.minY) {
                            continue;
                        }
                        depth = Math.max(depth, top - box.minY);
                        // Same as in Entity
                        current = current.add(depth < 0.4 ? slice.flow().scale(depth) : slice.flow());
                        currents++;
                    }
                }
            }
        }
        if (currents == 0) {
            return null;
        }
        // Last, since other mods hook into it
        if (!entity.isPushedByFluid()) {
            return new Contact(depth, Vec3.ZERO);
        }
        return new Contact(depth, current.scale(1.0 / currents));
    }

    /** Same as Entity does for real fluids. */
    public static void push(Entity entity, Vec3 current, double strength) {
        if (current.length() == 0.0) {
            return;
        }
        Vec3 push = (entity instanceof Player ? current : current.normalize()).scale(strength);
        Vec3 motion = entity.getDeltaMovement();
        // Keeps it moving in a weak current
        if (Math.abs(motion.x) < 0.003 && Math.abs(motion.z) < 0.003 && push.length() < 0.0045) {
            push = push.normalize().scale(0.0045);
        }
        entity.setDeltaMovement(motion.add(push));
    }

    /** Measured like Entity does. */
    public static boolean eyesUnderWater(Entity entity) {
        if (entity.getVehicle() instanceof Boat) {
            return false;
        }
        Vec3 eyes = new Vec3(entity.getX(), entity.getEyeY() - 0.11111111F, entity.getZ());
        return fluidAt(entity.level(), eyes).is(FluidTags.WATER);
    }

    /** The slot fluid at a point, for eyes and the camera. */
    public static FluidState fluidAt(Level level, Vec3 point) {
        FluidState none = Fluids.EMPTY.defaultFluidState();
        if (!SlotView.hasMiniBlocks(level)) {
            return none;
        }
        BlockPos host = BlockPos.containing(point);
        if (!SlotView.hasCell(level, host) || !(level.getBlockEntity(host) instanceof MiniBlockEntity mini)) {
            return none;
        }
        int x = MiniBlockEntity.clampSlot(point.x);
        int y = MiniBlockEntity.clampSlot(point.y);
        int z = MiniBlockEntity.clampSlot(point.z);
        FluidState fluid = mini.getSlot(x, y, z).getFluidState();
        if (fluid.isEmpty()) {
            return none;
        }
        float height = SlotView.run(level, host, x, y, z, pos -> fluid.getHeight(level, pos));
        return host.getY() + (y + height) / MiniBlockEntity.SIZE > point.y ? fluid : none;
    }

    // The slots a box overlaps along one axis
    private static int firstSlot(double offset) {
        return Mth.clamp(Mth.floor(offset * MiniBlockEntity.SIZE), 0, MiniBlockEntity.SIZE - 1);
    }

    private static int lastSlot(double offset) {
        return Mth.clamp(Mth.ceil(offset * MiniBlockEntity.SIZE) - 1, 0, MiniBlockEntity.SIZE - 1);
    }
}
