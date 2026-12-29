package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.MiniBlockBlacklist;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** C2S: places the held block in a slot. */
@SuppressWarnings("null")
public class MiniPlacePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "mini_place");

    private final BlockPos hostPos;
    private final int slotX, slotY, slotZ;
    private final Direction clickedFace;
    private final Vec3 hitPos;
    private final ResourceLocation blockId;

    public MiniPlacePacket(BlockPos hostPos, int slotX, int slotY, int slotZ,
            Direction clickedFace, Vec3 hitPos,
            ResourceLocation blockId) {
        this.hostPos = hostPos;
        this.slotX = slotX;
        this.slotY = slotY;
        this.slotZ = slotZ;
        this.clickedFace = clickedFace;
        this.hitPos = hitPos;
        this.blockId = blockId;
    }

    public MiniPlacePacket(FriendlyByteBuf buf) {
        this.hostPos = buf.readBlockPos();
        this.slotX = buf.readByte();
        this.slotY = buf.readByte();
        this.slotZ = buf.readByte();
        this.clickedFace = buf.readEnum(Direction.class);
        this.hitPos = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
        this.blockId = buf.readResourceLocation();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(hostPos);
        buf.writeByte(slotX);
        buf.writeByte(slotY);
        buf.writeByte(slotZ);
        buf.writeEnum(clickedFace);
        buf.writeDouble(hitPos.x);
        buf.writeDouble(hitPos.y);
        buf.writeDouble(hitPos.z);
        buf.writeResourceLocation(blockId);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctxSupplier) {
        var ctx = ctxSupplier.get();
        ctx.queue(() -> {
            if (ctx.getPlayer() instanceof ServerPlayer serverPlayer) {
                place(serverPlayer, hostPos, slotX, slotY, slotZ, clickedFace, hitPos, blockId);
            }
        });
    }

    /** Places the block next to the clicked slot. Called by MiniUsePacket if using the slot did nothing. */
    static void placeBeside(ServerPlayer player, InteractionHand hand, Direction face, Vec3 hit) {
        if (!(player.getItemInHand(hand).getItem() instanceof BlockItem blockItem)) {
            return;
        }
        Vec3 target = hit.add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.125));
        place(player, BlockPos.containing(target), MiniBlockEntity.clampSlot(target.x),
                MiniBlockEntity.clampSlot(target.y), MiniBlockEntity.clampSlot(target.z), face, hit,
                BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()));
    }

    private static void place(ServerPlayer serverPlayer, BlockPos hostPos, int slotX, int slotY, int slotZ,
            Direction clickedFace, Vec3 hitPos, ResourceLocation blockId) {
        if (!MiniBuildRequests.canTarget(serverPlayer, hostPos, slotX, slotY, slotZ, "MiniPlacePacket"))
            return;
        if (!placeInSlot(serverPlayer, hostPos, slotX, slotY, slotZ, clickedFace, hitPos, blockId)) {
            // The client already shows it (see MiniBlockPlaceMixin), so undo that
            MiniBuildRequests.sendSpot(serverPlayer, hostPos);
        }
    }

    /** Returns false if the block wasn't placed. */
    private static boolean placeInSlot(ServerPlayer serverPlayer, BlockPos hostPos, int slotX, int slotY,
            int slotZ, Direction clickedFace, Vec3 hitPos, ResourceLocation blockId) {
        ServerLevel level = serverPlayer.serverLevel();
        Block block = BuiltInRegistries.BLOCK.get(blockId);
        if (block == Blocks.AIR) {
            CreRaces.LOGGER.warn("MiniPlacePacket: unknown block {}", blockId);
            return false;
        }
        if (!MiniBlockBlacklist.isAllowed(block)) {
            CreRaces.LOGGER.warn("MiniPlacePacket: block {} is blacklisted", blockId);
            return false;
        }
        // Grass and the like are replaced
        BlockState current = MiniBlockEntity.getSlotGlobal(level, hostPos, slotX, slotY, slotZ);
        if (!current.isAir() && !current.canBeReplaced()) {
            return false;
        }

        InteractionHand hand = findHandHolding(serverPlayer, blockId);
        if (hand == null) {
            CreRaces.LOGGER.warn("MiniPlacePacket: rejected, player {} is not holding {}",
                    serverPlayer.getName().getString(), blockId);
            return false;
        }
        ItemStack held = serverPlayer.getItemInHand(hand);
        if (!(held.getItem() instanceof BlockItem blockItem)) {
            return false;
        }

        // Vanilla's own placement code, which also handles attaching, doors, beds, block entity
        // data and using up the item
        InteractionResult result = SlotView.run(level, hostPos, slotX, slotY, slotZ, pos -> blockItem.place(
                SlotView.placementContext(serverPlayer, hand, held, hostPos, hitPos, clickedFace, pos)));
        if (!result.consumesAction()) {
            return false;
        }
        if (level.getBlockEntity(hostPos) instanceof MiniBlockEntity mini) {
            mini.setFullScale(slotX, slotY, slotZ, DataUtils.getVariables(serverPlayer)
                    .map(IPlayerVariables::isMiniBuildFullScale).orElse(false));
        }
        CreRaces.LOGGER.debug("MiniPlacePacket: placed {} for {} at {} slot {},{},{}", blockId,
                serverPlayer.getName().getString(), hostPos, slotX, slotY, slotZ);
        return true;
    }

    /** Tries this hand first, then the others. Null if neither has the block. */
    private static InteractionHand findHandHolding(ServerPlayer player, ResourceLocation blockId) {
        InteractionHand usedHand = player.getUsedItemHand();
        if (holdsBlock(player.getItemInHand(usedHand), blockId)) return usedHand;
        if (holdsBlock(player.getMainHandItem(), blockId)) return InteractionHand.MAIN_HAND;
        if (holdsBlock(player.getOffhandItem(), blockId)) return InteractionHand.OFF_HAND;
        return null;
    }

    private static boolean holdsBlock(ItemStack stack, ResourceLocation blockId) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem
                && BuiltInRegistries.BLOCK.getKey(blockItem.getBlock()).equals(blockId);
    }
}
