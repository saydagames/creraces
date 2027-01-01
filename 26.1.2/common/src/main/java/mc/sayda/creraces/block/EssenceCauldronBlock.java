package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.entity.EssenceCauldronBlockEntity;
import mc.sayda.creraces.item.EssenceBottleItem;
import mc.sayda.creraces.item.EssenceBucketItem;
import mc.sayda.creraces.item.EssenceShardItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

public class EssenceCauldronBlock extends BaseEntityBlock {

    private static final int MAX_LEVEL = 4;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    public static final BooleanProperty HAS_ESSENCE = BooleanProperty.create("has_essence");

    protected static final VoxelShape INSIDE = Block.box(2.0, 4.0, 2.0, 14.0, 16.0, 14.0);
    private static final VoxelShape SHAPE = Shapes.join(
        Shapes.block(),
        Shapes.or(
            Block.box(0.0, 0.0, 4.0, 16.0, 3.0, 12.0),
            Block.box(4.0, 0.0, 0.0, 12.0, 3.0, 16.0),
            Block.box(2.0, 0.0, 2.0, 14.0, 3.0, 14.0),
            INSIDE
        ),
        BooleanOp.ONLY_FIRST
    );

    // Height of the liquid for each LEVEL, in blocks
    private static final double[] SURFACE_Y = { 0, 7.0/16, 9.0/16, 12.0/16, 15.0/16 };

    public static final MapCodec<EssenceCauldronBlock> CODEC = simpleCodec(EssenceCauldronBlock::new);

