package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.entity.TinkerersWorkshopBlockEntity;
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
import net.minecraft.world.level.Level;

/** The Tinkerer's Workshop: input, two fuel bottles and nine output slots, with the progress and what is missing. */
@SuppressWarnings("null")
public class TinkerersWorkshopMenu extends AbstractContainerMenu {
    // Synced data
    public static final int PROGRESS = 0;
    public static final int STATUS = 1;
    public static final int NEEDED = 2;
    public static final int DATA_COUNT = 3;

    // Slot positions on the screen
    public static final int INPUT_X = 35;
    public static final int INPUT_Y = 20;
    public static final int ARCANE_X = 26;
    public static final int VOID_X = 44;
    public static final int FUEL_Y = 56;
    public static final int OUTPUT_X = 108;
    public static final int OUTPUT_Y = 20;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 98;

    private static final int WORKSHOP_SLOTS = TinkerersWorkshopBlockEntity.SIZE;
    private static final int INVENTORY_END = WORKSHOP_SLOTS + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    private final Container workshop;
    private final ContainerData data;
    private final BlockPos pos;
    private final Level level;

    public TinkerersWorkshopMenu(int syncId, Inventory playerInventory, TinkerersWorkshopBlockEntity workshop) {
        this(syncId, playerInventory, workshop, workshop.menuData(), workshop.getBlockPos());
    }

    public TinkerersWorkshopMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(WORKSHOP_SLOTS), new SimpleContainerData(DATA_COUNT),
                buf.readBlockPos());
    }

    private TinkerersWorkshopMenu(int syncId, Inventory playerInventory, Container workshop, ContainerData data,
            BlockPos pos) {
        super(ModMenuTypes.TINKERERS_WORKSHOP.get(), syncId);
        this.workshop = workshop;
        this.data = data;
        this.pos = pos;
        this.level = playerInventory.player.level();

        addSlot(new WorkshopSlot(TinkerersWorkshopBlockEntity.INPUT_SLOT, INPUT_X, INPUT_Y));
        addSlot(new WorkshopSlot(TinkerersWorkshopBlockEntity.ARCANE_SLOT, ARCANE_X, FUEL_Y));
        addSlot(new WorkshopSlot(TinkerersWorkshopBlockEntity.VOID_SLOT, VOID_X, FUEL_Y));
        for (int i = 0; i < TinkerersWorkshopBlockEntity.OUTPUTS; i++) {
            addSlot(new WorkshopSlot(TinkerersWorkshopBlockEntity.FIRST_OUTPUT + i, OUTPUT_X + i % 3 * 18,
                    OUTPUT_Y + i / 3 * 18));
        }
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

    /** From 0 to 1. */
    public float progress() {
        return data.get(PROGRESS) / (float) TinkerersWorkshopBlockEntity.SALVAGE_TIME;
    }

    public TinkerersWorkshopBlockEntity.Status status() {
        TinkerersWorkshopBlockEntity.Status[] all = TinkerersWorkshopBlockEntity.Status.values();
        int index = data.get(STATUS);
        return index >= 0 && index < all.length ? all[index] : TinkerersWorkshopBlockEntity.Status.IDLE;
    }

    /** Input items per salvage. */
    public int needed() {
        return data.get(NEEDED);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, pos), player, ModBlocks.TINKERERS_WORKSHOP.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        if (index < WORKSHOP_SLOTS) {
            if (!moveItemStackTo(stack, WORKSHOP_SLOTS, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, TinkerersWorkshopBlockEntity.ARCANE_SLOT,
                TinkerersWorkshopBlockEntity.FIRST_OUTPUT, false)
                && !moveItemStackTo(stack, TinkerersWorkshopBlockEntity.INPUT_SLOT,
                        TinkerersWorkshopBlockEntity.INPUT_SLOT + 1, false)) {
            // Fuel first, then the input, otherwise between inventory and hotbar
            boolean fromInventory = index < INVENTORY_END;
            if (!moveItemStackTo(stack, fromInventory ? INVENTORY_END : WORKSHOP_SLOTS,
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

    /** The input takes anything, fuel slots their bottles, and outputs nothing. */
    private class WorkshopSlot extends Slot {
        WorkshopSlot(int slot, int x, int y) {
            super(workshop, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return TinkerersWorkshopBlockEntity.fits(getContainerSlot(), stack);
        }
    }
}
