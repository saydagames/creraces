package mc.sayda.creraces.block.entity;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.ability.HexPos;
import mc.sayda.creraces.ability.HexRecipe;
import mc.sayda.creraces.ability.HexRecipeManager;
import mc.sayda.creraces.block.ResearchTableBlock;
import mc.sayda.creraces.item.InkAndQuillItem;
import mc.sayda.creraces.network.BoundaryHandler;
import mc.sayda.creraces.network.ResearchResultPacket;
import mc.sayda.creraces.registry.ModBlocks;
import mc.sayda.creraces.util.EssenceBeltHelper;
import mc.sayda.creraces.world.inventory.ResearchTableMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ResearchTableBlockEntity extends BlockEntity implements ExtendedMenuProvider {

    private final SimpleContainer inventory = new SimpleContainer(2) {
        @Override
        public void setChanged() {
            super.setChanged();
            ResearchTableBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(ResearchTableBlockEntity.this, player);
        }
    };

    private final Map<HexPos, EssenceType> hexGrid = new HashMap<>();

    public ResearchTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RESEARCH_TABLE_ENTITY.get(), pos, state);
    }

    public Container getInventory() {
        return inventory;
    }

    /** Drops the quill and scroll. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            Containers.dropContents(level, pos, inventory);
        }
    }

    public Map<HexPos, EssenceType> getHexGrid() {
        return hexGrid;
    }

    public void placeEssence(HexPos pos, EssenceType essence) {
        hexGrid.put(pos, essence);
        setChanged();
    }

    public void removeEssence(HexPos pos) {
        hexGrid.remove(pos);
        setChanged();
    }

    public void clearGrid() {
        hexGrid.clear();
        setChanged();
    }

    public void attemptCraft(ServerPlayer player) {
        ItemStack quill = inventory.getItem(0);
        ItemStack scroll = inventory.getItem(1);

        if (!(quill.getItem() instanceof InkAndQuillItem) || scroll.isEmpty()) {
            sendFailure(player);
            return;
        }

        Optional<HexRecipe> match = HexRecipeManager.match(hexGrid, scroll);
        if (match.isEmpty()) {
            sendFailure(player);
            return;
        }

        HexRecipe recipe = match.get();

        // Take the essences from storage next to the table, then from the belt
        if (!player.getAbilities().instabuild) {
            List<BlockPos> tableParts = tableParts();
            Map<EssenceType, Integer> needed = new HashMap<>();
            for (EssenceType t : hexGrid.values()) {
                needed.merge(t, 1, Integer::sum);
            }
            for (var entry : needed.entrySet()) {
                if (EssenceBeltHelper.getEssenceCount(player, entry.getKey(), level, tableParts) < entry.getValue()) {
                    sendFailure(player);
                    return;
                }
            }
            for (var entry : needed.entrySet()) {
                EssenceBeltHelper.consumeEssence(player, entry.getKey(), entry.getValue(), level, tableParts);
            }

            int newDamage = quill.getDamageValue() + 1;
            if (newDamage >= quill.getMaxDamage()) {
                inventory.setItem(0, ItemStack.EMPTY);
            } else {
                ItemStack damagedQuill = quill.copy();
                damagedQuill.setDamageValue(newDamage);
                inventory.setItem(0, damagedQuill);
            }
        }
        inventory.setItem(1, recipe.result().create());

        clearGrid();
        BoundaryHandler.syncHexGrid(player, this);
        BoundaryHandler.sendResearchResult(player, new ResearchResultPacket(true));
    }

    private static void sendFailure(ServerPlayer player) {
        BoundaryHandler.sendResearchResult(player, new ResearchResultPacket(false));
    }

    private List<BlockPos> tableParts() {
        Direction facing = getBlockState().getValue(ResearchTableBlock.FACING);
        return List.of(worldPosition, worldPosition.relative(facing.getCounterClockWise()));
    }

    @Override
    public void saveExtraData(FriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
        // For the client's screen
        List<BlockPos> tableParts = tableParts();
        for (EssenceType type : EssenceType.values()) {
            buf.writeVarInt(level != null ? EssenceBeltHelper.getStorageCount(type, level, tableParts) : 0);
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.creraces.research_table");
    }

    @Override
    public AbstractContainerMenu createMenu(int syncId, @Nonnull Inventory playerInv, @Nonnull Player player) {
        return new ResearchTableMenu(syncId, playerInv, inventory, worldPosition);
    }

    @Override
    protected void saveAdditional(@Nonnull ValueOutput output) {
        super.saveAdditional(output);
        // The plain codec fails on an empty slot
        output.store("quill", ItemStack.OPTIONAL_CODEC, inventory.getItem(0));
        output.store("scroll", ItemStack.OPTIONAL_CODEC, inventory.getItem(1));

        ValueOutput.ValueOutputList gridList = output.childrenList("hex_grid");
        for (Map.Entry<HexPos, EssenceType> entry : hexGrid.entrySet()) {
            ValueOutput cell = gridList.addChild();
            cell.putInt("q", entry.getKey().q());
            cell.putInt("r", entry.getKey().r());
            cell.putString("essence", entry.getValue().getSerializedName());
        }
    }

    @Override
    protected void loadAdditional(@Nonnull ValueInput input) {
        super.loadAdditional(input);
        inventory.setItem(0, input.read("quill", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.setItem(1, input.read("scroll", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));

        hexGrid.clear();
        for (ValueInput cell : input.childrenListOrEmpty("hex_grid")) {
            HexPos pos = new HexPos(cell.getIntOr("q", 0), cell.getIntOr("r", 0));
            try {
                EssenceType essence = EssenceType.byId(cell.getStringOr("essence", ""));
                hexGrid.put(pos, essence);
            } catch (IllegalArgumentException unknownId) {
                // Drop cells with an essence that no longer exists
            }
        }
    }
}
