package mc.sayda.creraces.item;

import mc.sayda.creraces.entity.GoblinTurretEntity;
import mc.sayda.creraces.util.TargetList;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Types of entities to always target or skip. Use it on an entity to add or remove its type as a
 * target, sneak for the skip list, and sneak-use in the air to clear it. Use it on a turret to copy
 * it.
 */
public class TargetListItem extends Item {
    public TargetListItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
            InteractionHand hand) {
        if (target instanceof GoblinTurretEntity) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            // In creative this is a copy, so change the held stack
            ItemStack list = player.getItemInHand(hand);
            TargetList targets = targets(list);
            boolean alwaysTarget = !player.isShiftKeyDown();
            boolean listed = targets.toggle(target.getType(), alwaysTarget);
            setTargets(list, targets);
            String message = !listed ? "removed" : alwaysTarget ? "target" : "skip";
            player.displayClientMessage(Component.translatable("msg.creraces.target_list." + message,
                    target.getType().getDescription()), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack list = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(list);
        }
        if (!level.isClientSide()) {
            setTargets(list, new TargetList());
            player.displayClientMessage(Component.translatable("msg.creraces.target_list.cleared"), true);
        }
        return InteractionResultHolder.sidedSuccess(list, level.isClientSide());
    }

    public static TargetList targets(ItemStack list) {
        CustomData data = list.get(DataComponents.CUSTOM_DATA);
        return TargetList.load(data == null ? new CompoundTag() : data.copyTag());
    }

    private static void setTargets(ItemStack list, TargetList targets) {
        list.set(DataComponents.CUSTOM_DATA, CustomData.of(targets.save()));
    }

    @Override
    public void appendHoverText(ItemStack list, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        addTooltip(targets(list), tooltip);
    }

    private static void addTooltip(TargetList targets, List<Component> tooltip) {
        addSide(targets, true, tooltip);
        addSide(targets, false, tooltip);
        if (targets.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.creraces.target_list.hint")
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    private static void addSide(TargetList targets, boolean alwaysTarget, List<Component> tooltip) {
        List<Component> names = targets.names(alwaysTarget);
        if (names.isEmpty()) {
            return;
        }
        tooltip.add(Component.translatable("tooltip.creraces.target_list." + (alwaysTarget ? "target" : "skip"))
                .withStyle(alwaysTarget ? ChatFormatting.RED : ChatFormatting.GREEN));
        for (Component name : names) {
            tooltip.add(Component.literal("  ").append(name).withStyle(ChatFormatting.GRAY));
        }
    }
}
