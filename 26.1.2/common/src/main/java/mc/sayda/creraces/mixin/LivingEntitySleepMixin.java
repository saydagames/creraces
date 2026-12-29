package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.SlotHolderEntity;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.ISleepSlotTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.Optional;

/** Sleeping in mini and large beds, and without one for SleepAction. */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySleepMixin extends Entity {
    @Unique
    private static final String CRERACES_FORCE_SLEEP_TAG = "creraces_force_sleep";

    @Shadow
    public abstract Optional<BlockPos> getSleepingPos();

    public LivingEntitySleepMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true)
    private void creraces$allowSlotBedOrForceSleep(CallbackInfoReturnable<Boolean> cir) {
        if (this.entityTags().contains(CRERACES_FORCE_SLEEP_TAG)) {
            cir.setReturnValue(true);
            return;
        }
        this.getSleepingPos().ifPresent(pos -> {
            SlotHolderEntity holder = creraces$bedHolder(pos);
            if (holder != null && creraces$bedSlot(holder) >= 0) {
                cir.setReturnValue(true);
            }
        });
    }

    @Inject(method = "setPosToBed", at = @At("HEAD"), cancellable = true)
    private void creraces$lieInSlotBed(BlockPos pos, CallbackInfo ci) {
        if (this.entityTags().contains(CRERACES_FORCE_SLEEP_TAG)) {
            ci.cancel();
            return;
        }
        SlotHolderEntity holder = creraces$bedHolder(pos);
        int slot = holder == null ? -1 : creraces$bedSlot(holder);
        if (slot >= 0) {
            Vec3 spot = holder.sleepSpot(slot);
            this.setPos(spot.x, spot.y, spot.z);
            ci.cancel();
        }
    }

    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true)
    private void creraces$getSlotBedOrientation(CallbackInfoReturnable<Direction> cir) {
        if (this.entityTags().contains(CRERACES_FORCE_SLEEP_TAG)) {
            cir.setReturnValue(this.getDirection());
            return;
        }
        this.getSleepingPos().ifPresent(pos -> {
            SlotHolderEntity holder = creraces$bedHolder(pos);
            int slot = holder == null ? -1 : creraces$bedSlot(holder);
            if (slot >= 0) {
                cir.setReturnValue(holder.getSlot(slot).getValue(BedBlock.FACING));
            }
        });
    }

    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void creraces$clearForceSleepTag(CallbackInfo ci) {
        this.removeTag(CRERACES_FORCE_SLEEP_TAG);
    }

    /** Moves the sleeper next to a mini or large bed. Vanilla only does this for normal ones. */
    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void creraces$getUpBesideSlotBed(CallbackInfo ci) {
        this.getSleepingPos().filter(this.level()::hasChunkAt).ifPresent(pos -> {
            SlotHolderEntity holder = creraces$bedHolder(pos);
            int slot = holder == null ? -1 : creraces$bedSlot(holder);
            SlotHolderEntity.BedExit exit = slot < 0 ? null : holder.bedExit(slot, this.getType(), this.getYRot());
            if (exit != null) {
                this.setPos(exit.position().x, exit.position().y, exit.position().z);
                this.setYRot(exit.yaw());
                this.setXRot(0.0F);
            }
        });
    }

    /** Null if the bed isn't in one. */
    @Unique
    @Nullable
    private SlotHolderEntity creraces$bedHolder(BlockPos pos) {
        BlockState state = this.level().getBlockState(pos);
        boolean holds = state.is(ModBlocks.MINI_BLOCK.get()) || state.is(ModBlocks.LARGE_BLOCK.get());
        return holds && this.level().getBlockEntity(pos) instanceof SlotHolderEntity holder ? holder : null;
    }

    /** The slot this entity sleeps in, or the first bed. -1 without any. */
    @Unique
    private int creraces$bedSlot(SlotHolderEntity holder) {
        int slot = this instanceof ISleepSlotTracker tracker ? tracker.creraces$getSleepSlot() : -1;
        boolean tracked = slot >= 0 && slot < holder.slotCount() && holder.getSlot(slot).getBlock() instanceof BedBlock;
        return tracked ? slot : holder.findBedSlot();
    }
}
