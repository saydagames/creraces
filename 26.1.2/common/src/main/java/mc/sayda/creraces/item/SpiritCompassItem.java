package mc.sayda.creraces.item;

import mc.sayda.creraces.util.ItemNbt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.function.Consumer;

/**
 * A compass to a torii gate. Sneak-ring a finished bell to bind it, right-click to read it. Spins
 * if unbound or in another dimension.
 */
public class SpiritCompassItem extends Item {
    private static final String TAG_HAS_TARGET = "HasTarget";
    private static final String TAG_X = "TargetX";
    private static final String TAG_Y = "TargetY";
    private static final String TAG_Z = "TargetZ";
    private static final String TAG_DIMENSION = "TargetDim";

    public SpiritCompassItem(Properties properties) {
        super(properties);
    }

    /** Called by the torii bell. */
    public static void bindTo(ItemStack stack, Level level, BlockPos pos) {
        ItemNbt.mutate(stack, tag -> {
            tag.putInt(TAG_X, pos.getX());
            tag.putInt(TAG_Y, pos.getY());
            tag.putInt(TAG_Z, pos.getZ());
            tag.putString(TAG_DIMENSION, level.dimension().identifier().toString());
            tag.putBoolean(TAG_HAS_TARGET, true);
        });
    }

    /** From 0 to 1 as for vanilla's compass: 0 is ahead and 0.25 to the right. Item frames use their own facing. */
    public static float needleAngle(ItemStack stack, @Nullable Level level, @Nullable ItemOwner owner) {
        if (owner == null) {
            return 0f;
        }
        Level world = level != null ? level : owner.level();
        CompoundTag tag = ItemNbt.get(stack);
        boolean sameDim = world.dimension().identifier().toString().equals(tag.getStringOr(TAG_DIMENSION, ""));
        if (!tag.getBooleanOr(TAG_HAS_TARGET, false) || !sameDim) {
            return (world.getGameTime() % 32) / 32f;
        }
        double dx = tag.getIntOr(TAG_X, 0) + 0.5 - owner.position().x;
        double dz = tag.getIntOr(TAG_Z, 0) + 0.5 - owner.position().z;
        // atan2 starts at east and yaw at south, hence the quarter turn
        double bearing = Math.atan2(dz, dx) / (Math.PI * 2) - 0.25;
        double facing = owner.getVisualRotationYInDegrees() / 360.0;
        return Mth.positiveModulo((float) (bearing - facing), 1.0F);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return ItemNbt.get(stack).getBooleanOr(TAG_HAS_TARGET, false);
    }

    /** Shows what the compass is bound to. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide()) {
            player.sendOverlayMessage(trackingMessage(ItemNbt.get(stack)));
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
            Consumer<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = ItemNbt.get(stack);
        if (tag.getBooleanOr(TAG_HAS_TARGET, false)) {
            tooltip.accept(Component.translatable("item.creraces.spirit_compass.tracking",
                    tag.getIntOr(TAG_X, 0), tag.getIntOr(TAG_Y, 0), tag.getIntOr(TAG_Z, 0))
                    .withStyle(ChatFormatting.GRAY));
            tooltip.accept(Component.translatable("item.creraces.spirit_compass.tracking_dim",
                    tag.getStringOr(TAG_DIMENSION, "")).withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.accept(Component.translatable("item.creraces.spirit_compass.unbound")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    private static Component trackingMessage(CompoundTag tag) {
        if (!tag.getBooleanOr(TAG_HAS_TARGET, false)) {
            return Component.translatable("item.creraces.spirit_compass.unbound");
        }
        return Component.translatable("item.creraces.spirit_compass.tracking_actionbar", tag.getIntOr(TAG_X, 0),
                tag.getIntOr(TAG_Y, 0), tag.getIntOr(TAG_Z, 0), tag.getStringOr(TAG_DIMENSION, ""));
    }
}
