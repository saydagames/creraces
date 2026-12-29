package mc.sayda.creraces.block.entity;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.ability.EssenceRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.LevitationShaft;
import mc.sayda.creraces.block.LevitationStoneBlock;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.EssenceBeltHelper;
import mc.sayda.creraces.world.inventory.LevitationStoneMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Holds a Levitation Stone's fuel. Riding uses air at a steady rate, and arcane faster the higher the shaft is. */
@SuppressWarnings("null")
public class LevitationStoneBlockEntity extends SingleItemSlotsBlockEntity implements WorldlyContainer,
        ExtendedMenuProvider {
    public static final int ARCANE_SLOT = 0;
    public static final int AIR_SLOT = 1;
    public static final int SIZE = 2;
    /** Ticks of riding per use of air. */
    public static final int AIR_PER_USE = 200;
    /** Ticks of riding times the shaft's height per use of arcane, so 10 seconds at 48 blocks. */
    public static final int ARCANE_PER_USE = 200 * 48;
    private static final int[] HOPPER_SLOTS = { ARCANE_SLOT, AIR_SLOT };

    // Used since each bottle last lost a use
    private int airBurnt;
    private int arcaneBurnt;

    // Read live, so an open menu stays up to date
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            BlockState state = getBlockState();
            return switch (index) {
                case LevitationStoneMenu.HEIGHT -> state.getValue(LevitationStoneBlock.HEIGHT);
                case LevitationStoneMenu.REACH ->
                        level == null ? 0 : LevitationShaft.reach(level, worldPosition, state);
                case LevitationStoneMenu.ARCANE_CHARGE -> chargeLeft(ARCANE_SLOT);
                case LevitationStoneMenu.AIR_CHARGE -> chargeLeft(AIR_SLOT);
                case LevitationStoneMenu.POWERED -> state.getValue(LevitationStoneBlock.POWERED) ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return LevitationStoneMenu.DATA_COUNT;
        }
    };

    public LevitationStoneBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.LEVITATION_STONE_ENTITY.get(), pos, state, SIZE);
    }

    public static EssenceType fuelOf(int slot) {
        return slot == ARCANE_SLOT ? EssenceType.ARCANE : EssenceType.AIR;
    }

    public static boolean isFuel(int slot, ItemStack stack) {
        return stack.is(EssenceRegistry.BOTTLES.get(fuelOf(slot)).get());
    }

    public ContainerData menuData() {
        return menuData;
    }

    /** One tick of riding a shaft {@code reach} blocks high. */
    public void ride(int reach) {
        airBurnt++;
        arcaneBurnt += reach;
        if (airBurnt >= AIR_PER_USE) {
            airBurnt -= AIR_PER_USE;
            burnUse(AIR_SLOT);
        }
        if (arcaneBurnt >= ARCANE_PER_USE) {
            arcaneBurnt -= ARCANE_PER_USE;
            burnUse(ARCANE_SLOT);
        }
        setChanged();
    }

    private void burnUse(int slot) {
        EssenceBeltHelper.drainFromContainer(this, fuelOf(slot), 1);
        updateActive();
    }

    /** How full the current use of a bottle is, from 0 to LevitationStoneMenu.CHARGE_SCALE. */
    private int chargeLeft(int slot) {
        ItemStack bottle = items.get(slot);
        if (!isFuel(slot, bottle) || bottle.getDamageValue() >= bottle.getMaxDamage()) {
            return 0;
        }
        int burnt = slot == ARCANE_SLOT ? arcaneBurnt : airBurnt;
        int perUse = slot == ARCANE_SLOT ? ARCANE_PER_USE : AIR_PER_USE;
        return LevitationStoneMenu.CHARGE_SCALE - burnt * LevitationStoneMenu.CHARGE_SCALE / perUse;
    }

    public boolean hasFuel() {
        return EssenceBeltHelper.countInContainer(this, EssenceType.ARCANE) > 0
                && EssenceBeltHelper.countInContainer(this, EssenceType.AIR) > 0;
    }

    /** Changes the height setting, within 8 to 128 blocks. */
    public void changeHeight(int steps) {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        int max = LevitationShaft.MAX_HEIGHT / LevitationShaft.HEIGHT_STEP;
        int height = Math.max(1, Math.min(max, state.getValue(LevitationStoneBlock.HEIGHT) + steps));
        level.setBlock(worldPosition, state.setValue(LevitationStoneBlock.HEIGHT, height), Block.UPDATE_ALL);
    }

    /** Clients steer by the ACTIVE flag. */
    private void updateActive() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        boolean active = hasFuel();
        if (state.getValue(LevitationStoneBlock.ACTIVE) != active) {
            level.setBlock(worldPosition, state.setValue(LevitationStoneBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void contentsChanged(int slot) {
        super.contentsChanged(slot);
        updateActive();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isFuel(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return HOPPER_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return isFuel(slot, stack);
    }

    /** Hoppers can only take out empty glass bottles. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return stack.is(Items.GLASS_BOTTLE);
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.creraces.levitation_stone");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new LevitationStoneMenu(syncId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@Nonnull CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("AirBurnt", airBurnt);
        tag.putInt("ArcaneBurnt", arcaneBurnt);
    }

    @Override
    protected void loadAdditional(@Nonnull CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        airBurnt = tag.getInt("AirBurnt");
        arcaneBurnt = tag.getInt("ArcaneBurnt");
    }
}
