package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/** Remembers which shop the block opens. Only operators can set it, item data can't. */
@SuppressWarnings("null")
public class ItemShopBlockEntity extends BlockEntity {
    @Nullable
    private ResourceLocation shop;

    public ItemShopBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.ITEM_SHOP_ENTITY.get(), pos, state);
    }

    @Nullable
    public ResourceLocation getShop() {
        return shop;
    }

    public void setShop(@Nullable ResourceLocation shop) {
        this.shop = shop;
        setChanged();
    }

    @Override
    public boolean onlyOpCanSetNbt() {
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (shop != null) {
            tag.putString("shop", shop.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        shop = tag.contains("shop") ? ResourceLocation.tryParse(tag.getString("shop")) : null;
    }
}
