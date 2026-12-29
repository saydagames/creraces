package mc.sayda.creraces.util;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Where a player was before entering another dimension, for the tree gateways to send them back. In
 * the persistent data, which is lost on death.
 */
public final class ReturnPoint {
    private static final String KEY = "creraces:return_point";

    private ReturnPoint() {}

    /** Stores the current position as the way back from {@code destination}. */
    public static void save(ServerPlayer player, ResourceKey<Level> destination) {
        CompoundTag point = new CompoundTag();
        point.putString("dimension", player.level().dimension().identifier().toString());
        point.putDouble("x", player.getX());
        point.putDouble("y", player.getY());
        point.putDouble("z", player.getZ());
        point.putFloat("yaw", player.getYRot());
        point.putFloat("pitch", player.getXRot());
        point.putString("destination", destination.identifier().toString());
        data(player).put(KEY, point);
    }

    /** Teleports the player back and clears the point. Returns false if there was none. */
    public static boolean sendBack(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.contains(KEY)) {
            return false;
        }
        CompoundTag point = data.getCompoundOrEmpty(KEY);
        data.remove(KEY);
        ServerLevel level = levelOf(player, point.getStringOr("dimension", ""));
        if (level == null) {
            return false;
        }
        player.teleportTo(level, point.getDoubleOr("x", 0), point.getDoubleOr("y", 0), point.getDoubleOr("z", 0),
                Set.of(), point.getFloatOr("yaw", 0), point.getFloatOr("pitch", 0), true);
        return true;
    }

    /** Clears the point if the player is in any other dimension. */
    public static void forgetUnlessIn(ServerPlayer player, ResourceKey<Level> current) {
        CompoundTag data = data(player);
        String destination = data.getCompoundOrEmpty(KEY).getStringOr("destination", "");
        if (data.contains(KEY) && !destination.equals(current.identifier().toString())) {
            data.remove(KEY);
        }
    }

    private static CompoundTag data(ServerPlayer player) {
        return ((IPersistentDataAccessor) player).creraces$getPersistentData();
    }

    @Nullable
    private static ServerLevel levelOf(ServerPlayer player, String dimensionId) {
        Identifier id = Identifier.tryParse(dimensionId);
        return id == null ? null : player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }
}
