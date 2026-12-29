package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.race.CosmeticIncidents;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.twilight_lib.capabilities.IMorph;
import mc.sayda.twilight_lib.network.NetworkHandler;
import mc.sayda.twilight_lib.network.SyncMorphPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Morphs the caster into an entity with Twilight Lib, or back without an entity_type. Can also
 * change their size with Pehkui. "tint" is "#RRGGBB" or a {customization}, and applies to the
 * texture's tint mask.
 */
public class MorphAction implements ActionRegistry.RaceAction {

    @Nullable
    private final String entityType;
    private final ScalingValue scale;
    @Nullable
    private final String tint;

    public MorphAction(@Nullable String entityType, ScalingValue scale, @Nullable String tint) {
        this.entityType = entityType;
        this.scale = scale;
        this.tint = tint;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            if (entityType == null || entityType.isEmpty()) {
                endMorph(player, vars);
            } else {
                IMorph morphData = mc.sayda.twilight_lib.capabilities.DataUtils.getMorphData(player);
                Identifier entityId = Identifier.parse(
                        CosmeticIncidents.resolvePlaceholders(player, entityType));
                vars.setMorphed(true);
                morphData.setEntityType(Optional.of(entityId));
                int color = tint == null ? 0xFFFFFF : CosmeticIncidents.tintFor(player, tint);
                morphData.setTint(color, true);
                NetworkHandler.sendMorphToAll(SyncMorphPacket.of(player.getUUID(), Optional.of(entityId),
                        morphData.isNametagHidden(), color));

                double s = scale.evaluate(player, target, slot);
                if (s > 0 && s != 1.0) {
                    runScaleCommand(player, "scale set pehkui:base " + s + " @s");
                }
            }
            BoundaryHandler.resyncVariables(player, player);
        });
        return true;
    }

    public static void unmorph(Player player) {
        DataUtils.getVariables(player).ifPresent(vars -> {
            IMorph morphData = mc.sayda.twilight_lib.capabilities.DataUtils.getMorphData(player);
            if (vars.isMorphed() || morphData.getEntityType().isPresent()) {
                endMorph(player, vars);
                BoundaryHandler.resyncVariables(player, player);
            }
        });
    }

    private static void endMorph(Player player, IPlayerVariables vars) {
        IMorph morphData = mc.sayda.twilight_lib.capabilities.DataUtils.getMorphData(player);
        vars.setMorphed(false);
        morphData.setEntityType(Optional.empty());
        morphData.setTint(0xFFFFFF, true);
        NetworkHandler.sendMorphToAll(SyncMorphPacket.of(player.getUUID(), Optional.empty()));
        runScaleCommand(player, "scale reset @s");
    }

    /** Runs a /scale command as the player with full permissions. */
    private static void runScaleCommand(Player player, String command) {
        if (player instanceof ServerPlayer serverPlayer) {
            CommandSourceStack source = serverPlayer.createCommandSourceStack()
                    .withPermission(LevelBasedPermissionSet.OWNER).withSuppressedOutput();
            serverPlayer.level().getServer().getCommands().performPrefixedCommand(source, command);
        }
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("morph"), json -> new MorphAction(
                GsonHelper.getNullableString(json, "entity_type", null),
                ScalingValue.fromJson(json, "scale", 1.0),
                GsonHelper.getNullableString(json, "tint", null)));
    }
}
