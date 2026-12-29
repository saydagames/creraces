package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.util.IFoodDataAccessor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FoodData.class)
public class FoodDataMixin implements IFoodDataAccessor {

    @Shadow
    private int foodLevel;
    @Shadow
    private float saturationLevel;
    @Shadow
    private float exhaustionLevel;

    @Override
    public int creraces$getFoodLevel() {
        return foodLevel;
    }

    @Override
    public void creraces$setFoodLevel(int food) {
        this.foodLevel = food;
    }

    @Override
    public float creraces$getSaturation() {
        return saturationLevel;
    }

    @Override
    public void creraces$setSaturation(float saturation) {
        this.saturationLevel = saturation;
    }

    @Override
    public float creraces$getExhaustion() {
        return exhaustionLevel;
    }

    @Override
    public void creraces$setExhaustion(float exhaustion) {
        this.exhaustionLevel = exhaustion;
    }

    /** Only changes what was just gained from eating. */
    @Override
    public void creraces$applyFoodMultiplier(int oldFood, float oldSat, double multiplier) {
        int foodGained = foodLevel - oldFood;
        float satGained = saturationLevel - oldSat;
        int adjustedFood = (int) Math.round(foodGained * multiplier);
        float adjustedSat = (float) (satGained * multiplier);
        foodLevel = oldFood + adjustedFood;
        saturationLevel = Math.min(oldSat + adjustedSat, (float) foodLevel);
    }

    /** Read once per tick. */
    @Unique
    private float creraces$regenerationMultiplier = 1.0f;

    /** Clears exhaustion for no_hunger_drain, and reads regeneration_multiplier. */
    @Inject(method = "tick", at = @At("HEAD"))
    private void creraces$readRacePassives(Player player, CallbackInfo ci) {
        creraces$regenerationMultiplier = 1.0f;
        if (player.level().isClientSide())
            return;

        Race.Passives passives = RacePassives.of(player);
        if (passives.noHungerDrain()) {
            this.exhaustionLevel = 0.0f;
        }
        creraces$regenerationMultiplier = (float) passives.regenerationMultiplier().evaluate(player);
    }

    /** Skips regeneration and its hunger cost at 0 or below. */
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"),
            cancellable = true)
    private void creraces$skipRegeneration(Player player, CallbackInfo ci) {
        if (creraces$regenerationMultiplier <= 0.0f) {
            ci.cancel();
        }
    }

    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;heal(F)V"))
    private float creraces$scaleRegeneration(float amount) {
        return amount * creraces$regenerationMultiplier;
    }
}
