package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.race.MirrorAccess;
import mc.sayda.creraces.race.Race;
import mc.sayda.creraces.race.RaceCustomization;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.race.RaceRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** C2S: the customizations picked in the mirror. */
public class SetCustomizationPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreRaces.MODID,
            "set_customization");

    private static final int MAX_ENTRIES = 256;
    private static final int KEY_MAX_LEN = 128;
    private static final int VALUE_MAX_LEN = 4096;

    private final Map<String, String> customizations;

    public SetCustomizationPacket(Map<String, String> customizations) {
        this.customizations = customizations;
    }

    public SetCustomizationPacket(FriendlyByteBuf buf) {
        this.customizations = new HashMap<>();
        int size = buf.readInt();
        if (size < 0 || size > MAX_ENTRIES) throw new IllegalStateException("Oversized customization packet: " + size);
        for (int i = 0; i < size; i++) {
            this.customizations.put(buf.readUtf(KEY_MAX_LEN), buf.readUtf(VALUE_MAX_LEN));
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeInt(customizations.size());
        customizations.forEach((k, v) -> {
            buf.writeUtf(k);
            buf.writeUtf(v);
        });
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            if (!(context.getPlayer() instanceof ServerPlayer player)) return;
            DataUtils.getVariables(player).ifPresent(vars -> {
                Race race = RaceRegistry.get(vars.getRace());
                if (race == null) return;

                // More than the race has can't be valid
                if (customizations.size() > race.customization().size()) {
                    CreRaces.LOGGER.warn("Player {} sent oversized customization packet ({} entries, max {})",
                            player.getName().getString(), customizations.size(), race.customization().size());
                    return;
                }

                if (!MirrorAccess.close(player)) {
                    // Undo the client's preview
                    player.displayClientMessage(Component.translatable("msg.creraces.mirror.needs_item"), true);
                    BoundaryHandler.resyncVariables(player, player);
                    return;
                }

                accepted(race, customizations, CreRacesConfig.CUSTOMIZATION_VALUE_MAX_LENGTH.get(),
                        MirrorAccess.colorsLocked(race)).forEach(vars::setCustomization);
                RaceIncidents.applyCustomizationChange(player);
            });
        });
    }

    public static Map<String, String> accepted(Race race, Map<String, String> sent, int maxLength) {
        return accepted(race, sent, maxLength, false);
    }

    /**
     * Filters what the mirror can change. Skips hidden customizations (e.g. Kitsune tails, which
     * are earned), unknown keys and values that aren't an option. Tints and customizations without
     * options allow any value, cut to {@code maxLength} if set. {@code colorsLocked} skips tints
     * (see MirrorAccess).
     */
    public static Map<String, String> accepted(Race race, Map<String, String> sent, int maxLength,
            boolean colorsLocked) {
        Map<String, String> accepted = new HashMap<>();
        for (RaceCustomization cust : race.customization()) {
            String value = sent.get(cust.id());
            if (value == null || cust.hidden() || colorsLocked && cust.type().equals("tint")) {
                continue;
            }
            boolean freeValue = cust.type().equals("tint") || cust.options().isEmpty();
            if (!freeValue && !cust.options().contains(value)) {
                continue;
            }
            accepted.put(cust.id(), maxLength > 0 && value.length() > maxLength
                    ? value.substring(0, maxLength) : value);
        }
        return accepted;
    }
}
