package mc.sayda.creraces.race;

import dev.architectury.registry.menu.ExtendedMenuProvider;
import dev.architectury.registry.menu.MenuRegistry;
import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.InventoryTrait;
import mc.sayda.creraces.util.IRaceInventoryHolder;
import mc.sayda.creraces.world.inventory.RaceInventoryMenu;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Items in a player's race inventories (creraces:inventory) by id. Saved with the player and kept
 * on respawn. Only synced while open.
 */
public final class RaceInventories {
    private static final String TAG = "creraces:inventories";

    private final Map<Identifier, SimpleContainer> inventories = new LinkedHashMap<>();

    public static RaceInventories of(Player player) {
        return ((IRaceInventoryHolder) player).creraces$raceInventories();
    }

    /** If {@code size} got smaller, the player gets the items that don't fit. */
    public SimpleContainer get(Player player, Identifier id, int size) {
        SimpleContainer items = inventories.get(id);
        if (items != null && items.getContainerSize() == size) {
            return items;
        }
        SimpleContainer resized = new SimpleContainer(size);
        if (items != null) {
            for (int slot = 0; slot < items.getContainerSize(); slot++) {
                ItemStack stack = items.getItem(slot);
                if (slot < size) {
                    resized.setItem(slot, stack);
                } else {
                    giveBack(player, stack);
                }
            }
        }
        inventories.put(id, resized);
        return resized;
    }

    /** Returns false if the race doesn't have it. */
    public static boolean open(ServerPlayer player, Identifier id) {
        InventoryTrait declared = InventoryTrait.find(player, id);
        if (declared == null) {
            return false;
        }
        SimpleContainer items = of(player).get(player, id, declared.size());
        MenuRegistry.openExtendedMenu(player, new ExtendedMenuProvider() {
            @Override
            public void saveExtraData(FriendlyByteBuf buf) {
                buf.writeVarInt(declared.columns());
                buf.writeVarInt(declared.rows());
            }

            @Override
            public Component getDisplayName() {
                return declared.title();
            }

            @Override
            public AbstractContainerMenu createMenu(int syncId, Inventory inventory, Player opener) {
                return new RaceInventoryMenu(syncId, inventory, id, items, declared.columns(), declared.rows());
            }
        });
        return true;
    }

    /** For respawning and returning from the End. */
    public void moveTo(RaceInventories next) {
        next.inventories.clear();
        next.inventories.putAll(inventories);
        inventories.clear();
    }

    /** Drops items on death, for inventories that do. */
    public static void dropOnDeath(Player player) {
        RaceInventories stored = of(player);
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(player)) {
            if (!(trait instanceof InventoryTrait declared)) {
                continue;
            }
            SimpleContainer items = stored.inventories.get(declared.inventory());
            if (items == null) {
                continue;
            }
            for (int slot = 0; slot < items.getContainerSize(); slot++) {
                if (declared.dropsOnDeath(items.getItem(slot))) {
                    player.drop(items.removeItemNoUpdate(slot), true, false);
                }
            }
        }
    }

    /** Returns items from inventories the race doesn't have anymore. */
    public static void returnUnclaimed(Player player) {
        RaceInventories stored = of(player);
        Iterator<Map.Entry<Identifier, SimpleContainer>> entries = stored.inventories.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Identifier, SimpleContainer> entry = entries.next();
            if (InventoryTrait.find(player, entry.getKey()) != null) {
                continue;
            }
            for (ItemStack stack : entry.getValue().removeAllItems()) {
                giveBack(player, stack);
            }
            entries.remove();
        }
    }

    private static void giveBack(Player player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    public void save(ValueOutput playerData, HolderLookup.Provider registries) {
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        CompoundTag all = new CompoundTag();
        inventories.forEach((id, items) -> {
            CompoundTag inventory = new CompoundTag();
            inventory.putInt("Size", items.getContainerSize());
            ListTag list = new ListTag();
            for (int slot = 0; slot < items.getContainerSize(); slot++) {
                ItemStack stack = items.getItem(slot);
                if (!stack.isEmpty()) {
                    list.add(ItemStackWithSlot.CODEC.encodeStart(ops, new ItemStackWithSlot(slot, stack)).getOrThrow());
                }
            }
            inventory.put("Items", list);
            all.put(id.toString(), inventory);
        });
        if (!all.isEmpty()) {
            playerData.store(TAG, CompoundTag.CODEC, all);
        }
    }

    // As one tag, since ValueInput can't list its keys
    public void load(ValueInput playerData, HolderLookup.Provider registries) {
        inventories.clear();
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        CompoundTag all = playerData.read(TAG, CompoundTag.CODEC).orElseGet(CompoundTag::new);
        for (String key : all.keySet()) {
            Identifier id = Identifier.tryParse(key);
            if (id == null) {
                continue;
            }
            CompoundTag inventory = all.getCompoundOrEmpty(key);
            SimpleContainer items = new SimpleContainer(Math.max(1, inventory.getIntOr("Size", 0)));
            for (Tag slotTag : inventory.getListOrEmpty("Items")) {
                ItemStackWithSlot.CODEC.parse(ops, slotTag).result()
                        .filter(entry -> entry.isValidInContainer(items.getContainerSize()))
                        .ifPresent(entry -> items.setItem(entry.slot(), entry.stack()));
            }
            inventories.put(id, items);
        }
    }
}
