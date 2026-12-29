package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ScalingValue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;

import javax.annotation.Nullable;

/** Smelts up to "amount" items from the main hand. */
public class SmeltItemAction implements ActionRegistry.RaceAction {

    private final ScalingValue amount;

    private SmeltItemAction(ScalingValue amount) {
        this.amount = amount;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            return true;
        }

        ItemStack singleResult = smelted(stack, serverPlayer.level());
        if (singleResult.isEmpty()) {
            return true;
        }
        int toSmelt = Mth.clamp((int) amount.evaluate(player, target, slot, interactPos), 0, stack.getCount());
        stack.shrink(toSmelt);

        int remaining = singleResult.getCount() * toSmelt;
        int maxStack = singleResult.getMaxStackSize();
        if (stack.isEmpty()) {
            int inHand = Math.min(remaining, maxStack);
            player.setItemInHand(InteractionHand.MAIN_HAND, singleResult.copyWithCount(inHand));
            remaining -= inHand;
        } else {
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        }
        // One stack at a time, to drop the rest in normal stacks
        while (remaining > 0) {
            int count = Math.min(remaining, maxStack);
            player.getInventory().placeItemBackInInventory(singleResult.copyWithCount(count));
            remaining -= count;
        }
        return true;
    }

    /** Empty if the item can't be smelted. */
    static ItemStack smelted(ItemStack input, ServerLevel level) {
        SingleRecipeInput furnace = new SingleRecipeInput(input);
        return level.recipeAccess().getRecipeFor(RecipeType.SMELTING, furnace, level)
                .map(recipe -> recipe.value().assemble(furnace))
                .orElse(ItemStack.EMPTY);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("smelt_item"),
                json -> new SmeltItemAction(ScalingValue.fromJson(json, "amount", 1.0)));
    }
}
