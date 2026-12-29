package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.capability.DataUtils;
import mc.sayda.creraces.capability.IPlayerVariables;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.util.GsonHelper;
import mc.sayda.creraces.util.WorldUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * Adds a room to a pocket dimension from the expansion panel the player clicked. Each face of the
 * panel can have its own rule. Rooms count towards "limit" and have to stay within the owner's
 * plot.
 * <p>Fails if no new room was built, so the actions after it can charge for the room.
 */
@SuppressWarnings("null")
public class ExpandPocketAction implements ActionRegistry.RaceAction {
    private final ScalingValue limit;
    private final Map<Direction, ExpansionRule> rules;
    private final boolean defaultDoorwayClearance;
    private final int doorWidth;
    private final int doorHeight;
    private final int doorDepth;

    public ExpandPocketAction(ScalingValue limit, Map<Direction, ExpansionRule> rules,
            boolean defaultDoorwayClearance, int doorWidth, int doorHeight, int doorDepth) {
        this.limit = limit;
        this.rules = rules;
        this.defaultDoorwayClearance = defaultDoorwayClearance;
        this.doorWidth = doorWidth;
        this.doorHeight = doorHeight;
        this.doorDepth = doorDepth;
    }

    /**
     * What happens at a face of the panel. {@code mode} is "structure" or "shell". For structures,
     * if {@code checkBlock} is already at the check position the room exists and only the door is
     * opened. The check position defaults to one block past the panel.
     */
    private record ExpansionRule(ResourceLocation structure, ScalingValue offsetX, ScalingValue offsetY,
            ScalingValue offsetZ, String mode, @Nullable ResourceLocation shellBlock, int shellRadius,
            int shellHeight, @Nullable ResourceLocation checkBlock, @Nullable Integer checkX,
            @Nullable Integer checkY, @Nullable Integer checkZ) {

        boolean isShell() {
            return "shell".equals(mode);
        }

        BlockPos checkPos(BlockPos panelPos, Direction facing) {
            if (checkX == null && checkY == null && checkZ == null) {
                return panelPos.relative(facing.getOpposite(), 1);
            }
            return panelPos.offset(checkX != null ? checkX : 0, checkY != null ? checkY : 0,
                    checkZ != null ? checkZ : 0);
        }
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        if (player.level().isClientSide() || interactPos == null) {
            return true;
        }
        ServerLevel level = (ServerLevel) player.level();

        BlockState panel = level.getBlockState(interactPos);
        Direction facing;
        if (panel.hasProperty(BlockStateProperties.FACING)) {
            facing = panel.getValue(BlockStateProperties.FACING);
        } else if (panel.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            facing = panel.getValue(BlockStateProperties.HORIZONTAL_FACING);
        } else {
            CreRaces.LOGGER.warn("Pocket expansion panel at {} has no facing property", interactPos);
            return false;
        }

        ExpansionRule rule = rules.get(facing);
        if (rule == null) {
            CreRaces.LOGGER.warn("Pocket expansion has no rule for the {} face", facing);
            showNotSupported(player);
            return false;
        }

        IPlayerVariables vars = DataUtils.getVariables(player).orElse(null);
        if (vars == null) {
            showNotSupported(player);
            return false;
        }
        return expand(level, player, target, slot, interactPos, facing, rule, vars);
    }

    /** Returns whether a new room was built. */
    private boolean expand(ServerLevel level, Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            BlockPos panelPos, Direction facing, ExpansionRule rule, IPlayerVariables vars) {
        int maxLimit = (int) Math.round(limit.evaluate(player, target, slot));

        // Has to stay within the player's plot
        double dx = panelPos.getX() - vars.getPocketX();
        double dz = panelPos.getZ() - vars.getPocketZ();
        double boundary = CreRacesConfig.POCKET_BOUNDARY.get();
        if (dx * dx + dz * dz > boundary * boundary) {
            playNote(level, panelPos, SoundEvents.NOTE_BLOCK_BASS);
            player.displayClientMessage(Component.translatable("msg.creraces.pocket.boundary"), true);
            return false;
        }

        if (roomAlreadyExists(level, panelPos, facing, rule)) {
            clearDoorway(level, panelPos, facing);
            playNote(level, panelPos, SoundEvents.NOTE_BLOCK_CHIME);
            player.displayClientMessage(Component.translatable("msg.creraces.expand_pocket.existing"), true);
            return false;
        }

        if (vars.getPocketSize() >= maxLimit) {
            playNote(level, panelPos, SoundEvents.NOTE_BLOCK_BASS);
            player.displayClientMessage(Component.translatable("msg.creraces.expand_pocket.max_limit",
                    (int) vars.getPocketSize(), maxLimit), true);
            return false;
        }

        boolean built = rule.isShell()
                ? buildShell(level, player, panelPos, facing, rule)
                : placeStructure(level, player, target, slot, panelPos, facing, rule);
        if (!built) {
            return false;
        }

        playNote(level, panelPos, SoundEvents.NOTE_BLOCK_CHIME);
        vars.setPocketSize(vars.getPocketSize() + 1);
        player.displayClientMessage(Component.translatable("msg.creraces.expand_pocket.remaining",
                (int) vars.getPocketSize(), maxLimit), true);
        return true;
    }

    private static boolean roomAlreadyExists(ServerLevel level, BlockPos panelPos, Direction facing,
            ExpansionRule rule) {
        if (rule.isShell() || rule.checkBlock() == null) {
            return false;
        }
        Block expected = BuiltInRegistries.BLOCK.get(rule.checkBlock());
        return level.getBlockState(rule.checkPos(panelPos, facing)).getBlock() == expected;
    }

