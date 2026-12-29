package mc.sayda.creraces.engine;

import mc.sayda.creraces.ability.AbilitySlot;
import mc.sayda.creraces.util.DamageGuard;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Runs a launched projectile's "on_hit" and "on_hit_block" actions. Projectiles are weak keys, so
 * their actions go when they do.
 */
public final class ProjectileHooks {
    private record Hook(List<ActionRegistry.RaceAction> onHit, List<ActionRegistry.RaceAction> onHitBlock,
            @Nullable AbilitySlot slot) {
    }

    private static final Map<Entity, Hook> HOOKS = Collections.synchronizedMap(new WeakHashMap<>());

    private ProjectileHooks() {
    }

    public static void attach(Projectile projectile, List<ActionRegistry.RaceAction> onHit,
            List<ActionRegistry.RaceAction> onHitBlock, @Nullable AbilitySlot slot) {
        if (!onHit.isEmpty() || !onHitBlock.isEmpty()) {
            HOOKS.put(projectile, new Hook(onHit, onHitBlock, slot));
        }
    }

    public static void onHurt(LivingEntity victim, DamageSource source, float amount) {
        Entity direct = source.getDirectEntity();
        Hook hook = direct != null ? HOOKS.get(direct) : null;
        if (hook == null || hook.onHit().isEmpty() || !(direct instanceof Projectile projectile)
                || !(projectile.getOwner() instanceof Player owner) || DamageGuard.isProcessing()) {
            return;
        }
        // Damage from the actions isn't another hit
        DamageGuard.setProcessing(true);
        try {
            EventContext.ofDamage(source, amount)
                    .run(() -> ActionRegistry.runChain(hook.onHit(), owner, victim, hook.slot(), null));
        } finally {
            DamageGuard.setProcessing(false);
        }
    }

    /** Called by ProjectileMixin. */
    public static void onHitBlock(Projectile projectile, BlockHitResult hit) {
        Hook hook = HOOKS.get(projectile);
        if (hook == null || hook.onHitBlock().isEmpty() || projectile.level().isClientSide()
                || !(projectile.getOwner() instanceof Player owner)) {
            return;
        }
        ActionRegistry.runChain(hook.onHitBlock(), owner, null, hook.slot(), hit.getBlockPos());
    }
}
