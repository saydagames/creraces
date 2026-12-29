package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.client.render.SpiritMoons;
import mc.sayda.creraces.engine.WorldState;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.sprite.AtlasManager;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.MoonPhase;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The spirit realm's sky: black with stars and moons, and the overworld's spirit moon. */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererMixin {

    @Shadow
    @Final
    private TextureAtlas celestialsAtlas;

    @Unique
    private SpiritMoons creraces$spiritMoons;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void creraces$buildSpiritMoons(TextureManager textureManager, AtlasManager atlasManager, CallbackInfo ci) {
        this.creraces$spiritMoons = new SpiritMoons(this.celestialsAtlas);
    }

    @Inject(method = "close", at = @At("TAIL"))
    private void creraces$closeSpiritMoons(CallbackInfo ci) {
        this.creraces$spiritMoons.close();
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void creraces$spiritRealmSky(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state,
            CallbackInfo ci) {
        if (SpiritMoons.viewerInSpiritRealm()) {
            state.skyColor = ARGB.black(255);
            state.starBrightness = 1.0F;
        }
    }

    @WrapOperation(method = "renderSunMoonAndStars", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSun(FLcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void creraces$spiritRealmSun(SkyRenderer sky, float rainBrightness, PoseStack poseStack,
            Operation<Void> original, @Local(argsOnly = true) MoonPhase moonPhase) {
        if (SpiritMoons.viewerInSpiritRealm()) {
            this.creraces$spiritMoons.drawPair(poseStack, moonPhase);
        } else {
            original.call(sky, rainBrightness, poseStack);
        }
    }

    @WrapOperation(method = "renderSunMoonAndStars", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SkyRenderer;renderMoon(Lnet/minecraft/world/level/MoonPhase;FLcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void creraces$spiritMoon(SkyRenderer sky, MoonPhase phase, float rainBrightness, PoseStack poseStack,
            Operation<Void> original) {
        if (SpiritMoons.viewerInSpiritRealm()) {
            this.creraces$spiritMoons.drawPair(poseStack, phase);
        } else if (WorldState.isSpiritMoon(Minecraft.getInstance().level)) {
            this.creraces$spiritMoons.drawSpiritMoon(poseStack, phase, rainBrightness);
        } else {
            original.call(sky, phase, rainBrightness, poseStack);
        }
    }
}
