package mc.sayda.creraces.engine.traits;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;

/** Matches blocks by id or "#tag". */
public final class BlockDefinitionMatcher {
    private BlockDefinitionMatcher() {
    }

    public static boolean matches(BlockState state, String definition) {
        if (definition.startsWith("#")) {
            ResourceLocation tagId = ResourceLocation.parse(definition.substring(1));
            return state.is(TagKey.create(Registries.BLOCK, tagId));
        }
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().equals(definition);
    }
}
