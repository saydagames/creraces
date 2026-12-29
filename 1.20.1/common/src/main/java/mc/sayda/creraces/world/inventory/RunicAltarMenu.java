package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.RunicAltarBlock;
import mc.sayda.creraces.block.entity.RunicAltarBlockEntity;
import mc.sayda.creraces.recipe.RunicAltarRecipe;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Eight ingredient slots around the result. Works like a crafting table. */
@SuppressWarnings("null")
public class RunicAltarMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = RunicAltarRecipe.SLOTS;

    // Same positions as on Classic's screen, clockwise from the top like RunicAltarRecipe.RING
    private static final int[][] RING_POSITIONS = {
            {79, 22}, {115, 31}, {124, 67}, {115, 103}, {79, 112}, {43, 103}, {34, 67}, {43, 31}};
    private static final int RESULT_X = 79;
    private static final int RESULT_Y = 67;
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 148;

    private static final int INVENTORY_START = RESULT_SLOT + 1;
    private static final int INVENTORY_END = INVENTORY_START + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    // Null on the client
    @Nullable
    private final RunicAltarBlockEntity altarEntity;
    private final ResultContainer result = new ResultContainer();
    private final ContainerLevelAccess access;
    private final Player player;
    private final BlockPos pos;

    public RunicAltarMenu(int syncId, Inventory playerInventory, RunicAltarBlockEntity altar) {
        this(syncId, playerInventory, altar, altar, altar.getBlockPos());
    }

    public RunicAltarMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(RunicAltarRecipe.SLOTS), null, buf.readBlockPos());
    }

    private RunicAltarMenu(int syncId, Inventory playerInventory, Container altar,
            @Nullable RunicAltarBlockEntity altarEntity, BlockPos pos) {
        super(ModMenuTypes.RUNIC_ALTAR.get(), syncId);
        this.altarEntity = altarEntity;
        this.player = playerInventory.player;
        this.pos = pos;
        this.access = ContainerLevelAccess.create(player.level(), pos);

        for (int slot = 0; slot < RunicAltarRecipe.SLOTS; slot++) {
            addSlot(new Slot(altar, slot, RING_POSITIONS[slot][0], RING_POSITIONS[slot][1]));
        }
        addSlot(new ResultSlot(RESULT_X, RESULT_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, INVENTORY_X + column * 18,
                        INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
    }

    /** Whether all four pillars have fuel. Uses the block state, so it works on the client. */
    public boolean isActive() {
        BlockState state = player.level().getBlockState(pos);
        return state.getBlock() instanceof RunicAltarBlock && state.getValue(RunicAltarBlock.ACTIVE);
    }

    /** Updates the result every tick, since the pillars' fuel can change while it's open. */
    @Override
    public void broadcastChanges() {
        if (altarEntity != null) {
            updateResult();
        }
        super.broadcastChanges();
    }

    private void updateResult() {
        ItemStack made = altarEntity.result();
        if (!ItemStack.matches(made, result.getItem(0))) {
            result.setItem(0, made);
        }
    }

    @Override
    @Nonnull
    public ItemStack quickMoveStack(@Nonnull Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == RESULT_SLOT) {
            // Called again as long as the result is the same
            if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index < RESULT_SLOT) {
            if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, RunicAltarRecipe.SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        if (index == RESULT_SLOT) {
            // Drop what doesn't fit, like vanilla's crafting table
            player.drop(stack, false);
        }
        return original;
    }

    @Override
    public boolean canTakeItemForPickAll(@Nonnull ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        return stillValid(access, player, ModBlocks.RUNIC_ALTAR.get());
    }

    /** Only for taking items out. */
    private class ResultSlot extends Slot {
        ResultSlot(int x, int y) {
            super(result, 0, x, y);
        }

        @Override
        public boolean mayPlace(@Nonnull ItemStack stack) {
            return false;
        }

        /** Checks again on the server, since the pillars could have run out this tick. */
        @Override
        public boolean mayPickup(@Nonnull Player taker) {
            return altarEntity == null || ItemStack.matches(altarEntity.result(), getItem());
        }

        @Override
        public void onTake(@Nonnull Player taker, @Nonnull ItemStack stack) {
            if (altarEntity != null) {
                altarEntity.craft(taker);
                updateResult();
            }
            super.onTake(taker, stack);
        }

        @Override
        protected void onQuickCraft(@Nonnull ItemStack stack, int amount) {
            checkTakeAchievements(stack);
        }
    }
}
