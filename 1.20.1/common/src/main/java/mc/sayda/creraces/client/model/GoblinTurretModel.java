package mc.sayda.creraces.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mc.sayda.creraces.CreRaces;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.world.entity.Entity;

/**
 * The Goblin turrets, ported from Classic's ModelGoblinTurretTier1_2 and ModelGoblinTurretTier2_2
 * (Blockbench 4.8.3). The advanced one has two barrels.
 */
public class GoblinTurretModel<T extends Entity> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(CreRaces.id("goblin_turret"), "main");
    public static final ModelLayerLocation ADVANCED_LAYER_LOCATION =
            new ModelLayerLocation(CreRaces.id("goblin_turret_advanced"), "main");

    private final ModelPart head;
    private final ModelPart body;

    public GoblinTurretModel(ModelPart root) {
        this.head = root.getChild("head");
        this.body = root.getChild("body");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-2.5F, -1.375F, -1.0F, 5.0F, 2.0F, 2.0F)
                        .texOffs(0, 10).addBox(-2.0F, -2.625F, -4.0F, 4.0F, 3.0F, 8.0F)
                        .texOffs(18, 16).addBox(-1.0F, -1.625F, -10.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 15.375F, 0.0F));
        addBase(root, 24);
        return LayerDefinition.create(mesh, 48, 48);
    }

    public static LayerDefinition createAdvancedLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-5.5F, -1.375F, -1.0F, 11.0F, 2.0F, 2.0F)
                        .texOffs(0, 10).addBox(1.0F, -2.625F, -4.0F, 4.0F, 3.0F, 8.0F)
                        .texOffs(0, 10).addBox(-5.0F, -2.625F, -4.0F, 4.0F, 3.0F, 8.0F)
                        .texOffs(26, 17).addBox(-4.0F, -1.625F, -10.0F, 2.0F, 2.0F, 6.0F)
                        .texOffs(26, 17).addBox(2.0F, -1.625F, -10.0F, 2.0F, 2.0F, 6.0F),
                PartPose.offset(0.0F, 15.375F, 0.0F));
        addBase(root, 25);
        return LayerDefinition.create(mesh, 48, 48);
    }

    /** Three legs sit one texture row lower on the advanced turret. */
    private static void addBase(PartDefinition root, int legRow) {
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(16, 10).addBox(-2.8586F, -5.1272F, -2.0F, 6.0F, 2.0F, 4.0F)
                        .texOffs(0, 0).addBox(-3.8586F, -3.1272F, -4.0F, 8.0F, 2.0F, 8.0F),
                PartPose.offset(-0.1414F, 21.1272F, 0.0F));
        float eighthTurn = 0.7854F;
        body.addOrReplaceChild("leg4", leg(0, 25),
                PartPose.offsetAndRotation(-5.4444F, 0.3728F, 0.0F, 0.0F, 0.0F, eighthTurn));
        body.addOrReplaceChild("leg3", leg(30, legRow),
                PartPose.offsetAndRotation(5.0201F, 0.423F, 0.0F, 0.0F, 0.0F, -eighthTurn));
        body.addOrReplaceChild("leg2", leg(14, legRow),
                PartPose.offsetAndRotation(0.1414F, 0.6657F, -4.8787F, -eighthTurn, 0.0F, 0.0F));
        body.addOrReplaceChild("leg1", leg(22, legRow),
                PartPose.offsetAndRotation(0.1414F, 0.6657F, 4.8787F, eighthTurn, 0.0F, 0.0F));
    }

    private static CubeListBuilder leg(int u, int v) {
        return CubeListBuilder.create().texOffs(u, v).addBox(-1.0F, -3.5F, -1.0F, 2.0F, 7.0F, 2.0F);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
            float netHeadYaw, float headPitch) {
        head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        head.xRot = headPitch * ((float) Math.PI / 180F);
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
            int packedOverlay, float red, float green, float blue, float alpha) {
        head.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
        body.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