    public EssenceCauldronBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0).setValue(HAS_ESSENCE, false));
    }

    @Override
    protected MapCodec<? extends EssenceCauldronBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, HAS_ESSENCE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** Mobs walk around it instead of into it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return INSIDE;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EssenceCauldronBlockEntity(pos, state);
    }

    @Override
    public InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EssenceCauldronBlockEntity be)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        Exchange exchange = exchangeFor(state, be.getEssenceType(), held);
        if (exchange == null) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            apply(level, pos, be, exchange);
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, exchange.result()));
        }
        return InteractionResult.SUCCESS;
    }

    /** Uses {@code held} on the cauldron for a dispenser and returns what it gets back. Null if nothing happened. */
    @Nullable
    public static ItemStack useFromDispenser(Level level, BlockPos pos, ItemStack held) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof EssenceCauldronBlock)
                || !(level.getBlockEntity(pos) instanceof EssenceCauldronBlockEntity be)) {
            return null;
        }
        Exchange exchange = exchangeFor(state, be.getEssenceType(), held);
        if (exchange == null) {
            return null;
        }
        apply(level, pos, be, exchange);
        return exchange.result();
    }

    /** The result of using an item on the cauldron. */
    private record Exchange(BlockState state, @Nullable EssenceType essence, ItemStack result, SoundEvent sound,
            Holder<GameEvent> event) {
    }

    /** Null if {@code held} does nothing here. */
    @Nullable
    private static Exchange exchangeFor(BlockState state, @Nullable EssenceType essence, ItemStack held) {
        int lvl = state.getValue(LEVEL);
        boolean hasEssence = state.getValue(HAS_ESSENCE);

        // Water bucket: fill completely
        if (held.is(Items.WATER_BUCKET)) {
            return lvl >= MAX_LEVEL || hasEssence ? null
                    : new Exchange(state.setValue(LEVEL, MAX_LEVEL).setValue(HAS_ESSENCE, false), null,
                            new ItemStack(Items.BUCKET), SoundEvents.BUCKET_EMPTY, GameEvent.FLUID_PLACE);
        }

        // Water bottle: add 1 level
        if (held.is(Items.POTION) && isWaterPotion(held)) {
            return lvl >= MAX_LEVEL || hasEssence ? null
                    : new Exchange(state.setValue(LEVEL, lvl + 1).setValue(HAS_ESSENCE, false), essence,
                            new ItemStack(Items.GLASS_BOTTLE), SoundEvents.BOTTLE_EMPTY, GameEvent.FLUID_PLACE);
        }

        // Empty bucket: collect a full essence cauldron, or drain any amount of water
        if (held.is(Items.BUCKET)) {
            if (lvl <= 0 || hasEssence && lvl != MAX_LEVEL) return null;
            ItemStack bucket = essence != null ? EssenceBucketItem.of(essence, held)
                    : new ItemStack(Items.WATER_BUCKET);
            return new Exchange(state.setValue(LEVEL, 0).setValue(HAS_ESSENCE, false), null, bucket,
                    SoundEvents.BUCKET_FILL, GameEvent.FLUID_PICKUP);
        }

        // Essence bucket: fill an empty cauldron completely
        if (held.getItem() instanceof EssenceBucketItem) {
            EssenceType bucketType = EssenceBucketItem.getEssenceType(held);
            if (lvl > 0 || bucketType == null) return null;
            ItemStack emptyBucket = new ItemStack(Items.BUCKET);
            EssenceBucketItem.transferDisplay(held, emptyBucket);
            return new Exchange(state.setValue(LEVEL, MAX_LEVEL).setValue(HAS_ESSENCE, true), bucketType, emptyBucket,
                    SoundEvents.BUCKET_EMPTY, GameEvent.FLUID_PLACE);
        }

        // Glass bottle: collect 1 level of essence or water
        if (held.is(Items.GLASS_BOTTLE)) {
            if (lvl <= 0) return null;
            ItemStack bottle = essence == null ? waterPotion()
                    : new ItemStack(EssenceRegistry.BOTTLES.get(essence).get());
            int newLvl = lvl - 1;
            return new Exchange(state.setValue(LEVEL, newLvl).setValue(HAS_ESSENCE, essence != null && newLvl > 0),
                    newLvl > 0 ? essence : null, bottle, SoundEvents.BOTTLE_FILL, GameEvent.FLUID_PICKUP);
        }

        // Essence bottle: pour into an empty cauldron or one with the same essence
        if (held.getItem() instanceof EssenceBottleItem bottleItem) {
            EssenceType bottleType = bottleItem.getEssenceType();
            if (lvl >= MAX_LEVEL || essence != null && essence != bottleType || essence == null && lvl > 0) return null;
            return new Exchange(state.setValue(LEVEL, lvl + 1).setValue(HAS_ESSENCE, true), bottleType,
                    new ItemStack(Items.GLASS_BOTTLE), SoundEvents.BOTTLE_EMPTY, GameEvent.FLUID_PLACE);
        }

        return null;
    }

    private static void apply(Level level, BlockPos pos, EssenceCauldronBlockEntity be, Exchange exchange) {
        be.setEssenceType(exchange.essence());
        level.setBlock(pos, exchange.state(), Block.UPDATE_ALL);
        level.playSound(null, pos, exchange.sound(), SoundSource.BLOCKS, 1f, 1f);
        level.gameEvent(null, exchange.event(), pos);
    }

    private static boolean isWaterPotion(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && contents.is(Potions.WATER);
    }

    private static ItemStack waterPotion() {
        return PotionContents.createItemStack(Items.POTION, Potions.WATER);
    }

    /** A shard thrown into heated water turns it into that essence. */
    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (level.isClientSide()) return;
        if (!(entity instanceof ItemEntity itemEntity)) return;

        ItemStack stack = itemEntity.getItem();
        if (!(stack.getItem() instanceof EssenceShardItem shardItem)) return;

        int lvl = state.getValue(LEVEL);
        if (lvl <= 0) return;
        if (!isHeated(level, pos)) return;

        if (!(level.getBlockEntity(pos) instanceof EssenceCauldronBlockEntity be)) return;
        if (be.getEssenceType() != null) return;

        // Set right away for the tint handler
        be.setEssenceType(shardItem.getEssenceType());
        level.setBlock(pos, state.setValue(HAS_ESSENCE, true), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5f, 1.8f);

        if (stack.getCount() <= 1) {
            itemEntity.discard();
        } else {
            stack.shrink(1);
            itemEntity.setItem(stack);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int lvl = state.getValue(LEVEL);
        if (lvl <= 0) return;
        if (!isHeated(level, pos)) return;

        if (random.nextInt(4) != 0) return;

        double surfaceY = pos.getY() + SURFACE_Y[lvl] - 0.05;
        double x = pos.getX() + 0.125 + random.nextDouble() * 0.75;
        double z = pos.getZ() + 0.125 + random.nextDouble() * 0.75;
        level.addParticle(ParticleTypes.BUBBLE_POP, x, surfaceY, z, 0, 0.05, 0);
    }

    private static boolean isHeated(Level level, BlockPos pos) {
        Block blockBelow = level.getBlockState(pos.below()).getBlock();
        return blockBelow == Blocks.FIRE
            || blockBelow == Blocks.SOUL_FIRE
            || blockBelow == Blocks.LAVA
            || blockBelow == Blocks.MAGMA_BLOCK;
    }
}
