package mc.sayda.creraces.block.entity;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.RunicStructures;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.world.inventory.RunicPillarMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.TagKey;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Holds one stack of #creraces:runic_fuel in the lower half. Hoppers can fill it but not empty it.
 * Synced to clients, which draw the fuel above the pillar.
 */
@SuppressWarnings("null")
public class RunicPillarBlockEntity extends SingleItemSlotsBlockEntity implements WorldlyContainer,
        ExtendedMenuProvider {
    public static final TagKey<Item> FUEL = TagKey.create(Registries.ITEM, CreRaces.id("runic_fuel"));
    private static final int[] FUEL_SLOTS = {0};

    public RunicPillarBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RUNIC_PILLAR_ENTITY.get(), pos, state, 1);
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.is(FUEL);
    }

    public ItemStack fuel() {
        return getItem(0);
    }

    public boolean hasFuel() {
        return !fuel().isEmpty();
    }

    public void burnFuel() {
        removeItem(0, 1);
    }

    /** Takes as much of {@code stack} as fits. Returns whether anything did. */
    public boolean addFuel(ItemStack stack) {
        if (!isFuel(stack)) {
            return false;
        }
        ItemStack held = fuel();
        if (!held.isEmpty() && !ItemStack.isSameItemSameComponents(held, stack)) {
            return false;
        }
        int room = Math.min(getMaxStackSize(), stack.getMaxStackSize()) - held.getCount();
        int moved = Math.min(room, stack.getCount());
        if (moved <= 0) {
            return false;
        }
        setItem(0, stack.copyWithCount(held.getCount() + moved));
        stack.shrink(moved);
        return true;
    }

    @Override
    protected void contentsChanged(int slot) {
        super.contentsChanged(slot);
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            RunicStructures.pillarChanged(level, worldPosition);
        }
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isFuel(stack);
    }

    @Override
    @Nonnull
    public int[] getSlotsForFace(@Nonnull Direction side) {
        return FUEL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @Nonnull ItemStack stack, @Nullable Direction side) {
        return isFuel(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @Nonnull ItemStack stack, @Nonnull Direction side) {
        return false;
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    @Nonnull
    public Component getDisplayName() {
        return Component.translatable(getBlockState().getBlock().getDescriptionId());
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new RunicPillarMenu(syncId, playerInventory, this);
    }

    @Override
    @Nonnull
    public CompoundTag getUpdateTag(@Nonnull HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