    /** Builds a box of the rule's shell block. */
    private static boolean buildShell(ServerLevel level, Player player, BlockPos panelPos, Direction facing,
            ExpansionRule rule) {
        if (rule.shellBlock() == null) {
            CreRaces.LOGGER.error("Pocket expansion has no shell_block set for the {} face", facing);
            showNotSupported(player);
            return false;
        }
        if (!BuiltInRegistries.BLOCK.containsKey(rule.shellBlock())) {
            CreRaces.LOGGER.error("Unknown shell block '{}' in a pocket expansion", rule.shellBlock());
            return false;
        }
        BlockState shell = BuiltInRegistries.BLOCK.get(rule.shellBlock()).defaultBlockState();

        int r = rule.shellRadius();
        BlockPos corner1 = panelPos.offset(r, rule.shellHeight() - 2, r);
        BlockPos corner2 = panelPos.offset(-r, 5 - rule.shellHeight(), -r);
        for (BlockPos pos : BlockPos.betweenClosed(corner1, corner2)) {
            boolean onFace = pos.getX() == corner1.getX() || pos.getX() == corner2.getX()
                    || pos.getY() == corner1.getY() || pos.getY() == corner2.getY()
                    || pos.getZ() == corner1.getZ() || pos.getZ() == corner2.getZ();
            if (onFace) {
                level.setBlock(pos, shell, Block.UPDATE_ALL);
            }
        }
        return true;
    }

    private boolean placeStructure(ServerLevel level, Player player, @Nullable LivingEntity target,
            @Nullable AbilitySlot slot, BlockPos panelPos, Direction facing, ExpansionRule rule) {
        BlockPos origin = panelPos.offset(
                (int) Math.round(rule.offsetX().evaluate(player, target, slot)),
                (int) Math.round(rule.offsetY().evaluate(player, target, slot)),
                (int) Math.round(rule.offsetZ().evaluate(player, target, slot)));

        // Cleared again after placing, since the new room has a wall there
        clearDoorway(level, panelPos, facing);
        StructureTemplate template = level.getStructureManager().getOrCreate(rule.structure());
        if (template == null) {
            CreRaces.LOGGER.error("Unknown structure '{}' in a pocket expansion", rule.structure());
            return false;
        }
        template.placeInWorld(level, origin, origin, new StructurePlaceSettings(), level.random, Block.UPDATE_ALL);
        clearDoorway(level, panelPos, facing);
        return true;
    }

    private void clearDoorway(ServerLevel level, BlockPos panelPos, Direction facing) {
        if (defaultDoorwayClearance) {
            WorldUtils.removeDoor(level, panelPos, facing, doorWidth, doorHeight, doorDepth);
        }
    }

    private static void playNote(ServerLevel level, BlockPos pos, Holder<SoundEvent> sound) {
        level.playSound(null, pos, sound.value(), SoundSource.NEUTRAL, 1.0f, 1.0f);
    }

    private static void showNotSupported(Player player) {
        player.displayClientMessage(Component.translatable("msg.creraces.expand_pocket.not_supported"), true);
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("expand_pocket"), json -> {
            Map<Direction, ExpansionRule> rules = new HashMap<>();
            if (json.has("faces") && json.get("faces").isJsonObject()) {
                JsonObject faces = json.getAsJsonObject("faces");
                for (Direction dir : Direction.values()) {
                    if (faces.has(dir.getName())) {
                        rules.put(dir, parseRule(faces.getAsJsonObject(dir.getName())));
                    }
                }
            } else {
                // Without "faces" all horizontal ones use the same rule
                ExpansionRule shared = new ExpansionRule(
                        ResourceLocation.parse(GsonHelper.getAsString(json, "structure", "creraces:pocket")),
                        ScalingValue.fromJson(json, "offset_x", 0.0),
                        ScalingValue.fromJson(json, "offset_y", 0.0),
                        ScalingValue.fromJson(json, "offset_z", 0.0),
                        "structure", null, 0, 0, null, null, null, null);
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    rules.put(dir, shared);
                }
            }

            return new ExpandPocketAction(
                    ScalingValue.fromJson(json, "limit", 9.0),
                    rules,
                    GsonHelper.getAsBoolean(json, "doorway_clearance", true),
                    GsonHelper.getAsInt(json, "door_width", 3),
                    GsonHelper.getAsInt(json, "door_height", 3),
                    GsonHelper.getAsInt(json, "door_depth", 2));
        });
    }

    private static ExpansionRule parseRule(JsonObject face) {
        String shellBlock = GsonHelper.getNullableString(face, "shell_block", null);
        String checkBlock = GsonHelper.getNullableString(face, "check_block", null);
        return new ExpansionRule(
                ResourceLocation.parse(GsonHelper.getAsString(face, "structure", "creraces:pocket")),
                ScalingValue.fromJson(face, "offset_x", 0.0),
                ScalingValue.fromJson(face, "offset_y", 0.0),
                ScalingValue.fromJson(face, "offset_z", 0.0),
                GsonHelper.getAsString(face, "mode", "structure"),
                shellBlock != null ? ResourceLocation.parse(shellBlock) : null,
                GsonHelper.getAsInt(face, "shell_radius", 14),
                GsonHelper.getAsInt(face, "shell_height", 7),
                checkBlock != null ? ResourceLocation.parse(checkBlock) : null,
                face.has("check_x") ? face.get("check_x").getAsInt() : null,
                face.has("check_y") ? face.get("check_y").getAsInt() : null,
                face.has("check_z") ? face.get("check_z").getAsInt() : null);
    }
}
