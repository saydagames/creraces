package mc.sayda.creraces.fabric;

import mc.sayda.creraces.client.render.MiniChunkMesh;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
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
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Supplier;

/** Draws a mini block's mesh with the chunk while mini light is off (see MiniChunkMesh). */
public class MiniBlockModel extends ForwardingBakedModel {
    public MiniBlockModel(BakedModel placeholder) {
        wrapped = placeholder;
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
            Supplier<RandomSource> randomSupplier, RenderContext context) {
        QuadEmitter emitter = context.getEmitter();
        MiniChunkMesh.meshAt(blockView, pos).forEach((layer, quads) -> {
            // SlotShading already shaded the faces and corners
            RenderMaterial material = RendererAccess.INSTANCE.getRenderer().materialFinder()
                    .blendMode(BlendMode.fromRenderLayer(layer))
                    .ambientOcclusion(TriState.FALSE)
                    .disableDiffuse(true)
                    .find();
            for (BakedQuad quad : quads) {
                emitter.fromVanilla(quad, material, null).emit();
            }
        });
    }

    // See emitBlockQuads
    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction face, RandomSource random) {
        return List.of();
    }
}
