package com.omegaflowey.boss.registry;

import com.omegaflowey.boss.OmegaFloweyMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, OmegaFloweyMod.MOD_ID);

    // Replaceable placeholder BGM tracks
    public static final RegistryObject<SoundEvent> MUSIC_INTRO = reg("music.intro");
    public static final RegistryObject<SoundEvent> MUSIC_PHASE_NORMAL = reg("music.phase_normal");
    public static final RegistryObject<SoundEvent> MUSIC_SOUL_MINIGAME = reg("music.soul_minigame");
    public static final RegistryObject<SoundEvent> MUSIC_FINALE = reg("music.finale");
    public static final RegistryObject<SoundEvent> MUSIC_GAMEOVER_MERCY = reg("music.gameover_mercy");

    // SFX
    public static final RegistryObject<SoundEvent> LAUGH = reg("sfx.laugh");
    public static final RegistryObject<SoundEvent> STATIC_NOISE = reg("sfx.static_noise");
    public static final RegistryObject<SoundEvent> SAVE_SOUND = reg("sfx.save_sound");
    public static final RegistryObject<SoundEvent> LOAD_SOUND = reg("sfx.load_sound");
    public static final RegistryObject<SoundEvent> TEXT_BEEP = reg("sfx.text_beep");
    public static final RegistryObject<SoundEvent> WARNING_ALARM = reg("sfx.warning_alarm");
    public static final RegistryObject<SoundEvent> FLAMETHROWER = reg("sfx.flamethrower");
    public static final RegistryObject<SoundEvent> SHURIKEN = reg("sfx.shuriken");
    public static final RegistryObject<SoundEvent> PELLET = reg("sfx.pellet");
    public static final RegistryObject<SoundEvent> NUKE_DROP = reg("sfx.nuke_drop");
    public static final RegistryObject<SoundEvent> NUKE_EXPLODE = reg("sfx.nuke_explode");
    public static final RegistryObject<SoundEvent> VINE_THRUST = reg("sfx.vine_thrust");
    public static final RegistryObject<SoundEvent> FLYTRAP_INHALE = reg("sfx.flytrap_inhale");
    public static final RegistryObject<SoundEvent> FINGER_GUN = reg("sfx.finger_gun");
    public static final RegistryObject<SoundEvent> HYPER_LASER = reg("sfx.hyper_laser");
    public static final RegistryObject<SoundEvent> SOUL_KNIFE = reg("sfx.soul_knife");
    public static final RegistryObject<SoundEvent> SOUL_GLOVE = reg("sfx.soul_glove");
    public static final RegistryObject<SoundEvent> SOUL_SHOE = reg("sfx.soul_shoe");
    public static final RegistryObject<SoundEvent> SOUL_NOTE = reg("sfx.soul_note");
    public static final RegistryObject<SoundEvent> SOUL_PAN = reg("sfx.soul_pan");
    public static final RegistryObject<SoundEvent> SOUL_REVOLVER = reg("sfx.soul_revolver");
    public static final RegistryObject<SoundEvent> ACT_HELP = reg("sfx.act_help");
    public static final RegistryObject<SoundEvent> HEAL_CHIME = reg("sfx.heal_chime");
    public static final RegistryObject<SoundEvent> FIGHT_SLASH = reg("sfx.fight_slash");
    public static final RegistryObject<SoundEvent> SOUL_REVOLT = reg("sfx.soul_revolt");

    private static RegistryObject<SoundEvent> reg(String name) {
        return SOUND_EVENTS.register(name, () ->
                SoundEvent.createVariableRangeEvent(new ResourceLocation(OmegaFloweyMod.MOD_ID, name)));
    }
}
