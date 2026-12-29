package mc.sayda.creraces.item;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.util.EssenceBeltHelper;
import mc.sayda.creraces.util.ItemNbt;
import mc.sayda.creraces.world.inventory.EssenceBeltMenu;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class EssenceBeltItem extends Item {

    public static final int SLOTS = 8;
    private static final String NBT_KEY = "EssenceInventory";

    public EssenceBeltItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp) {
            openBeltMenu(sp);
        }
        return InteractionResult.SUCCESS;
    }

    public static void openBeltMenu(ServerPlayer player) {
        ItemStack belt = EssenceBeltMenu.findBeltStack(player);
        if (belt == null) return;
        HolderLookup.Provider registries = player.level().registryAccess();
        // Save after every click, or bottles could be duplicated by moving the belt
        SimpleContainer beltInv = new SimpleContainer(SLOTS) {
            @Override
            public void setChanged() {
                super.setChanged();
                saveInventory(belt, this, registries);
            }
        };
        loadInto(beltInv, belt, registries);
        MenuRegistry.openExtendedMenu(player, new ExtendedMenuProvider() {
            @Override
            public void saveExtraData(FriendlyByteBuf buf) {}
            @Override
            public Component getDisplayName() {
                return Component.translatable("container.creraces.essence_belt");
            }
            @Override
            public AbstractContainerMenu createMenu(int syncId, Inventory inv, Player p) {
                return new EssenceBeltMenu(syncId, inv, beltInv, belt);
            }
        });
    }

    public static SimpleContainer loadInventory(ItemStack stack, HolderLookup.Provider registries) {
        SimpleContainer inv = new SimpleContainer(SLOTS);
        loadInto(inv, stack, registries);
        return inv;
    }

    /** Doesn't mark the inventory as changed, so loading doesn't save. */
    private static void loadInto(SimpleContainer inv, ItemStack stack, HolderLookup.Provider registries) {
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        for (Tag slotTag : ItemNbt.get(stack).getListOrEmpty(NBT_KEY)) {
            ItemStackWithSlot.CODEC.parse(ops, slotTag).result()
                    .filter(entry -> entry.isValidInContainer(SLOTS))
                    .ifPresent(entry -> inv.getItems().set(entry.slot(), entry.stack()));
        }
    }

    public static void saveInventory(ItemStack stack, SimpleContainer inv, HolderLookup.Provider registries) {
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ListTag list = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            ItemStack slotStack = inv.getItem(i);
            if (!slotStack.isEmpty()) {
                list.add(ItemStackWithSlot.CODEC.encodeStart(ops, new ItemStackWithSlot(i, slotStack)).getOrThrow());
            }
        }
        ItemNbt.mutate(stack, t -> t.put(NBT_KEY, list));
    }

    public int getEssenceCount(ItemStack beltStack, EssenceType type, HolderLookup.Provider registries) {
        return EssenceBeltHelper.countInContainer(loadInventory(beltStack, registries), type);
    }

    /** Returns false and takes nothing if there isn't enough. */
    public boolean consumeEssence(ItemStack beltStack, EssenceType type, int amount, HolderLookup.Provider registries) {
        SimpleContainer inv = loadInventory(beltStack, registries);
        if (EssenceBeltHelper.drainFromContainer(inv, type, amount) > 0) return false;
        saveInventory(beltStack, inv, registries);
        return true;
    }
}
