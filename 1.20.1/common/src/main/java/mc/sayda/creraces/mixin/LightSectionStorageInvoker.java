package mc.sayda.creraces.mixin;

import net.minecraft.world.level.lighting.LayerLightSectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LayerLightSectionStorage.class)
public interface LightSectionStorageInvoker {
    @Invoker("lightOnInSection")
    boolean creraces$lightOnInSection(long section);
}
