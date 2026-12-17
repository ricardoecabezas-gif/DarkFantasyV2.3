package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Luna de sangre (cliente): cielo teñido de rojo con resplandor en el horizonte, luna enorme con halo pulsante,
 * niebla carmesí más cercana, esporas rojas y ceniza cayendo, y una viñeta roja en pantalla.
 */
@Mod.EventBusSubscriber(modid = DarkRealm.MODID, value = Dist.CLIENT)
public class BloodMoonClient {
    private static final ResourceLocation MOON = new ResourceLocation(DarkRealm.MODID, "textures/environment/blood_moon.png");
    private static final ResourceLocation HALO = new ResourceLocation(DarkRealm.MODID, "textures/environment/blood_moon_halo.png");
    private static final ResourceLocation VIGNETTE = new ResourceLocation(DarkRealm.MODID, "textures/gui/blood_vignette.png");
    private static final RandomSource RANDOM = RandomSource.create();

    private static boolean active = false;
    private static float intensity = 0F;

    public static void setActive(boolean a) {
        active = a;
    }

    /** Intensidad sólo durante la noche (para que no tiña el día). */
    private static float nightFactor(ClientLevel level, float partialTick) {
        float t = level.getTimeOfDay(partialTick);
        // 0.25 = atardecer, 0.5 = medianoche, 0.75 = amanecer
        float d = Math.abs(t - 0.5F);
        return Mth.clamp((0.27F - d) / 0.06F, 0F, 1F);
    }

