package mc.sayda.creraces.race;

import com.google.common.collect.MapMaker;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.engine.Possession;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.registry.ModTriggers;
import mc.sayda.creraces.util.RaceUtils;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mini players riding on bigger ones: on the head and shoulders, or only the head if the carrier is
 * smaller than normal but over half size. Right-click the spot to sit there, sneak to get off.
 * Attacking, hitting a block or raising a shield shakes off the rider on that arm's shoulder.
 */
public final class ShoulderRiding {
    public enum Seat {
        HEAD, LEFT_SHOULDER, RIGHT_SHOULDER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        @Nullable
        static Seat byId(String id) {
            for (Seat seat : values()) {
                if (seat.id().equals(id)) {
                    return seat;
                }
            }
            return null;
        }
    }

    // Sizes are relative to a normal player's height
    private static final float PLAYER_HEIGHT = 1.8f;
    private static final float SHOULDERS_SIZE = 1.0f;
    private static final float HEAD_SIZE = 0.5f;
    // Above this share of the height it's the head
    private static final double HEAD_LINE = 0.75;
    // Relative to the carrier's height and width
    private static final double SHOULDER_HEIGHT = 0.76;
    private static final double SHOULDER_OUT = 0.55;
    // Distance from the head or shoulder, relative to the carrier's height
    private static final double SEAT_LIFT = 0.06;
    private static final double REACH = 6.0;

    /** The passengers last sent to each carrier. Weak keys compare by identity. */
    private static final Map<Player, List<Entity>> SENT_PASSENGERS = new MapMaker().weakKeys().makeMap();

    private ShoulderRiding() {
    }

    public static void register() {
        InteractionEvent.INTERACT_ENTITY.register(ShoulderRiding::onInteract);
        PlayerEvent.ATTACK_ENTITY.register((player, level, target, hand, hit) -> {
            if (!level.isClientSide()) {
                shake(player, hand);
            }
            return EventResult.pass();
        });
        InteractionEvent.LEFT_CLICK_BLOCK.register((player, hand, pos, face) -> {
            if (!player.level().isClientSide()) {
                shake(player, hand);
            }
            return InteractionResult.PASS;
        });
        TickEvent.SERVER_POST.register(ShoulderRiding::tick);
    }

    /** The head from half size, shoulders from full size. */
    public static List<Seat> seatsFor(float size) {
        if (size >= SHOULDERS_SIZE) {
            return List.of(Seat.HEAD, Seat.LEFT_SHOULDER, Seat.RIGHT_SHOULDER);
        }
        return size > HEAD_SIZE ? List.of(Seat.HEAD) : List.of();
    }

    /** The shoulder on this arm's side. */
    public static Seat shoulderOf(HumanoidArm arm) {
        return arm == HumanoidArm.RIGHT ? Seat.RIGHT_SHOULDER : Seat.LEFT_SHOULDER;
    }

    @Nullable
    public static Seat seatOf(Player rider) {
        return DataUtils.getVariables(rider).map(vars -> Seat.byId(vars.getShoulderSeat())).orElse(null);
    }

    private static List<Seat> seatsOf(Player carrier) {
        return seatsFor(carrier.getDimensions(Pose.STANDING).height() / PLAYER_HEIGHT);
    }

    private static EventResult onInteract(Player rider, Entity entity, InteractionHand hand) {
        // Called once per hand, only the server picks the seat
        if (hand != InteractionHand.MAIN_HAND || !(entity instanceof Player carrier) || rider.level().isClientSide()
                || !RaceUtils.isMini(rider)) {
            return EventResult.pass();
        }
        Seat seat = seatClicked(rider, carrier);
        if (!canSit(rider, carrier, seat)) {
            return EventResult.pass();
        }
        if (rider.getVehicle() != carrier && !rider.startRiding(carrier, true, true)) {
            return EventResult.pass();
        }
        setSeat(rider, seat);
        if (carrier instanceof ServerPlayer serverCarrier) {
            ModTriggers.RACE_EVENT.trigger(serverCarrier, "public_transport");
        }
        return EventResult.interruptTrue();
    }

