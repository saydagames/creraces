package mc.sayda.creraces.mixin;

import mc.sayda.creraces.race.RaceCrafting;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

// Race recipes for crafting tables and the inventory (see RaceCrafting)
@Mixin(CraftingMenu.class)
public abstract class CraftingMenuMixin {

    @Inject(method = "slotChangedCraftingGrid", at = @At("TAIL"))
    private static void creraces$raceCrafting(AbstractContainerMenu menu, ServerLevel level, Player player,
            CraftingContainer grid, ResultContainer resultSlots, @Nullable RecipeHolder<CraftingRecipe> recipe,
            CallbackInfo ci) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        ItemStack crafted = resultSlots.getItem(0);
        var used = resultSlots.getRecipeUsed();
        Identifier usedId = used != null ? used.id().identifier() : null;
        ItemStack result = RaceCrafting.result(player, grid, level, crafted, usedId);
        if (result != crafted) {
            resultSlots.setItem(0, result);
            menu.setRemoteSlot(0, result);
            serverPlayer.connection.send(
                    new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), 0, result));
        }
    }
}
