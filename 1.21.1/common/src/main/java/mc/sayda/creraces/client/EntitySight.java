package mc.sayda.creraces.client;

import mc.sayda.creraces.engine.TraitDispatch;
import mc.sayda.creraces.engine.TraitRegistry;
import mc.sayda.creraces.engine.traits.GlowingEntitiesTrait;
import mc.sayda.creraces.engine.traits.HideEntitiesTrait;
import mc.sayda.creraces.engine.traits.UnselectableEntitiesTrait;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** The hide_entities, glowing_entities and unselectable_entities traits of the player's race. */
public final class EntitySight {
    private EntitySight() {
    }

    public static boolean hidden(Entity entity) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null || !(entity instanceof LivingEntity living)) {
            return false;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(viewer)) {
            if (trait instanceof HideEntitiesTrait hide && hide.hides(viewer, living)) {
                return true;
            }
        }
        return false;
    }

    public static boolean unselectable(Entity entity) {
        if (PossessionClient.unselectable(entity)) {
            return true;
        }
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null || !(entity instanceof LivingEntity living)) {
            return false;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(viewer)) {
            if (trait instanceof UnselectableEntitiesTrait rule && rule.unselectable(viewer, living)) {
                return true;
            }
        }
        return false;
    }

    public static boolean glowing(Entity entity) {
        LocalPlayer viewer = Minecraft.getInstance().player;
        if (viewer == null || !(entity instanceof LivingEntity living)) {
            return false;
        }
        for (TraitRegistry.RaceTrait trait : TraitDispatch.forPlayer(viewer)) {
            if (trait instanceof GlowingEntitiesTrait glow && glow.glows(viewer, living)) {
                return true;
            }
        }
        return false;
    }
}
