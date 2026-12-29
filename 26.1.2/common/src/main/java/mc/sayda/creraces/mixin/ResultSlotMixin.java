package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RaceCrafting;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Uses up ingredients of race recipes and runs crafting actions
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    @Shadow
    @Final
    private CraftingContainer craftSlots;

    @Shadow
    @Final
    private Player player;

    @Inject(method = "onTake", at = @At("HEAD"))
    private void creraces$onCrafted(Player player, ItemStack taken, CallbackInfo ci) {
        if (player.level() instanceof ServerLevel level) {
            RaceCrafting.onCrafted(player, craftSlots, level);
        }
    }

    // Vanilla doesn't know race recipes and would return the ingredients
    @Inject(method = "getRemainingItems", at = @At("HEAD"), cancellable = true)
    private void creraces$raceRecipeRemains(CraftingInput input, Level level,
            CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        NonNullList<ItemStack> remaining = RaceCrafting.remaining(player, input, level);
        if (remaining != null) {
            cir.setReturnValue(remaining);
        }
    }
}
