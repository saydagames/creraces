package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nonnull;
import java.util.Optional;
import java.util.UUID;

public class RatHoleBlockEntity extends BlockEntity {
    private BlockPos destination;
    private UUID ownerUUID;

    public RatHoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RAT_HOLE_ENTITY.get(), pos, state);
    }

    public void setDestination(BlockPos destination) {
        this.destination = destination;
        setChanged();
    }

    public BlockPos getDestination() {
        return destination;
    }

    public void setOwnerUUID(UUID ownerUUID) {
        this.ownerUUID = ownerUUID;
        setChanged();
    }

    public UUID getOwnerUUID() {
        return ownerUUID;
    }

    @Override
    protected void saveAdditional(@Nonnull ValueOutput output) {
        super.saveAdditional(output);
        if (destination != null) {
            output.putInt("destX", destination.getX());
            output.putInt("destY", destination.getY());
            output.putInt("destZ", destination.getZ());
        }
        output.storeNullable("owner", UUIDUtil.CODEC, ownerUUID);
    }

    @Override
    protected void loadAdditional(@Nonnull ValueInput input) {
        super.loadAdditional(input);
        Optional<Integer> x = input.getInt("destX");
        Optional<Integer> y = input.getInt("destY");
        Optional<Integer> z = input.getInt("destZ");
        if (x.isPresent() && y.isPresent() && z.isPresent()) {
            destination = new BlockPos(x.get(), y.get(), z.get());
        }
        input.read("owner", UUIDUtil.CODEC).ifPresent(owner -> ownerUUID = owner);
    }
}
