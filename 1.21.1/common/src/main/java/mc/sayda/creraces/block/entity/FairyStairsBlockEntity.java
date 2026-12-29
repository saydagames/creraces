package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which planks the stairs are made of. */
public class FairyStairsBlockEntity extends BlockEntity {
    public static final String MATERIAL_KEY = "material";

    private Block material = Blocks.OAK_PLANKS;

    public FairyStairsBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.FAIRY_STAIRS_ENTITY.get(), pos, state);
    }

    public Block getMaterial() {
        return material;
    }

    /** Falls back to oak. */
    public static Block readMaterial(CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(MATERIAL_KEY));
        return id != null && BuiltInRegistries.BLOCK.containsKey(id)
                ? BuiltInRegistries.BLOCK.get(id)
                : Blocks.OAK_PLANKS;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(MATERIAL_KEY, BuiltInRegistries.BLOCK.getKey(material).toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        material = readMaterial(tag);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
