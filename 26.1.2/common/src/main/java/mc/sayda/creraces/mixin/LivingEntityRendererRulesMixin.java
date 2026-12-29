package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import mc.sayda.creraces.client.render.PlayerRenderStates;
import mc.sayda.creraces.race.RacePassives;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.ArrowLayer;
import net.minecraft.client.renderer.entity.layers.BeeStingerLayer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.entity.layers.Deadmau5EarsLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.ParrotOnShoulderLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.layers.SpinAttackEffectLayer;
import net.minecraft.client.renderer.entity.layers.WingsLayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** creraces:shaking and creraces:hidden_render_layers. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererRulesMixin {

    @ModifyReturnValue(method = "isShaking(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)Z",
            at = @At("RETURN"))
    private boolean creraces$shaking(boolean shaking, LivingEntityRenderState state) {
        if (shaking) {
            return true;
        }
        Player player = PlayerRenderStates.playerOf(state);
        return player != null && RacePassives.of(player).shaking();
    }

    @WrapWithCondition(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"))
    private boolean creraces$drawLayer(RenderLayer<?, ?> layer, PoseStack poseStack, SubmitNodeCollector collector,
            int light, EntityRenderState state, float yRot, float xRot) {
        Player player = PlayerRenderStates.playerOf(state);
        if (player == null) {
            return true;
        }
        List<String> hidden = RacePassives.of(player).hiddenRenderLayers();
        return hidden.isEmpty() || !hidden.contains(creraces$layerName(layer));
    }

    /** The layer's name in race files. */
    @Unique
    private static String creraces$layerName(RenderLayer<?, ?> layer) {
        if (layer instanceof HumanoidArmorLayer) {
            return "armor";
        } else if (layer instanceof WingsLayer) {
            return "elytra";
        } else if (layer instanceof ItemInHandLayer) {
            return "held_item";
        } else if (layer instanceof CapeLayer) {
            return "cape";
        } else if (layer instanceof CustomHeadLayer) {
            return "head";
        } else if (layer instanceof ArrowLayer) {
            return "stuck_arrows";
        } else if (layer instanceof BeeStingerLayer) {
            return "stuck_stingers";
        } else if (layer instanceof ParrotOnShoulderLayer) {
            return "shoulder_parrot";
        } else if (layer instanceof SpinAttackEffectLayer) {
            return "trident_riptide";
        } else if (layer instanceof Deadmau5EarsLayer) {
            return "deadmau5";
        }
        return "";
    }
}
