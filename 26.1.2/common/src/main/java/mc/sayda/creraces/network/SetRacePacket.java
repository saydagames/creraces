package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** C2S: the race the player picked. */
public class SetRacePacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CreRaces.MODID, "set_race");

    private final Identifier raceId;
    /** Bit per ability slot that has a key bound, see RaceIncidents.startingSlots. */
    private final int boundAbilityKeys;

    public SetRacePacket(Identifier raceId, int boundAbilityKeys) {
        this.raceId = raceId;
        this.boundAbilityKeys = boundAbilityKeys;
    }

    public SetRacePacket(FriendlyByteBuf buf) {
        this.raceId = buf.readIdentifier();
        this.boundAbilityKeys = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeIdentifier(this.raceId);
        buf.writeVarInt(this.boundAbilityKeys);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            if (!(context.getPlayer() instanceof ServerPlayer sp)) return;
            DataUtils.getVariables(sp).ifPresent(vars -> {
                // Only the first pick is free, changing it needs op
                if (vars.hasChosenRace() && !sp.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return;

                Race race = RaceRegistry.get(raceId);
                if (race == null) {
                    CreRaces.LOGGER.warn("Player {} attempted to set unregistered race: {}",
                            sp.getName().getString(), raceId);
                    return;
                }

                // Before the change, which clears the return point and can move the player
                String oldDimension = sp.level().dimension().identifier().toString();
                Vec3 oldPosition = sp.position();
                RaceIncidents.transformPlayer(sp, raceId, RaceIncidents.startingSlots(boundAbilityKeys));
                CreRaces.LOGGER.info("Player {} chose race: {}", sp.getName().getString(), raceId);

                double[] spot = race.selectionPos();
                if (spot == null) return;
                vars.setReturnDim(oldDimension);
                vars.setReturnX(oldPosition.x);
                vars.setReturnY(oldPosition.y);
                vars.setReturnZ(oldPosition.z);
                // Otherwise they were already teleported
                if (race.selectionDimension() == null) {
                    RaceIncidents.teleportToRaceSpot(sp, sp.level(), spot[0], spot[1], spot[2]);
                }
            });
        });
    }
}
