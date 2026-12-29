package mc.sayda.creraces.block.entity;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.block.Salvaging;
import mc.sayda.creraces.block.TinkerersWorkshopBlock;
import mc.sayda.creraces.config.CreRacesConfig;
import mc.sayda.creraces.item.EssenceBottleItem;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.world.inventory.TinkerersWorkshopMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/**
 * Works like a furnace: takes one item apart at a time, for one use of an Arcane and a Void Essence
 * Bottle. See {@link Salvaging}.
 */
@SuppressWarnings("null")
public class TinkerersWorkshopBlockEntity extends SingleItemSlotsBlockEntity implements WorldlyContainer,
        ExtendedMenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int ARCANE_SLOT = 1;
    public static final int VOID_SLOT = 2;
    public static final int FIRST_OUTPUT = 3;
    public static final int OUTPUTS = 9;
    public static final int SIZE = FIRST_OUTPUT + OUTPUTS;
    /** In ticks. */
    public static final int SALVAGE_TIME = 100;
    private static final int[] TOP_SLOTS = { INPUT_SLOT };
    private static final int[] SIDE_SLOTS = { ARCANE_SLOT, VOID_SLOT };
    private static final int[] BOTTOM_SLOTS =
            IntStream.concat(IntStream.of(ARCANE_SLOT, VOID_SLOT), IntStream.range(FIRST_OUTPUT, SIZE)).toArray();

    /** What the workshop is doing, shown on its screen. */
    public enum Status {
        IDLE, WORKING, CANNOT, TOO_FEW, NO_FUEL, NO_ROOM, DISABLED;

        public String translationKey() {
            return "gui.creraces.tinkerers_workshop." + name().toLowerCase(Locale.ROOT);
        }
    }

    private int progress;
    private Status status = Status.IDLE;
    // Cached, because looking it up searches every recipe. Looked up again when the recipes or the blacklist change
    @Nullable
    private RecipeManager salvageRecipes;
    private List<String> salvageBlacklist = List.of();
    private ItemStack salvageInput = ItemStack.EMPTY;
    @Nullable
    private Salvaging.Salvage salvage;

    // Read live, so an open menu stays up to date
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case TinkerersWorkshopMenu.PROGRESS -> progress;
                case TinkerersWorkshopMenu.STATUS -> status.ordinal();
                case TinkerersWorkshopMenu.NEEDED -> salvage != null ? salvage.count() : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return TinkerersWorkshopMenu.DATA_COUNT;
        }
    };

    public TinkerersWorkshopBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.TINKERERS_WORKSHOP_ENTITY.get(), pos, state, SIZE);
    }

    public ContainerData menuData() {
        return menuData;
    }

    public Status status() {
        return status;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TinkerersWorkshopBlockEntity workshop) {
        workshop.tick((ServerLevel) level, state);
    }

    private void tick(ServerLevel level, BlockState state) {
        Salvaging.Salvage current = salvageOf(level, getItem(INPUT_SLOT));
        status = statusFor(current);
        if (status != Status.WORKING) {
            progress = 0;
        } else if (++progress >= SALVAGE_TIME) {
            progress = 0;
            salvage(level, current);
        }
        boolean working = status == Status.WORKING;
        if (state.getValue(TinkerersWorkshopBlock.LIT) != working) {
            level.setBlock(worldPosition, state.setValue(TinkerersWorkshopBlock.LIT, working), Block.UPDATE_ALL);
        }
    }

    @Nullable
    private Salvaging.Salvage salvageOf(ServerLevel level, ItemStack input) {
        RecipeManager recipes = level.recipeAccess();
        List<String> blacklist = CreRacesConfig.SALVAGE_BLACKLIST.get();
        if (recipes != salvageRecipes || !blacklist.equals(salvageBlacklist)
                || !ItemStack.isSameItemSameComponents(input, salvageInput)) {
            salvageRecipes = recipes;
            salvageBlacklist = blacklist;
            salvageInput = input.copyWithCount(1);
            salvage = Salvaging.of(level, input);
        }
        return salvage;
    }

    private Status statusFor(@Nullable Salvaging.Salvage current) {
        ItemStack input = getItem(INPUT_SLOT);
        if (!CreRacesConfig.SALVAGING_ENABLED.get()) {
            return Status.DISABLED;
        } else if (input.isEmpty()) {
            return Status.IDLE;
        } else if (current == null) {
            return Status.CANNOT;
        } else if (input.getCount() < current.count()) {
            return Status.TOO_FEW;
        } else if (!EssenceBottleItem.isBottleOf(getItem(ARCANE_SLOT), EssenceType.ARCANE)
                || !EssenceBottleItem.isBottleOf(getItem(VOID_SLOT), EssenceType.VOID)) {
            return Status.NO_FUEL;
        } else if (!putAway(current.parts(), copyOfOutputs())) {
            return Status.NO_ROOM;
        }
        return Status.WORKING;
    }

    private void salvage(Level level, Salvaging.Salvage current) {
        double returnRate = CreRacesConfig.SALVAGE_RETURN_PERCENT.get() / 100.0;
        List<ItemStack> parts = Salvaging.partsFor(current, getItem(INPUT_SLOT), returnRate, level.getRandom());
        removeItem(INPUT_SLOT, current.count());
        burnUse(ARCANE_SLOT);
        burnUse(VOID_SLOT);
        List<ItemStack> outputs = items.subList(FIRST_OUTPUT, SIZE);
        putAway(parts, outputs);
        contentsChanged(FIRST_OUTPUT);
        level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8f, 1.2f);
    }

    private List<ItemStack> copyOfOutputs() {
        List<ItemStack> copies = new ArrayList<>(OUTPUTS);
        for (int slot = FIRST_OUTPUT; slot < SIZE; slot++) {
            copies.add(getItem(slot).copy());
        }
        return copies;
    }

    /**
     * Puts the parts into {@code outputs}, matching stacks first. Returns false if some didn't fit.
     * Also used on a copy to test that.
     */
    private static boolean putAway(List<ItemStack> parts, List<ItemStack> outputs) {
        for (ItemStack part : parts) {
            ItemStack left = part.copy();
            for (int i = 0; i < outputs.size() && !left.isEmpty(); i++) {
                ItemStack output = outputs.get(i);
                if (ItemStack.isSameItemSameComponents(output, left) && output.getCount() < output.getMaxStackSize()) {
                    int moved = Math.min(left.getCount(), output.getMaxStackSize() - output.getCount());
                    output.grow(moved);
                    left.shrink(moved);
                }
            }
            for (int i = 0; i < outputs.size() && !left.isEmpty(); i++) {
                if (outputs.get(i).isEmpty()) {
                    outputs.set(i, left);
                    left = ItemStack.EMPTY;
                }
            }
            if (!left.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Leaves a glass bottle when empty. */
    private void burnUse(int slot) {
        ItemStack bottle = getItem(slot);
        if (bottle.getDamageValue() + 1 >= bottle.getMaxDamage()) {
            setItem(slot, new ItemStack(Items.GLASS_BOTTLE));
        } else {
            bottle.setDamageValue(bottle.getDamageValue() + 1);
            contentsChanged(slot);
        }
    }

    /** Anything in the input, matching bottles in the fuel slots. */
    public static boolean fits(int slot, ItemStack stack) {
        return switch (slot) {
            case INPUT_SLOT -> true;
            case ARCANE_SLOT -> EssenceBottleItem.isBottleOf(stack, EssenceType.ARCANE);
            case VOID_SLOT -> EssenceBottleItem.isBottleOf(stack, EssenceType.VOID);
            default -> false;
        };
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return fits(slot, stack);
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    // Like a furnace: input from above, fuel from the sides, output below
    @Override
    public int[] getSlotsForFace(@Nonnull Direction side) {
        return switch (side) {
            case UP -> TOP_SLOTS;
            case DOWN -> BOTTOM_SLOTS;
            default -> SIDE_SLOTS;
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @Nonnull ItemStack stack, @Nullable Direction side) {
        return fits(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @Nonnull ItemStack stack, @Nonnull Direction side) {
        return slot >= FIRST_OUTPUT || stack.is(Items.GLASS_BOTTLE);
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.creraces.tinkerers_workshop");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInventory, @Nonnull Player player) {
        return new TinkerersWorkshopMenu(syncId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(@Nonnull ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(@Nonnull ValueInput input) {
        super.loadAdditional(input);
        progress = input.getIntOr("Progress", 0);
    }
}
