package mc.sayda.creraces.neoforge;

import mc.sayda.creraces.client.render.LargeChunkMesh;
import mc.sayda.creraces.client.render.SlotQuad;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import net.neoforged.neoforge.client.model.quad.BakedNormals;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Draws the placeholder's part of a large block (see LargeChunkMesh). Each quad has its own colours. */
public class LargeBlockModel extends DelegateBlockStateModel {
    public LargeBlockModel(BlockStateModel placeholder) {
        super(placeholder);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
            List<BlockStateModelPart> parts) {
        LargeChunkMesh.Part part = LargeChunkMesh.partAt(level, pos);
        if (!part.quads().isEmpty()) {
            parts.add(new Share(coloured(part.quads()), part.smooth(), particleMaterial()));
        }
    }

    /** Only used for mining cracks, which the block entity draws. */
    @Override
    public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
    }

    /** Adds the colour of each corner to the quads. */
    static List<BakedQuad> coloured(List<SlotQuad> quads) {
        List<BakedQuad> coloured = new ArrayList<>(quads.size());
        for (SlotQuad slotQuad : quads) {
            BakedQuad quad = slotQuad.quad();
            coloured.add(new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(),
                    quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
                    quad.materialInfo(), BakedNormals.UNSPECIFIED, BakedColors.of(slotQuad.colour(0),
                            slotQuad.colour(1), slotQuad.colour(2), slotQuad.colour(3))));
        }
        return coloured;
    }

    /** A part of a large block, or a mini block's mesh, without culling. */
    record Share(List<BakedQuad> quads, boolean smooth, Material.Baked particle)
            implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction side) {
            return side == null ? quads : List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return smooth;
        }

        @Override
        public Material.Baked particleMaterial() {
            return particle;
        }

        @Override
        public int materialFlags() {
            int flags = 0;
            for (BakedQuad quad : quads) {
                flags |= quad.materialInfo().flags();
            }
            return flags;
        }
    }
}
