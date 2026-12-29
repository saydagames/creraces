package mc.sayda.creraces.mixin;

import mc.sayda.creraces.client.AbilityIconRenderer;
import mc.sayda.creraces.item.QuestScrollItem;
import mc.sayda.creraces.item.ScrollItem;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin {

    @Inject(method = "itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V", at = @At("TAIL"))
    private void creraces$renderScrollLevelOverlay(Font font, ItemStack stack, int x, int y, String text,
            CallbackInfo ci) {
        if (stack.getItem() instanceof ScrollItem) {
            int level = ScrollItem.getLevel(stack);
            if (level > 0) {
                AbilityIconRenderer.renderLevel((GuiGraphicsExtractor) (Object) this, level, x, y, 16);
            }
        } else if (stack.getItem() instanceof QuestScrollItem) {
            int tier = QuestScrollItem.getTier(stack);
            if (tier > 0) {
                AbilityIconRenderer.renderLevel((GuiGraphicsExtractor) (Object) this, tier, x, y, 16);
            }
        }
    }
}
