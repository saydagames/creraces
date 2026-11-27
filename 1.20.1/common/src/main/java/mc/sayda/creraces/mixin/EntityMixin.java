package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.engine.AquaticMovementHandler;
import mc.sayda.creraces.engine.Bouncing;
import mc.sayda.creraces.engine.Breathing;
import mc.sayda.creraces.entity.PoseStandIn;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.registry.ModMobEffects;
import mc.sayda.creraces.util.IPersistentDataAccessor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Predicate;

@Mixin(Entity.class)
public abstract class EntityMixin implements IPersistentDataAccessor {
    @Unique
    private static final String CRERACES_PERSISTENT_DATA_KEY = "creraces:persistent_data";

    @Unique
    private CompoundTag creraces$persistentData;

    /**
     * A player coming into someone's view is sent to them with their variables. A client can't keep
     * them for a player it doesn't have, so this is the moment they are needed.
     */
    @Inject(method = "startSeenByPlayer", at = @At("HEAD"))
    private void creraces$syncToNewViewer(ServerPlayer viewer, CallbackInfo ci) {
        if ((Object) this instanceof Player player) {
            BoundaryHandler.resyncVariables(player, viewer);
        }
    }

    @Override
    public CompoundTag creraces$getPersistentData() {
        if (this.creraces$persistentData == null) {
            this.creraces$persistentData = new CompoundTag();
        }
        return this.creraces$persistentData;
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void creraces$readPersistentData(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(CRERACES_PERSISTENT_DATA_KEY, Tag.TAG_COMPOUND)) {
            this.creraces$persistentData = tag.getCompound(CRERACES_PERSISTENT_DATA_KEY);
        }
    }

    @Inject(method = "saveWithoutId", at = @At("TAIL"))
    private void creraces$writePersistentData(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (this.creraces$persistentData != null && !this.creraces$persistentData.isEmpty()) {
            tag.put(CRERACES_PERSISTENT_DATA_KEY, this.creraces$persistentData);
        }
    }

    @Inject(method = "updateFluidHeightAndDoFluidPushing", at = @At("HEAD"), cancellable = true)
    private void creraces$cancelFluidDetection(TagKey<Fluid> tag, double motionScale,
            CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && AquaticMovementHandler.isUnaffected(player, tag)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setSwimming", at = @At("HEAD"), cancellable = true)
    private void creraces$blockSwimming(boolean swimming, CallbackInfo ci) {
        if (swimming && (Object) this instanceof Player player
                && creraces$hasPassive(player, Race.Passives::unaffectedByWater)) {
            ci.cancel();
        }
    }

    /** While Breathing runs a player's air, vanilla's own changes to it are ignored. */
    @Inject(method = "setAirSupply", at = @At("HEAD"), cancellable = true)
    private void creraces$ignoreVanillaAir(int air, CallbackInfo ci) {
        if (Breathing.ignoresVanillaAir((Entity) (Object) this)) {
            ci.cancel();
        }
    }

    /** A body drawn as its owner shows its own pose; see PoseStandIn. */
    @Inject(method = "getPose", at = @At("HEAD"), cancellable = true)
    private void creraces$poseStandIn(CallbackInfoReturnable<Pose> cir) {
        Pose standIn = PoseStandIn.of((Entity) (Object) this);
        if (standIn != null) {
            cir.setReturnValue(standIn);
        }
    }

    /** How far the entity had fallen and how high it was when this move began; landing resets the fall. */
    @Unique
    private float creraces$fallBeforeMove;
    @Unique
    private double creraces$yBeforeMove;

    @Inject(method = "move", at = @At("HEAD"))
    private void creraces$rememberFall(MoverType type, Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        this.creraces$fallBeforeMove = self.fallDistance;
        this.creraces$yBeforeMove = self.getY();
    }

    /** A bouncy entity bounces off whatever it lands on, as off a slime block, if it fell far enough. */
    @WrapOperation(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"))
    private void creraces$bounce(Block block, BlockGetter level, Entity entity, Operation<Void> original) {
        Vec3 motion = entity.getDeltaMovement();
        // The whole drop, including the bit of it this landing move covered.
        float fallen = creraces$fallBeforeMove + (float) Math.max(0, creraces$yBeforeMove - entity.getY());
        if (motion.y < 0 && Bouncing.isBouncy(entity) && Bouncing.bouncesAfter(entity, fallen)) {
            entity.setDeltaMovement(motion.x, -motion.y, motion.z);
        } else {
            original.call(block, level, entity);
        }
    }

    /** A bouncy entity's landing doesn't hurt either, as on a slime block. */
    @WrapOperation(method = "checkFallDamage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;fallOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;F)V"))
    private void creraces$bouncyLanding(Block block, Level level, BlockState state, BlockPos pos, Entity entity,
            float fallDistance, Operation<Void> original) {
        if (Bouncing.isBouncy(entity)) {
            entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
        } else {
            original.call(block, level, state, pos, entity, fallDistance);
        }
    }

    /** Lava-immune races can't be set on fire by lava or fire blocks. */
    @Inject(method = "setRemainingFireTicks", at = @At("HEAD"), cancellable = true)
    private void creraces$suppressFireFromLava(int fireTicks, CallbackInfo ci) {
        if ((Object) this instanceof Player player && fireTicks > player.getRemainingFireTicks()
                && creraces$hasPassive(player, Race.Passives::unaffectedByLava)) {
            ci.cancel();
        }
    }

    @Inject(method = "isInvisible", at = @At("HEAD"), cancellable = true)
    private void creraces$trueInvisibilityFlag(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LivingEntity living && ModMobEffects.isInvisible(living)) {
            cir.setReturnValue(true);
        }
    }

    @Unique
    private static boolean creraces$hasPassive(Player player, Predicate<Race.Passives> test) {
        return test.test(RacePassives.of(player));
    }
}
