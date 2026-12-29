package mc.sayda.creraces.client.render;

import com.google.common.collect.MapMaker;
import mc.sayda.creraces.block.entity.FairyStairsBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Puts the texture of the used planks on the fairy stairs model. Each loader's FairyStairsModel
 * reads the planks from the block entity.
 */
public final class FairyStairsModels {
    // Retextured faces by their original list and planks. Entries go away with the old models after
    // a reload. Shared by the chunk builder threads
    private static final Map<List<BakedQuad>, Map<Block, List<BakedQuad>>> RETEXTURED =
            new MapMaker().weakKeys().makeMap();

    private FairyStairsModels() {
    }

    /** Oak until the block entity is there. */
    public static Block planksAt(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FairyStairsBlockEntity stairs ? stairs.getMaterial()
                : Blocks.OAK_PLANKS;
    }

    public static BlockStateModel retextured(BlockStateModel model, Block planks) {
        return new RetexturedModel(model, planks);
    }

    public static BlockStateModelPart retextured(BlockStateModelPart part, Block planks) {
        return new RetexturedPart(part, planks);
    }

    public static List<BakedQuad> retextured(List<BakedQuad> quads, Block planks) {
        if (quads.isEmpty()) {
            return quads;
        }
        return RETEXTURED.computeIfAbsent(quads, key -> new MapMaker().makeMap()).computeIfAbsent(planks, key -> {
            TextureAtlasSprite target = Minecraft.getInstance().getModelManager().getBlockStateModelSet()
                    .get(planks.defaultBlockState()).particleMaterial().sprite();
            List<BakedQuad> moved = new ArrayList<>(quads.size());
            for (BakedQuad quad : quads) {
                moved.add(retextured(quad, target));
            }
            return List.copyOf(moved);
        });
    }

    /** Moves the texture coordinates to {@code target}. */
    private static BakedQuad retextured(BakedQuad quad, TextureAtlasSprite target) {
        BakedQuad.MaterialInfo info = quad.materialInfo();
        TextureAtlasSprite source = info.sprite();
        long[] uvs = new long[4];
        for (int i = 0; i < 4; i++) {
            long uv = quad.packedUV(i);
            float u = (UVPair.unpackU(uv) - source.getU0()) / (source.getU1() - source.getU0());
            float v = (UVPair.unpackV(uv) - source.getV0()) / (source.getV1() - source.getV0());
            uvs[i] = UVPair.pack(target.getU0() + u * (target.getU1() - target.getU0()),
                    target.getV0() + v * (target.getV1() - target.getV0()));
        }
        return new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), uvs[0], uvs[1],
                uvs[2], uvs[3], quad.direction(), new BakedQuad.MaterialInfo(target, info.layer(),
                        info.itemRenderType(), info.tintIndex(), info.shade(), info.lightEmission()));
    }

    private record RetexturedModel(BlockStateModel model, Block planks) implements BlockStateModel {
        @Override
        public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
            int from = parts.size();
            model.collectParts(random, parts);
            for (int i = from; i < parts.size(); i++) {
                parts.set(i, retextured(parts.get(i), planks));
            }
        }

        @Override
        public Material.Baked particleMaterial() {
            return model.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return model.materialFlags();
        }
    }

    private record RetexturedPart(BlockStateModelPart part, Block planks) implements BlockStateModelPart {
        @Override
        public List<BakedQuad> getQuads(@Nullable Direction side) {
            return retextured(part.getQuads(side), planks);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return part.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return part.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return part.materialFlags();
        }
    }
}
