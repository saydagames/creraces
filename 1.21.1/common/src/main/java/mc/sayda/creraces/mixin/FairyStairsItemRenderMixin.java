package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.client.render.FairyStairsRenderer;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Draws fairy stairs items with their planks. Replaces the model just before it's drawn, which works everywhere. */
@Mixin(ItemRenderer.class)
public class FairyStairsItemRenderMixin {
    @WrapOperation(method = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;"
            + "ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II"
            + "Lnet/minecraft/client/resources/model/BakedModel;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemRenderer;renderModelLists("
                    + "Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/world/item/ItemStack;II"
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V"))
    private void creraces$fairyStairsWood(ItemRenderer renderer, BakedModel model, ItemStack stack, int light,
            int overlay, PoseStack poseStack, VertexConsumer consumer, Operation<Void> original) {
        if (stack.is(ModItems.FAIRY_STAIRS.get())) {
            model = FairyStairsRenderer.itemModel(model, FairyStairsItem.materialOf(stack));
        }
        original.call(renderer, model, stack, light, overlay, poseStack, consumer);
    }
}
