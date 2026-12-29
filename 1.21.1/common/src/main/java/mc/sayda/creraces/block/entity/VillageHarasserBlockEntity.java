package mc.sayda.creraces.block.entity;

import mc.sayda.creraces.block.VillageHarasserBlock;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.registry.ModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** The Village Harasser's owner and up to a stack of Pennies. Hoppers below can take them, nothing can be put in. */
public class VillageHarasserBlockEntity extends BlockEntity implements WorldlyContainer {
    /** Villagers by default. */
    public static final TagKey<EntityType<?>> TARGETS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath("creraces", "harasser_target"));
    private static final int INTERVAL_TICKS = 1200;
    private static final double RADIUS = 16;
    private static final int MAX_COINS = 64;
    private static final int[] SLOTS = {0};

    private ItemStack pennies = ItemStack.EMPTY;
    @Nullable
    private UUID owner;
    private int timer;

    public VillageHarasserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.VILLAGE_HARASSER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VillageHarasserBlockEntity harasser) {
        if (++harasser.timer < INTERVAL_TICKS) {
            return;
        }
        harasser.timer = 0;
        if (!state.getValue(VillageHarasserBlock.POWERED) && level instanceof ServerLevel server) {
            harasser.harass(server, pos);
        }
    }

    /** Hurts each nearby target for a Penny while there is room. */
    private void harass(ServerLevel level, BlockPos pos) {
        Player ownerPlayer = owner != null ? level.getPlayerByUUID(owner) : null;
        DamageSource source = ownerPlayer != null
                ? level.damageSources().playerAttack(ownerPlayer)
                : level.damageSources().generic();
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(RADIUS),
                entity -> entity.getType().is(TARGETS))) {
            if (pennies.getCount() >= MAX_COINS) {
                break;
            }
            target.hurt(source, 1.0f);
            // From a Ratkin owner's attacks
            target.removeEffect(ModMobEffects.RAT_VENOM);
            if (pennies.isEmpty()) {
                pennies = new ItemStack(ModItems.PENNY.get());
            } else {
                pennies.grow(1);
            }
        }
        setChanged();
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    public boolean isOwner(Player player) {
        return owner == null || owner.equals(player.getUUID());
    }

    /** Empties the box. */
    public ItemStack takeCoins() {
        ItemStack taken = pennies;
        pennies = ItemStack.EMPTY;
        setChanged();
        return taken;
    }

    private void writeData(CompoundTag tag) {
        tag.putInt("coins", pennies.getCount());
        tag.putInt("timer", timer);
        if (owner != null) {
            tag.putUUID("owner", owner);
        }
    }

    private void readData(CompoundTag tag) {
        int coins = tag.getInt("coins");
        pennies = coins > 0 ? new ItemStack(ModItems.PENNY.get(), coins) : ItemStack.EMPTY;
        timer = tag.getInt("timer");
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        writeData(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        readData(tag);
    }

    // ---- Inventory for hoppers ----

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return pennies.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return pennies;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack taken = pennies.split(amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack all = pennies;
        pennies = ItemStack.EMPTY;
        return all;
    }

    /** Only for Pennies a hopper puts back. */
    @Override
    public void setItem(int slot, ItemStack stack) {
        pennies = stack.is(ModItems.PENNY.get()) ? stack : ItemStack.EMPTY;
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
        pennies = ItemStack.EMPTY;
        setChanged();
    }
}
