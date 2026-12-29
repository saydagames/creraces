package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.OnGameEventTrait;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// creraces:blocked_game_events and creraces:on_game_event
@Mixin(ServerLevel.class)
public abstract class ServerLevelGameEventMixin {

    @Inject(method = "gameEvent(Lnet/minecraft/world/level/gameevent/GameEvent;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
            at = @At("HEAD"), cancellable = true)
    private void creraces$blockedGameEvent(GameEvent event, Vec3 pos, GameEvent.Context context, CallbackInfo ci) {
        if (context.sourceEntity() instanceof Player player && creraces$blocks(player, event)) {
            ci.cancel();
            return;
        }
        // Not for the player who caused it
        LivingEntity source = context.sourceEntity() instanceof LivingEntity living ? living : null;
        for (ServerPlayer player : ((ServerLevel) (Object) this).players()) {
            // on_game_event has a limit of 64 blocks
            if (player == source || player.distanceToSqr(pos) > 64 * 64) {
                continue;
            }
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
                if (trait instanceof OnGameEventTrait listener && (listener.events().isEmpty()
                        || listener.events().stream().anyMatch(entry -> creraces$matches(entry, event)))) {
                    listener.hear(player, pos, source);
                }
            }
        }
    }

    @Unique
    private static boolean creraces$blocks(Player player, GameEvent event) {
        return RacePassives.of(player).blockedGameEvents().stream()
                .anyMatch(blocked -> creraces$matches(blocked, event));
    }

    /** {@code entry} is an id or #tag. */
    @Unique
    private static boolean creraces$matches(String entry, GameEvent event) {
        boolean tag = entry.startsWith("#");
        ResourceLocation id = ResourceLocation.tryParse(tag ? entry.substring(1) : entry);
        return id != null && (tag ? event.is(TagKey.create(Registries.GAME_EVENT, id))
                : id.equals(BuiltInRegistries.GAME_EVENT.getKey(event)));
    }
}
