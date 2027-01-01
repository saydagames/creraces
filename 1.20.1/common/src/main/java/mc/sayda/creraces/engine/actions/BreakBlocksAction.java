package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import mc.sayda.creraces.engine.Position;
import mc.sayda.creraces.engine.ScalingValue;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.util.BlockProtection;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Breaks the block at "position", or all blocks within "radius" or a "shape" (see AreaShape). Skips
 * "exclude", unbreakable blocks and blocks harder than the limit or "max_hardness", though "bypass"
 * ignores the last two. "silk_touch" and "fortune" change the drops.
 */
@SuppressWarnings("null")
public class BreakBlocksAction implements ActionRegistry.RaceAction {
    private final Position position;
    private final ScalingValue radius;
    @Nullable
    private final AreaShape area;
    private final boolean dropItems;
    private final boolean bypass;
    @Nullable
    private final ScalingValue maxHardness;
    private final List<String> exclude;
    private final boolean silkTouch;
    private final ScalingValue fortune;

    public BreakBlocksAction(Position position, ScalingValue radius, @Nullable AreaShape area, boolean dropItems,
            boolean bypass, @Nullable ScalingValue maxHardness, List<String> exclude, boolean silkTouch,
            ScalingValue fortune) {
        this.position = position;
        this.radius = radius;
        this.area = area;
        this.dropItems = dropItems;
        this.bypass = bypass;
        this.maxHardness = maxHardness;
        this.exclude = exclude;
        this.silkTouch = silkTouch;
        this.fortune = fortune;
    }

    @Override
    public boolean execute(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        Level level = player.level();
        if (level.isClientSide()) {
            return true;
        }
        if (!level.getGameRules().getBoolean(ModGameRules.RULE_RACEGRIEFING)) {
            player.displayClientMessage(Component.translatable("msg.creraces.race_griefing_disabled"), true);
            return false;
        }
        List<BlockPos> blocks = targetBlocks(player, target, slot, interactPos);
        if (blocks == null) {
            return false;
        }

        float hardnessLimit = hardnessLimit(player, target, slot, interactPos);
        int fortuneLevel = (int) fortune.evaluate(player, target, slot, interactPos);
        ItemStack tool = silkTouch || fortuneLevel > 0 ? MiningTool.of(level, silkTouch, fortuneLevel)
                : ItemStack.EMPTY;
        boolean brokeAny = false;
        BlockProtection protection = new BlockProtection(player);
        for (BlockPos pos : blocks) {
            if (!canBreak(level, pos, hardnessLimit) || !protection.allows(pos)) {
                continue;
            }
            if (!dropItems) {
                brokeAny |= level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            } else if (tool.isEmpty()) {
                brokeAny |= level.destroyBlock(pos, true, player);
            } else {
                brokeAny |= breakWith(level, pos, player, tool);
            }
        }
        protection.tellIfRefused();
        return brokeAny;
    }

    /** Breaks the block with {@code tool}'s enchantments. */
    private static boolean breakWith(Level level, BlockPos pos, Player player, ItemStack tool) {
        Block.dropResources(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), player, tool);
        return level.destroyBlock(pos, false, player);
    }

    @Nullable
    private List<BlockPos> targetBlocks(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        int maxRadius = CreRacesConfig.BREAK_BLOCKS_MAX_RADIUS.get();
        if (area != null) {
            AreaShape.Placed placed = area.place(player, target, slot, interactPos, maxRadius);
            return placed != null ? placed.blocks() : null;
        }

        BlockPos center = position.resolveBlock(player, target, slot, interactPos);
        if (center == null) {
            return null;
        }
        double r = radius.evaluate(player, target, slot, interactPos);
        if (maxRadius > 0) {
            r = Math.min(r, maxRadius);
        }
        int reach = (int) Math.max(0, r);
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-reach, -reach, -reach),
                center.offset(reach, reach, reach))) {
            blocks.add(pos.immutable());
        }
        return blocks;
    }

    /** The lower of the config's limit and "max_hardness". Negative is no limit. */
    private float hardnessLimit(Player player, @Nullable LivingEntity target, @Nullable AbilitySlot slot,
            @Nullable BlockPos interactPos) {
        float limit = CreRacesConfig.REMOVE_BLOCK_HARDNESS_LIMIT.get().floatValue();
        if (maxHardness == null) {
            return limit;
        }
        float own = (float) maxHardness.evaluate(player, target, slot, interactPos);
        return limit < 0 ? own : Math.min(limit, own);
    }

    /** "bypass" allows unbreakable and too hard blocks. */
    private boolean canBreak(Level level, BlockPos pos, float hardnessLimit) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || exclude.stream().anyMatch(definition ->
                BlockDefinitionMatcher.matches(state, definition))) {
            return false;
        }
        if (bypass) {
            return true;
        }
        float hardness = state.getDestroySpeed(level, pos);
        return hardness >= 0 && (hardnessLimit < 0 || hardness <= hardnessLimit);
    }

    static List<String> blockList(JsonObject json, String key) {
        List<String> list = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement entry : json.getAsJsonArray(key)) {
                list.add(entry.getAsString());
            }
        }
        return list;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("break_blocks"), json -> new BreakBlocksAction(
                Position.fromJson(json, "position", Position.of(Position.Source.SELF)),
                ScalingValue.fromJson(json, "radius", 0.0),
                json.has("shape") ? AreaShape.fromJson(json, 0.0) : null,
                GsonHelper.getAsBoolean(json, "drop_items", true),
                GsonHelper.getAsBoolean(json, "bypass", false),
                json.has("max_hardness") ? ScalingValue.fromJson(json, "max_hardness", 0.0) : null,
                blockList(json, "exclude"),
                GsonHelper.getAsBoolean(json, "silk_touch", false),
                ScalingValue.fromJson(json, "fortune", 0.0)));
    }
}
