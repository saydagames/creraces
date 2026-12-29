package mc.sayda.creraces.client.render;

import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import mc.sayda.creraces.mixin.BoatRendererAccessor;
import net.minecraft.client.model.ListModel;
import net.minecraft.client.renderer.entity.BoatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.vehicle.Boat;

/** A boat with one texture. Mod boats always have the oak type, so only that entry is replaced. */
public abstract class SingleTextureBoatRenderer extends BoatRenderer {
    private final ResourceLocation activeTexture;

    protected SingleTextureBoatRenderer(EntityRendererProvider.Context context, boolean hasChest,
            ResourceLocation texture, ResourceLocation chestTexture) {
        super(context, hasChest);
        this.activeTexture = hasChest ? chestTexture : texture;
        ImmutableMap.Builder<Boat.Type, Pair<ResourceLocation, ListModel<Boat>>> builder = ImmutableMap.builder();
        var accessor = (BoatRendererAccessor) this;
        accessor.creraces$getBoatResources().forEach((type, pair) -> {
            if (type == Boat.Type.OAK) {
                builder.put(type, Pair.of(activeTexture, pair.getSecond()));
            } else {
                builder.put(type, pair);
            }
        });
        accessor.creraces$setBoatResources(builder.build());
    }

    @Override
    public ResourceLocation getTextureLocation(Boat entity) {
        return activeTexture;
    }
}
