package mc.sayda.creraces.engine.actions;

import mc.sayda.creraces.CreRaces;
import mc.sayda.creraces.engine.ActionRegistry;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;

/** creraces:tame, creraces:breed and creraces:leash. They fail if the target can't be tamed, bred or leashed. */
public final class AnimalActions {
    private AnimalActions() {
    }

    public static void register() {
        ActionRegistry.register(CreRaces.id("tame"), json -> (player, target, slot, pos) -> {
            if (target instanceof TamableAnimal animal && !animal.isTame()) {
                animal.tame(player);
                return true;
            }
            if (target instanceof AbstractHorse horse && !horse.isTamed()) {
                horse.tameWithName(player);
                return true;
            }
            return false;
        });

        ActionRegistry.register(CreRaces.id("breed"), json -> (player, target, slot, pos) -> {
            if (target instanceof Animal animal && animal.canFallInLove()) {
                animal.setInLove(player);
                return true;
            }
            return false;
        });

        ActionRegistry.register(CreRaces.id("leash"), json -> (player, target, slot, pos) -> {
            if (target instanceof Mob mob && mob.canBeLeashed(player)) {
                mob.setLeashedTo(player, true);
                return true;
            }
            return false;
        });
    }
}
