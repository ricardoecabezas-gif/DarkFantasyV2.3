package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.darkrealm.entity.SkyDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Dibuja el dragón carmesí enorme en el cielo, con ojos brillantes. */
public class SkyDragonRenderer extends EntityRenderer<SkyDragonEntity> {
    private static final ResourceLocation TEX = new ResourceLocation(DarkRealm.MODID, "textures/entity/sky_dragon.png");
    private static final ResourceLocation EYES = new ResourceLocation(DarkRealm.MODID, "textures/entity/sky_dragon_eyes.png");
    private static final float SCALE = 3.2F;
    private final SkyDragonModel model;

    public SkyDragonRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new SkyDragonModel(ctx.bakeLayer(SkyDragonModel.LAYER));
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(SkyDragonEntity entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float yaw = Mth.rotLerp(partialTicks, entity.yRotO, entity.getYRot());
        poseStack.translate(0.0D, 1.5D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        poseStack.scale(-SCALE, -SCALE, SCALE);
        float age = entity.tickCount + partialTicks;
        this.model.setupAnim(entity, 0.0F, 0.0F, age, 0.0F, 0.0F);
        this.model.renderToBuffer(poseStack, buffer.getBuffer(this.model.renderType(TEX)), packedLight,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.eyes(EYES)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

    @Override
    public boolean shouldRender(SkyDragonEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(SkyDragonEntity entity) {
        return TEX;
    }
}
