package mc.sayda.creraces.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** An entity's render state, drawn in place of another entity. Used for clones and bodies. */
record OwnerDraw<S extends EntityRenderState>(EntityRenderer<?, S> renderer, S state) {

    /** Extracts {@code entity} with the light and outline of {@code standIn}. */
    static <E extends Entity, S extends EntityRenderState> OwnerDraw<S> extract(EntityRenderer<? super E, S> renderer,
            E entity, float partialTick, EntityRenderState standIn) {
        S state = renderer.createRenderState(entity, partialTick);
        state.lightCoords = standIn.lightCoords;
        state.outlineColor = standIn.outlineColor;
        return new OwnerDraw<>(renderer, state);
    }

    Vec3 renderOffset() {
        return renderer.getRenderOffset(state);
    }

    void submit(PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        renderer.submit(state, poseStack, collector, camera);
    }
}
