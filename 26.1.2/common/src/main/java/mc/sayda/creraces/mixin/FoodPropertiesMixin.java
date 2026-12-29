package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.util.IFoodDataAccessor;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Applies the race's food multiplier (see FoodDataMixin.creraces$applyFoodMultiplier). */
@Mixin(FoodProperties.class)
public abstract class FoodPropertiesMixin {

    // Only called for players, before the item is used up
    @WrapOperation(method = "onConsume", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/food/FoodData;eat(Lnet/minecraft/world/food/FoodProperties;)V"))
    private void creraces$applyFoodMultiplier(FoodData food, FoodProperties properties, Operation<Void> original,
            @Local(argsOnly = true) LivingEntity user, @Local(argsOnly = true) ItemStack stack) {
        IFoodDataAccessor bar = (IFoodDataAccessor) food;
        int foodBefore = bar.creraces$getFoodLevel();
        float saturationBefore = bar.creraces$getSaturation();
        original.call(food, properties);

        double multiplier = RaceUtils.getFoodMultiplier((Player) user, stack);
        if (multiplier != 1.0) {
            bar.creraces$applyFoodMultiplier(foodBefore, saturationBefore, multiplier);
        }
    }
}
