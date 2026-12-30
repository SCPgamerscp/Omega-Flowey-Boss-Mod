package com.omegaflowey.boss.client;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.client.render.OmegaFloweyRenderer;
import com.omegaflowey.boss.client.render.SubEntityRenderers;
import com.omegaflowey.boss.client.render.WildFloweyRenderer;
import com.omegaflowey.boss.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OmegaFloweyMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.OMEGA_FLOWEY.get(), OmegaFloweyRenderer::new);
        event.registerEntityRenderer(ModEntities.WILD_FLOWEY.get(), WildFloweyRenderer::new);
        event.registerEntityRenderer(ModEntities.ACT_BUTTON.get(), SubEntityRenderers.ActButtonRenderer::new);
        event.registerEntityRenderer(ModEntities.ORBITING_SOUL.get(), SubEntityRenderers.OrbitingSoulRenderer::new);
        event.registerEntityRenderer(ModEntities.FLOWEY_NUKE.get(), SubEntityRenderers.NukeRenderer::new);
        event.registerEntityRenderer(ModEntities.CHOMPER_VINE.get(), SubEntityRenderers.ChomperRenderer::new);
        event.registerEntityRenderer(ModEntities.VINE_SPIKE.get(), SubEntityRenderers.VineSpikeRenderer::new);
        event.registerEntityRenderer(ModEntities.OMEGA_PROJECTILE.get(), SubEntityRenderers.ProjectileRenderer::new);
    }
}
