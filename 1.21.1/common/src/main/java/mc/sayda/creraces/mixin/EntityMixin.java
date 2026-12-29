package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.enchantment.TaxingDrops;
import mc.sayda.creraces.engine.AquaticMovementHandler;
import mc.sayda.creraces.engine.Bouncing;
import mc.sayda.creraces.engine.Breathing;
import mc.sayda.creraces.engine.EntityLifetime;
import mc.sayda.creraces.entity.PoseStandIn;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.BlockPhasing;
import mc.sayda.creraces.race.EntityCollisionRules;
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
import net.minecraft.world.item.ItemStack;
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
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin implements IPersistentDataAccessor {
    @Unique
    private static final String CRERACES_PERSISTENT_DATA_KEY = "creraces:persistent_data";

    @Unique
    private CompoundTag creraces$persistentData;

    /** Sends a player's variables to players that start seeing them. */
    @Inject(method = "startSeenByPlayer", at = @At("HEAD"))
    private void creraces$syncToNewViewer(ServerPlayer viewer, CallbackInfo ci) {
        if ((Object) this instanceof Player player) {
            BoundaryHandler.resyncVariables(player, viewer);
        }
    }

    /** creraces:pass_through_entities, no pushing. */
    @Inject(method = "push(Lnet/minecraft/world/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void creraces$passThroughPush(Entity other, CallbackInfo ci) {
        if (EntityCollisionRules.passThrough((Entity) (Object) this, other)) {
            ci.cancel();
        }
    }

    /** creraces:pass_through_entities, no collision with boats and shulkers. */
    @ModifyReturnValue(method = "canCollideWith", at = @At("RETURN"))
    private boolean creraces$passThroughCollision(boolean collides, Entity other) {
        return collides && !EntityCollisionRules.passThrough((Entity) (Object) this, other);
    }

    /** creraces:grounded, always counts as on the ground. */
    @ModifyReturnValue(method = "onGround", at = @At("RETURN"))
    private boolean creraces$grounded(boolean onGround) {
        return onGround || (Object) this instanceof Player player && RacePassives.of(player).grounded();
    }

    /** creraces:swimming, swims without water. */
    @Inject(method = "updateSwimming", at = @At("TAIL"))
    private void creraces$swimAnywhere(CallbackInfo ci) {
        if ((Object) this instanceof Player player && player.isSprinting() && !player.isPassenger()
                && RacePassives.of(player).swimming()) {
            player.setSwimming(true);
        }
    }

    /** creraces:phasing, no suffocation. */
    @ModifyReturnValue(method = "isInWall", at = @At("RETURN"))
    private boolean creraces$noSuffocationWhilePhasing(boolean inWall) {
        if (!inWall || !((Object) this instanceof Player player)) {
            return inWall;
        }
        Race.Phasing phasing = BlockPhasing.of(player);
        return phasing == null ? inWall : BlockPhasing.isInSolidWall(player, phasing);
    }

    /** Checks for temporary summons once a second. Most entities have no persistent data. */
    @Inject(method = "baseTick", at = @At("HEAD"))
    private void creraces$expireTemporarySummons(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (this.creraces$persistentData != null && self.tickCount % 20 == 0 && !self.level().isClientSide()) {
            EntityLifetime.tick(self, this.creraces$persistentData);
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
        if (swimming && (Object) this instanceof Player player && RacePassives.of(player).unaffectedByWater()) {
            ci.cancel();
        }
    }

    /** Ignores vanilla's air changes, see Breathing. */
    @Inject(method = "setAirSupply", at = @At("HEAD"), cancellable = true)
    private void creraces$ignoreVanillaAir(int air, CallbackInfo ci) {
        if (Breathing.ignoresVanillaAir((Entity) (Object) this)) {
            ci.cancel();
        }
    }

    /** See PoseStandIn. */
    @Inject(method = "getPose", at = @At("HEAD"), cancellable = true)
    private void creraces$poseStandIn(CallbackInfoReturnable<Pose> cir) {
        Pose standIn = PoseStandIn.of((Entity) (Object) this);
        if (standIn != null) {
            cir.setReturnValue(standIn);
        }
    }

    /** Saved before moving, since landing resets the fall. */
    @Unique
    private float creraces$fallBeforeMove;
    @Unique
    private double creraces$yBeforeMove;

    // creraces:movement_multiplier, only for the player's own movement
    @ModifyVariable(method = "move", at = @At("HEAD"), argsOnly = true)
    private Vec3 creraces$movementMultiplier(Vec3 movement, MoverType type, Vec3 unchanged) {
        if (type != MoverType.SELF || !((Object) this instanceof Player player)) {
            return movement;
        }
        Race.Movement multiplier = RacePassives.of(player).movementMultiplier();
        return multiplier == Race.Movement.NONE ? movement : multiplier.apply(player, movement);
    }

    @Inject(method = "move", at = @At("HEAD"))
    private void creraces$rememberFall(MoverType type, Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        this.creraces$fallBeforeMove = self.fallDistance;
        this.creraces$yBeforeMove = self.getY();
    }

    /** Bounces like on a slime block. */
    @WrapOperation(method = "move", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;updateEntityAfterFallOn(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;)V"))
    private void creraces$bounce(Block block, BlockGetter level, Entity entity, Operation<Void> original) {
        Vec3 motion = entity.getDeltaMovement();
        // Includes the distance of this move
        float fallen = creraces$fallBeforeMove + (float) Math.max(0, creraces$yBeforeMove - entity.getY());
        if (motion.y < 0 && Bouncing.isBouncy(entity) && Bouncing.bouncesAfter(entity, fallen)) {
            entity.setDeltaMovement(motion.x, -motion.y, motion.z);
        } else {
            original.call(block, level, entity);
        }
    }

    /** No fall damage, like on a slime block. */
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

    /** Races that are immune to lava can't be set on fire by anything. */
    @Inject(method = "setRemainingFireTicks", at = @At("HEAD"), cancellable = true)
    private void creraces$suppressFireFromLava(int fireTicks, CallbackInfo ci) {
        if ((Object) this instanceof Player player && fireTicks > player.getRemainingFireTicks()
                && RacePassives.of(player).unaffectedByLava()) {
            ci.cancel();
        }
    }

    @Inject(method = "isInvisible", at = @At("HEAD"), cancellable = true)
    private void creraces$trueInvisibilityFlag(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof LivingEntity living && ModMobEffects.isInvisible(living)) {
            cir.setReturnValue(true);
        }
    }

    /** Turns drops into coins for Taxing. */
    @ModifyVariable(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)"
            + "Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("HEAD"), argsOnly = true)
    private ItemStack creraces$taxLootStack(ItemStack stack) {
        return (Object) this instanceof LivingEntity victim ? TaxingDrops.taxed(victim, stack) : stack;
    }
}
