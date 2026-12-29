package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.EnchantmentBonusTrait;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// creraces:enchantment_bonus
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {

    @ModifyReturnValue(method = "getEnchantmentLevel(Lnet/minecraft/core/Holder;Lnet/minecraft/world/entity/LivingEntity;)I",
            at = @At("RETURN"))
    private static int creraces$enchantmentBonus(int level, Holder<Enchantment> enchantment, LivingEntity entity) {
        if (!(entity instanceof Player player) || enchantment.unwrapKey().isEmpty()) {
            return level;
        }
        int bonus = 0;
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (trait instanceof EnchantmentBonusTrait extra) {
                bonus += extra.bonus(player, enchantment.unwrapKey().get().identifier());
            }
        }
        return Math.max(0, level + bonus);
    }
}
