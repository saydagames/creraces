package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mc.sayda.creraces.client.EntitySight;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Makes entities glow for players whose race sees them that way (see EntitySight)
@Mixin(Minecraft.class)
public abstract class MinecraftGlowMixin {

    @ModifyReturnValue(method = "shouldEntityAppearGlowing", at = @At("RETURN"))
    private boolean creraces$glowingEntity(boolean glowing, Entity entity) {
        return glowing || EntitySight.glowing(entity);
    }
}
