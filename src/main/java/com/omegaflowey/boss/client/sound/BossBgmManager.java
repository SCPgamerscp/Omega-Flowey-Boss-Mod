package com.omegaflowey.boss.client.sound;

import com.omegaflowey.boss.OmegaFloweyMod;
import com.omegaflowey.boss.network.S2CBgmControlPacket;
import com.omegaflowey.boss.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = OmegaFloweyMod.MOD_ID, value = Dist.CLIENT)
public class BossBgmManager {
    private static SoundInstance currentMusic = null;
    private static S2CBgmControlPacket.Track currentTrack = S2CBgmControlPacket.Track.STOP;

    public static void playTrack(S2CBgmControlPacket.Track track) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (track == currentTrack && currentMusic != null && mc.getSoundManager().isActive(currentMusic)) {
            return;
        }
        stop();
        currentTrack = track;
        if (track == S2CBgmControlPacket.Track.STOP) return;

        SoundEvent ev = switch (track) {
            case INTRO -> ModSounds.MUSIC_INTRO.get();
            case NORMAL -> ModSounds.MUSIC_PHASE_NORMAL.get();
            case SOUL -> ModSounds.MUSIC_SOUL_MINIGAME.get();
            case FINALE -> ModSounds.MUSIC_FINALE.get();
            case GAMEOVER_MERCY -> ModSounds.MUSIC_GAMEOVER_MERCY.get();
            default -> null;
        };
        if (ev != null) {
            boolean loop = (track == S2CBgmControlPacket.Track.NORMAL
                    || track == S2CBgmControlPacket.Track.SOUL
                    || track == S2CBgmControlPacket.Track.FINALE);
            currentMusic = new SimpleSoundInstance(ev.getLocation(), SoundSource.RECORDS, 0.85f, 1.0f,
                    SoundInstance.createUnseededRandom(), loop, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
            mc.getSoundManager().play(currentMusic);
        }
    }

    public static void stop() {
        if (currentMusic != null) {
            Minecraft.getInstance().getSoundManager().stop(currentMusic);
            currentMusic = null;
        }
        currentTrack = S2CBgmControlPacket.Track.STOP;
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        stop();
    }
}
