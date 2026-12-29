package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.engine.traits.InventoryTrait;
import mc.sayda.creraces.registry.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * A race inventory (see RaceInventories), in rows of up to nine slots like a chest.
 * RaceInventoryScreen draws the background.
 */
public class RaceInventoryMenu extends AbstractContainerMenu {
    public static final int SLOTS_TOP = 18;

    /** Null on the client. */
    @Nullable
    private final ResourceLocation inventory;
    private final Container items;
    private final int columns;
    private final int rows;

    public RaceInventoryMenu(int syncId, Inventory playerInventory, @Nullable ResourceLocation inventory,
            Container items, int columns, int rows) {
        super(ModMenuTypes.RACE_INVENTORY.get(), syncId);
        checkContainerSize(items, columns * rows);
        this.inventory = inventory;
        this.items = items;
        this.columns = columns;
        this.rows = rows;
        items.startOpen(playerInventory.player);

        int left = 8 + (9 - columns) * 9;
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                addSlot(new Slot(items, column + row * columns, left + column * 18, SLOTS_TOP + row * 18));
            }
        }
        int inventoryTop = inventoryTop(rows);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, inventoryTop + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, inventoryTop + 58));
        }
    }

    /** Called on the client. */
    public static RaceInventoryMenu fromNetwork(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        int columns = buf.readVarInt();
        int rows = buf.readVarInt();
        return new RaceInventoryMenu(syncId, playerInventory, null, new SimpleContainer(columns * rows), columns, rows);
    }

    /** Y position of the player's inventory. */
    public static int inventoryTop(int rows) {
        return SLOTS_TOP + rows * 18 + 13;
    }

    public int columns() {
        return columns;
    }

    public int rows() {
        return rows;
    }

    // Closes when the race changes, before the items are returned
    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && (inventory == null || InventoryTrait.find(player, inventory) != null);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        int size = columns * rows;
        boolean fromRaceInventory = index < size;
        if (!moveItemStackTo(stack, fromRaceInventory ? size : 0, fromRaceInventory ? slots.size() : size,
                fromRaceInventory)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return moved;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        items.stopOpen(player);
    }
}