    private static Seat seatClicked(Player rider, Player carrier) {
        Vec3 eye = rider.getEyePosition();
        Vec3 point = carrier.getBoundingBox().clip(eye, eye.add(rider.getLookAngle().scale(REACH)))
                .orElse(carrier.getEyePosition());
        if (point.y >= carrier.getY() + carrier.getBbHeight() * HEAD_LINE) {
            return Seat.HEAD;
        }
        double yaw = Math.toRadians(carrier.yBodyRot);
        double toRight = (point.x - carrier.getX()) * -Math.cos(yaw) + (point.z - carrier.getZ()) * -Math.sin(yaw);
        return toRight >= 0 ? Seat.RIGHT_SHOULDER : Seat.LEFT_SHOULDER;
    }

    private static boolean canSit(Player rider, Player carrier, Seat seat) {
        if (rider == carrier || rider.hasIndirectPassenger(carrier) || !seatsOf(carrier).contains(seat)) {
            return false;
        }
        // Not for spirits in a body
        if (Possession.isPossessing(carrier) || Possession.isPossessing(rider)) {
            return false;
        }
        for (Entity passenger : carrier.getPassengers()) {
            // Riders without a seat sit on the head
            Seat taken = passenger instanceof Player other ? seatOf(other) : null;
            if (passenger != rider && (taken == null ? Seat.HEAD : taken) == seat) {
                return false;
            }
        }
        return true;
    }

    private static void setSeat(Player rider, @Nullable Seat seat) {
        DataUtils.getVariables(rider).ifPresent(vars -> vars.setShoulderSeat(seat == null ? "" : seat.id()));
        BoundaryHandler.resyncForAllTrackers(rider, false);
    }

    /** Shakes off the rider on this hand's shoulder. */
    private static void shake(Player carrier, InteractionHand hand) {
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? carrier.getMainArm() : carrier.getMainArm().getOpposite();
        Seat shaken = shoulderOf(arm);
        for (Entity passenger : List.copyOf(carrier.getPassengers())) {
            if (passenger instanceof Player rider && seatOf(rider) == shaken) {
                rider.stopRiding();
                setSeat(rider, null);
            }
        }
    }

    private static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            // Got off, or the carrier shrank
            Seat seat = seatOf(player);
            if (seat != null && !(player.getVehicle() instanceof Player carrier && seatsOf(carrier).contains(seat))) {
                if (player.getVehicle() instanceof Player) {
                    player.stopRiding();
                }
                setSeat(player, null);
            }

            if (player.isBlocking()) {
                shake(player, player.getUsedItemHand());
            }

            // Vanilla doesn't send players their own passengers
            List<Entity> passengers = player.getPassengers();
            if (!passengers.equals(SENT_PASSENGERS.getOrDefault(player, List.of()))) {
                player.connection.send(new ClientboundSetPassengersPacket(player));
                SENT_PASSENGERS.put(player, List.copyOf(passengers));
            }
        }
    }

    /** Returns false to use vanilla's position. */
    public static boolean positionRider(Entity vehicle, Entity passenger, Entity.MoveFunction move) {
        if (!(vehicle instanceof Player carrier) || !(passenger instanceof Player rider)) {
            return false;
        }
        Seat seat = seatOf(rider);
        if (seat == null) {
            return false;
        }
        double x = carrier.getX();
        double z = carrier.getZ();
        double y;
        if (seat == Seat.HEAD) {
            y = carrier.getY() + carrier.getBbHeight();
        } else {
            y = carrier.getY() + carrier.getBbHeight() * SHOULDER_HEIGHT;
            double yaw = Math.toRadians(carrier.yBodyRot);
            double out = carrier.getBbWidth() * SHOULDER_OUT * (seat == Seat.RIGHT_SHOULDER ? 1 : -1);
            x -= Math.cos(yaw) * out;
            z -= Math.sin(yaw) * out;
        }
        y += carrier.getBbHeight() * SEAT_LIFT;
        // Vanilla also subtracts the rider's own offset
        Vec3 sitting = rider.getVehicleAttachmentPoint(carrier);
        move.accept(rider, x - sitting.x, y - sitting.y, z - sitting.z);
        return true;
    }
}
