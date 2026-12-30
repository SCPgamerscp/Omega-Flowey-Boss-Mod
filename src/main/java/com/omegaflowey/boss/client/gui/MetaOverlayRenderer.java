package com.omegaflowey.boss.client.gui;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.config.ModConfig;
import com.omegaflowey.boss.network.S2CBossOverlayPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/**
 * Renders safe in-game meta effects & spectacle HUD layers:
 * - Phase-reactive colored screen vignette & subtle retro CRT scanlines during battle
 * - Impact COLOR_FLASH (nukes, vine slams, hyper laser, ACT green burst)
 * - Full-screen pulsing SOUL_WARNING_BANNER
 * - Static TV noise, red silhouette drop, glitch crash flashes, whiteout finale, FILE 2/3 banners, subtitles, camera shake
 */
@Mod.EventBusSubscriber(modid = OmegaFloweyMod.MOD_ID, value = Dist.CLIENT)
public class MetaOverlayRenderer {
    private static int noiseTicks = 0;
    private static int silhouetteTicks = 0;
    private static int glitchTicks = 0;
    private static int whiteoutTicks = 0;
    private static int whiteoutMax = 65;
    private static int shakeTicks = 0;
    private static float shakeIntensity = 1.0f;
    private static int subtitleTicks = 0;
    private static String subtitleText = "";

    private static int colorFlashTicks = 0;
    private static int colorFlashMax = 10;
    private static int colorFlashRgb = 0xFFFFFF;
    private static float colorFlashIntensity = 0.5f;

    private static int soulWarnTicks = 0;
    private static int soulWarnRgb = 0xFFCC00;
    private static String soulWarnLabel = "";

    private static int bannerTicks = 0;
    private static String bannerLabel = "";
    private static boolean bannerIsLoad = false;

    private static final Random RNG = new Random();

