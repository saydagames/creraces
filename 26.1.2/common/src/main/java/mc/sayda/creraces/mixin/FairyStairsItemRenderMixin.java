package mc.sayda.creraces.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import mc.sayda.creraces.client.render.FairyStairsModels;
import mc.sayda.creraces.item.FairyStairsItem;
import mc.sayda.creraces.registry.ModItems;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Draws fairy stairs items with their planks. Replaces the texture when the item's model is
 * prepared, which works everywhere.
 */
@Mixin(CuboidItemModelWrapper.class)
public class FairyStairsItemRenderMixin {
    // Items with the same model are cached, so the planks have to be part of the key
    @Inject(method = "update", at = @At("HEAD"))
    private void creraces$planksTellApart(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver,
            ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed,
            CallbackInfo ci) {
        if (item.is(ModItems.FAIRY_STAIRS.get())) {
            output.appendModelIdentityElement(FairyStairsItem.materialOf(item));
        }
    }

    @WrapOperation(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/model/geometry/QuadCollection;getAll()Ljava/util/List;"))
    private List<BakedQuad> creraces$fairyStairsWood(QuadCollection quads, Operation<List<BakedQuad>> original,
            @Local(argsOnly = true) ItemStack item) {
        List<BakedQuad> all = original.call(quads);
        return item.is(ModItems.FAIRY_STAIRS.get())
                ? FairyStairsModels.retextured(all, FairyStairsItem.materialOf(item)) : all;
    }
}
