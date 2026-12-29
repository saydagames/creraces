package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.mixin.PickItemInvoker;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * C2S: picks the block in a slot, since the server doesn't know which one the player looks at. Only
 * checks the reach.
 */
@SuppressWarnings("null")
public class MiniPickPacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CreRaces.MODID, "mini_pick");

    private final BlockPos hostPos;
    private final int slotX, slotY, slotZ;
    private final boolean includeData;

    public MiniPickPacket(BlockPos hostPos, int slotX, int slotY, int slotZ, boolean includeData) {
        this.hostPos = hostPos;
        this.slotX = slotX;
        this.slotY = slotY;
        this.slotZ = slotZ;
        this.includeData = includeData;
    }

    public MiniPickPacket(FriendlyByteBuf buf) {
        this.hostPos = buf.readBlockPos();
        this.slotX = buf.readByte();
        this.slotY = buf.readByte();
        this.slotZ = buf.readByte();
        this.includeData = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(hostPos);
        buf.writeByte(slotX);
        buf.writeByte(slotY);
        buf.writeByte(slotZ);
        buf.writeBoolean(includeData);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext ctx = contextSupplier.get();
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer player) {
                pick(player, hostPos, slotX, slotY, slotZ, includeData);
            }
        });
    }

    /**
     * Like vanilla: from the inventory, or a new stack with infinite materials. {@code includeData}
     * adds its block entity data.
     */
    public static void pick(ServerPlayer player, BlockPos hostPos, int slotX, int slotY, int slotZ,
            boolean includeData) {
        ServerLevel level = player.level();
        if (!player.isWithinBlockInteractionRange(hostPos, 1.0) || !level.isLoaded(hostPos)
                || !MiniBuildRequests.isInGrid(slotX) || !MiniBuildRequests.isInGrid(slotY)
                || !MiniBuildRequests.isInGrid(slotZ)
                || !(level.getBlockEntity(hostPos) instanceof MiniBlockEntity mini)) {
            return;
        }
        BlockState slot = mini.getSlot(slotX, slotY, slotZ);
        if (slot.isAir()) {
            return;
        }
        boolean withData = includeData && player.hasInfiniteMaterials();
        ItemStack picked = SlotView.run(level, hostPos, slotX, slotY, slotZ, slotPos -> {
            ItemStack stack = slot.getCloneItemStack(level, slotPos, withData);
            if (withData && !stack.isEmpty()) {
                PickItemInvoker.creraces$addBlockDataToItem(slot, level, slotPos, stack);
            }
            return stack;
        });
        if (!picked.isEmpty()) {
            ((PickItemInvoker) player.connection).creraces$tryPickItem(picked);
        }
    }
}
