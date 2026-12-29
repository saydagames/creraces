package mc.sayda.creraces.mixin;

import mc.sayda.creraces.recipe.CloningRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/** Returns the original after copying it. Smithing always uses up all inputs. */
@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {
    private static final int BASE_SLOT = 1;

    @Shadow
    @Nullable
    private RecipeHolder<SmithingRecipe> selectedRecipe;

    @Unique
    private ItemStack creraces$original = ItemStack.EMPTY;

    public SmithingMenuMixin(@Nullable MenuType<?> type, int id, Inventory inventory, ContainerLevelAccess access) {
        super(type, id, inventory, access);
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void creraces$rememberOriginal(Player player, ItemStack result, CallbackInfo ci) {
        boolean cloning = selectedRecipe != null && selectedRecipe.value() instanceof CloningRecipe;
        creraces$original = cloning ? inputSlots.getItem(BASE_SLOT).copyWithCount(1) : ItemStack.EMPTY;
    }

    @Inject(method = "onTake", at = @At("TAIL"))
    private void creraces$returnOriginal(Player player, ItemStack result, CallbackInfo ci) {
        if (creraces$original.isEmpty()) {
            return;
        }
        ItemStack base = inputSlots.getItem(BASE_SLOT);
        inputSlots.setItem(BASE_SLOT, base.isEmpty() ? creraces$original : base.copyWithCount(base.getCount() + 1));
        creraces$original = ItemStack.EMPTY;
    }
}
