package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.RunicRitual;
import mc.sayda.creraces.block.entity.RunicControlPanelBlockEntity;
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

import javax.annotation.Nullable;

/** Slots for the relic and fuel, and a button to start the ritual. */
@SuppressWarnings("null")
public class RunicControlPanelMenu extends AbstractContainerMenu {
    // Synced data
    public static final int RUNNING = 0;
    public static final int PROGRESS = 1;
    public static final int DATA_COUNT = 2;
    // Button ids
    public static final int BEGIN_BUTTON = 0;

    // Slot positions on the screen, all three in one row
    public static final int RELIC_X = 8;
    public static final int ARCANE_X = 34;
    public static final int SOUL_X = 52;
    public static final int SLOTS_Y = 72;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 104;

    private static final int PANEL_SLOTS = RunicRitual.PANEL_SLOTS;
    private static final int INVENTORY_END = PANEL_SLOTS + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    private final Container panel;
    // Null on the client
    @Nullable
    private final RunicControlPanelBlockEntity panelEntity;
    private final ContainerData data;
    private final BlockPos pos;
    private final Level level;

    public RunicControlPanelMenu(int syncId, Inventory playerInventory, RunicControlPanelBlockEntity panel) {
        this(syncId, playerInventory, panel, panel, panel.menuData(), panel.getBlockPos());
    }

    public RunicControlPanelMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(PANEL_SLOTS), null, new SimpleContainerData(DATA_COUNT),
                buf.readBlockPos());
    }

    private RunicControlPanelMenu(int syncId, Inventory playerInventory, Container panel,
            @Nullable RunicControlPanelBlockEntity panelEntity, ContainerData data, BlockPos pos) {
        super(ModMenuTypes.RUNIC_CONTROL_PANEL.get(), syncId);
        this.panel = panel;
        this.panelEntity = panelEntity;
        this.data = data;
        this.pos = pos;
        this.level = playerInventory.player.level();

        addSlot(new PanelSlot(RunicRitual.RELIC_SLOT, RELIC_X));
        addSlot(new PanelSlot(RunicRitual.ARCANE_SLOT, ARCANE_X));
        addSlot(new PanelSlot(RunicRitual.SOUL_SLOT, SOUL_X));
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

    /** Checks if a ritual can start, works on both sides. */
    public RunicRitual.Check check() {
        return RunicRitual.check(level, pos, panel);
    }

    public boolean running() {
        return data.get(RUNNING) != 0;
    }

    /** From 0 to 1. */
    public float progress() {
        return data.get(PROGRESS) / (float) RunicRitual.DURATION;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return panelEntity != null && id == BEGIN_BUTTON && panelEntity.begin();
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, pos), player, ModBlocks.RUNIC_CONTROL_PANEL.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        if (index < PANEL_SLOTS) {
            if (!moveItemStackTo(stack, PANEL_SLOTS, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (running() || !moveItemStackTo(stack, 0, PANEL_SLOTS, false)) {
            // Doesn't fit, move it between inventory and hotbar
            boolean fromInventory = index < INVENTORY_END;
            if (!moveItemStackTo(stack, fromInventory ? INVENTORY_END : PANEL_SLOTS,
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

    /** Can't be changed during a ritual. */
    private class PanelSlot extends Slot {
        PanelSlot(int slot, int x) {
            super(panel, slot, x, SLOTS_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return !running() && RunicControlPanelBlockEntity.fits(getContainerSlot(), stack);
        }

        @Override
        public boolean mayPickup(Player player) {
            return !running();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
