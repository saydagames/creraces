package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.client.render.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

import javax.annotation.Nullable;
import java.util.List;

/** Asks the model for its layers, as NeoForge's chunk does. Mods name them in their model files. */
public class NeoForgeModelLayers implements ModelLayers.Source {
    @Override
    public Iterable<RenderType> layers(BakedModel model, BlockState state, RandomSource random) {
        return model.getRenderTypes(state, random, ModelData.EMPTY);
    }

    @Override
    public List<BakedQuad> quads(BakedModel model, BlockState state, @Nullable Direction side, RandomSource random,
            RenderType layer) {
        return model.getQuads(state, side, random, ModelData.EMPTY, layer);
    }
}
