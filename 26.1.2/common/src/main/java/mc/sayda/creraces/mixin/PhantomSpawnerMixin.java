package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stat;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// creraces:insomnia_multiplier
@Mixin(PhantomSpawner.class)
public abstract class PhantomSpawnerMixin {

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/stats/ServerStatsCounter;getValue(Lnet/minecraft/stats/Stat;)I"))
    private int creraces$insomnia(ServerStatsCounter stats, Stat<?> stat, Operation<Integer> original,
            @Local ServerPlayer player) {
        int ticks = original.call(stats, stat);
        double multiplier = RacePassives.of(player).insomniaMultiplier().evaluate(player);
        return (int) Math.max(0, Math.min(Integer.MAX_VALUE, Math.round(ticks * multiplier)));
    }
}
