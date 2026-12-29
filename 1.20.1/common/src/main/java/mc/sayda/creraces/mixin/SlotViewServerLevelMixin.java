package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.block.scaled.SlotView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

/**
 * Moves sounds, items, experience and block entity updates from virtual positions to the real ones.
 * Particles and level events are sent with the virtual position, for the client to scale them.
 * Block events and ticks of slots run together with vanilla's, for contraptions across several mini
 * blocks.
 */
@Mixin(ServerLevel.class)
public abstract class SlotViewServerLevelMixin {

    // To find the slot of a scheduled tick
    @Inject(method = "<init>", at = @At("RETURN"))
    private void creraces$linkTicks(CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        ((SlotView.TicksLevel) level.getBlockTicks()).creraces$setLevel(level);
        ((SlotView.TicksLevel) level.getFluidTicks()).creraces$setLevel(level);
    }

    @Inject(method = "sendBlockUpdated(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;I)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotBlockUpdated(BlockPos pos, BlockState old, BlockState state, int flags, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
            SlotView.slotEntityChanged((ServerLevel) (Object) this, pos, true);
        }
    }

    // Includes the player who caused it, whose client played it too far away
    @Inject(method = "playSeededSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotSound(Player player, double x, double y, double z, Holder<SoundEvent> sound,
            SoundSource source, float volume, float pitch, long seed, CallbackInfo ci) {
        if (SlotView.isVirtual(x)) {
            ci.cancel();
            Vec3 real = SlotView.toReal((ServerLevel) (Object) this, x, y, z);
            if (real != null) {
                ((ServerLevel) (Object) this).playSeededSound(null, real.x, real.y, real.z, sound, source,
                        volume, pitch, seed);
            }
        }
    }

    // Includes the player who caused it, like above
    @Inject(method = "levelEvent(Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/core/BlockPos;I)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotLevelEvent(Player player, int type, BlockPos pos, int data, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ci.cancel();
            ServerLevel level = (ServerLevel) (Object) this;
            Vec3 real = SlotView.toReal(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (real != null) {
                level.getServer().getPlayerList().broadcast(null, real.x, real.y, real.z, 64.0, level.dimension(),
                        new ClientboundLevelEventPacket(type, pos, data, false));
            }
        }
    }

    @Inject(method = "sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I",
            at = @At("HEAD"), cancellable = true)
    private <T extends ParticleOptions> void creraces$slotParticles(T particle, double x, double y, double z,
            int count, double dx, double dy, double dz, double speed, CallbackInfoReturnable<Integer> cir) {
        if (SlotView.isVirtual(x)) {
            ServerLevel level = (ServerLevel) (Object) this;
            Vec3 real = SlotView.toReal(level, x, y, z);
            int sent = 0;
            if (real != null) {
                ClientboundLevelParticlesPacket packet = new ClientboundLevelParticlesPacket(particle, false, x, y, z,
                        (float) dx, (float) dy, (float) dz, (float) speed, count);
                for (ServerPlayer player : level.players()) {
                    // Vanilla's range for particles
                    if (player.distanceToSqr(real) < 32.0 * 32.0) {
                        player.connection.send(packet);
                        sent++;
                    }
                }
            }
            cir.setReturnValue(sent);
        }
    }

    @Inject(method = "addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void creraces$slotEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (SlotView.isVirtual(entity.getX()) && !SlotView.placeSpawnedEntity((ServerLevel) (Object) this, entity)) {
            cir.setReturnValue(false);
        }
    }

    // No sculk sensors in virtual space
    @Inject(method = "gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotGameEvent(GameEvent event, Vec3 pos, GameEvent.Context context, CallbackInfo ci) {
        if (SlotView.isVirtual(pos.x)) {
            ci.cancel();
        }
    }

    // After the level's own ticks of the same kind
    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/ticks/LevelTicks;tick(JILjava/util/function/BiConsumer;)V", ordinal = 0,
            shift = At.Shift.AFTER))
    private void creraces$runSlotBlockTicks(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        SlotView.runSlotTicks((ServerLevel) (Object) this, false);
    }

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/ticks/LevelTicks;tick(JILjava/util/function/BiConsumer;)V", ordinal = 1,
            shift = At.Shift.AFTER))
    private void creraces$runSlotFluidTicks(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        SlotView.runSlotTicks((ServerLevel) (Object) this, true);
    }

    // Queued at the slot's position, or a piston could run twice in one tick
    @Inject(method = "blockEvent(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/Block;II)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$slotEventAtOwnAddress(BlockPos pos, Block block, int type, int data, CallbackInfo ci) {
        if (SlotView.isVirtual(pos)) {
            ServerLevel level = (ServerLevel) (Object) this;
            BlockPos own = SlotView.ownAddress(level, pos);
            if (!own.equals(pos)) {
                ci.cancel();
                level.blockEvent(own, block, type, data);
            }
        }
    }

    // Uses the slot's real position to check if it ticks. Events without a mini or large block go
    // through and do nothing
    @WrapOperation(method = "runBlockEvents()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;shouldTickBlocksAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean creraces$slotEventsTick(ServerLevel level, BlockPos pos, Operation<Boolean> original) {
        if (!SlotView.isVirtual(pos)) {
            return original.call(level, pos);
        }
        BlockPos real = SlotView.toRealBlock(level, pos);
        return real == null || original.call(level, real);
    }

    // Sent to players near the real position
    @WrapOperation(method = "runBlockEvents()V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/players/PlayerList;broadcast(Lnet/minecraft/world/entity/player/Player;DDDDLnet/minecraft/resources/ResourceKey;Lnet/minecraft/network/protocol/Packet;)V"))
    private void creraces$slotEventsReachPlayers(PlayerList players, @Nullable Player except, double x, double y,
            double z, double radius, ResourceKey<Level> dimension, Packet<?> packet, Operation<Void> original) {
        if (!SlotView.isVirtual(x)) {
            original.call(players, except, x, y, z, radius, dimension, packet);
            return;
        }
        Vec3 real = SlotView.toReal((ServerLevel) (Object) this, x + 0.5, y + 0.5, z + 0.5);
        if (real != null) {
            original.call(players, except, real.x, real.y, real.z, radius, dimension, packet);
        }
    }
}
