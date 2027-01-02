package mc.sayda.creraces.faith;

import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.FollowOfferPacket;
import mc.sayda.creraces.race.RaceFaith;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Players who follow someone of a faith race. Giving a player an Omamori asks them in a popup.
 * Followers count as believers and can work as shrine maidens. They follow one person at a time,
 * and players of a faith race follow no one. Saved in the FaithLedger.
 */
@SuppressWarnings("null")
public final class Followers {
    /** How long an offer can be answered, and how long a no keeps that owner from asking again. */
    private static final int OFFER_TICKS = 60 * 20;

    // By the player who was asked. Only the server uses it
    private static final Map<UUID, Offer> OFFERS = new HashMap<>();
    // The tick a turned-down owner may ask that player again
    private static final Map<Refusal, Integer> REFUSALS = new HashMap<>();

    private record Offer(UUID owner, String ownerName, int expires) {
    }

    private record Refusal(UUID asked, UUID owner) {
    }

    private Followers() {
    }

    /**
     * {@code owner} gave {@code asked} an Omamori. The charm isn't used up. Returns whether the popup
     * was sent: a player gets one at a time, and a no makes that owner wait before asking again.
     */
    public static boolean offer(ServerPlayer owner, ServerPlayer asked) {
        if (RaceFaith.of(owner) == null) {
            owner.displayClientMessage(Component.translatable("msg.creraces.omamori.no_faith")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        if (RaceFaith.of(asked) != null) {
            owner.displayClientMessage(Component.translatable("msg.creraces.follow.has_faith",
                    asked.getDisplayName()), true);
            return false;
        }
        FaithLedger ledger = FaithLedger.get(owner.server);
        UUID following = ledger.following(asked.getUUID());
        if (owner.getUUID().equals(following)) {
            owner.displayClientMessage(Component.translatable("msg.creraces.follow.already_yours",
                    asked.getDisplayName()), true);
            return false;
        }

        int now = owner.server.getTickCount();
        OFFERS.values().removeIf(offer -> offer.expires() < now);
        REFUSALS.values().removeIf(until -> until < now);
        if (OFFERS.containsKey(asked.getUUID())) {
            owner.displayClientMessage(Component.translatable("msg.creraces.follow.pending",
                    asked.getDisplayName()), true);
            return false;
        }
        if (REFUSALS.containsKey(new Refusal(asked.getUUID(), owner.getUUID()))) {
            owner.displayClientMessage(Component.translatable("msg.creraces.follow.declined_recently",
                    asked.getDisplayName()), true);
            return false;
        }
        String ownerName = owner.getGameProfile().getName();
        OFFERS.put(asked.getUUID(), new Offer(owner.getUUID(), ownerName, now + OFFER_TICKS));
        BoundaryHandler.sendFollowOffer(asked, new FollowOfferPacket(owner.getUUID(), ownerName,
                following != null ? ledger.followingName(asked.getUUID()) : ""));
        owner.displayClientMessage(Component.translatable("msg.creraces.follow.offered", asked.getDisplayName()),
                true);
        return true;
    }

    /** From the popup. Only counts for the offer that is still open. */
    public static void answer(ServerPlayer asked, UUID owner, boolean accepted) {
        Offer offer = OFFERS.get(asked.getUUID());
        if (offer == null || !offer.owner().equals(owner)) {
            return;
        }
        OFFERS.remove(asked.getUUID());
        int now = asked.server.getTickCount();
        if (now > offer.expires()) {
            asked.displayClientMessage(Component.translatable("msg.creraces.follow.expired"), true);
            return;
        }
        ServerPlayer ownerPlayer = asked.server.getPlayerList().getPlayer(owner);
        if (!accepted) {
            REFUSALS.put(new Refusal(asked.getUUID(), owner), now + OFFER_TICKS);
            if (ownerPlayer != null) {
                ownerPlayer.displayClientMessage(Component.translatable("msg.creraces.follow.declined",
                        asked.getDisplayName()), true);
            }
            return;
        }
        // Their race may have changed while the popup was open
        if (RaceFaith.of(asked) != null) {
            return;
        }
        FaithLedger.get(asked.server).follow(asked.getUUID(), owner, offer.ownerName());
        asked.displayClientMessage(Component.translatable("msg.creraces.follow.now_following", offer.ownerName())
                .withStyle(ChatFormatting.GOLD), false);
        if (ownerPlayer != null) {
            ownerPlayer.displayClientMessage(Component.translatable("msg.creraces.follow.new_follower",
                    asked.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        }
    }

    /** For an owner who can no longer be followed. */
    public static void withdrawOffers(UUID owner) {
        OFFERS.values().removeIf(offer -> offer.owner().equals(owner));
    }

    /** Offers count server ticks, which start over in the next world. */
    public static void clearAll() {
        OFFERS.clear();
        REFUSALS.clear();
    }

    public static boolean follows(ServerPlayer player, UUID owner) {
        return owner.equals(FaithLedger.get(player.server).following(player.getUUID()));
    }
}
