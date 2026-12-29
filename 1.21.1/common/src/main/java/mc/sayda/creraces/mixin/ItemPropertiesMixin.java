package mc.sayda.creraces.mixin;

import mc.sayda.creraces.item.SpellGlyphItem;
import mc.sayda.creraces.registry.ModItems;
import mc.sayda.creraces.spellcraft.ComponentKind;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds a model property to the spell glyph for each area and function, e.g.
 * "creraces:function/effect", to give them their own textures.
 */
@Mixin(ItemProperties.class)
public abstract class ItemPropertiesMixin {

    @Inject(method = "getProperty", at = @At("HEAD"), cancellable = true)
    private static void creraces$glyphComponent(ItemStack stack, ResourceLocation id,
                                                CallbackInfoReturnable<ItemPropertyFunction> cir) {
        if (!stack.is(ModItems.SPELL_GLYPH.get())) {
            return;
        }
        String path = id.getPath();
        int slash = path.indexOf('/');
        ComponentKind kind = slash < 0 ? null : ComponentKind.byId(path.substring(0, slash));
        if (kind != null) {
            ResourceLocation component = ResourceLocation.fromNamespaceAndPath(id.getNamespace(),
                    path.substring(slash + 1));
            cir.setReturnValue((glyph, level, entity, seed) -> SpellGlyphItem.holds(glyph, kind, component) ? 1 : 0);
        }
    }
}
