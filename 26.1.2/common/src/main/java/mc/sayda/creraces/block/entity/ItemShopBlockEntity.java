package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nullable;

/** Remembers which shop the block opens. Only operators can set it, see BlockEntityTypeMixin. */
@SuppressWarnings("null")
public class ItemShopBlockEntity extends BlockEntity {
    @Nullable
    private Identifier shop;

    public ItemShopBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.ITEM_SHOP_ENTITY.get(), pos, state);
    }

    @Nullable
    public Identifier getShop() {
        return shop;
    }

    public void setShop(@Nullable Identifier shop) {
        this.shop = shop;
        setChanged();
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("shop", Identifier.CODEC, shop);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        shop = input.read("shop", Identifier.CODEC).orElse(null);
    }
}
