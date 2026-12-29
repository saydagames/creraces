package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;

/** Holds one item for the ritual. Synced to clients, which draw it and preview the recipe. */
@SuppressWarnings("null")
public class RunicEnhancerBlockEntity extends SingleItemSlotsBlockEntity {
    public RunicEnhancerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RUNIC_ENHANCER_ENTITY.get(), pos, state, 1);
    }

    public ItemStack held() {
        return items.get(0);
    }

    /** Puts one item in and returns the old one. */
    public ItemStack swap(ItemStack stack) {
        ItemStack before = held();
        setItem(0, stack.split(1));
        return before;
    }

    public ItemStack takeHeld() {
        return removeItemNoUpdate(0);
    }

    /** Leaves the crafting remainder, if there is one. */
    public void useUp() {
        ItemStack held = held();
        setItem(0, held.getItem().hasCraftingRemainingItem()
                ? new ItemStack(held.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY);
    }

    @Override
    protected void contentsChanged(int slot) {
        super.contentsChanged(slot);
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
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
