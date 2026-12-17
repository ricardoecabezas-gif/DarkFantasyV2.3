package com.darkrealm.client;

import com.darkrealm.DarkRealm;
import com.darkrealm.ModEntities;
import com.darkrealm.entity.*;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DarkRealm.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.WIZARD.get(), ctx -> new NpcRenderer<WizardEntity>(ctx, en -> Skin.WIZARD));
        e.registerEntityRenderer(ModEntities.ROYAL_KNIGHT.get(),
                ctx -> new NpcRenderer<RoyalKnightEntity>(ctx, en -> Skin.pick(Skin.ROYAL_KNIGHT, en.getSkin())));
        e.registerEntityRenderer(ModEntities.DARK_KNIGHT.get(),
                ctx -> new NpcRenderer<DarkKnightEntity>(ctx, en -> Skin.pick(Skin.DARK_KNIGHT, en.getSkin())));
        e.registerEntityRenderer(ModEntities.DARK_WIZARD.get(),
                ctx -> new NpcRenderer<DarkWizardEntity>(ctx, en -> Skin.pick(Skin.DARK_WIZARD, en.getSkin())));
        e.registerEntityRenderer(ModEntities.ROYAL_NPC.get(),
                ctx -> new NpcRenderer<RoyalNpcEntity>(ctx, en -> Skin.pick(Skin.ROYALS[en.getVariant()], en.getSkin())));
        e.registerEntityRenderer(ModEntities.DARK_SKELETON.get(),
                ctx -> new NpcRenderer<DarkSkeletonEntity>(ctx, en -> Skin.pick(Skin.DARK_SKELETON, en.getSkin())));
        e.registerEntityRenderer(ModEntities.SKELETON_MAGE.get(), ctx -> new NpcRenderer<SkeletonMageEntity>(ctx, en -> Skin.SKELETON_MAGE));
        e.registerEntityRenderer(ModEntities.FROZEN_ZOMBIE.get(),
                ctx -> new NpcRenderer<FrozenZombieEntity>(ctx, en -> Skin.FROZEN_ZOMBIE, 1.0F, true));
        e.registerEntityRenderer(ModEntities.FROST_KING.get(),
                ctx -> new NpcRenderer<FrostKingEntity>(ctx, en -> Skin.FROST_KING, 1.4F, false));
        e.registerEntityRenderer(ModEntities.SKY_DRAGON.get(), SkyDragonRenderer::new);
        e.registerEntityRenderer(ModEntities.ICE_SHARD.get(), ctx -> new ThrownItemRenderer<IceShardEntity>(ctx, 1.5F, true));
        e.registerEntityRenderer(ModEntities.DARK_BOLT.get(), NoopRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(SkyDragonModel.LAYER, SkyDragonModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent e) {
        e.registerBelowAll("blood_moon", BloodMoonClient::renderOverlay);
    }
}