    private static float effective(float partialTick) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || level.dimension() != Level.OVERWORLD) return 0F;
        return intensity * nightFactor(level, partialTick);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            intensity = 0F;
            active = false;
            return;
        }
        intensity = Mth.clamp(intensity + (active ? 0.005F : -0.005F), 0F, 1F);
        float k = effective(1F);
        LocalPlayer p = mc.player;
        if (k > 0.25F && p != null && !mc.isPaused()) {
            int n = k > 0.7F ? 3 : 1;
            for (int i = 0; i < n; i++) {
                double x = p.getX() + (RANDOM.nextDouble() - 0.5D) * 32D;
                double y = p.getY() + 4D + RANDOM.nextDouble() * 10D;
                double z = p.getZ() + (RANDOM.nextDouble() - 0.5D) * 32D;
                mc.level.addParticle(ParticleTypes.CRIMSON_SPORE, x, y, z, 0D, -0.02D, 0D);
                if (RANDOM.nextInt(4) == 0) mc.level.addParticle(ParticleTypes.ASH, x, y, z, 0D, -0.03D, 0D);
            }
        }
    }

    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) return;
        ClientLevel level = Minecraft.getInstance().level;
        float pt = e.getPartialTick();
        float k = effective(pt);
        if (level == null || k <= 0.01F) return;

        PoseStack ps = e.getPoseStack();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();

        // 1) Cúpula roja: resplandor en el horizonte y cielo oscuro teñido
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        Matrix4f m = ps.last().pose();
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int seg = 24;
        float R = 100F;
        for (int i = 0; i < seg; i++) {
            float a0 = (float) (Math.PI * 2 * i / seg), a1 = (float) (Math.PI * 2 * (i + 1) / seg);
            float x0 = Mth.cos(a0) * R, z0 = Mth.sin(a0) * R, x1 = Mth.cos(a1) * R, z1 = Mth.sin(a1) * R;
            // banda baja (bajo el horizonte) muy roja
            b.vertex(m, x0, -40F, z0).color(0.45F, 0.02F, 0.02F, 0.75F * k).endVertex();
            b.vertex(m, x1, -40F, z1).color(0.45F, 0.02F, 0.02F, 0.75F * k).endVertex();
            b.vertex(m, x1, 4F, z1).color(0.85F, 0.10F, 0.05F, 0.65F * k).endVertex();
            b.vertex(m, x0, 4F, z0).color(0.85F, 0.10F, 0.05F, 0.65F * k).endVertex();
            // resplandor que se desvanece hacia arriba
            b.vertex(m, x0, 4F, z0).color(0.85F, 0.10F, 0.05F, 0.65F * k).endVertex();
            b.vertex(m, x1, 4F, z1).color(0.85F, 0.10F, 0.05F, 0.65F * k).endVertex();
            b.vertex(m, x1 * 0.7F, 55F, z1 * 0.7F).color(0.35F, 0.01F, 0.03F, 0.30F * k).endVertex();
            b.vertex(m, x0 * 0.7F, 55F, z0 * 0.7F).color(0.35F, 0.01F, 0.03F, 0.30F * k).endVertex();
            // techo
            b.vertex(m, x0 * 0.7F, 55F, z0 * 0.7F).color(0.35F, 0.01F, 0.03F, 0.30F * k).endVertex();
            b.vertex(m, x1 * 0.7F, 55F, z1 * 0.7F).color(0.35F, 0.01F, 0.03F, 0.30F * k).endVertex();
            b.vertex(m, 0F, 100F, 0F).color(0.20F, 0.00F, 0.02F, 0.30F * k).endVertex();
            b.vertex(m, 0F, 100F, 0F).color(0.20F, 0.00F, 0.02F, 0.30F * k).endVertex();
        }
        BufferUploader.drawWithShader(b.end());

        // 2) Luna con halo
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-90.0F));
        ps.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(pt) * 360.0F));
        m = ps.last().pose();
        float time = (level.getGameTime() + pt) * 0.05F;
        float pulse = 0.85F + 0.15F * Mth.sin(time);

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderTexture(0, HALO);
        quad(m, 95F * pulse, 1F, 0.12F, 0.08F, 0.75F * k);
        quad(m, 55F, 1F, 0.25F, 0.15F, 0.55F * k * pulse);

        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderTexture(0, MOON);
        quad(m, 34F, 1F, 1F, 1F, k);
        ps.popPose();

        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private static void quad(Matrix4f m, float size, float r, float g, float bl, float a) {
        RenderSystem.setShaderColor(r, g, bl, a);
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, -size, -100.0F, size).uv(1F, 1F).endVertex();
        b.vertex(m, size, -100.0F, size).uv(0F, 1F).endVertex();
        b.vertex(m, size, -100.0F, -size).uv(0F, 0F).endVertex();
        b.vertex(m, -size, -100.0F, -size).uv(1F, 0F).endVertex();
        BufferUploader.drawWithShader(b.end());
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor e) {
        float k = effective((float) e.getPartialTick());
        if (k <= 0.01F) return;
        float f = k * 0.8F;
        e.setRed(Mth.lerp(f, e.getRed(), 0.34F));
        e.setGreen(Mth.lerp(f, e.getGreen(), 0.02F));
        e.setBlue(Mth.lerp(f, e.getBlue(), 0.03F));
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog e) {
        float k = effective((float) e.getPartialTick());
        if (k <= 0.02F || e.getMode() != FogRenderer.FogMode.FOG_TERRAIN || e.getType() != FogType.NONE) return;
        float h = k * 0.5F;
        float far = e.getFarPlaneDistance();
        e.setFarPlaneDistance(Mth.lerp(h, far, Math.min(far, 80F)));
        e.setNearPlaneDistance(Mth.lerp(h, e.getNearPlaneDistance(), 0F));
        e.setCanceled(true);
    }

    /** Viñeta roja + leve tinte rojo sobre el mundo (iluminación de luna de sangre). */
    public static void renderOverlay(ForgeGui gui, GuiGraphics g, float partialTick, int width, int height) {
        float k = effective(partialTick);
        if (k <= 0.01F) return;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        int tint = ((int) (k * 34F) << 24) | (110 << 16) | (4 << 8) | 6;
        g.fill(0, 0, width, height, tint);
        g.setColor(1F, 1F, 1F, k * 0.9F);
        g.blit(VIGNETTE, 0, 0, 0F, 0F, width, height, width, height);
        g.setColor(1F, 1F, 1F, 1F);
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }
}
