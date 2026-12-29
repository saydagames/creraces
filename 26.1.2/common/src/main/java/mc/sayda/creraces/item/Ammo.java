package mc.sayda.creraces.item;

import mc.sayda.creraces.registry.ModItems;
import net.minecraft.world.item.ItemStack;

/** Ammunition for anything that fires bullets: loose bullets and Ammo Magazines. */
public final class Ammo {
    public static final int ROUNDS_PER_BULLET = 32;
    public static final int MAGAZINE_ROUNDS = 512;

    private Ammo() {
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.is(ModItems.BULLETS.get()) || stack.is(ModItems.AMMO_MAGAZINE.get());
    }

    /**
     * Uses up to {@code room} rounds from bullets or a magazine and returns how many. Takes one
     * bullet, or the whole stack with {@code all}. The last one is used up even if it doesn't fit
     * completely. Free in creative.
     */
    public static int draw(ItemStack ammo, int room, boolean all, boolean creative) {
        if (room <= 0) {
            return 0;
        }
        if (ammo.is(ModItems.BULLETS.get())) {
            int wanted = all ? (room + ROUNDS_PER_BULLET - 1) / ROUNDS_PER_BULLET : 1;
            int bullets = Math.min(ammo.getCount(), wanted);
            if (!creative) {
                ammo.shrink(bullets);
            }
            return Math.min(room, bullets * ROUNDS_PER_BULLET);
        }
        if (ammo.is(ModItems.AMMO_MAGAZINE.get())) {
            int taken = Math.min(room, AmmoMagazineItem.rounds(ammo));
            if (!creative) {
                AmmoMagazineItem.setRounds(ammo, AmmoMagazineItem.rounds(ammo) - taken);
            }
            return taken;
        }
        return 0;
    }
}
