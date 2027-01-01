package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.engine.ActionRegistry;
import mc.sayda.creraces.engine.AreaShape;
import mc.sayda.creraces.engine.traits.BlockDefinitionMatcher;
import mc.sayda.creraces.registry.ModGameRules;
import mc.sayda.creraces.util.BlockProtection;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Turns blocks in an area into others. "conversions" lists what changes ("from", an id or #tag with
 * optional "state") and into what ("to"). The first match counts. Needs the raceGriefing game rule.
 */
@SuppressWarnings("null")
public class ConvertBlocksAction implements ActionRegistry.RaceAction {
    private record Conversion(String from, Map<String, String> state, BlockState to) {
        boolean fits(BlockState block) {
            if (!BlockDefinitionMatcher.matches(block, from)) {
                return false;
            }
            for (Map.Entry<String, String> wanted : state.entrySet()) {
                Property<?> property = block.getBlock().getStateDefinition().getProperty(wanted.getKey());
                if (property == null || !wanted.getValue().equals(valueName(block, property))) {
                    return false;
                }
            }
            return true;
        }

        private static <T extends Comparable<T>> String valueName(BlockState block, Property<T> property) {
            return property.getName(block.getValue(property));
        }
    }

    private final AreaShape area;
    private final List<Conversion> conversions;

    private ConvertBlocksAction(AreaShape area, List<Conversion> conversions) {
        this.area = area;
        this.conversions = conversions;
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
        AreaShape.Placed placed = area.place(player, target, slot, interactPos, CreRacesConfig.AOE_MAX_RADIUS.get());
        if (placed == null) {
            return false;
        }
        boolean convertedAny = false;
        BlockProtection protection = new BlockProtection(player);
        for (BlockPos pos : placed.blocks()) {
            BlockState block = level.getBlockState(pos);
            for (Conversion conversion : conversions) {
                if (conversion.fits(block)) {
                    if (protection.allows(pos)) {
                        level.setBlockAndUpdate(pos, conversion.to());
                        convertedAny = true;
                    }
                    break;
                }
            }
        }
        protection.tellIfRefused();
        return convertedAny;
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("convert_blocks"), json -> {
            if (!json.has("conversions")) {
                throw new IllegalArgumentException("convert_blocks needs a \"conversions\" list");
            }
            List<Conversion> conversions = new ArrayList<>();
            for (JsonElement element : json.getAsJsonArray("conversions")) {
                JsonObject entry = element.getAsJsonObject();
                conversions.add(new Conversion(GsonHelper.getAsString(entry, "from"), BlockDataEdit.parseState(entry),
                        PlaceBlockAction.parseBlock(GsonHelper.getAsString(entry, "to")).defaultBlockState()));
            }
            return new ConvertBlocksAction(AreaShape.fromJson(json, 3.0), conversions);
        });
    }
}
