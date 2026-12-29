package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.LevitationShaft;
import mc.sayda.creraces.block.entity.LevitationStoneBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/** Two fuel slots and buttons for the height. */
@SuppressWarnings("null")
public class LevitationStoneMenu extends AbstractContainerMenu {
    // Synced data
    public static final int HEIGHT = 0;
    public static final int REACH = 1;
    public static final int ARCANE_CHARGE = 2;
    public static final int AIR_CHARGE = 3;
    public static final int POWERED = 4;
    public static final int DATA_COUNT = 5;
    /** Charge is synced as an int from 0 to this. */
    public static final int CHARGE_SCALE = 1000;
    // Button ids
    public static final int LOWER_BUTTON = 0;
    public static final int RAISE_BUTTON = 1;

    // Slot positions on the screen
    public static final int ARCANE_X = 8;
    public static final int AIR_X = 90;
    public static final int SLOTS_Y = 20;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 118;

    private static final int STONE_SLOTS = LevitationStoneBlockEntity.SIZE;
    private static final int INVENTORY_END = STONE_SLOTS + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    private final Container stone;
    // Null on the client
    @Nullable
    private final LevitationStoneBlockEntity stoneEntity;
    private final ContainerData data;
    private final ContainerLevelAccess access;

    public LevitationStoneMenu(int syncId, Inventory playerInventory, LevitationStoneBlockEntity stone) {
        this(syncId, playerInventory, stone, stone, stone.menuData(), stone.getBlockPos());
    }

    public LevitationStoneMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(LevitationStoneBlockEntity.SIZE), null,
                new SimpleContainerData(DATA_COUNT), buf.readBlockPos());
    }

    private LevitationStoneMenu(int syncId, Inventory playerInventory, Container stone,
            @Nullable LevitationStoneBlockEntity stoneEntity, ContainerData data, BlockPos pos) {
        super(ModMenuTypes.LEVITATION_STONE.get(), syncId);
        this.stone = stone;
        this.stoneEntity = stoneEntity;
        this.data = data;
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);

        addSlot(new FuelSlot(stone, LevitationStoneBlockEntity.ARCANE_SLOT, ARCANE_X));
        addSlot(new FuelSlot(stone, LevitationStoneBlockEntity.AIR_SLOT, AIR_X));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, INVENTORY_X + column * 18,
                        INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    /** In blocks. */
    public int height() {
        return data.get(HEIGHT) * LevitationShaft.HEIGHT_STEP;
    }

    /** The actual height, can be lower because of blocks in the way. */
    public int reach() {
        return data.get(REACH);
    }

    public ItemStack fuel(int slot) {
        return stone.getItem(slot);
    }

    /** From 1 to 0 for the bottle's current use. */
    public float chargeLeft(int slot) {
        int index = slot == LevitationStoneBlockEntity.ARCANE_SLOT ? ARCANE_CHARGE : AIR_CHARGE;
        return data.get(index) / (float) CHARGE_SCALE;
    }

    public boolean switchedOff() {
        return data.get(POWERED) != 0;
    }

    /** Whether both fuels have a use left. */
    public boolean fuelled() {
        return charged(LevitationStoneBlockEntity.ARCANE_SLOT) && charged(LevitationStoneBlockEntity.AIR_SLOT);
    }

    private boolean charged(int slot) {
        ItemStack bottle = fuel(slot);
        return LevitationStoneBlockEntity.isFuel(slot, bottle) && bottle.getDamageValue() < bottle.getMaxDamage();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (stoneEntity == null || (id != LOWER_BUTTON && id != RAISE_BUTTON)) {
            return false;
        }
        stoneEntity.changeHeight(id == RAISE_BUTTON ? 1 : -1);
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.LEVITATION_STONE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        if (index < STONE_SLOTS) {
            if (!moveItemStackTo(stack, STONE_SLOTS, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, STONE_SLOTS, false)) {
            // Not a fuel, move it between inventory and hotbar
            boolean fromInventory = index < INVENTORY_END;
            if (!moveItemStackTo(stack, fromInventory ? INVENTORY_END : STONE_SLOTS,
                    fromInventory ? HOTBAR_END : INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == moved.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return moved;
    }

    /** Takes one bottle of its essence. */
    private static class FuelSlot extends Slot {
        FuelSlot(Container stone, int slot, int x) {
            super(stone, slot, x, SLOTS_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return LevitationStoneBlockEntity.isFuel(getContainerSlot(), stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
