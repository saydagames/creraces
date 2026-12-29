package mc.sayda.creraces.network;

import dev.architectury.networking.NetworkManager;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.race.RaceIncidents;
import mc.sayda.creraces.registry.ModAttributes;
import net.minecraft.SharedConstants;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

import java.util.Locale;
import java.util.function.Supplier;

/** C2S: changes the operator's own data or the world's time from the debug screen. */
@SuppressWarnings("null")
public class DebugActionPacket {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(CreRaces.MODID, "debug_action");

    private final String action;
    private final String key;
    private final String value;

    public DebugActionPacket(String action, String key, String value) {
        this.action = action;
        this.key = key;
        this.value = value;
    }

    public DebugActionPacket(FriendlyByteBuf buf) {
        this.action = buf.readUtf(32);
        this.key = buf.readUtf(256);
        this.value = buf.readUtf(1024);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(action);
        buf.writeUtf(key);
        buf.writeUtf(value);
    }

    public void handle(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();

        context.queue(() -> {
            // Checked here, they could have lost op in the meantime
            if (!(context.getPlayer() instanceof ServerPlayer player)
                    || !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                return;
            }

            DataUtils.getVariables(player).ifPresent(vars -> {
                try {
                    switch (action) {
                        case "variable", "state" -> {
                            applyVariable(player, vars, key, value);
                            CreRaces.LOGGER.debug("Applied debug variable/state: {} = {}", key, value);
                        }
                        case "customization" -> {
                            vars.setCustomization(key, value);
                            CreRaces.LOGGER.debug("Applied debug customization: {} = {}", key, value);
                        }
                        case "ability_state" -> {
                            vars.setPersistentState(Identifier.parse(key), Double.parseDouble(value));
                            CreRaces.LOGGER.debug("Applied debug ability state: {} = {}", key, value);
                        }
                        case "cooldown" -> {
                            vars.setCooldown(Identifier.parse(key), (int) Double.parseDouble(value));
                            CreRaces.LOGGER.debug("Applied debug cooldown: {} = {}", key, value);
                        }
                        case "race" -> {
                            RaceIncidents.transformPlayer(player, Identifier.parse(value));
                            CreRaces.LOGGER.debug("Applied debug race transformation: {}", value);
                        }
                        case "attribute" -> {
                            applyAttribute(player, key, value);
                            CreRaces.LOGGER.debug("Applied debug attribute: {} = {}", key, value);
                        }
                        case "flag" -> applyFlag(vars, key, value);
                        case "time" -> applyTime(player, key, value);
                    }
                    // transformPlayer already syncs, and time isn't player data
                    if (!action.equals("race") && !action.equals("time")) {
                        RaceIncidents.refreshPlayer(player);
                    }
                } catch (Exception e) {
                    CreRaces.LOGGER.error("Failed to apply debug action: {} {} {}", action, key, value, e);
                }
            });
        });
    }

    private void applyVariable(ServerPlayer player, IPlayerVariables vars, String key, String value) {
        if (key.equalsIgnoreCase("race")) {
            RaceIncidents.transformPlayer(player, Identifier.parse(value));
            return;
        }
        // Not a number, so handle it before parsing
        if (key.equalsIgnoreCase("returndim")) {
            vars.setReturnDim(value);
            return;
        }

        double val;
        try {
            val = Double.parseDouble(value);
        } catch (NumberFormatException e) {
            if (value.equalsIgnoreCase("true"))
                val = 1.0;
            else if (value.equalsIgnoreCase("false"))
                val = 0.0;
            else
                return;
        }

        switch (key.toLowerCase(Locale.ROOT)) {
            case "mana" -> vars.setMana(val);
            case "energy" -> vars.setEnergy(val);
            case "grit" -> vars.setGrit(val);
            case "rage" -> vars.setRage(val);
            case "karma" -> vars.setKarma(val);
            case "ap" -> vars.setAp(val);
            case "ad" -> vars.setAd(val);
            case "ah" -> vars.setAh(val);
            case "cr" -> vars.setCr(val);
            case "coins" -> vars.setCoins(val);
            case "faith" -> vars.setFaith(Math.max(0, val));
            case "raceage" -> vars.setRaceAgeTicks((long) (Math.max(0, val) * SharedConstants.TICKS_PER_GAME_DAY));
            case "soul" -> vars.setSoul(val);
            case "gstate" -> vars.setGState((int) val);
            case "gstatepreference" -> vars.setGStatePreference((int) val);
            case "pocketx" -> vars.setPocketX(val);
            case "pockety" -> vars.setPocketY(val);
            case "pocketz" -> vars.setPocketZ(val);
            case "pocketsize" -> vars.setPocketSize(val);
        }
    }

    private void applyFlag(IPlayerVariables vars, String key, String value) {
        boolean val = value.equalsIgnoreCase("true") || value.equals("1") || value.equals("1.0");
        switch (key) {
            case "isUndead" -> vars.setUndead(val);
            case "isAquatic" -> vars.setAquatic(val);
            case "isSpirit" -> vars.setSpirit(val);
            case "isMini" -> vars.setMini(val);
            case "isLarge" -> vars.setLarge(val);
            case "inSpirit" -> vars.setInSpiritRealm(val);
            case "morphed" -> vars.setMorphed(val);
            case "miniBuild" -> vars.setMiniBuild(val);
            case "largeBuild" -> vars.setLargeBuild(val);
            case "largeMine" -> vars.setLargeMine(val);
        }
    }

    /** Changes the time of day or the day on the overworld's clock, like /time set. */
    private void applyTime(ServerPlayer player, String key, String value) {
        long entered = Math.max(0, (long) Double.parseDouble(value));
        long dayTime = player.level().getOverworldClockTime();
        long time = key.equals("day")
                ? entered * 24000L + dayTime % 24000L
                : dayTime / 24000L * 24000L + entered;
        MinecraftServer server = player.level().getServer();
        server.registryAccess().get(WorldClocks.OVERWORLD)
                .ifPresent(clock -> server.clockManager().setTotalTicks(clock, time));
    }

    private void applyAttribute(ServerPlayer player, String attrId, String value) {
        try {
            double val = Double.parseDouble(value);
            var attr = ModAttributes.getAttribute(Identifier.parse(attrId));
            if (attr != null) {
                AttributeInstance instance = player.getAttribute(attr);
                if (instance != null) {
                    instance.setBaseValue(val);
                }
            }
        } catch (Exception e) {
            CreRaces.LOGGER.error("Failed to apply attribute debug: {} {}", attrId, value, e);
        }
    }
}
