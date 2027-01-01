package mc.sayda.creraces.registry;

import com.google.common.collect.ImmutableSet;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.block.DonationBoxBlock;
import mc.sayda.creraces.block.QuestBoardBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.level.block.state.BlockState;

public class ModPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES = DeferredRegister.create(CreRaces.MODID,
            Registries.POINT_OF_INTEREST_TYPE);

    // Only the main block of the 3x2 Quest Board, like vanilla only uses the head of beds
    public static final RegistrySupplier<PoiType> GUILD_RECEPTIONIST = POI_TYPES.register("guild_receptionist",
            () -> {
                ImmutableSet<BlockState> masterStates = ModBlocks.QUEST_BOARD.get().getStateDefinition()
                        .getPossibleStates().stream()
                        .filter(QuestBoardBlock::isMaster)
                        .collect(ImmutableSet.toImmutableSet());
                return new PoiType(masterStates, 1, 1);
            });

    // The half with the block entity. Not in #acquirable_job_site: the box picks its maiden itself
    public static final RegistrySupplier<PoiType> SHRINE_MAIDEN = POI_TYPES.register("shrine_maiden",
            () -> {
                ImmutableSet<BlockState> boxStates = ModBlocks.DONATION_BOX.get().getStateDefinition()
                        .getPossibleStates().stream()
                        .filter(DonationBoxBlock::isJobSite)
                        .collect(ImmutableSet.toImmutableSet());
                return new PoiType(boxStates, 1, 1);
            });

    public static void register() {
        POI_TYPES.register();
    }
}
