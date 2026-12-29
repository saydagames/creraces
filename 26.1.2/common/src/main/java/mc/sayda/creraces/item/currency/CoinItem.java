package mc.sayda.creraces.item.currency;

import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.registry.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * A coin that adds its value to the player's balance when used. Stacks in the inventory do this by
 * themselves, one coin per tick.
 */
public class CoinItem extends Item {
    private final int value;
    private final String descriptionKey;

    protected CoinItem(Properties properties, int value, String descriptionKey) {
        super(properties);
        this.value = value;
        this.descriptionKey = descriptionKey;
    }

    public int value() {
        return value;
    }

    @Override
    public @Nonnull ItemUseAnimation getUseAnimation(@Nonnull ItemStack stack) {
        return ItemUseAnimation.EAT;
    }

    @Override
    public void appendHoverText(@Nonnull ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            @Nonnull Consumer<Component> tooltip, @Nonnull TooltipFlag flag) {
        tooltip.accept(Component.translatable(descriptionKey));
    }

    @Override
    public @Nonnull InteractionResult use(@Nonnull Level level, @Nonnull Player player,
            @Nonnull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        cashIn(level, player, stack);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull ServerLevel level, @Nonnull Entity entity,
            @Nullable EquipmentSlot slot) {
        if (entity instanceof Player player && stack.getCount() > 1) {
            cashIn(level, player, stack);
        }
    }

    private void cashIn(Level level, Player player, ItemStack stack) {
        if (level.isClientSide())
            return;

        DataUtils.getVariables(player).ifPresent(vars -> {
            vars.setCoins(vars.getCoins() + value);
            vars.sync(player);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.COIN_PICKUP_1.get(), SoundSource.PLAYERS, 1.0f, 1.0f);

            // Take any coin like Classic did, or each stack would keep its last one
            player.getInventory().clearOrCountMatchingItems(
                    s -> s.getItem() == stack.getItem(), 1, player.inventoryMenu.getCraftSlots());
        });
    }
}
