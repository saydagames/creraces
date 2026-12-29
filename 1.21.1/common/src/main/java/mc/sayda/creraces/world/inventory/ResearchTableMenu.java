package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.ability.HexPos;
import mc.sayda.creraces.item.InkAndQuillItem;
import mc.sayda.creraces.item.ScrollItem;
import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.mixin.SlotAccessor;
import mc.sayda.creraces.registry.ModMenuTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ResearchTableMenu extends AbstractContainerMenu {
    /** Items shown in the screen's own row. */
    public static final TagKey<Item> SHOWN_ITEMS = TagKey.create(Registries.ITEM, CreRaces.id("research_table_items"));

    // Two table slots, the inventory, then the hotbar
    public static final int TABLE_SLOTS = 2;
    private static final int INVENTORY_END = TABLE_SLOTS + 27;
    private static final int HOTBAR_END = INVENTORY_END + 9;

    private final Container tableInventory;
    private final BlockPos tablePos;
    private final int[] storageEssenceCounts = new int[EssenceType.values().length];
    private final List<InventorySlot> inventorySlots = new ArrayList<>();
    // A pattern from JEI's Move Items, only on the client. The screen places it
    @Nullable
    private Map<HexPos, EssenceType> requestedPattern;

    public ResearchTableMenu(int syncId, Inventory playerInv, Container tableInventory, BlockPos pos) {
        super(ModMenuTypes.RESEARCH_TABLE.get(), syncId);
        this.tableInventory = tableInventory;
        this.tablePos = pos;
        tableInventory.startOpen(playerInv.player);

        // Ink and quill
        this.addSlot(new Slot(tableInventory, 0, 136, 10) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof InkAndQuillItem;
            }
        });

        // An ability scroll or spell glyph. Only one, since crafting replaces it
        this.addSlot(new Slot(tableInventory, 1, 155, 10) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof ScrollItem || stack.getItem() instanceof SpellGlyphItem;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // Player inventory
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                inventorySlots.add((InventorySlot) this.addSlot(
                        new InventorySlot(playerInv, col + row * 9 + 9, 91 + col * 18, 219 + row * 18)));
            }
        }

        // Hotbar
        for (int col = 0; col < 9; col++) {
            inventorySlots.add((InventorySlot) this.addSlot(new InventorySlot(playerInv, col, 91 + col * 18, 276)));
        }
    }

    public ResearchTableMenu(int syncId, Inventory playerInv, FriendlyByteBuf buf) {
        this(syncId, playerInv, new SimpleContainer(2), buf.readBlockPos());
        for (int i = 0; i < storageEssenceCounts.length; i++) {
            storageEssenceCounts[i] = buf.readVarInt();
        }
    }

    /** Inventory first, then the hotbar. */
    public List<InventorySlot> getInventorySlots() {
        return inventorySlots;
    }

    /** An inventory slot the screen can move or hide. Only on the client, the server doesn't use positions. */
    public static class InventorySlot extends Slot {
        private final int homeX;
        private final int homeY;
        private boolean shown = true;

        InventorySlot(Container inventory, int index, int x, int y) {
            super(inventory, index, x, y);
            this.homeX = x;
            this.homeY = y;
        }

        @Override
        public boolean isActive() {
            return shown;
        }

        public void showAt(int x, int y) {
            ((SlotAccessor) this).creraces$setX(x);
            ((SlotAccessor) this).creraces$setY(y);
            shown = true;
        }

        /** Moves it back to its normal position. */
        public void showAtHome() {
            showAt(homeX, homeY);
        }

        public void hide() {
            shown = false;
        }
    }

    public int getStorageCount(EssenceType type) {
        return storageEssenceCounts[type.ordinal()];
    }

    public void requestPattern(Map<HexPos, EssenceType> pattern) {
        requestedPattern = Map.copyOf(pattern);
    }

    /** The last pattern from JEI, or null. */
    @Nullable
    public Map<HexPos, EssenceType> takeRequestedPattern() {
        Map<HexPos, EssenceType> pattern = requestedPattern;
        requestedPattern = null;
        return pattern;
    }

    public BlockPos getTablePos() {
        return tablePos;
    }

    public boolean hasScroll() {
        return !tableInventory.getItem(1).isEmpty();
    }

    public boolean isScrollCrafted() {
        ItemStack scroll = tableInventory.getItem(1);
        return !scroll.isEmpty() && !ScrollItem.isEmptyScroll(scroll) && !SpellGlyphItem.isEmptyGlyph(scroll);
    }

    @Override
    public boolean stillValid(Player player) {
        return tableInventory.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return result;

        ItemStack stack = slot.getItem();
        result = stack.copy();

        if (index < TABLE_SLOTS) {
            if (!this.moveItemStackTo(stack, TABLE_SLOTS, HOTBAR_END, true)) return ItemStack.EMPTY;
        } else {
            // Quill, then scroll, otherwise between inventory and hotbar
            if (!this.moveItemStackTo(stack, 0, 1, false)) {
                if (!this.moveItemStackTo(stack, 1, 2, false)) {
                    if (index < INVENTORY_END) {
                        if (!this.moveItemStackTo(stack, INVENTORY_END, HOTBAR_END, false)) return ItemStack.EMPTY;
                    } else {
                        if (!this.moveItemStackTo(stack, TABLE_SLOTS, INVENTORY_END, false)) return ItemStack.EMPTY;
                    }
                }
            }
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();

        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return result;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        tableInventory.stopOpen(player);
    }
}
