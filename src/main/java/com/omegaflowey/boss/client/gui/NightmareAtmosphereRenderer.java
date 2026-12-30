package com.omegaflowey.boss.client.gui;

import com.mojang.blaze3d.shaders.FogShape;
import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.boss.BossPhaseManager;
import com.omegaflowey.boss.boss.SoulType;
import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.entity.OmegaFloweyEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.awt.Color;
import java.util.List;

/**
 * Phase-reactive nightmare atmosphere renderer for Omega Flowey:
 * - Smoothly pulls arena fog to 28..58 blocks so distant terrain vanishes into an Undertale void
 *   while the boss, 300 glowing bullets, and overhead Frying Pans stay razor-sharp!
 * - Normal fight: pitch-black / deep crimson nightmare
 * - Soul phases: dark void glowing in the active Soul's neon color
 * - Finale: dark void pulsing with rainbow-gold shimmer + stardust particles
 */
@Mod.EventBusSubscriber(modid = OmegaFloweyMod.MOD_ID, value = Dist.CLIENT)
public class NightmareAtmosphereRenderer {
    private static float atmosphereBlend = 0.0f;
    private static BossPhaseManager.Stage activeStage = BossPhaseManager.Stage.NORMAL_CYCLE;
    private static SoulType activeSoul = SoulType.CYAN;
    private static int clientTicks = 0;

    public static float getAtmosphereBlend() {
        return atmosphereBlend;
    }

    public static BossPhaseManager.Stage getActiveStage() {
        return activeStage;
    }

    public static int getThemeRgb() {
        return switch (activeStage) {
            case SOUL_WARNING, SOUL_PHASE -> activeSoul.getRgb();
            case SAVE_OVERWRITE_LASER -> 0x66FFFF;
            case FINALE -> {
                float hue = ((clientTicks * 3) % 360) / 360.0f;
                yield Color.HSBtoRGB(hue, 0.78f, 1.0f) & 0xFFFFFF;
            }
            case PELLET_TRAP, SOUL_REVOLT -> 0xFFFFFF;
            default -> 0xDD1428;
        };
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        clientTicks++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !ModConfig.isNightmareAtmosphereEnabled()) {
            atmosphereBlend = Math.max(0.0f, atmosphereBlend - 0.08f);
            return;
        }

        AABB search = mc.player.getBoundingBox().inflate(96.0);
        List<OmegaFloweyEntity> bosses = mc.level.getEntitiesOfClass(OmegaFloweyEntity.class, search,
                b -> b.isAlive() && !b.isRemoved());
        if (!bosses.isEmpty()) {
            OmegaFloweyEntity boss = bosses.get(0);
            activeStage = boss.getSyncedStage();
            activeSoul = boss.getSyncedSoul();
            atmosphereBlend = Math.min(1.0f, atmosphereBlend + 0.06f);

            // Subtle ambient arena particles matching the active phase!
            if (clientTicks % 2 == 0) {
                double ang = mc.level.random.nextDouble() * Math.PI * 2;
                double rad = 6.0 + mc.level.random.nextDouble() * 18.0;
                double px = mc.player.getX() + Math.cos(ang) * rad;
                double py = mc.player.getY() + 0.5 + mc.level.random.nextDouble() * 11.0;
                double pz = mc.player.getZ() + Math.sin(ang) * rad;
                if (activeStage == BossPhaseManager.Stage.FINALE) {
                    mc.level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0, 0.08, 0);
                } else if (activeStage == BossPhaseManager.Stage.SOUL_PHASE || activeStage == BossPhaseManager.Stage.SOUL_WARNING) {
                    mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0, 0.05, 0);
                } else {
                    mc.level.addParticle(ParticleTypes.CRIMSON_SPORE, px, py, pz, 0, 0.04, 0);
                }
            }
        } else {
            atmosphereBlend = Math.max(0.0f, atmosphereBlend - 0.06f);
        }
    }

    @SubscribeEvent
    public static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (atmosphereBlend <= 0.005f || !ModConfig.isNightmareAtmosphereEnabled()) return;

        float tr, tg, tb;
        float pulse = (float) (0.5 + 0.5 * Math.sin(clientTicks * 0.14));
        switch (activeStage) {
            case SOUL_WARNING, SOUL_PHASE -> {
                int rgb = activeSoul.getRgb();
                float sr = ((rgb >> 16) & 0xFF) / 255.0f;
                float sg = ((rgb >> 8) & 0xFF) / 255.0f;
                float sb = (rgb & 0xFF) / 255.0f;
                float scale = 0.22f + pulse * 0.09f;
                tr = sr * scale;
                tg = sg * scale;
                tb = sb * scale;
            }
            case SAVE_OVERWRITE_LASER -> {
                tr = 0.06f + pulse * 0.10f;
                tg = 0.14f + pulse * 0.14f;
                tb = 0.20f + pulse * 0.16f;
            }
            case FINALE -> {
                int rgb = getThemeRgb();
                float sr = ((rgb >> 16) & 0xFF) / 255.0f;
                float sg = ((rgb >> 8) & 0xFF) / 255.0f;
                float sb = (rgb & 0xFF) / 255.0f;
                float scale = 0.16f + pulse * 0.10f;
                tr = sr * scale;
                tg = sg * scale;
                tb = sb * scale;
            }
            case PELLET_TRAP, SOUL_REVOLT -> {
                tr = 0.03f;
                tg = 0.03f;
                tb = 0.03f;
            }
            default -> {
                // Pitch-black to deep crimson nightmare void
                tr = 0.065f + pulse * 0.045f;
                tg = 0.006f;
                tb = 0.012f;
            }
        }

        float b = atmosphereBlend;
        event.setRed(event.getRed() * (1.0f - b) + tr * b);
        event.setGreen(event.getGreen() * (1.0f - b) + tg * b);
        event.setBlue(event.getBlue() * (1.0f - b) + tb * b);
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        if (atmosphereBlend <= 0.005f || !ModConfig.isNightmareAtmosphereEnabled()) return;

        // Medium-far arena fog (28..58 blocks): distant world fades into nightmare void while boss & bullets pop!
        float targetNear = 28.0f;
        float targetFar = 58.0f;
        float curNear = event.getNearPlaneDistance();
        float curFar = event.getFarPlaneDistance();
        float b = atmosphereBlend;

        event.setNearPlaneDistance(Math.min(curNear, curNear * (1.0f - b) + targetNear * b));
        event.setFarPlaneDistance(Math.min(curFar, curFar * (1.0f - b) + targetFar * b));
        event.setFogShape(FogShape.SPHERE);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        atmosphereBlend = 0.0f;
    }
}
