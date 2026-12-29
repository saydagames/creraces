package mc.sayda.creraces.fabric;

import mc.sayda.creraces.client.render.LargeChunkMesh;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.material.ShadeMode;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/**
 * Draws the placeholder's part of a large block (see LargeChunkMesh). Uses Fabric's renderer to set
 * the render layer and smooth lighting of each quad.
 */
public class LargeBlockModel extends ForwardingBakedModel {
    public LargeBlockModel(BakedModel placeholder) {
        wrapped = placeholder;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
            Supplier<RandomSource> randomSupplier, RenderContext context) {
        // Only vanilla's mining cracks use the Level here, the block entity draws those
        if (blockView instanceof Level) {
            return;
        }
        LargeChunkMesh.Part part = LargeChunkMesh.partAt(blockView, pos);
        if (part.quads().isEmpty() || part.layer() == null) {
            return;
        }
        RenderMaterial material = RendererAccess.INSTANCE.getRenderer().materialFinder()
                .blendMode(BlendMode.fromRenderLayer(part.layer()))
                .ambientOcclusion(part.smooth() ? TriState.DEFAULT : TriState.FALSE)
                // Added to the shading from SlotShading.largeChunkPieces
                .shadeMode(ShadeMode.VANILLA)
                .find();
        QuadEmitter emitter = context.getEmitter();
        for (BakedQuad quad : part.quads()) {
            emitter.fromVanilla(quad, material, null).emit();
        }
    }

    // See emitBlockQuads
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, RandomSource random) {
        return List.of();
    }
}
