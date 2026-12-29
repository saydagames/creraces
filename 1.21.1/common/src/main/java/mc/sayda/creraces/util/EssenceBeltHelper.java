package mc.sayda.creraces.util;

import mc.sayda.creraces.ability.EssenceType;
import mc.sayda.creraces.item.EssenceBeltItem;
import mc.sayda.creraces.item.EssenceBottleItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Counts and takes essence from bottles in containers, in the player's belt and in containers next
 * to a research table.
 */
public class EssenceBeltHelper {

    /** Only the player's belt, since clients don't know what is in containers. */
    public static int getEssenceCount(Player player, EssenceType type) {
        return PlatformServices.findBelt(player)
                .map(belt -> belt.getItem() instanceof EssenceBeltItem item
                        ? item.getEssenceCount(belt, type, player.level().registryAccess()) : 0)
                .orElse(0);
    }

    /** The belt and all containers next to the table. */
    public static int getEssenceCount(Player player, EssenceType type, Level level, Collection<BlockPos> tableParts) {
        return getStorageCount(type, level, tableParts) + getEssenceCount(player, type);
    }

    /** Uses containers first, then the belt. Returns false without taking anything if there isn't enough. */
    public static boolean consumeEssence(ServerPlayer player, EssenceType type, int amount, Level level,
            Collection<BlockPos> tableParts) {
        if (getEssenceCount(player, type, level, tableParts) < amount) return false;
        int remaining = drainFromStorage(type, level, tableParts, amount);
        if (remaining > 0) {
            Optional<ItemStack> belt = PlatformServices.findBelt(player);
            if (belt.isEmpty()) return false;
            ItemStack beltStack = belt.get();
            if (!(beltStack.getItem() instanceof EssenceBeltItem beltItem)) return false;
            beltItem.consumeEssence(beltStack, type, remaining, player.level().registryAccess());
        }
        return true;
    }

    /** Only containers next to the table. */
    public static int getStorageCount(EssenceType type, Level level, Collection<BlockPos> tableParts) {
        int count = 0;
        for (BlockPos neighborPos : neighborSet(tableParts)) {
            if (level.getBlockEntity(neighborPos) instanceof Container c) {
                count += countInContainer(c, type);
            }
        }
        return count;
    }

    /** Charges left in all bottles of the type. */
    public static int countInContainer(Container container, EssenceType type) {
        int count = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.getItem() instanceof EssenceBottleItem b && b.getEssenceType() == type) {
                count += stack.getMaxDamage() - stack.getDamageValue();
            }
        }
        return count;
    }

    /** Leaves empty glass bottles. Returns what is still missing. */
    public static int drainFromContainer(Container container, EssenceType type, int amount) {
        int remaining = amount;
        for (int i = 0; i < container.getContainerSize() && remaining > 0; i++) {
            ItemStack stack = container.getItem(i);
            if (!(stack.getItem() instanceof EssenceBottleItem b) || b.getEssenceType() != type) continue;
            int charges = stack.getMaxDamage() - stack.getDamageValue();
            if (charges <= remaining) {
                remaining -= charges;
                container.setItem(i, new ItemStack(Items.GLASS_BOTTLE));
            } else {
                stack.setDamageValue(stack.getDamageValue() + remaining);
                remaining = 0;
            }
        }
        container.setChanged();
        return remaining;
    }

    private static int drainFromStorage(EssenceType type, Level level, Collection<BlockPos> tableParts, int amount) {
        int remaining = amount;
        for (BlockPos neighborPos : neighborSet(tableParts)) {
            if (remaining <= 0) break;
            if (level.getBlockEntity(neighborPos) instanceof Container c) {
                remaining = drainFromContainer(c, type, remaining);
            }
        }
        return remaining;
    }

    /** All positions next to the table's blocks. */
    private static Set<BlockPos> neighborSet(Collection<BlockPos> tableParts) {
        Set<BlockPos> neighbors = new HashSet<>();
        for (BlockPos part : tableParts) {
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = part.relative(dir);
                if (!tableParts.contains(neighbor)) {
                    neighbors.add(neighbor);
                }
            }
        }
        return neighbors;
    }
}
