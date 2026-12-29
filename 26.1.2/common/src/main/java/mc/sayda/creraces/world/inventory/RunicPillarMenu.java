package mc.sayda.creraces.world.inventory;

import mc.sayda.creraces.block.entity.RunicPillarBlockEntity;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.registry.ModMenuTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

/** One fuel slot, looks like Classic's. */
@SuppressWarnings("null")
public class RunicPillarMenu extends AbstractContainerMenu {
    private static final int FUEL_X = 79;
    private static final int FUEL_Y = 12;
    private static final int INVENTORY_X = 8;
    private static final int INVENTORY_Y = 38;

    private static final int INVENTORY_START = 1;
    private static final int HOTBAR_END = INVENTORY_START + 36;

    private final ContainerLevelAccess access;

    public RunicPillarMenu(int syncId, Inventory playerInventory, RunicPillarBlockEntity pillar) {
        this(syncId, playerInventory, pillar, ContainerLevelAccess.create(pillar.getLevel(), pillar.getBlockPos()));
    }

    public RunicPillarMenu(int syncId, Inventory playerInventory, FriendlyByteBuf buf) {
        this(syncId, playerInventory, new SimpleContainer(1),
                ContainerLevelAccess.create(playerInventory.player.level(), buf.readBlockPos()));
    }

    private RunicPillarMenu(int syncId, Inventory playerInventory, Container pillar, ContainerLevelAccess access) {
        super(ModMenuTypes.RUNIC_PILLAR.get(), syncId);
        this.access = access;

        addSlot(new Slot(pillar, 0, FUEL_X, FUEL_Y) {
            @Override
            public boolean mayPlace(@Nonnull ItemStack stack) {
                return RunicPillarBlockEntity.isFuel(stack);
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
        boolean moved = index == 0
                ? moveItemStackTo(stack, INVENTORY_START, HOTBAR_END, true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(@Nonnull Player player) {
        return stillValid(access, player, ModBlocks.RUNIC_PILLAR.get());
    }
}
