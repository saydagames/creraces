package mc.sayda.creraces.spellcraft;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;

import javax.annotation.Nullable;

/** Registries for spell entries, by their section in modifiers and blacklists. */
@SuppressWarnings("null")
public enum RegistryKind {
    EFFECTS("effects", BuiltInRegistries.MOB_EFFECT),
    BLOCKS("blocks", BuiltInRegistries.BLOCK),
    ENTITIES("entities", BuiltInRegistries.ENTITY_TYPE),
    PARTICLES("particles", BuiltInRegistries.PARTICLE_TYPE),
    SOUNDS("sounds", BuiltInRegistries.SOUND_EVENT),
    ITEMS("items", BuiltInRegistries.ITEM);

    private final String section;
    private final Registry<?> registry;

    RegistryKind(String section, Registry<?> registry) {
        this.section = section;
        this.registry = registry;
    }

    public String section() {
        return section;
    }

    public boolean exists(ResourceLocation id) {
        return registry.containsKey(id);
    }

    public boolean isIn(ResourceLocation id, ResourceLocation tag) {
        return isIn(registry, id, tag);
    }

    private static <T> boolean isIn(Registry<T> registry, ResourceLocation id, ResourceLocation tag) {
        return registry.getHolder(ResourceKey.create(registry.key(), id))
                .map(holder -> holder.is(TagKey.create(registry.key(), tag)))
                .orElse(false);
    }

    @Nullable
    public static RegistryKind bySection(String section) {
        for (RegistryKind kind : values()) {
            if (kind.section.equals(section)) {
                return kind;
            }
        }
        return null;
    }
}
