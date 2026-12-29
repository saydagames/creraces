package mc.sayda.creraces.engine.traits;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Predicate;

/** Matches fluids by id or "#tag". */
public final class FluidDefinitionMatcher {
    private FluidDefinitionMatcher() {
    }

    /** Throws if the definition is invalid. */
    public static Predicate<FluidState> of(String definition) {
        ResourceLocation id = id(definition);
        if (id == null) {
            throw new IllegalArgumentException("malformed fluid '" + definition + "'");
        }
        if (definition.startsWith("#")) {
            TagKey<Fluid> tag = TagKey.create(Registries.FLUID, id);
            return state -> state.is(tag);
        }
        return state -> BuiltInRegistries.FLUID.getKey(state.getType()).equals(id);
    }

    /** Ignores invalid definitions. */
    public static boolean matchesAny(FluidState state, List<String> definitions) {
        for (String definition : definitions) {
            ResourceLocation id = id(definition);
            if (id == null) {
                continue;
            }
            boolean matches = definition.startsWith("#") ? state.is(TagKey.create(Registries.FLUID, id))
                    : BuiltInRegistries.FLUID.getKey(state.getType()).equals(id);
            if (matches) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private static ResourceLocation id(String definition) {
        return ResourceLocation.tryParse(definition.startsWith("#") ? definition.substring(1) : definition);
    }
}
