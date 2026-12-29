package mc.sayda.creraces.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** For MiniPickPacket. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface PickItemInvoker {
    @Invoker("tryPickItem")
    void creraces$tryPickItem(ItemStack stack);

    @Invoker("addBlockDataToItem")
    static void creraces$addBlockDataToItem(BlockState state, ServerLevel level, BlockPos pos, ItemStack stack) {
        throw new UnsupportedOperationException("Mixin not applied");
    }
}
