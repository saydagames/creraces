package mc.sayda.creraces.mixin;

import mc.sayda.creraces.registry.ModItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Stops #creraces:unenchantable items from being enchanted by anvils and /enchant. Not needed in
// 1.21, which has tags for what can be enchanted
@Mixin(Enchantment.class)
public abstract class EnchantmentMixin {

    @Inject(method = "canEnchant", at = @At("HEAD"), cancellable = true)
    private void creraces$rejectUnenchantable(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.is(ModItemTags.UNENCHANTABLE)) {
            cir.setReturnValue(false);
        }
    }
}
