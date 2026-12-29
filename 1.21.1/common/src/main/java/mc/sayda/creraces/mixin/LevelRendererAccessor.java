package mc.sayda.creraces.mixin;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.server.level.BlockDestructionProgress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.SortedSet;

/** For drawing cracks on the whole large block, and checking mini blocks against the view. */
@Mixin(LevelRenderer.class)
public interface LevelRendererAccessor {
    @Accessor("destructionProgress")
    Long2ObjectMap<SortedSet<BlockDestructionProgress>> creraces$destructionProgress();

    @Accessor("cullingFrustum")
    Frustum creraces$cullingFrustum();
}
