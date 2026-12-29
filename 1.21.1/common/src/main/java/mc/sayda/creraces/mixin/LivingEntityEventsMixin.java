package mc.sayda.creraces.mixin;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Finishing an item, avoiding death and getting effects. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityEventsMixin {
    @Shadow
    protected ItemStack useItem;
    // The current hit's damage, set before the totem check
    @Shadow
    protected float lastHurt;

    @Unique
    private ItemStack creraces$usedItem = ItemStack.EMPTY;

    // Copied, since it may be used up
    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void creraces$noteUsedItem(CallbackInfo ci) {
        creraces$usedItem = (Object) this instanceof Player player && !player.level().isClientSide()
                ? useItem.copyWithCount(1) : ItemStack.EMPTY;
    }

    @Inject(method = "completeUsingItem", at = @At("TAIL"))
    private void creraces$onItemUse(CallbackInfo ci) {
        ItemStack used = creraces$usedItem;
        creraces$usedItem = ItemStack.EMPTY;
        if (!used.isEmpty() && (Object) this instanceof Player player) {
            TraitDispatch.runVoid("onItemUse", player, trait -> trait.onItemUse(player, used));
        }
    }

    // creraces:prevent_death, before totems
    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void creraces$preventDeath(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Player player && !player.level().isClientSide()) {
            for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
                if (trait.preventsDeath(player, source, lastHurt)) {
                    cir.setReturnValue(true);
                    return;
                }
            }
        }
    }

    // creraces:effect_modifier
    @ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"), argsOnly = true)
    private MobEffectInstance creraces$modifyEffect(MobEffectInstance effect) {
        if (!((Object) this instanceof Player player) || player.level().isClientSide()) {
            return effect;
        }
        MobEffectInstance changed = effect;
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            changed = trait.modifyEffect(player, changed);
        }
        return changed;
    }
}
