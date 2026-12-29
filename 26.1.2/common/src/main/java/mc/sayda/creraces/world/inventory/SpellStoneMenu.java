package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.entity.SpellStoneBlockEntity;
import mc.sayda.creraces.block.entity.SpellStoneBlockEntity.Access;
import mc.sayda.creraces.block.entity.SpellStoneBlockEntity.Status;
import mc.sayda.creraces.block.entity.SpellStoneBlockEntity.Trigger;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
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

/** Slots for the page and fuel, and buttons for triggers and access. The stone checks if the player can change them. */
@SuppressWarnings("null")
public class SpellStoneMenu extends AbstractContainerMenu {
    // Synced data
    public static final int TRIGGERS = 0;
    public static final int ACCESS = 1;
    public static final int STATUS = 2;
    public static final int USES = 3;
    public static final int DATA_COUNT = 4;
    /** After one button per trigger. */
    public static final int ACCESS_BUTTON = Trigger.values().length;

    // Slot positions on the screen
    public static final int PAGE_X = 8;
    public static final int FUEL_X = 152;
    public static final int SLOTS_Y = 20;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 146;

    private static final int STONE_SLOTS = SpellStoneBlockEntity.SIZE;
    private static final int INVENTORY_END = STONE_SLOTS + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    private final Container stone;
    // Null on the client
    @Nullable
    private final SpellStoneBlockEntity stoneEntity;
    private final ContainerData data;
    private final ContainerLevelAccess access;

    public SpellStoneMenu(int syncId, Inventory playerInventory, SpellStoneBlockEntity stone) {
        this(syncId, playerInventory, stone, stone, stone.menuData(), stone.getBlockPos());
    }

    public SpellStoneMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(SpellStoneBlockEntity.SIZE), null,
                new SimpleContainerData(DATA_COUNT), buf.readBlockPos());
    }

    private SpellStoneMenu(int syncId, Inventory playerInventory, Container stone,
            @Nullable SpellStoneBlockEntity stoneEntity, ContainerData data, BlockPos pos) {
        super(ModMenuTypes.SPELL_STONE.get(), syncId);
        this.stone = stone;
        this.stoneEntity = stoneEntity;
        this.data = data;
        Player player = playerInventory.player;
        this.access = ContainerLevelAccess.create(player.level(), pos);

        addSlot(new Slot(stone, SpellStoneBlockEntity.PAGE_SLOT, PAGE_X, SLOTS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SpellStoneBlockEntity.isPage(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            // The player who inserts a page becomes the owner
            @Override
            public void set(ItemStack stack) {
                super.set(stack);
                if (stoneEntity != null && !stack.isEmpty() && player instanceof ServerPlayer loader) {
                    stoneEntity.pageLoadedBy(loader);
                }
            }
        });
        addSlot(new Slot(stone, SpellStoneBlockEntity.FUEL_SLOT, FUEL_X, SLOTS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SpellStoneBlockEntity.isFuel(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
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

    public boolean isOn(Trigger trigger) {
        return (data.get(TRIGGERS) & trigger.bit()) != 0;
    }

    public Access access() {
        Access[] values = Access.values();
        return values[Math.floorMod(data.get(ACCESS), values.length)];
    }

    public Status status() {
        Status[] values = Status.values();
        return values[Math.floorMod(data.get(STATUS), values.length)];
    }

    public int usesPerCast() {
        return data.get(USES);
    }

    public ItemStack page() {
        return stone.getItem(SpellStoneBlockEntity.PAGE_SLOT);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (stoneEntity == null || !stoneEntity.mayEdit(player)) {
            return false;
        }
        if (id == ACCESS_BUTTON) {
            stoneEntity.cycleAccess();
            return true;
        }
        if (id >= 0 && id < ACCESS_BUTTON) {
            stoneEntity.toggle(Trigger.values()[id]);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.SPELL_STONE.get());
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
}
