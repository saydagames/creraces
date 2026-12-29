package mc.sayda.creraces.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.pools.alias.PoolAliasLookup;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;

import java.util.Optional;

/**
 * A jigsaw structure moved down by "surface_offset" blocks. JigsawPlacement already puts it one
 * block into the ground, so grass at y=2 in the template needs an offset of 1.
 */
public class SurfaceOffsetJigsawStructure extends Structure {

    public static StructureType<SurfaceOffsetJigsawStructure> TYPE;

    public static final MapCodec<SurfaceOffsetJigsawStructure> CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(
            Structure.settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.startPool),
            Codec.intRange(1, 128).fieldOf("max_distance_from_center").forGetter(s -> s.maxDistanceFromCenter),
            Codec.INT.optionalFieldOf("surface_offset", 0).forGetter(s -> s.surfaceOffset)
        ).apply(instance, SurfaceOffsetJigsawStructure::new)
    );

    private final Holder<StructureTemplatePool> startPool;
    private final int maxDistanceFromCenter;
    private final int surfaceOffset;

    public SurfaceOffsetJigsawStructure(StructureSettings settings,
                                        Holder<StructureTemplatePool> startPool,
                                        int maxDistanceFromCenter,
                                        int surfaceOffset) {
        super(settings);
        this.startPool = startPool;
        this.maxDistanceFromCenter = maxDistanceFromCenter;
        this.surfaceOffset = surfaceOffset;
    }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        ChunkPos chunkPos = context.chunkPos();
        int x = chunkPos.getMiddleBlockX();
        int z = chunkPos.getMiddleBlockZ();
        int surfaceY = context.chunkGenerator().getFirstOccupiedHeight(
            x, z, Heightmap.Types.WORLD_SURFACE_WG, context.heightAccessor(), context.randomState()
        );
        BlockPos startPos = new BlockPos(x, surfaceY - surfaceOffset, z);
        return JigsawPlacement.addPieces(
            context,
            startPool,
            Optional.empty(),
            1,
            startPos,
            false,
            Optional.empty(),
            new JigsawStructure.MaxDistance(maxDistanceFromCenter),
            PoolAliasLookup.EMPTY,
            DimensionPadding.ZERO,
            LiquidSettings.APPLY_WATERLOGGING
        );
    }

    @Override
    public StructureType<?> type() {
        return TYPE;
    }
}
