package mc.sayda.creraces.util;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Entity types to always or never target, set with a Target List. Used by turrets. */
public class TargetList {
    private static final String TARGET = "Target";
    private static final String SKIP = "Skip";

    private final Set<String> target = new LinkedHashSet<>();
    private final Set<String> skip = new LinkedHashSet<>();

    /** True to always target it, false to never, null for the default rules. */
    @Nullable
    public Boolean verdict(EntityType<?> type) {
        String id = idOf(type);
        if (skip.contains(id)) {
            return false;
        }
        return target.contains(id) ? Boolean.TRUE : null;
    }

    /**
     * Adds the type to one side and removes it from the other. If it was already there it's
     * removed. Returns whether it's on the list now.
     */
    public boolean toggle(EntityType<?> type, boolean alwaysTarget) {
        String id = idOf(type);
        Set<String> side = alwaysTarget ? target : skip;
        if (side.remove(id)) {
            return false;
        }
        (alwaysTarget ? skip : target).remove(id);
        side.add(id);
        return true;
    }

    public boolean isEmpty() {
        return target.isEmpty() && skip.isEmpty();
    }

    public void clear() {
        target.clear();
        skip.clear();
    }

    public void copyFrom(TargetList other) {
        clear();
        target.addAll(other.target);
        skip.addAll(other.skip);
    }

    /** Names for the tooltip, or the id if the type doesn't exist anymore. */
    public List<Component> names(boolean alwaysTarget) {
        List<Component> names = new ArrayList<>();
        for (String id : alwaysTarget ? target : skip) {
            ResourceLocation key = ResourceLocation.tryParse(id);
            names.add(key == null ? Component.literal(id) : BuiltInRegistries.ENTITY_TYPE.getOptional(key)
                    .<Component>map(EntityType::getDescription)
                    .orElse(Component.literal(id)));
        }
        return names;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put(TARGET, saveSide(target));
        tag.put(SKIP, saveSide(skip));
        return tag;
    }

    public static TargetList load(CompoundTag tag) {
        TargetList targets = new TargetList();
        loadSide(tag, TARGET, targets.target);
        loadSide(tag, SKIP, targets.skip);
        return targets;
    }

    private static ListTag saveSide(Set<String> side) {
        ListTag list = new ListTag();
        for (String id : side) {
            list.add(StringTag.valueOf(id));
        }
        return list;
    }

    private static void loadSide(CompoundTag tag, String key, Set<String> into) {
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            into.add(list.getString(i));
        }
    }

    private static String idOf(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }
}
