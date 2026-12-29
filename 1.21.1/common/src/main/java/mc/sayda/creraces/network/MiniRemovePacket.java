package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.config.CreRacesConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * C2S: starts mining a slot, or breaks it. The start is only sent with timed mining, to check the
 * time (see ScaledMining).
 */
@SuppressWarnings("null")
public class MiniRemovePacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID, "mini_remove");

    private final BlockPos hostPos;
    private final int slotX, slotY, slotZ;
    private final boolean finished;

    public MiniRemovePacket(BlockPos hostPos, int slotX, int slotY, int slotZ, boolean finished) {
        this.hostPos = hostPos;
        this.slotX = slotX;
        this.slotY = slotY;
        this.slotZ = slotZ;
        this.finished = finished;
    }

    public MiniRemovePacket(FriendlyByteBuf buf) {
        this.hostPos = buf.readBlockPos();
        this.slotX = buf.readByte();
        this.slotY = buf.readByte();
        this.slotZ = buf.readByte();
        this.finished = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(hostPos);
        buf.writeByte(slotX);
        buf.writeByte(slotY);
        buf.writeByte(slotZ);
        buf.writeBoolean(finished);
    }

    public void handle(Supplier<NetworkManager.PacketContext> ctxSupplier) {
        var ctx = ctxSupplier.get();
        ctx.queue(() -> {
            if (!(ctx.getPlayer() instanceof ServerPlayer serverPlayer))
                return;
            if (!MiniBuildRequests.canTarget(serverPlayer, hostPos, slotX, slotY, slotZ, "MiniRemovePacket"))
                return;

            ServerLevel level = serverPlayer.serverLevel();
            if (!(level.getBlockEntity(hostPos) instanceof MiniBlockEntity mini))
                return;
            if (!finished) {
                ScaledMining.started(serverPlayer, hostPos, MiniBlockEntity.toIndex(slotX, slotY, slotZ));
                return;
            }

            BlockState removed = mini.getSlot(slotX, slotY, slotZ);
            if (removed.isAir())
                return;
            boolean survival = !serverPlayer.isCreative();
            boolean timed = survival && CreRacesConfig.MINI_TIMED_MINING.get();
            if (survival && !mayBreak(serverPlayer, level, removed, timed)) {
                // Undo it on the client
                BlockState hostState = level.getBlockState(hostPos);
                level.sendBlockUpdated(hostPos, hostState, hostState, Block.UPDATE_CLIENTS);
                return;
            }

            // No drops without the right tool
            boolean harvested = !timed || serverPlayer.hasCorrectToolForDrops(removed);
            boolean silkTouch = CreRacesConfig.MINI_SILK_TOUCH.get();
            ItemStack tool = ScaledMining.dropTool(serverPlayer);

            // The block's own code removes its other half and spills its contents. Drops are
            // calculated here for the held tool or silk touch, including the other half's
            List<ItemStack> spilled = new ArrayList<>();
            List<ItemStack> taken = SlotView.runWithoutDrops(level, hostPos, slotX, slotY, slotZ, spilled, pos -> {
                BlockState state = level.getBlockState(pos);
                List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), serverPlayer,
                        tool);
                state.getBlock().playerWillDestroy(level, pos, state, serverPlayer);
                if (level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL)) {
                    state.getBlock().destroy(level, pos, state);
                }
                // Such as experience from ores
                if (survival && harvested && !silkTouch) {
                    state.spawnAfterBreak(level, pos, tool, true);
                }
                return drops;
            });
            if (timed) {
                ScaledMining.afterMining(serverPlayer, hostPos, slotX, slotY, slotZ, removed, harvested);
            }
            // Nothing in creative, except for what a chest spills
            if (!survival || !harvested) {
                return;
            }
            // Silk touch gives the block itself if it has no drops
            Item own = removed.getBlock().asItem();
            if (silkTouch && taken.isEmpty() && spilled.stream().noneMatch(stack -> stack.is(own))) {
                taken = List.of(new ItemStack(own));
            }
            for (ItemStack stack : taken) {
                if (CreRacesConfig.MINI_BREAK_DROPS_ITEMS.get()) {
                    SlotView.dropAtSlot(level, hostPos, slotX, slotY, slotZ, stack);
                } else if (!stack.isEmpty() && !serverPlayer.getInventory().add(stack)) {
                    ItemEntity itemEntity = new ItemEntity(level, serverPlayer.getX(), serverPlayer.getY(),
                            serverPlayer.getZ(), stack);
                    itemEntity.setDefaultPickUpDelay();
                    level.addFreshEntity(itemEntity);
                }
            }
        });
    }

    /** Checks for unbreakable blocks and the mining time. */
    private boolean mayBreak(ServerPlayer player, ServerLevel level, BlockState state, boolean timed) {
        if (CreRacesConfig.MINI_RESPECT_HARDNESS.get()
                && SlotView.run(level, hostPos, slotX, slotY, slotZ, pos -> state.getDestroySpeed(level, pos)) < 0) {
            return false;
        }
        return !timed || ScaledMining.minedLongEnough(player, hostPos, slotX, slotY, slotZ, state);
    }
}
