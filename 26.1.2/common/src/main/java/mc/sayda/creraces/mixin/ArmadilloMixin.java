package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mc.sayda.creraces.race.StandInEntityTypes;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.armadillo.Armadillo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Armadillo.class)
public abstract class ArmadilloMixin {

    // Armadillos also curl up for undead players
    @WrapOperation(method = "isScaredBy", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean creraces$checkStandInTypes(LivingEntity entity, TagKey<EntityType<?>> tag,
            Operation<Boolean> original) {
        return original.call(entity, tag) || StandInEntityTypes.standInIs(entity, tag);
    }
}