    private static int parseHexRgb(String raw, int fallback) {
        if (raw == null || raw.isEmpty()) return fallback;
        String s = raw.startsWith("#") ? raw.substring(1) : raw;
        try {
            return Integer.parseInt(s, 16) & 0xFFFFFF;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    public static void trigger(S2CBossOverlayPacket.Kind kind, int durationTicks, float intensity, String text) {
        switch (kind) {
            case STATIC_NOISE -> noiseTicks = Math.max(noiseTicks, durationTicks);
            case RED_SILHOUETTE -> {
                silhouetteTicks = Math.max(silhouetteTicks, durationTicks);
                subtitleText = text;
                subtitleTicks = Math.max(subtitleTicks, durationTicks);
            }
            case GLITCH_CRASH_FLASH -> {
                glitchTicks = Math.max(glitchTicks, durationTicks);
                if (text != null && !text.isEmpty()) {
                    subtitleText = text;
                    subtitleTicks = Math.max(subtitleTicks, durationTicks);
                }
            }
            case WHITE_OUT -> {
                whiteoutTicks = durationTicks;
                whiteoutMax = Math.max(1, durationTicks);
            }
            case SHAKE -> {
                shakeTicks = Math.max(shakeTicks, durationTicks);
                shakeIntensity = Math.max(shakeIntensity * 0.5f, Math.max(0.2f, intensity));
            }
            case SUBTITLE -> {
                subtitleText = text;
                subtitleTicks = Math.max(subtitleTicks, durationTicks);
            }
            case COLOR_FLASH -> {
                colorFlashTicks = Math.max(1, durationTicks);
                colorFlashMax = Math.max(1, durationTicks);
                colorFlashIntensity = Math.max(0.1f, Math.min(1.0f, intensity));
                colorFlashRgb = parseHexRgb(text, 0xFFFFFF);
            }
            case SOUL_WARNING_BANNER -> {
                soulWarnTicks = Math.max(20, durationTicks);
                String[] parts = text != null ? text.split("\\|", 2) : new String[0];
                if (parts.length == 2) {
                    soulWarnRgb = parseHexRgb(parts[0], 0xFFCC00);
                    soulWarnLabel = parts[1];
                } else {
                    soulWarnRgb = 0xFFCC00;
                    soulWarnLabel = text == null ? "WARNING!!" : text;
                }
            }
        }
    }

    public static void showSaveLoadBanner(String label, boolean isLoad, int durationTicks) {
        bannerLabel = label;
        bannerIsLoad = isLoad;
        bannerTicks = Math.max(10, durationTicks);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (noiseTicks > 0) noiseTicks--;
        if (silhouetteTicks > 0) silhouetteTicks--;
        if (glitchTicks > 0) glitchTicks--;
        if (whiteoutTicks > 0) whiteoutTicks--;
        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) shakeIntensity = 0.0f;
        }
        if (subtitleTicks > 0) subtitleTicks--;
        if (bannerTicks > 0) bannerTicks--;
        if (colorFlashTicks > 0) colorFlashTicks--;
        if (soulWarnTicks > 0) soulWarnTicks--;
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && (mc.player.isCreative() || mc.player.isSpectator())) return;
        if (shakeTicks > 0) {
            float amt = shakeIntensity * 2.8f;
            event.setYaw(event.getYaw() + (RNG.nextFloat() - 0.5f) * amt);
            event.setPitch(event.getPitch() + (RNG.nextFloat() - 0.5f) * amt);
            event.setRoll(event.getRoll() + (RNG.nextFloat() - 0.5f) * amt * 0.85f);
        }
    }

    @SubscribeEvent
    public static void onRenderHud(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean spectatorView = mc.player.isCreative() || mc.player.isSpectator();
        GuiGraphics gg = event.getGuiGraphics();
        int w = gg.guiWidth();
        int h = gg.guiHeight();

        // Phase-reactive screen-edge vignette & subtle retro CRT scanlines during battle!
        float atmo = NightmareAtmosphereRenderer.getAtmosphereBlend();
        if (atmo > 0.02f && ModConfig.isNightmareAtmosphereEnabled()) {
            int themeRgb = NightmareAtmosphereRenderer.getThemeRgb();
            int steps = 5;
            int maxThick = Math.max(16, Math.min(w, h) / 10);
            for (int i = 0; i < steps; i++) {
                float frac = 1.0f - (i / (float) steps);
                int alpha = Math.min(115, (int) (atmo * 42.0f * frac * frac));
                int col = (alpha << 24) | themeRgb;
                int t0 = (i * maxThick) / steps;
                int t1 = ((i + 1) * maxThick) / steps;
                gg.fill(0, t0, w, t1, col);
                gg.fill(0, h - t1, w, h - t0, col);
                gg.fill(t0, t1, t1, h - t1, col);
                gg.fill(w - t1, t1, w - t0, h - t1, col);
            }
            int scanAlpha = Math.min(34, (int) (atmo * 26.0f));
            int scanCol = (scanAlpha << 24);
            for (int y = 0; y < h; y += 3) {
                gg.fill(0, y, w, y + 1, scanCol);
            }
        }

        if (!spectatorView && silhouetteTicks > 0) {
            gg.fill(0, 0, w, h, 0x994A0000);
        }

        if (!spectatorView && noiseTicks > 0) {
            for (int i = 0; i < 65; i++) {
                int rx = RNG.nextInt(Math.max(1, w));
                int ry = RNG.nextInt(Math.max(1, h));
                int rw = 16 + RNG.nextInt(108);
                int rh = 2 + RNG.nextInt(6);
                int col = RNG.nextBoolean() ? 0xAAEAEAEA : 0xAA0C0C0C;
                gg.fill(rx, ry, rx + rw, ry + rh, col);
            }
        }

        if (!spectatorView && glitchTicks > 0) {
            int bg = (glitchTicks / 2) % 2 == 0 ? 0x66FF0000 : 0x6600FF66;
            gg.fill(0, 0, w, h, bg);
            for (int i = 0; i < 16; i++) {
                int y = RNG.nextInt(Math.max(1, h));
                gg.fill(0, y, w, y + 3, 0xCCFFFFFF);
            }
        }

        if (!spectatorView && colorFlashTicks > 0) {
            float ratio = colorFlashTicks / (float) Math.max(1, colorFlashMax);
            int alpha = Math.min(200, (int) (210.0f * colorFlashIntensity * ratio));
            gg.fill(0, 0, w, h, (alpha << 24) | colorFlashRgb);
        }

        if (!spectatorView && soulWarnTicks > 0) {
            boolean pulseOn = (soulWarnTicks / 3) % 2 == 0;
            int borderCol = (pulseOn ? 0xDD000000 : 0x66000000) | soulWarnRgb;
            gg.fill(0, 0, w, 6, borderCol);
            gg.fill(0, h - 6, w, h, borderCol);
            int bx0 = w / 2 - 155;
            int bx1 = w / 2 + 155;
            int by0 = 36;
            int by1 = 68;
            gg.fill(bx0 - 3, by0 - 3, bx1 + 3, by1 + 3, borderCol);
            gg.fill(bx0, by0, bx1, by1, 0xDD08080C);
            int txtCol = pulseOn ? (0xFF000000 | soulWarnRgb) : 0xFFFFFFFF;
            gg.drawCenteredString(mc.font, "⚠ " + soulWarnLabel + " ⚠", w / 2, by0 + 12, txtCol);
        }

        if (!spectatorView && bannerTicks > 0) {
            int col = bannerIsLoad ? 0xFFFFEA55 : 0xFFFFFFFF;
            gg.fill(w / 2 - 96, h - 78, w / 2 + 96, h - 54, 0xD8000000);
            gg.drawCenteredString(mc.font, bannerLabel, w / 2, h - 70, col);
        }

        if (subtitleTicks > 0 && !subtitleText.isEmpty()) {
            gg.fill(w / 2 - 185, h - 108, w / 2 + 185, h - 84, 0xB8000000);
            gg.drawCenteredString(mc.font, subtitleText, w / 2, h - 100, 0xFFFFFFFF);
        }

        if (!spectatorView && whiteoutTicks > 0) {
            int alpha = Math.min(255, (int) (255f * whiteoutTicks / Math.max(1f, whiteoutMax)));
            gg.fill(0, 0, w, h, (alpha << 24) | 0xFFFFFF);
        }
    }
}
