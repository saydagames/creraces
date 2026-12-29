package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
    public static Block readMaterial(String savedId) {
        Identifier id = Identifier.tryParse(savedId);
        return id != null && BuiltInRegistries.BLOCK.containsKey(id)
                ? BuiltInRegistries.BLOCK.getValue(id)
                : Blocks.OAK_PLANKS;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(MATERIAL_KEY, BuiltInRegistries.BLOCK.getKey(material).toString());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        material = readMaterial(input.getStringOr(MATERIAL_KEY, ""));
        if (level != null && level.isClientSide()) {
            // Redraws the chunk section with the new planks
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
