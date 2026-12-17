package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.darkrealm.entity.SkyDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** Modelo del dragón carmesí (alas de dos segmentos, cuello, mandíbula y cola articulada). */
public class SkyDragonModel extends EntityModel<SkyDragonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(DarkRealm.id("sky_dragon"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart jaw;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    private final ModelPart leftWing;
    private final ModelPart leftWingTip;
    private final ModelPart rightWing;
    private final ModelPart rightWingTip;

    public SkyDragonModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("body");
        this.neck = this.body.getChild("neck");
        this.jaw = this.neck.getChild("head").getChild("jaw");
        this.tail1 = this.body.getChild("tail1");
        this.tail2 = this.tail1.getChild("tail2");
        this.tail3 = this.tail2.getChild("tail3");
        this.leftWing = this.body.getChild("left_wing");
        this.leftWingTip = this.leftWing.getChild("left_wing_tip");
        this.rightWing = this.body.getChild("right_wing");
        this.rightWingTip = this.rightWing.getChild("right_wing_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -6.0F, -14.0F, 14.0F, 12.0F, 28.0F), PartPose.ZERO);
        for (int i = 0; i < 4; i++) {
            body.addOrReplaceChild("spike" + i,
                    CubeListBuilder.create().texOffs(48, 80).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                    PartPose.offset(0.0F, -6.0F, -10.0F + i * 6.0F));
        }
        PartDefinition neck = body.addOrReplaceChild("neck",
                CubeListBuilder.create().texOffs(88, 0).addBox(-4.0F, -4.0F, -14.0F, 8.0F, 8.0F, 14.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, -13.0F, -0.25F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(136, 0).addBox(-5.0F, -5.0F, -12.0F, 10.0F, 9.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -13.0F, 0.25F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw",
                CubeListBuilder.create().texOffs(184, 0).addBox(-4.0F, 0.0F, -11.0F, 8.0F, 3.0F, 11.0F),
                PartPose.offset(0.0F, 4.0F, 0.0F));
        head.addOrReplaceChild("left_horn",
                CubeListBuilder.create().texOffs(224, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(3.0F, -5.0F, -2.0F, 0.5F, 0.2F, 0.0F));
        head.addOrReplaceChild("right_horn",
                CubeListBuilder.create().texOffs(224, 8).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(-3.0F, -5.0F, -2.0F, 0.5F, -0.2F, 0.0F));
        PartDefinition t1 = body.addOrReplaceChild("tail1",
                CubeListBuilder.create().texOffs(88, 24).addBox(-4.0F, -4.0F, 0.0F, 8.0F, 8.0F, 14.0F),
                PartPose.offset(0.0F, -1.0F, 13.0F));
        PartDefinition t2 = t1.addOrReplaceChild("tail2",
                CubeListBuilder.create().texOffs(136, 24).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 14.0F),
                PartPose.offset(0.0F, 0.0F, 13.0F));
        PartDefinition t3 = t2.addOrReplaceChild("tail3",
                CubeListBuilder.create().texOffs(180, 24).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 16.0F),
                PartPose.offset(0.0F, 0.0F, 13.0F));
        t3.addOrReplaceChild("tail_fin",
                CubeListBuilder.create().texOffs(224, 24).addBox(0.0F, -6.0F, 4.0F, 0.0F, 6.0F, 12.0F), PartPose.ZERO);
        PartDefinition lw = body.addOrReplaceChild("left_wing",
                CubeListBuilder.create().texOffs(0, 44).addBox(0.0F, -1.5F, -1.5F, 26.0F, 3.0F, 3.0F)
                        .texOffs(0, 52).addBox(0.0F, 0.0F, 0.0F, 26.0F, 0.0F, 22.0F),
                PartPose.offset(7.0F, -4.0F, -6.0F));
        lw.addOrReplaceChild("left_wing_tip",
                CubeListBuilder.create().texOffs(100, 52).addBox(0.0F, -1.0F, -1.0F, 24.0F, 2.0F, 2.0F)
                        .texOffs(100, 58).addBox(0.0F, 0.0F, 0.0F, 24.0F, 0.0F, 20.0F),
                PartPose.offset(26.0F, 0.0F, 0.0F));
        PartDefinition rw = body.addOrReplaceChild("right_wing",
                CubeListBuilder.create().mirror().texOffs(0, 44).addBox(-26.0F, -1.5F, -1.5F, 26.0F, 3.0F, 3.0F)
                        .texOffs(0, 52).addBox(-26.0F, 0.0F, 0.0F, 26.0F, 0.0F, 22.0F),
                PartPose.offset(-7.0F, -4.0F, -6.0F));
        rw.addOrReplaceChild("right_wing_tip",
                CubeListBuilder.create().mirror().texOffs(100, 52).addBox(-24.0F, -1.0F, -1.0F, 24.0F, 2.0F, 2.0F)
                        .texOffs(100, 58).addBox(-24.0F, 0.0F, 0.0F, 24.0F, 0.0F, 20.0F),
                PartPose.offset(-26.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("front_left_leg",
                CubeListBuilder.create().texOffs(0, 80).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(5.0F, 5.0F, -9.0F, 1.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("front_right_leg",
                CubeListBuilder.create().mirror().texOffs(0, 80).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(-5.0F, 5.0F, -9.0F, 1.1F, 0.0F, 0.0F));
        body.addOrReplaceChild("hind_left_leg",
                CubeListBuilder.create().texOffs(20, 80).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 10.0F, 5.0F),
                PartPose.offsetAndRotation(5.0F, 5.0F, 9.0F, 1.2F, 0.0F, 0.0F));
        body.addOrReplaceChild("hind_right_leg",
                CubeListBuilder.create().mirror().texOffs(20, 80).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 10.0F, 5.0F),
                PartPose.offsetAndRotation(-5.0F, 5.0F, 9.0F, 1.2F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public void setupAnim(SkyDragonEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        float f = ageInTicks * 0.16F;
        float flap = Mth.sin(f);
        this.leftWing.zRot = flap * 0.65F - 0.05F;
        this.leftWingTip.zRot = Mth.sin(f - 0.9F) * 0.55F;
        this.rightWing.zRot = -this.leftWing.zRot;
        this.rightWingTip.zRot = -this.leftWingTip.zRot;
        this.body.y = -flap * 1.5F;
        this.tail1.yRot = Mth.sin(f * 0.5F) * 0.12F;
        this.tail2.yRot = Mth.sin(f * 0.5F - 0.8F) * 0.16F;
        this.tail3.yRot = Mth.sin(f * 0.5F - 1.6F) * 0.2F;
        this.tail1.xRot = 0.08F + Mth.sin(f) * 0.04F;
        this.neck.xRot = -0.25F + Mth.sin(f * 0.5F) * 0.05F;
        this.jaw.xRot = entity.isRoaring() ? 0.55F + Mth.sin(ageInTicks * 0.8F) * 0.08F : 0.05F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay,
                               float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
