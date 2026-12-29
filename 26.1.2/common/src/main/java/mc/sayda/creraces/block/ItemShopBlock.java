package mc.sayda.creraces.block;

import com.mojang.serialization.MapCodec;
import mc.sayda.creraces.block.entity.ItemShopBlockEntity;
import mc.sayda.creraces.shop.Shop;
import mc.sayda.creraces.shop.ShopManager;
import mc.sayda.creraces.world.inventory.ShopMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Opens a shop from data/&lt;namespace&gt;/shops/. Operators in creative sneak-use it with an empty
 * hand to pick the shop.
 */
@SuppressWarnings("null")
public class ItemShopBlock extends BaseEntityBlock {
    public static final MapCodec<ItemShopBlock> CODEC = simpleCodec(ItemShopBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

    public ItemShopBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends ItemShopBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemShopBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)
                || !(level.getBlockEntity(pos) instanceof ItemShopBlockEntity shopBlock)) {
            return InteractionResult.CONSUME;
        }
        if (player.isShiftKeyDown() && player.getMainHandItem().isEmpty() && canLink(player)) {
            linkNext(serverPlayer, shopBlock);
            return InteractionResult.CONSUME;
        }
        open(serverPlayer, shopBlock, pos);
        return InteractionResult.CONSUME;
    }

    /** Opens the linked shop. */
    private static void open(ServerPlayer player, ItemShopBlockEntity shopBlock, BlockPos pos) {
        Shop shop = shopBlock.getShop() != null ? ShopManager.get(shopBlock.getShop()) : null;
        if (shop == null) {
            String key = canLink(player) ? "block.creraces.item_shop.unlinked_hint" : "block.creraces.item_shop.closed";
            player.sendOverlayMessage(Component.translatable(key));
            return;
        }
        ShopMenu.open(player, shop, pos);
    }

    private static boolean canLink(Player player) {
        return player.isCreative() && player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /** Links the next shop by id, wrapping round to unlinked. */
    private static void linkNext(ServerPlayer player, ItemShopBlockEntity shopBlock) {
        List<Identifier> ids = ShopManager.ids();
        int next = shopBlock.getShop() == null ? 0 : ids.indexOf(shopBlock.getShop()) + 1;
        Identifier shop = next < ids.size() ? ids.get(next) : null;
        shopBlock.setShop(shop);
        player.sendOverlayMessage(shop == null ? Component.translatable("block.creraces.item_shop.unlinked")
                : Component.translatable("block.creraces.item_shop.linked", shop.toString()));
    }
}
