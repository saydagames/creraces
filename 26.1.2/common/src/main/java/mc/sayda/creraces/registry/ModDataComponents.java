package mc.sayda.creraces.registry;

import com.mojang.serialization.Codec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.power.ItemPowers;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.List;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(CreRaces.MODID, Registries.DATA_COMPONENT_TYPE);

    /**
     * Tier of a completed quest scroll, missing while the quest is active. Not in CUSTOM_DATA,
     * because trades compare whole components and that one is different for each scroll.
     */
    public static final RegistrySupplier<DataComponentType<Integer>> QUEST_GRADE =
            COMPONENTS.register("quest_grade", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** Water left in a water tub, missing while it is full. See TubItem. */
    public static final RegistrySupplier<DataComponentType<Integer>> WATER =
            COMPONENTS.register("water", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    /** See ItemPowers. */
    public static final RegistrySupplier<DataComponentType<List<ItemPowers.Entry>>> POWERS =
            COMPONENTS.register("powers", () -> DataComponentType.<List<ItemPowers.Entry>>builder()
                    .persistent(ItemPowers.Entry.CODEC.listOf())
                    .networkSynchronized(ByteBufCodecs.fromCodec(ItemPowers.Entry.CODEC.listOf()))
                    .build());

    public static void register() {
        COMPONENTS.register();
    }
}
