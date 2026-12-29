package mc.sayda.creraces.item;

import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Holds up to {@link Ammo#MAGAZINE_ROUNDS} rounds. Right-click with bullets in the other hand to
 * load one, or sneak to fill it up. The rounds are the item's damage value, so it's crafted empty
 * and the bar shows how full it is.
 */
public class AmmoMagazineItem extends Item {
    private static final int BAR_COLOR = 0xE0B040;

    public AmmoMagazineItem(Properties properties) {
        super(properties);
    }

    public static int rounds(ItemStack magazine) {
        return magazine.getDamageValue();
    }

    public static void setRounds(ItemStack magazine, int rounds) {
        magazine.setDamageValue(Math.max(0, Math.min(Ammo.MAGAZINE_ROUNDS, rounds)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack magazine = player.getItemInHand(hand);
        ItemStack bullets = player.getItemInHand(hand == InteractionHand.MAIN_HAND
                ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!bullets.is(ModItems.BULLETS.get())) {
            return InteractionResultHolder.pass(magazine);
        }
        if (!level.isClientSide()) {
            int room = Ammo.MAGAZINE_ROUNDS - rounds(magazine);
            int loaded = Ammo.draw(bullets, room, player.isShiftKeyDown(), player.getAbilities().instabuild);
            if (loaded == 0) {
                player.displayClientMessage(Component.translatable("msg.creraces.ammo.magazine_full"), true);
            } else {
                setRounds(magazine, rounds(magazine) + loaded);
                level.playSound(null, player.blockPosition(), ModSounds.COIN_PICKUP_2.get(), SoundSource.PLAYERS,
                        1.0f, 1.2f);
                player.displayClientMessage(Component.translatable("msg.creraces.ammo.rounds",
                        rounds(magazine), Ammo.MAGAZINE_ROUNDS), true);
            }
        }
        return InteractionResultHolder.sidedSuccess(magazine, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.translatable("msg.creraces.ammo.rounds", rounds(stack), Ammo.MAGAZINE_ROUNDS)
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return rounds(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * rounds(stack) / Ammo.MAGAZINE_ROUNDS);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    // The damage is its ammo, so it can't be repaired or enchanted
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairWith) {
        return false;
    }
}
