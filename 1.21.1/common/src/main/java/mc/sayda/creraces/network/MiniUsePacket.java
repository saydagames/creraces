package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * C2S: a right-click on a mini block, or on an empty slot with a bucket. With placeIfUnused the
 * held block is placed if the clicked one did nothing.
 */
@SuppressWarnings("null")
public class MiniUsePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "mini_use");

    private final BlockPos hostPos;
    private final int slotX, slotY, slotZ;
    private final InteractionHand hand;
    private final Direction face;
    private final Vec3 hit;
    private final boolean placeIfUnused;

    public MiniUsePacket(BlockPos hostPos, int slotX, int slotY, int slotZ, InteractionHand hand,
            Direction face, Vec3 hit, boolean placeIfUnused) {
        this.placeIfUnused = placeIfUnused;
        this.face = face;
        this.hit = hit;
        this.hostPos = hostPos;
        this.slotX = slotX;
        this.slotY = slotY;
        this.slotZ = slotZ;
        this.hand = hand;
    }

    public MiniUsePacket(FriendlyByteBuf buf) {
        this.hostPos = buf.readBlockPos();
        this.slotX = buf.readByte();
        this.slotY = buf.readByte();
        this.slotZ = buf.readByte();
        this.hand = buf.readEnum(InteractionHand.class);
        this.face = buf.readEnum(Direction.class);
        this.hit = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        this.placeIfUnused = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(hostPos);
        buf.writeByte(slotX);
        buf.writeByte(slotY);
        buf.writeByte(slotZ);
        buf.writeEnum(hand);
        buf.writeEnum(face);
        buf.writeDouble(hit.x);
        buf.writeDouble(hit.y);
        buf.writeDouble(hit.z);
        buf.writeBoolean(placeIfUnused);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext ctx = contextSupplier.get();
        ctx.queue(() -> {
            if (!(ctx.getPlayer() instanceof ServerPlayer player))
                return;
            if (!MiniBuildRequests.canTarget(player, hostPos, slotX, slotY, slotZ, "MiniUsePacket"))
                return;

            ServerLevel level = player.serverLevel();
            BlockState host = level.getBlockState(hostPos);
            MiniBlockEntity mini = level.getBlockEntity(hostPos) instanceof MiniBlockEntity found ? found : null;
            if (mini == null || mini.getSlot(slotX, slotY, slotZ).isAir()) {
                // Buckets can be poured into empty slots. Creates the mini block if there isn't one yet
                if (host.is(ModBlocks.MINI_BLOCK.get()) || host.canBeReplaced()) {
                    MiniBlockEntity.useBucket(level, hostPos, player, hand, slotX, slotY, slotZ, face, hit);
                }
                return;
            }

            InteractionResult result = mini.handleSlotUse(player, hand, slotX, slotY, slotZ, face, hit);
            if (placeIfUnused && !result.consumesAction()) {
                MiniPlacePacket.placeBeside(player, hand, face, hit);
            }
        });
    }
}
