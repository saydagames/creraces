package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.EntitySelector;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.SafeSpot;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.ReturnPoint;
import mc.sayda.creraces.worldgen.FairyRealmTrees;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Teleports an entity to "position", for players also in another "dimension". "save_return_point"
 * saves where they left from. "safety" searches for a free spot within "safety_range" (see
 * SafeSpot). Fails without one, or if it's further than "max_distance". Players going to a fairy
 * realm tree wait until it has grown.
 */
@SuppressWarnings("null")
public class TeleportAction implements ActionRegistry.RaceAction {
    private final Position position;
    @Nullable
    private final Identifier dimension;
    private final boolean saveReturnPoint;
    private final EntitySelector entity;
    private final SafeSpot.Search safety;
    private final ScalingValue safetyRange;
    @Nullable
    private final ScalingValue maxDistance;

    public TeleportAction(Position position, @Nullable Identifier dimension, boolean saveReturnPoint,
            EntitySelector entity, SafeSpot.Search safety, ScalingValue safetyRange,
            @Nullable ScalingValue maxDistance) {
        this.position = position;
        this.dimension = dimension;
        this.saveReturnPoint = saveReturnPoint;
        this.entity = entity;
        this.safety = safety;
        this.safetyRange = safetyRange;
        this.maxDistance = maxDistance;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        LivingEntity subject = entity.resolve(player, target);
        if (subject == null || !(subject.level() instanceof ServerLevel currentLevel)) {
            return true;
        }
        Vec3 destination = position.resolve(player, target, slot, interactPos);
        if (destination == null) {
            return false;
        }

        ServerLevel targetLevel = currentLevel;
        if (dimension != null) {
            targetLevel = currentLevel.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
            if (targetLevel == null) {
                CreRaces.LOGGER.error("TeleportAction: unknown dimension '{}'", dimension);
                return false;
            }
        }

        if (maxDistance != null && targetLevel == currentLevel
                && subject.position().distanceTo(destination) > maxDistance.evaluate(player, target, slot,
                        interactPos)) {
            player.sendOverlayMessage(Component.translatable("msg.creraces.teleport_too_far"));
            return false;
        }

        if (subject instanceof ServerPlayer traveller && FairyRealmTrees.isGrowing(targetLevel, destination)) {
            FairyRealmTrees.whenGrown(traveller, targetLevel, destination,
                    () -> execute(player, target, slot, interactPos));
            return true;
        }

        destination = SafeSpot.find(subject, targetLevel, destination, safety,
                (int) safetyRange.evaluate(player, target, slot, interactPos));
        if (destination == null) {
            return false;
        }

        if (subject instanceof ServerPlayer serverPlayer) {
            if (saveReturnPoint) {
                ReturnPoint.save(serverPlayer, targetLevel.dimension());
            }
            serverPlayer.teleportTo(targetLevel, destination.x, destination.y, destination.z, Set.of(),
                    serverPlayer.getYRot(), serverPlayer.getXRot(), true);
        } else if (targetLevel == currentLevel) {
            subject.teleportTo(destination.x, destination.y, destination.z);
        } else {
            return false;
        }
        return true;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("teleport"), json -> {
            if (!json.has("position")) {
                throw new IllegalArgumentException("teleport needs a \"position\"");
            }
            String dimensionText = GsonHelper.getNullableString(json, "dimension", null);
            Identifier dimension = dimensionText != null ? Identifier.tryParse(dimensionText) : null;
            if (dimensionText != null && dimension == null) {
                throw new IllegalArgumentException("malformed dimension '" + dimensionText + "'");
            }
            return new TeleportAction(
                    Position.fromJson(json, "position", Position.of(Position.Source.SELF)),
                    dimension,
                    GsonHelper.getAsBoolean(json, "save_return_point", false),
                    EntitySelector.fromJson(json, EntitySelector.SELF),
                    SafeSpot.Search.fromJson(json, "safety"),
                    ScalingValue.fromJson(json, "safety_range", 8.0),
                    json.has("max_distance") ? ScalingValue.fromJson(json, "max_distance", 0.0) : null);
        });
    }
}
