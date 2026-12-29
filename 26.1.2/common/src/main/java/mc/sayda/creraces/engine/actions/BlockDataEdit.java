package mc.sayda.creraces.engine.actions;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.engine.DataValue;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.TagValueInput;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * "data" and "state" for place_block and update_block. "data" is a list of changes to the block
 * entity, each with a "key" and a "value" or "operation": "remove". "state" has block state
 * properties.
 */
@SuppressWarnings("null")
record BlockDataEdit(String key, @Nullable DataValue value) {

    static List<BlockDataEdit> parseList(JsonObject json) {
        List<BlockDataEdit> edits = new ArrayList<>();
        if (!json.has("data")) {
            return edits;
        }
        for (JsonElement element : json.getAsJsonArray("data")) {
            JsonObject entry = element.getAsJsonObject();
            String key = GsonHelper.getAsString(entry, "key");
            String operation = GsonHelper.getAsString(entry, "operation", "set");
            if (operation.equals("remove")) {
                edits.add(new BlockDataEdit(key, null));
            } else if (operation.equals("set")) {
                DataValue value = DataValue.fromJson(entry, "value", DataValue.DataType.DOUBLE);
                if (value == null) {
                    throw new IllegalArgumentException("block data '" + key + "' needs a \"value\"");
                }
                edits.add(new BlockDataEdit(key, value));
            } else {
                throw new IllegalArgumentException("unknown operation '" + operation + "' (set, remove)");
            }
        }
        return edits;
    }

    static Map<String, String> parseState(JsonObject json) {
        Map<String, String> changes = new LinkedHashMap<>();
        if (json.has("state") && json.get("state").isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("state").entrySet()) {
                changes.put(entry.getKey(), entry.getValue().getAsString());
            }
        }
        return changes;
    }

    /** Skips unknown properties and values. */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    static BlockState withProperties(BlockState state, Map<String, String> changes) {
        for (Map.Entry<String, String> change : changes.entrySet()) {
            for (Property<?> property : state.getProperties()) {
                if (property.getName().equals(change.getKey())) {
                    Optional<? extends Comparable<?>> parsed = ((Property) property).getValue(change.getValue());
                    if (parsed.isPresent()) {
                        state = state.setValue((Property) property, (Comparable) parsed.get());
                    }
                }
            }
        }
        return state;
    }

    /** Returns whether anything changed. */
    static boolean applyAll(List<BlockDataEdit> edits, BlockEntity blockEntity, Player player,
            @Nullable LivingEntity target, @Nullable AbilitySlot slot, @Nullable BlockPos interactPos) {
        HolderLookup.Provider registries = player.level().registryAccess();
        CompoundTag tag = blockEntity.saveWithFullMetadata(registries);
        boolean changed = false;
        for (BlockDataEdit edit : edits) {
            if (edit.value() == null) {
                changed |= tag.contains(edit.key());
                tag.remove(edit.key());
            } else {
                changed |= edit.value().writeInto(tag, edit.key(), player, target, slot, interactPos);
            }
        }
        if (changed) {
            try (ProblemReporter.ScopedCollector reporter =
                    new ProblemReporter.ScopedCollector(blockEntity.problemPath(), CreRaces.LOGGER)) {
                blockEntity.loadWithComponents(TagValueInput.create(reporter, registries, tag));
            }
            blockEntity.setChanged();
        }
        return changed;
    }
}
