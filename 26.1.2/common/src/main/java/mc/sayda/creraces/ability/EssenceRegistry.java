package mc.sayda.creraces.ability;

import dev.architectury.registry.registries.RegistrySupplier;
import mc.sayda.creraces.block.EssenceClusterBlock;
import mc.sayda.creraces.block.EssenceVortexBlock;
import mc.sayda.creraces.item.EssenceBottleItem;
import mc.sayda.creraces.item.EssenceShardItem;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.EnumMap;

public class EssenceRegistry {

    public static final EnumMap<EssenceType, RegistrySupplier<Item>> SHARDS = new EnumMap<>(EssenceType.class);
    public static final EnumMap<EssenceType, RegistrySupplier<Item>> BOTTLES = new EnumMap<>(EssenceType.class);
    public static final EnumMap<EssenceType, RegistrySupplier<Block>> CLUSTERS = new EnumMap<>(EssenceType.class);
    public static final EnumMap<EssenceType, RegistrySupplier<Block>> VORTEXES = new EnumMap<>(EssenceType.class);

    public static final EnumMap<EssenceType, RegistrySupplier<Item>> CLUSTER_ITEMS = new EnumMap<>(EssenceType.class);
    public static final EnumMap<EssenceType, RegistrySupplier<Item>> VORTEX_ITEMS = new EnumMap<>(EssenceType.class);

    public static void registerItems() {
        for (EssenceType type : EssenceType.values()) {
            String id = type.getSerializedName();
            SHARDS.put(type,
                ModItems.registerItem(id + "_essence_shard",
                    properties -> new EssenceShardItem(type, properties)));
            BOTTLES.put(type,
                ModItems.registerItem(id + "_essence_bottle",
                    properties -> new EssenceBottleItem(type, properties), new Item.Properties().durability(16)));
        }
    }

    public static void registerBlocks() {
        for (EssenceType type : EssenceType.values()) {
            String id = type.getSerializedName();
            RegistrySupplier<Block> cluster = ModBlocks.registerBlock(id + "_essence_cluster",
                properties -> new EssenceClusterBlock(type, properties), EssenceClusterBlock::getDefaultProperties);
            RegistrySupplier<Block> vortex = ModBlocks.registerBlock(id + "_essence_vortex",
                properties -> new EssenceVortexBlock(type, properties), EssenceVortexBlock::getDefaultProperties);

            CLUSTERS.put(type, cluster);
            VORTEXES.put(type, vortex);

            CLUSTER_ITEMS.put(type, ModItems.registerItem(id + "_essence_cluster",
                properties -> new EssenceBlockItem(cluster.get(), type, "block.creraces.essence_cluster", properties),
                new Item.Properties().useBlockDescriptionPrefix()));
            VORTEX_ITEMS.put(type, ModItems.registerItem(id + "_essence_vortex",
                properties -> new EssenceBlockItem(vortex.get(), type, "block.creraces.essence_vortex", properties),
                new Item.Properties().useBlockDescriptionPrefix()));
        }
    }

    public static EssenceType typeFromShard(Item item) {
        for (var entry : SHARDS.entrySet()) {
            if (entry.getValue().get() == item) return entry.getKey();
        }
        return null;
    }

    public static EssenceType typeFromBottle(Item item) {
        for (var entry : BOTTLES.entrySet()) {
            if (entry.getValue().get() == item) return entry.getKey();
        }
        return null;
    }

    private static class EssenceBlockItem extends BlockItem {
        private final EssenceType essenceType;
        private final String langKey;

        EssenceBlockItem(Block block, EssenceType type, String langKey, Item.Properties properties) {
            super(block, properties);
            this.essenceType = type;
            this.langKey = langKey;
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.translatable(langKey,
                    Component.translatable("essence.creraces." + essenceType.getSerializedName()));
        }
    }
}
