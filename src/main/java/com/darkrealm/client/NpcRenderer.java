package com.darkrealm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;

/** Renderer humanoide (skins 64x64 de jugador) que soporta brazos normales y finos según la skin. */
public class NpcRenderer<T extends Mob> extends HumanoidMobRenderer<T, NpcModel<T>> {
    private final Function<T, Skin> skinFn;
    private final NpcModel<T> wideModel;
    private final NpcModel<T> slimModel;
    private final float scale;

    public NpcRenderer(EntityRendererProvider.Context ctx, Function<T, Skin> skinFn) {
        this(ctx, skinFn, 1.0F, false);
    }

    public NpcRenderer(EntityRendererProvider.Context ctx, Function<T, Skin> skinFn, float scale, boolean zombieArms) {
        super(ctx, new NpcModel<>(ctx.bakeLayer(ModelLayers.PLAYER), false, zombieArms), 0.5F * scale);
        this.skinFn = skinFn;
        this.scale = scale;
        this.wideModel = this.model;
        this.slimModel = new NpcModel<>(ctx.bakeLayer(ModelLayers.PLAYER_SLIM), true, zombieArms);
        this.addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()));
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int light) {
        this.model = this.skinFn.apply(entity).slim() ? this.slimModel : this.wideModel;
        super.render(entity, yaw, partialTicks, poseStack, buffer, light);
    }

    @Override
    protected void scale(T entity, PoseStack poseStack, float partialTicks) {
        if (this.scale != 1.0F) poseStack.scale(this.scale, this.scale, this.scale);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return this.skinFn.apply(entity).texture();
    }
}
