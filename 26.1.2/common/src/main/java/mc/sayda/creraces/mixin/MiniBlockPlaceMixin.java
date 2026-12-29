package mc.sayda.creraces.mixin;

import mc.sayda.creraces.block.entity.MiniBlockEntity;
import mc.sayda.creraces.block.scaled.ScaledMining;
import mc.sayda.creraces.block.scaled.SlotView;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.MiniBlockBlacklist;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.MiniPlacePacket;
import mc.sayda.creraces.network.MiniRemovePacket;
import mc.sayda.creraces.network.MiniUsePacket;
import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clicks for mini building. Changes show on the client right away, the packets then do them on the server. */
@Mixin(MultiPlayerGameMode.class)
public class MiniBlockPlaceMixin {

    @Unique
    private long creraces$lastMiniInteractionTime = 0;
    // For timed mining
    @Unique
    private BlockPos creraces$miningHost;
    @Unique
    private int creraces$miningSlot = -1;
    @Unique
    private float creraces$miningProgress;
    @Unique
    private int creraces$miningTicks;
    @Unique
    private int creraces$miningDelay;
    // Same as vanilla's, in ticks
    @Unique
    private static final int creraces$BREAK_DELAY = 5;

    @Inject(method = "useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$interceptMiniBlockPlace(
            LocalPlayer player, InteractionHand hand, BlockHitResult hitResult,
            CallbackInfoReturnable<InteractionResult> cir) {

        if (!CreRacesConfig.MINI_BUILD_ENABLED.get())
            return;

        if (!DataUtils.canInteractWithMiniBuild(player)) {
            // Don't let vanilla use the holder either
            if (player.level().getBlockState(hitResult.getBlockPos()).is(ModBlocks.MINI_BLOCK.get())) {
                cir.setReturnValue(InteractionResult.SUCCESS);
            }
            return;
        }
        if (!creraces$miniBuilding(player)) {
            return;
        }

        ItemStack held = player.getItemInHand(hand);
        BlockPos hitPos = hitResult.getBlockPos();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;
        boolean placing = held.getItem() instanceof BlockItem;

        if (held.is(Items.BUCKET) && creraces$scoopMiniFluid(player, hand)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
            return;
        }

        if (minecraft.level.getBlockState(hitPos).is(ModBlocks.MINI_BLOCK.get())) {
            Vec3 normal = Vec3.atLowerCornerOf(hitResult.getDirection().getUnitVec3i());
            Vec3 hitCenter = hitResult.getLocation().subtract(normal.scale(0.005));

            int slotX = MiniBlockEntity.clampSlot(hitCenter.x);
            int slotY = MiniBlockEntity.clampSlot(hitCenter.y);
            int slotZ = MiniBlockEntity.clampSlot(hitCenter.z);

            if (minecraft.level.getBlockEntity(hitPos) instanceof MiniBlockEntity mini) {
                BlockState slotState = mini.getSlot(slotX, slotY, slotZ);
                if (placing && (slotState.isAir() || slotState.canBeReplaced())) {
                    // Grass and the like are replaced
                    creraces$place(player, hand, hitResult, hitPos, slotX, slotY, slotZ, true);
                    cir.setReturnValue(InteractionResult.SUCCESS);
                    return;
                }

                // As in vanilla, use the block first unless sneaking with an item. If that does
                // nothing the server places the held block
                boolean useFirst = !player.isSecondaryUseActive()
                        || (player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty());
                if (!slotState.isAir() && (useFirst || !placing)) {
                    InteractionResult predicted = mini.handleSlotUse(player, hand, slotX, slotY, slotZ,
                            hitResult.getDirection(), hitResult.getLocation());
                    BoundaryHandler.sendMiniUse(new MiniUsePacket(hitPos, slotX, slotY, slotZ, hand,
                            hitResult.getDirection(), hitResult.getLocation(), placing));
                    if (placing && !predicted.consumesAction()) {
                        creraces$placeBeside(player, hand, hitResult, false);
                    }
                    cir.setReturnValue(InteractionResult.SUCCESS);
                    return;
                }
            }

            if (!placing) {
                BoundaryHandler.sendMiniUse(new MiniUsePacket(hitPos, slotX, slotY, slotZ, hand,
                        hitResult.getDirection(), hitResult.getLocation(), false));
                cir.setReturnValue(InteractionResult.SUCCESS);
                return;
            }
        }

        if (placing && creraces$placeBeside(player, hand, hitResult, true)) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    /** Buckets that weren't used on a block. Empty ones pick up mini fluids, full ones pour into the slot in front. */
    @Inject(method = "useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            at = @At("HEAD"), cancellable = true)
    private void creraces$useMiniBucket(Player player, InteractionHand hand,
            CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack held = player.getItemInHand(hand);
        if (!(player instanceof LocalPlayer local) || !(held.getItem() instanceof BucketItem)
                || !creraces$miniBuilding(local)) {
            return;
        }
        boolean used = held.is(Items.BUCKET) ? creraces$scoopMiniFluid(local, hand)
                : Minecraft.getInstance().hitResult instanceof BlockHitResult clicked
                        && clicked.getType() == HitResult.Type.BLOCK && creraces$pourBeside(local, hand, clicked);
        if (used) {
            cir.setReturnValue(InteractionResult.SUCCESS);
        }
    }

    /** Whether mini build is on and allowed here. Never in Adventure mode. */
    @Unique
    private static boolean creraces$miniBuilding(LocalPlayer player) {
        if (!CreRacesConfig.MINI_BUILD_ENABLED.get() || !player.mayBuild()
                || !DataUtils.canInteractWithMiniBuild(player)) {
            return false;
        }
        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        return vars != null && vars.isMiniBuild() && !CreRacesConfig.MINI_BUILD_DIMENSION_BLACKLIST.get()
                .contains(player.level().dimension().identifier().toString());
    }

    /** Fluids have no outline, so vanilla doesn't find them. Only counts if it's closer than the block. */
    @Unique
    private static boolean creraces$scoopMiniFluid(LocalPlayer player, InteractionHand hand) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        HitResult aimed = Minecraft.getInstance().hitResult;
        double nearest = aimed != null && aimed.getType() != HitResult.Type.MISS
                ? aimed.getLocation().distanceToSqr(from) : Double.MAX_VALUE;
        BlockHitResult best = null;
        float scale = 1F / MiniBlockEntity.SIZE;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(Math.min(from.x, to.x), Math.min(from.y, to.y),
                Math.min(from.z, to.z)), BlockPos.containing(Math.max(from.x, to.x), Math.max(from.y, to.y),
                Math.max(from.z, to.z)))) {
            if (!(player.level().getBlockEntity(pos) instanceof MiniBlockEntity mini)) {
                continue;
            }
            for (int i = 0; i < MiniBlockEntity.TOTAL; i++) {
                int x = i % MiniBlockEntity.SIZE;
                int y = i / MiniBlockEntity.SIZE % MiniBlockEntity.SIZE;
                int z = i / (MiniBlockEntity.SIZE * MiniBlockEntity.SIZE);
                FluidState fluid = mini.getSlot(x, y, z).getFluidState();
                if (!fluid.isSource()) {
                    continue;
                }
                BlockHitResult hit = Shapes.box(x * scale, y * scale, z * scale, (x + 1) * scale,
                        (y + fluid.getOwnHeight()) * scale, (z + 1) * scale).clip(from, to, mini.getBlockPos());
                if (hit != null && hit.getLocation().distanceToSqr(from) < nearest) {
                    nearest = hit.getLocation().distanceToSqr(from);
                    best = hit;
                }
            }
        }
        if (best == null) {
            return false;
        }
        Vec3 inward = Vec3.atLowerCornerOf(best.getDirection().getUnitVec3i()).scale(0.005);
        Vec3 inside = best.getLocation().subtract(inward);
        BoundaryHandler.sendMiniUse(new MiniUsePacket(best.getBlockPos(), MiniBlockEntity.clampSlot(inside.x),
                MiniBlockEntity.clampSlot(inside.y), MiniBlockEntity.clampSlot(inside.z), hand,
                best.getDirection(), best.getLocation(), false));
        return true;
    }

    /** Pours a bucket next to a normal block, or into a replaceable one. */
    @Unique
    private static boolean creraces$pourBeside(LocalPlayer player, InteractionHand hand, BlockHitResult clicked) {
        Level level = player.level();
        BlockState clickedState = level.getBlockState(clicked.getBlockPos());
        if (clickedState.is(ModBlocks.MINI_BLOCK.get())) {
            return false;
        }
        Vec3 normal = Vec3.atLowerCornerOf(clicked.getDirection().getUnitVec3i());
        Vec3 target = clickedState.canBeReplaced() ? clicked.getLocation().subtract(normal.scale(0.005))
                : clicked.getLocation().add(normal.scale(0.125));
        BlockPos host = BlockPos.containing(target);
        BlockState hostState = level.getBlockState(host);
        if (!hostState.is(ModBlocks.MINI_BLOCK.get()) && !hostState.canBeReplaced()) {
            return false;
        }
        BoundaryHandler.sendMiniUse(new MiniUsePacket(host, MiniBlockEntity.clampSlot(target.x),
                MiniBlockEntity.clampSlot(target.y), MiniBlockEntity.clampSlot(target.z), hand,
                clicked.getDirection(), clicked.getLocation(), false));
        return true;
    }

    /**
     * Places the held block next to the clicked face, or in a replaceable block. Returns false to
     * leave the click to vanilla, if the block can't be mini or a normal one is in the way.
     */
    @Unique
    private boolean creraces$placeBeside(LocalPlayer player, InteractionHand hand, BlockHitResult hitResult,
            boolean send) {
        Minecraft minecraft = Minecraft.getInstance();
        Block heldBlock = ((BlockItem) player.getItemInHand(hand).getItem()).getBlock();
        if (!MiniBlockBlacklist.isAllowed(heldBlock)) {
            return false;
        }

        Vec3 placeNormal = Vec3.atLowerCornerOf(hitResult.getDirection().getUnitVec3i());
        Vec3 hitLocation = hitResult.getLocation();
        Vec3 newCenter = minecraft.level.getBlockState(hitResult.getBlockPos()).canBeReplaced()
                ? hitLocation.subtract(placeNormal.scale(0.005))
                : hitLocation.add(placeNormal.scale(0.125));

        BlockPos hostPos = BlockPos.containing(newCenter.x, newCenter.y, newCenter.z);
        int slotX = MiniBlockEntity.clampSlot(newCenter.x);
        int slotY = MiniBlockEntity.clampSlot(newCenter.y);
        int slotZ = MiniBlockEntity.clampSlot(newCenter.z);

        BlockState hostState = minecraft.level.getBlockState(hostPos);
        if (hostState.is(ModBlocks.MINI_BLOCK.get())) {
            if (minecraft.level.getBlockEntity(hostPos) instanceof MiniBlockEntity mini) {
                BlockState targetSlotState = mini.getSlot(slotX, slotY, slotZ);
                if (!targetSlotState.isAir() && !targetSlotState.canBeReplaced()) {
                    return true;
                }
            }
        } else if (!hostState.canBeReplaced()) {
            return false;
        }

        creraces$place(player, hand, hitResult, hostPos, slotX, slotY, slotZ, send);
        return true;
    }

    /**
     * Shows the block right away and tells the server, unless it already knows. The state is
     * decided before the mini block exists, like on the server, or it could see different light and
     * allow a mushroom there.
     */
    @Unique
    private void creraces$place(LocalPlayer player, InteractionHand hand, BlockHitResult hitResult,
            BlockPos hostPos, int slotX, int slotY, int slotZ, boolean send) {
        ItemStack held = player.getItemInHand(hand);
        Block heldBlock = ((BlockItem) held.getItem()).getBlock();
        creraces$lastMiniInteractionTime = Util.getMillis();
        if (send) {
            BoundaryHandler.sendMiniPlace(new MiniPlacePacket(hostPos, slotX, slotY, slotZ,
                    hitResult.getDirection(), hitResult.getLocation(), BuiltInRegistries.BLOCK.getKey(heldBlock)));
        }
        Level level = player.level();
        BlockItem blockItem = (BlockItem) held.getItem();
        BlockState predicted = SlotView.run(level, hostPos, slotX, slotY, slotZ, pos -> {
            BlockPlaceContext context = blockItem.updatePlacementContext(SlotView.placementContext(player, hand,
                    held, hostPos, hitResult.getLocation(), hitResult.getDirection(), pos));
            return context == null || !context.getClickedPos().equals(pos) ? null
                    : ((BlockItemAccessor) blockItem).creraces$getPlacementState(context);
        });
        if (predicted == null) {
            return;
        }
        // The server confirms or removes it
        if (!level.getBlockState(hostPos).is(ModBlocks.MINI_BLOCK.get())) {
            level.setBlock(hostPos, ModBlocks.MINI_BLOCK.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        if (level.getBlockEntity(hostPos) instanceof MiniBlockEntity mini) {
            mini.setSlot(slotX, slotY, slotZ, predicted);
        }
    }

    @Inject(method = "startDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$interceptMiniBlockStartBreak(BlockPos pos, Direction face,
            CallbackInfoReturnable<Boolean> cir) {
        if (creraces$handleMiniBreak(pos, true)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "continueDestroyBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z",
            at = @At("HEAD"), cancellable = true)
    private void creraces$interceptMiniBlockContinueBreak(BlockPos pos, Direction face,
            CallbackInfoReturnable<Boolean> cir) {
        if (creraces$handleMiniBreak(pos, false)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "stopDestroyBlock()V", at = @At("HEAD"))
    private void creraces$stopMiningSlot(CallbackInfo ci) {
        creraces$stopMining();
    }

    /**
     * Breaks slots of a mini block, with vanilla's timing. With timed mining (see ScaledMining) it
     * takes as long as it should, in creative there is a short pause between slots. Without it each
     * click breaks one.
     */
    @Unique
    private boolean creraces$handleMiniBreak(BlockPos pos, boolean isStart) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !creraces$miniBuilding(player) || !(minecraft.hitResult instanceof BlockHitResult bhr))
            return false;

        Level level = minecraft.level;
        if (!level.getBlockState(pos).is(ModBlocks.MINI_BLOCK.get())) {
            creraces$stopMining();
            return false;
        }
        if (!(level.getBlockEntity(pos) instanceof MiniBlockEntity mini))
            return true;

        Vec3 normal = Vec3.atLowerCornerOf(bhr.getDirection().getUnitVec3i());
        Vec3 hitCenter = bhr.getLocation().subtract(normal.scale(0.005));
        int slotX = MiniBlockEntity.clampSlot(hitCenter.x);
        int slotY = MiniBlockEntity.clampSlot(hitCenter.y);
        int slotZ = MiniBlockEntity.clampSlot(hitCenter.z);
        BlockState state = mini.getSlot(slotX, slotY, slotZ);

        // The pause is only for holding the button
        if (!isStart && creraces$miningDelay > 0) {
            creraces$miningDelay--;
            return true;
        }
        if (player.isCreative()) {
            if (!state.isAir()) {
                creraces$breakSlot(mini, pos, slotX, slotY, slotZ);
                creraces$miningDelay = creraces$BREAK_DELAY;
            }
            return true;
        }
        ScaledMining.Rules rules = ScaledMining.clientRules();
        if (!rules.timed()) {
            boolean unbreakable = rules.respectHardness()
                    && SlotView.run(level, pos, slotX, slotY, slotZ, p -> state.getDestroySpeed(level, p)) < 0;
            if (isStart && !state.isAir() && !unbreakable && creraces$offCooldown()) {
                creraces$breakSlot(mini, pos, slotX, slotY, slotZ);
            }
            return true;
        }

        int slot = MiniBlockEntity.toIndex(slotX, slotY, slotZ);
        if (!pos.equals(creraces$miningHost) || slot != creraces$miningSlot) {
            creraces$startMining(mini, pos, slotX, slotY, slotZ, state, rules);
            return true;
        }
        if (isStart)
            return true;

        if (creraces$miningTicks++ % 4 == 0) {
            creraces$playHitSound(state, pos, slotX, slotY, slotZ);
        }
        creraces$miningProgress += ScaledMining.progressPerTick(player, level, pos, slotX, slotY, slotZ, state,
                rules.timeMultiplier());
        if (creraces$miningProgress >= 1.0F) {
            creraces$breakSlot(mini, pos, slotX, slotY, slotZ);
            creraces$stopMining();
            creraces$miningDelay = creraces$BREAK_DELAY;
        } else {
            int stage = (int) (creraces$miningProgress * 10);
            ScaledMining.showCracks(new ScaledMining.Cracks(creraces$miningHost, slot, stage));
        }
        return true;
    }

    /** Starts mining a slot, like vanilla's startDestroyBlock. Instant blocks break right away without a pause. */
    @Unique
    private void creraces$startMining(MiniBlockEntity mini, BlockPos pos, int x, int y, int z, BlockState state,
            ScaledMining.Rules rules) {
        creraces$stopMining();
        if (state.isAir())
            return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (ScaledMining.progressPerTick(player, mini.getLevel(), pos, x, y, z, state,
                rules.timeMultiplier()) >= 1.0F) {
            creraces$breakSlot(mini, pos, x, y, z);
            return;
        }
        creraces$miningHost = pos.immutable();
        creraces$miningSlot = MiniBlockEntity.toIndex(x, y, z);
        BoundaryHandler.sendMiniRemove(new MiniRemovePacket(pos, x, y, z, false));
    }

    /** Removes the slot and tells the server. */
    @Unique
    private void creraces$breakSlot(MiniBlockEntity mini, BlockPos pos, int x, int y, int z) {
        mini.setSlot(x, y, z, Blocks.AIR.defaultBlockState());
        BoundaryHandler.sendMiniRemove(new MiniRemovePacket(pos, x, y, z, true));
    }

    @Unique
    private void creraces$stopMining() {
        creraces$miningHost = null;
        creraces$miningSlot = -1;
        creraces$miningProgress = 0.0F;
        creraces$miningTicks = 0;
        ScaledMining.showCracks(null);
    }

    /** MINI_PLACEMENT_SPAM_THRESHOLD_MS, without timed mining. */
    @Unique
    private boolean creraces$offCooldown() {
        long now = Util.getMillis();
        if (now - creraces$lastMiniInteractionTime < CreRacesConfig.MINI_PLACEMENT_SPAM_THRESHOLD_MS.get()) {
            return false;
        }
        creraces$lastMiniInteractionTime = now;
        return true;
    }

    /** Every fourth tick, like vanilla. */
    @Unique
    private static void creraces$playHitSound(BlockState state, BlockPos host, int x, int y, int z) {
        SoundType sound = state.getSoundType();
        double scale = 1.0 / MiniBlockEntity.SIZE;
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.getHitSound(),
                SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F, RandomSource.create(),
                host.getX() + (x + 0.5) * scale, host.getY() + (y + 0.5) * scale, host.getZ() + (z + 0.5) * scale));
    }
}
