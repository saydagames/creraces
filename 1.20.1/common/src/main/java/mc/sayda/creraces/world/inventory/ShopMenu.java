package mc.sayda.creraces.world.inventory;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.block.ItemShopBlock;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.ShopOffersPacket;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.registry.ModSounds;
import mc.sayda.creraces.shop.Shop;
import mc.sayda.creraces.shop.ShopOfferView;
import mc.sayda.creraces.shop.ShopTrade;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An open shop, without item slots. The server sends the offers with ShopOffersPacket when opening
 * it, after buying, and when stock or what the player can afford changes.
 */
@SuppressWarnings("null")
public class ShopMenu extends AbstractContainerMenu {
    private static final int REFRESH_TICKS = 20;

    @Nullable
    private final BlockPos shopPos;
    // Only on the server. A copy, in case the shops are reloaded while it's open
    @Nullable
    private final Shop shop;
    @Nullable
    private final ServerPlayer viewer;

    private List<ShopOfferView> offers = List.of();
    private List<Object> lastState = List.of();
    private long offersReceivedAt;
    private int ticksToRefresh = REFRESH_TICKS;

    private ShopMenu(int syncId, @Nullable BlockPos shopPos, @Nullable Shop shop, @Nullable ServerPlayer viewer) {
        super(ModMenuTypes.SHOP.get(), syncId);
        this.shopPos = shopPos;
        this.shop = shop;
        this.viewer = viewer;
    }

    public ShopMenu(int syncId, Inventory playerInv, FriendlyByteBuf buf) {
        this(syncId, buf.readBoolean() ? buf.readBlockPos() : null, null, null);
    }

    /** {@code shopPos} is the Shop block, or null. */
    public static void open(ServerPlayer player, Shop shop, @Nullable BlockPos shopPos) {
        MenuRegistry.openExtendedMenu(player, new ExtendedMenuProvider() {
            @Override
            public void saveExtraData(FriendlyByteBuf buf) {
                buf.writeBoolean(shopPos != null);
                if (shopPos != null) {
                    buf.writeBlockPos(shopPos);
                }
            }

            @Override
            public Component getDisplayName() {
                return shop.name();
            }

            @Override
            public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory inventory,
                    @Nonnull Player menuPlayer) {
                return new ShopMenu(syncId, shopPos, shop, player);
            }
        });
        if (player.containerMenu instanceof ShopMenu menu && menu.shop == shop) {
            menu.sendOffers();
        }
    }

    /** On the server, also sends the result and new offers. */
    public void buy(int index) {
        if (shop == null || viewer == null) {
            return;
        }
        ShopTrade.Outcome outcome = ShopTrade.buy(viewer, shop, index, shopPos);
        if (outcome == ShopTrade.Outcome.BOUGHT) {
            viewer.level().playSound(null, viewer.blockPosition(), ModSounds.COIN_PICKUP_1.get(), SoundSource.PLAYERS,
                    1.0f, 1.0f);
        } else {
            viewer.level().playSound(null, viewer.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(),
                    SoundSource.PLAYERS, 1.0f, 1.0f);
            String key = switch (outcome) {
                case SOLD_OUT -> "gui.creraces.shop.sold_out";
                case TOO_EXPENSIVE -> "gui.creraces.shop.too_expensive";
                default -> "gui.creraces.shop.unavailable";
            };
            viewer.displayClientMessage(Component.translatable(key), true);
        }
        sendOffers();
    }

    private void sendOffers() {
        if (shop == null || viewer == null) {
            return;
        }
        List<ShopOfferView> views = ShopTrade.views(viewer, shop, shopPos);
        lastState = state(views);
        BoundaryHandler.sendShopOffers(viewer, new ShopOffersPacket(containerId, views));
    }

    /** Everything that can change while it's open. */
    private static List<Object> state(List<ShopOfferView> views) {
        List<Object> state = new ArrayList<>();
        for (ShopOfferView view : views) {
            state.add(view.index());
            state.add(view.affordable());
            state.add(view.stockLeft());
            state.add(view.percentOff());
            view.costs().forEach(cost -> state.add(cost.enough()));
        }
        return state;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (shop != null && viewer != null && --ticksToRefresh <= 0) {
            ticksToRefresh = REFRESH_TICKS;
            if (!Objects.equals(state(ShopTrade.views(viewer, shop, shopPos)), lastState)) {
                sendOffers();
            }
        }
    }

    /** On the client. The game time is for the restock countdown. */
    public void setOffers(List<ShopOfferView> offers, long gameTime) {
        this.offers = offers;
        this.offersReceivedAt = gameTime;
    }

    public List<ShopOfferView> getOffers() {
        return offers;
    }

    public long getOffersReceivedAt() {
        return offersReceivedAt;
    }

    @Override
    public boolean stillValid(Player player) {
        if (shopPos == null) {
            return true;
        }
        return player.level().getBlockState(shopPos).getBlock() instanceof ItemShopBlock
                && player.distanceToSqr(Vec3.atCenterOf(shopPos)) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
