package mc.sayda.creraces.engine;

import com.google.gson.JsonObject;
import mc.sayda.creraces.ability.AbilitySlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/** Turns an action away from where its source looks: "yaw" degrees to the right and "pitch" degrees up. */
public record AimOffset(ScalingValue yaw, ScalingValue pitch) {

    public static AimOffset fromJson(JsonObject json) {
        return new AimOffset(ScalingValue.fromJson(json, "yaw", 0.0), ScalingValue.fromJson(json, "pitch", 0.0));
    }

    /** The source's look direction with the offsets. */
    public Vec3 direction(LivingEntity source, Player caster, @Nullable LivingEntity target,
            @Nullable AbilitySlot slot, @Nullable BlockPos interactPos) {
        float right = (float) yaw.evaluate(caster, target, slot, interactPos);
        float up = (float) pitch.evaluate(caster, target, slot, interactPos);
        return turn(source.getViewXRot(1f), source.getViewYRot(1f), right, up);
    }

    /** Turns a view {@code right} and {@code up}, all in degrees. */
    public static Vec3 turn(float xRot, float yRot, float right, float up) {
        return Vec3.directionFromRotation(xRot - up, yRot + right);
    }
}
