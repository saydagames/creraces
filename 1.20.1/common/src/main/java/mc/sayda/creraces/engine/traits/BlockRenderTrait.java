package mc.sayda.creraces.engine.traits;

import com.google.gson.JsonObject;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.util.GsonHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Shows "blocks" as "render_as" to the player, for example ores as stone, or air to hide them. See
 * BlockRenderRules.
 */
public class BlockRenderTrait implements TraitRegistry.RaceTrait {
    private final List<String> blocks;
    private final BlockState renderAs;

    BlockRenderTrait(JsonObject json) {
        this.blocks = GsonHelper.getStringList(json, "blocks");
        ResourceLocation id = ResourceLocation.tryParse(GsonHelper.getAsString(json, "render_as"));
        Block block = id != null ? BuiltInRegistries.BLOCK.getOptional(id).orElse(null) : null;
        if (block == null) {
            throw new IllegalArgumentException("\"render_as\" must be a block id");
        }
        this.renderAs = block.defaultBlockState();
    }

    public List<String> blocks() {
        return blocks;
    }

    public BlockState renderAs() {
        return renderAs;
    }

    public static void register() {
        TraitRegistry.register(CreRaces.id("block_render"), BlockRenderTrait::new);
    }
}
