package mc.sayda.creraces.block;

import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.utils.Env;
import dev.architectury.utils.EnvExecutor;
import mc.sayda.creraces.client.screen.WaypointEditorScreen;
import mc.sayda.creraces.item.SpiritCompassItem;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Sneak-clicks on a torii gate: a Spirit Compass binds to it, and kitsune can edit the waypoint.
 * Uses the click event because vanilla skips the block when a sneaking player holds something.
 */
public final class ToriiGateInteractions {

    private ToriiGateInteractions() {
    }

    public static void register() {
        InteractionEvent.RIGHT_CLICK_BLOCK.register(ToriiGateInteractions::onRightClickBlock);
    }

    private static InteractionResult onRightClickBlock(Player player, InteractionHand hand, BlockPos pos,
            Direction face) {
        // Fires once per hand, check both on the first
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        Level level = player.level();
        if (!level.getBlockState(pos).is(ModBlocks.TORII_BELL.get())) {
            return InteractionResult.PASS;
        }

        ItemStack compass = heldCompass(player);
        if (compass != null) {
            if (!level.isClientSide()) {
                SpiritCompassItem.bindTo(compass, level, pos);
                player.sendOverlayMessage(Component.translatable("item.creraces.spirit_compass.bound"));
            }
            return InteractionResult.SUCCESS;
        }

        if (RaceUtils.isKitsune(player)) {
            if (level.isClientSide()) {
                BlockPos gate = pos.immutable();
                String dimension = level.dimension().identifier().toString();
                EnvExecutor.runInEnv(Env.CLIENT, () -> () -> WaypointEditorScreen.openFor(dimension, gate));
            }
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Nullable
    private static ItemStack heldCompass(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof SpiritCompassItem) {
                return stack;
            }
        }
        return null;
    }
}
