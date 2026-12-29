package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RacePassives;
import mc.sayda.creraces.util.IFoodDataAccessor;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies the race's food multiplier to what eating added (see
 * FoodDataMixin.creraces$applyFoodMultiplier), and exhaustion_multiplier. The item is copied since
 * it may be used up.
 */
@Mixin(Player.class)
public abstract class PlayerFoodMixin {

    @Shadow
    public abstract FoodData getFoodData();

    @Unique
    private int creraces$foodBeforeEat;
    @Unique
    private float creraces$saturationBeforeEat;
    @Unique
    private ItemStack creraces$eatenItem = ItemStack.EMPTY;

    @Inject(method = "eat", at = @At("HEAD"))
    private void creraces$snapshotPreEat(Level level, ItemStack stack, FoodProperties foodProperties,
            CallbackInfoReturnable<ItemStack> cir) {
        IFoodDataAccessor food = (IFoodDataAccessor) getFoodData();
        this.creraces$foodBeforeEat = food.creraces$getFoodLevel();
        this.creraces$saturationBeforeEat = food.creraces$getSaturation();
        this.creraces$eatenItem = stack.copyWithCount(1);
    }

    @Inject(method = "eat", at = @At("RETURN"))
    private void creraces$applyMultiplier(Level level, ItemStack stack, FoodProperties foodProperties,
            CallbackInfoReturnable<ItemStack> cir) {
        double multiplier = RaceUtils.getFoodMultiplier((Player) (Object) this, this.creraces$eatenItem);
        this.creraces$eatenItem = ItemStack.EMPTY;
        if (multiplier != 1.0) {
            ((IFoodDataAccessor) getFoodData()).creraces$applyFoodMultiplier(
                    this.creraces$foodBeforeEat, this.creraces$saturationBeforeEat, multiplier);
        }
    }

    // Only the server uses exhaustion
    @ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
    private float creraces$scaleExhaustion(float exhaustion) {
        Player player = (Player) (Object) this;
        if (player.level().isClientSide()) {
            return exhaustion;
        }
        double multiplier = RacePassives.of(player).exhaustionMultiplier().evaluate(player);
        return (float) (exhaustion * Math.max(0, multiplier));
    }
}
