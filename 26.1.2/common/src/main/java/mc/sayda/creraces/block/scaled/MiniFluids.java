package mc.sayda.creraces.block.scaled;

import mc.sayda.creraces.block.entity.MiniBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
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
    private MiniFluids() {
    }

    /** The depth in blocks and the sum of the currents. */
    public record Contact(double depth, Vec3 current, int currents) {
    }

    // Fluid height and flow in one slot
    private record Slice(float height, Vec3 flow) {
    }

    /** Same calculation as in EntityFluidInteraction, for the slots the entity touches. */
    @Nullable
    public static Contact touching(Entity entity, TagKey<Fluid> kind) {
        Level level = entity.level();
        if (!SlotView.hasMiniBlocks(level)) {
            return null;
        }
        AABB box = entity.getFluidInteractionBox();
        if (box == null) {
            return null;
        }
        double bottom = entity.getBoundingBox().minY;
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
                        depth = Math.max(depth, top - bottom);
                        // Same as in EntityFluidInteraction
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
            return new Contact(depth, Vec3.ZERO, 0);
        }
        return new Contact(depth, current, currents);
    }

    /** Same as EntityFluidInteraction does for real fluids. */
    public static void push(Entity entity, Contact contact, double strength) {
        if (contact.currents() == 0 || contact.current().lengthSqr() < 1.0E-5F) {
            return;
        }
        // Players get the average current, everything else the full one
        Vec3 push = entity instanceof Player
                ? contact.current().scale(1.0 / contact.currents())
                : contact.current().normalize();
        push = push.scale(strength);
        Vec3 motion = entity.getDeltaMovement();
        // Keeps it moving in a weak current
        if (Math.abs(motion.x) < 0.003 && Math.abs(motion.z) < 0.003 && push.length() < 0.0045) {
            push = push.normalize().scale(0.0045);
        }
        entity.addDeltaMovement(push);
    }

    /** Measured like EntityFluidInteraction does. */
    public static boolean eyesUnderWater(Entity entity) {
        // Null while riding a boat
        return entity.getFluidInteractionBox() != null
                && fluidAt(entity.level(), entity.getEyePosition()).is(FluidTags.WATER);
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
