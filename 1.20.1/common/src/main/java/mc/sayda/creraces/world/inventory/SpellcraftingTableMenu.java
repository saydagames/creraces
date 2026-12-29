package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.entity.SpellcraftingTableBlockEntity;
import mc.sayda.creraces.item.InkAndQuillItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.item.SpellPageItem;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMenuTypes;
import mc.sayda.creraces.spellcraft.ComponentKind;
import mc.sayda.creraces.spellcraft.Spellcasting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Slots of the spellcrafting table. The player's level decides how many area and function slots are
 * unlocked, and the screen only shows one kind at a time.
 */
@SuppressWarnings("null")
public class SpellcraftingTableMenu extends AbstractContainerMenu {
    // Slot positions on the screen
    public static final int COMPONENT_X = 12;
    public static final int COMPONENT_Y = 20;
    public static final int COMPONENT_ROW = 24;
    public static final int INK_X = 250;
    public static final int SCROLL_X = 274;
    public static final int MATERIALS_Y = 188;
    public static final int INVENTORY_X = 12;
    public static final int INVENTORY_Y = 164;

    private static final int TABLE_SLOTS = SpellcraftingTableBlockEntity.SIZE;
    private static final int INVENTORY_END = TABLE_SLOTS + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    private final Container table;
    private final BlockPos pos;
    private final Player player;
    private final ContainerLevelAccess access;
    @Nullable
    private ComponentKind shownKind = ComponentKind.AREA;

    public SpellcraftingTableMenu(int syncId, Inventory playerInventory, Container table, BlockPos pos) {
        super(ModMenuTypes.SPELLCRAFTING_TABLE.get(), syncId);
        this.table = table;
        this.pos = pos;
        this.player = playerInventory.player;
        this.access = ContainerLevelAccess.create(player.level(), pos);
        table.startOpen(player);

        addSlot(new SingleSlot(table, SpellcraftingTableBlockEntity.INK_SLOT, INK_X, MATERIALS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof InkAndQuillItem;
            }
        });
        addSlot(new SingleSlot(table, SpellcraftingTableBlockEntity.SCROLL_SLOT, SCROLL_X, MATERIALS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SpellPageItem.isEmptyPage(stack);
            }
        });
        for (ComponentKind kind : ComponentKind.values()) {
            for (int i = 0; i < SpellcraftingTableBlockEntity.COMPONENT_SLOTS; i++) {
                addSlot(new ComponentSlot(kind, i));
            }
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
    }

    public SpellcraftingTableMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(SpellcraftingTableBlockEntity.SIZE), buf.readBlockPos());
    }

    public BlockPos tablePos() {
        return pos;
    }

    /** Unlocked slots per kind. */
    public int unlockedSlots() {
        return Math.min(SpellcraftingTableBlockEntity.COMPONENT_SLOTS,
                Spellcasting.maxComponents(Spellcasting.book(player)));
    }

    /** Null hides both. */
    public void showComponents(@Nullable ComponentKind kind) {
        shownKind = kind;
    }

    /** Null if the slot is empty, locked or has another item. */
    @Nullable
    public ResourceLocation componentIn(ComponentKind kind, int index) {
        if (index >= unlockedSlots()) {
            return null;
        }
        ItemStack held = table.getItem(SpellcraftingTableBlockEntity.firstSlot(kind) + index);
        return SpellGlyphItem.kindOf(held) == kind ? SpellGlyphItem.componentOf(held) : null;
    }

    public ItemStack tableItem(int slot) {
        return table.getItem(slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.SPELLCRAFTING_TABLE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack moved = stack.copy();
        if (index < TABLE_SLOTS) {
            if (!moveItemStackTo(stack, TABLE_SLOTS, HOTBAR_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, TABLE_SLOTS, false)) {
            // Doesn't fit, move it between inventory and hotbar
            boolean fromInventory = index < INVENTORY_END;
            if (!moveItemStackTo(stack, fromInventory ? INVENTORY_END : TABLE_SLOTS,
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

    @Override
    public void removed(Player player) {
        super.removed(player);
        table.stopOpen(player);
    }

    /** Holds a single item. */
    private static class SingleSlot extends Slot {
        SingleSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    /** Only takes its own kind, and only once unlocked. */
    private class ComponentSlot extends SingleSlot {
        private final ComponentKind kind;
        private final int row;

        ComponentSlot(ComponentKind kind, int row) {
            super(table, SpellcraftingTableBlockEntity.firstSlot(kind) + row, COMPONENT_X,
                    COMPONENT_Y + row * COMPONENT_ROW);
            this.kind = kind;
            this.row = row;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return row < unlockedSlots() && SpellGlyphItem.kindOf(stack) == kind;
        }

        @Override
        public boolean isActive() {
            return shownKind == kind;
        }
    }
}
