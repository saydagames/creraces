package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.condition.Condition;
import mc.sayda.creraces.engine.condition.ConditionRegistry;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.PocketManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Moves the caster to their pocket dimension, or back out. The first time it claims a plot and
 * builds the starting room.
 */
public class PocketEntryAction implements ActionRegistry.RaceAction {
    private final Identifier dimension;
    private final Identifier structure;
    private final ScalingValue spawnOffsetX;
    private final ScalingValue spawnOffsetY;
    private final ScalingValue spawnOffsetZ;
    private final ScalingValue structureOffsetX;
    private final ScalingValue structureOffsetY;
    private final ScalingValue structureOffsetZ;
    private final ScalingValue returnOffsetX;
    private final ScalingValue returnOffsetY;
    private final ScalingValue returnOffsetZ;
    @Nullable
    private final Condition condition;
    @Nullable
    private final String blockedMessage;

    public PocketEntryAction(Identifier dimension, Identifier structure,
            ScalingValue spawnOffsetX, ScalingValue spawnOffsetY, ScalingValue spawnOffsetZ,
            ScalingValue structureOffsetX, ScalingValue structureOffsetY, ScalingValue structureOffsetZ,
            ScalingValue returnOffsetX, ScalingValue returnOffsetY, ScalingValue returnOffsetZ,
            @Nullable Condition condition, @Nullable String blockedMessage) {
        this.dimension = dimension;
        this.structure = structure;
        this.spawnOffsetX = spawnOffsetX;
        this.spawnOffsetY = spawnOffsetY;
        this.spawnOffsetZ = spawnOffsetZ;
        this.structureOffsetX = structureOffsetX;
        this.structureOffsetY = structureOffsetY;
        this.structureOffsetZ = structureOffsetZ;
        this.returnOffsetX = returnOffsetX;
        this.returnOffsetY = returnOffsetY;
        this.returnOffsetZ = returnOffsetZ;
        this.condition = condition;
        this.blockedMessage = blockedMessage;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return true;
        }
        ServerLevel pocketWorld = serverPlayer.level().getServer()
                .getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (pocketWorld == null) {
            CreRaces.LOGGER.error("Could not find pocket dimension: {}", dimension);
            return true;
        }

        DataUtils.getVariables(serverPlayer).ifPresent(vars -> {
            if (serverPlayer.level().dimension().identifier().equals(dimension)) {
                double x = vars.getReturnX() + returnOffsetX.evaluate(player, target, slot);
                double y = vars.getReturnY() + returnOffsetY.evaluate(player, target, slot);
                double z = vars.getReturnZ() + returnOffsetZ.evaluate(player, target, slot);
                teleport(serverPlayer, vars.getReturnDim(), x, y, z);
                return;
            }

            if (condition != null && !condition.evaluate(player, target, slot, interactPos)) {
                serverPlayer.sendOverlayMessage(Component.translatable(
                        blockedMessage != null ? blockedMessage : "msg.creraces.pocket.entry_blocked"));
                return;
            }

            vars.setReturnX(serverPlayer.getX());
            vars.setReturnY(serverPlayer.getY());
            vars.setReturnZ(serverPlayer.getZ());
            vars.setReturnDim(serverPlayer.level().dimension().identifier().toString());

            if (!vars.hasPocket()) {
                createPocket(serverPlayer, pocketWorld, vars, target, slot);
            }
            serverPlayer.teleportTo(pocketWorld, vars.getPocketSpawnX(), vars.getPocketSpawnY(),
                    vars.getPocketSpawnZ(), Set.of(), 0, 0, true);
        });
        return true;
    }

    private void createPocket(ServerPlayer player, ServerLevel pocketWorld, IPlayerVariables vars,
            @Nullable LivingEntity target, @Nullable AbilitySlot slot) {
        // Always a new index, even after a race reset
        vars.setPocketIndex(PocketManager.getNextIndex());
        Vec3 corner = PocketManager.plotCorner(vars.getPocketIndex());
        double x = corner.x;
        double y = corner.y;
        double z = corner.z;
        vars.setPocketX(x);
        vars.setPocketY(y);
        vars.setPocketZ(z);

        double structureX = structureOffsetX.evaluate(player, target, slot);
        double structureY = structureOffsetY.evaluate(player, target, slot);
        double structureZ = structureOffsetZ.evaluate(player, target, slot);
        StructureTemplate template = pocketWorld.getStructureManager().getOrCreate(structure);
        if (template == null) {
            CreRaces.LOGGER.warn("Pocket structure not found: {}", structure);
            return;
        }
        BlockPos origin = BlockPos.containing(x + structureX, y + structureY, z + structureZ);
        template.placeInWorld(pocketWorld, origin, origin, new StructurePlaceSettings(), pocketWorld.getRandom(),
                Block.UPDATE_ALL);
        vars.setHasPocket(true);

        // Only set once
        vars.setPocketSpawnX(x + spawnOffsetX.evaluate(player, target, slot) + structureX);
        vars.setPocketSpawnY(y + spawnOffsetY.evaluate(player, target, slot) + structureY);
        vars.setPocketSpawnZ(z + spawnOffsetZ.evaluate(player, target, slot) + structureZ);
    }

    /** Falls back to the world's spawn if the dimension is gone. */
    private static void teleport(ServerPlayer player, String dimension, double x, double y, double z) {
        Identifier dimensionId = Identifier.tryParse(
                dimension == null || dimension.isEmpty() ? "minecraft:overworld" : dimension);
        ServerLevel level = dimensionId != null
                ? player.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimensionId))
                : player.level().getServer().getLevel(Level.OVERWORLD);
        if (level != null) {
            player.teleportTo(level, x, y, z, Set.of(), player.getYRot(), player.getXRot(), true);
        } else {
            ServerLevel spawnLevel = player.level().getServer().findRespawnDimension();
            BlockPos spawn = spawnLevel.getRespawnData().pos();
            player.teleportTo(spawnLevel, spawn.getX(), spawn.getY(), spawn.getZ(), Set.of(), 0, 0, true);
        }
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("enter_pocket"), json -> new PocketEntryAction(
                Identifier.parse(GsonHelper.getAsString(json, "dimension", "creraces:pocket")),
                Identifier.parse(GsonHelper.getAsString(json, "structure", "creraces:box")),
                ScalingValue.fromJson(json, "spawn_x", 6),
                ScalingValue.fromJson(json, "spawn_y", 2.0),
                ScalingValue.fromJson(json, "spawn_z", 6),
                ScalingValue.fromJson(json, "structure_x", 0.0),
                ScalingValue.fromJson(json, "structure_y", 0.0),
                ScalingValue.fromJson(json, "structure_z", 0.0),
                ScalingValue.fromJson(json, "return_offset_x", 0.0),
                ScalingValue.fromJson(json, "return_offset_y", 0.0),
                ScalingValue.fromJson(json, "return_offset_z", 0.0),
                ConditionRegistry.optional(json, "condition"),
                GsonHelper.getNullableString(json, "blocked_message", null)));
    }
}
