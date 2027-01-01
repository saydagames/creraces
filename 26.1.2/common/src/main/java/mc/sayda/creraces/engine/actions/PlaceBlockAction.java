package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.block.FadingBlock;
import mc.sayda.creraces.block.RootBlock;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.util.BlockProtection;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.Scheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * Places "block" at "position" or in every free spot of a "shape", with optional "state" and "data"
 * (see BlockDataEdit). "overwrite" replaces other blocks. Fails if the same block is already there,
 * so abilities don't charge for it.
 * <p>"lifetime" removes the block after that many ticks. Only a FadingBlock remembers this across a
 * restart.
 * <p>"consume" uses up an item from the inventory, and only places blocks where they can stay.
 */
@SuppressWarnings("null")
public class PlaceBlockAction implements ActionRegistry.RaceAction {
    private final Block block;
    private final Position position;
    @Nullable
    private final AreaShape area;
    private final boolean overwrite;
    private final Map<String, String> stateChanges;
    private final List<BlockDataEdit> dataEdits;
    @Nullable
    private final ScalingValue lifetime;
    private final boolean consume;

    private PlaceBlockAction(Block block, Position position, @Nullable AreaShape area, boolean overwrite,
            Map<String, String> stateChanges, List<BlockDataEdit> dataEdits, @Nullable ScalingValue lifetime,
            boolean consume) {
        this.block = block;
        this.position = position;
        this.area = area;
        this.overwrite = overwrite;
        this.stateChanges = stateChanges;
        this.dataEdits = dataEdits;
        this.lifetime = lifetime;
        this.consume = consume;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Level level = player.level();
        if (!ModGameRules.allowsRaceGriefing(level)) {
            player.sendOverlayMessage(Component.translatable("msg.creraces.race_griefing_disabled"));
            return false;
        }
        int ticks = lifetime != null ? (int) lifetime.evaluate(player, target, slot, interactPos) : 0;
        BlockProtection protection = new BlockProtection(player);

        if (area != null) {
            AreaShape.Placed placed = area.place(player, target, slot, interactPos,
                    CreRacesConfig.AOE_MAX_RADIUS.get());
            if (placed == null) {
                return false;
            }
            boolean placedAny = false;
            for (BlockPos pos : placed.blocks()) {
                placedAny |= placeAt(level, pos, player, target, slot, interactPos, ticks, protection);
            }
            protection.tellIfRefused();
            return placedAny;
        }

        BlockPos pos = position.resolveBlock(player, target, slot, interactPos);
        if (pos == null) {
            return false;
        }
        BlockState existing = level.getBlockState(pos);
        if (!overwrite && !existing.is(block) && !canPlaceAt(level, pos, existing, player)) {
            player.sendOverlayMessage(Component.translatable("msg.creraces.place_block_failed"));
            return false;
        }
        boolean placedBlock = placeAt(level, pos, player, target, slot, interactPos, ticks, protection);
        protection.tellIfRefused();
        return placedBlock;
    }

    private boolean placeAt(Level level, BlockPos pos, Player player, @Nullable LivingEntity target,
            @Nullable AbilitySlot slot, @Nullable BlockPos interactPos, int lifetimeTicks,
            BlockProtection protection) {
        BlockState existing = level.getBlockState(pos);
        if (!overwrite && existing.is(block)) {
            return false;
        }
        if (!canPlaceAt(level, pos, existing, player)) {
            return false;
        }
        // Territory roots can only be replaced by their owner or in creative
        if (existing.getBlock() instanceof RootBlock && !player.isCreative() && !RootBlock.isOwner(player, pos)) {
            return false;
        }
        if (!protection.allows(pos)) {
            return false;
        }
        BlockState state = placedState();
        // Evaporates in the Nether, like from a bucket
        if (level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)
                && state.getFluidState().is(FluidTags.WATER)) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 2.6f);
            return false;
        }
        if (consume && !(state.canSurvive(level, pos) && takeItem(player))) {
            return false;
        }

        level.setBlockAndUpdate(pos, state);
        if (!dataEdits.isEmpty()) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity != null && BlockDataEdit.applyAll(dataEdits, blockEntity, player, target, slot,
                    interactPos)) {
                BlockState placed = level.getBlockState(pos);
                level.sendBlockUpdated(pos, placed, placed, Block.UPDATE_ALL);
            }
        }
        if (lifetimeTicks > 0) {
            expireLater(level, pos, lifetimeTicks);
        }
        return true;
    }

    /** Returns false if they have none. Free in creative. */
    private boolean takeItem(Player player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        Item item = block.asItem();
        if (item == Items.AIR) {
            return false;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(item)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private void expireLater(Level level, BlockPos pos, int ticks) {
        if (block instanceof FadingBlock) {
            level.scheduleTick(pos, block, ticks);
            return;
        }
        Scheduler.delay(ticks, () -> {
            if (level.getBlockState(pos).is(block)) {
                level.removeBlock(pos, false);
            }
        });
    }

    /** Checks for a replaceable block and entities in the way, ignoring the caster. */
    private boolean canPlaceAt(Level level, BlockPos pos, BlockState existing, Player player) {
        if (overwrite) {
            return true;
        }
        if (!existing.isAir() && !existing.canBeReplaced()) {
            return false;
        }
        VoxelShape solid = placedState().getCollisionShape(level, pos);
        return level.isUnobstructed(player, solid.move(pos.getX(), pos.getY(), pos.getZ()));
    }

    /** The block with its "state". */
    private BlockState placedState() {
        return BlockDataEdit.withProperties(block.defaultBlockState(), stateChanges);
    }

    /** Reports unknown ids, the registry would return air. */
    static Block parseBlock(String text) {
        Identifier id = Identifier.tryParse(text);
        if (id == null || !BuiltInRegistries.BLOCK.containsKey(id)) {
            throw new IllegalArgumentException("unknown block '" + text + "'");
        }
        return BuiltInRegistries.BLOCK.getValue(id);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("place_block"), json -> new PlaceBlockAction(
                parseBlock(GsonHelper.getAsString(json, "block")),
                Position.fromJson(json, "position", Position.of(Position.Source.SELF)),
                json.has("shape") ? AreaShape.fromJson(json, 1.0) : null,
                GsonHelper.getAsBoolean(json, "overwrite", false),
                BlockDataEdit.parseState(json),
                BlockDataEdit.parseList(json),
                json.has("lifetime") ? ScalingValue.fromJson(json, "lifetime", 0.0) : null,
                GsonHelper.getAsBoolean(json, "consume", false)));
    }
}
