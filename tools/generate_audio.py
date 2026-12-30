#!/usr/bin/env python3
"""Generate original placeholder BGM (5 tracks) and SFX (22 effects) as Ogg Vorbis + sounds.json."""

import array
import json
import math
import random
import subprocess
import tempfile
import wave
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOUNDS_DIR = ROOT / "src/main/resources/assets/omega_flowey_boss/sounds"
SOUNDS_JSON = ROOT / "src/main/resources/assets/omega_flowey_boss/sounds.json"
SR = 44100


def write_ogg(samples, out_path: Path):
    out_path.parent.mkdir(parents=True, exist_ok=True)
    # Peak normalize gently
    peak = max((abs(s) for s in samples), default=1.0)
    scale = 0.85 / max(0.05, peak)
    pcm = array.array("h", (max(-32767, min(32767, int(s * scale * 32767))) for s in samples))
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tf:
        wav_path = Path(tf.name)
    try:
        with wave.open(str(wav_path), "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(SR)
            wf.writeframes(pcm.tobytes())
        subprocess.run(
            ["ffmpeg", "-y", "-loglevel", "error", "-i", str(wav_path), "-ar", str(SR), "-ac", "1", "-c:a", "libvorbis", "-q:a", "3", str(out_path)],
            check=True,
        )
    finally:
        wav_path.unlink(missing_ok=True)


def osc_saw(phase):
    return 2.0 * (phase - math.floor(phase + 0.5))


def osc_sq(phase):
    return 1.0 if (phase % 1.0) < 0.5 else -1.0


def osc_tri(phase):
    return 2.0 * abs(2.0 * (phase - math.floor(phase + 0.5))) - 1.0


def env_ad(t, dur, attack=0.01):
    if t < 0 or t > dur:
        return 0.0
    if t < attack:
        return t / max(1e-5, attack)
    return max(0.0, 1.0 - (t - attack) / max(1e-5, dur - attack))


def note_freq(midi):
    return 440.0 * (2.0 ** ((midi - 69) / 12.0))


def gen_bgm_intro():
    """Eerie music box turning into warped bass drone (16s)."""
    dur = 16.0
    n = int(dur * SR)
    out = [0.0] * n
    melody = [64, 67, 71, 64, 63, 66, 70, 63, 60, 64, 67, 60, 59, 62, 66, 59]
    for idx, m in enumerate(melody):
        t0 = idx * 0.95
        detune = 0.0 if idx < 8 else (idx - 7) * 0.28
        f = note_freq(m - detune)
        start = int(t0 * SR)
        length = int(0.88 * SR)
        for i in range(length):
            if start + i >= n:
                break
            t = i / SR
            out[start + i] += 0.45 * math.sin(2 * math.pi * f * t) * math.exp(-t * 3.8)
    for i in range(n):
        t = i / SR
        fade = min(1.0, max(0.0, (t - 6.0) / 8.0))
        out[i] += fade * 0.35 * math.sin(2 * math.pi * (49 + 3 * math.sin(t * 1.8)) * t)
    return out


def gen_bgm_normal():
    """Original aggressive industrial breakbeat loop (16s, 150 BPM)."""
    dur = 16.0
    n = int(dur * SR)
    out = [0.0] * n
    rng = random.Random(7)
    step = 60.0 / 150.0 / 2.0  # 8th notes = 0.2s
    bass_seq = [36, 36, 48, 36, 39, 36, 43, 41, 36, 36, 46, 36, 42, 41, 39, 38]
    lead_seq = [60, 63, 66, 63, 60, 72, 70, 66, 67, 63, 60, 62, 63, 66, 69, 72]
    total_steps = int(dur / step)
    for s in range(total_steps):
        t0 = s * step
        start = int(t0 * SR)
        bm = bass_seq[s % len(bass_seq)]
        lm = lead_seq[s % len(lead_seq)] + (12 if (s // 16) % 2 == 1 else 0)
        bf, lf = note_freq(bm), note_freq(lm)
        kick = (s % 4 == 0) or (s % 16 == 14)
        snare = (s % 8 == 4)
        for i in range(int(step * SR)):
            if start + i >= n:
                break
            t = i / SR
            val = 0.34 * osc_saw(bf * t) * math.exp(-t * 5.0)
            if s % 2 == 0:
                val += 0.18 * osc_sq(lf * t) * math.exp(-t * 6.5)
            if kick:
                kf = 150.0 * math.exp(-t * 28.0) + 42.0
                val += 0.55 * math.sin(2 * math.pi * kf * t) * math.exp(-t * 14.0)
            if snare:
                val += 0.32 * rng.uniform(-1, 1) * math.exp(-t * 22.0)
            # soft clip
            out[start + i] += math.tanh(val * 1.4)
    return out


def gen_bgm_soul():
    """Retro chiptune loop for the 6 Soul phases (12.8s, 150 BPM)."""
    dur = 12.8
    n = int(dur * SR)
    out = [0.0] * n
    step = 0.2
    arp = [60, 64, 67, 72, 67, 64, 62, 65, 69, 74, 69, 65, 64, 67, 71, 76]
    bass = [48, 48, 50, 50, 52, 52, 53, 55]
    for s in range(int(dur / step)):
        t0 = s * step
        start = int(t0 * SR)
        af = note_freq(arp[s % len(arp)])
        bf = note_freq(bass[(s // 2) % len(bass)])
        for i in range(int(step * SR)):
            if start + i >= n:
                break
            t = i / SR
            out[start + i] += 0.24 * osc_sq(af * t) * env_ad(t, step, 0.005)
            out[start + i] += 0.28 * osc_tri(bf * t) * env_ad(t, step, 0.005)
    return out


def gen_bgm_finale():
    """Uplifting heroic high-energy finale loop (16s, 165 BPM)."""
    dur = 16.0
    n = int(dur * SR)
    out = [0.0] * n
    rng = random.Random(19)
    step = 60.0 / 165.0 / 2.0
    chords = [(48, 60, 64, 67), (53, 65, 69, 72), (55, 67, 71, 74), (52, 64, 67, 71)]
    mel = [72, 76, 79, 84, 83, 79, 76, 74, 72, 74, 76, 79, 84, 86, 84, 79]
    for s in range(int(dur / step)):
        t0 = s * step
        start = int(t0 * SR)
        ch = chords[(s // 8) % len(chords)]
        mf = note_freq(mel[s % len(mel)])
        kick = s % 4 == 0
        for i in range(int(step * SR)):
            if start + i >= n:
                break
            t = i / SR
            v = 0.22 * osc_saw(mf * t) * env_ad(t, step, 0.008)
            v += 0.14 * osc_sq(note_freq(ch[0]) * t)
            v += 0.09 * osc_tri(note_freq(ch[1 + (s % 3)]) * t)
            if kick:
                v += 0.45 * math.sin(2 * math.pi * (160 * math.exp(-t * 26) + 46) * t) * math.exp(-t * 14)
            if s % 4 == 2:
                v += 0.14 * rng.uniform(-1, 1) * math.exp(-t * 35)
            out[start + i] += math.tanh(v * 1.3)
    return out


def gen_bgm_gameover():
    """Somber minimal music box loop (12s)."""
    dur = 12.0
    n = int(dur * SR)
    out = [0.0] * n
    notes = [64, 62, 60, 59, 57, 55, 57, 59]
    for idx, m in enumerate(notes):
        t0 = idx * 1.4
        start = int(t0 * SR)
        f = note_freq(m)
        for i in range(int(1.3 * SR)):
            if start + i >= n:
                break
            t = i / SR
            out[start + i] += 0.42 * math.sin(2 * math.pi * f * t) * math.exp(-t * 2.1)
    return out


def gen_sfx_map():
    rng = random.Random(99)

    def mk(dur, fn):
        n = int(dur * SR)
        return [fn(i / SR, dur) for i in range(n)]

    return {
        "laugh": mk(1.8, lambda t, d: math.tanh(2.0 * osc_saw((260 + 180 * math.sin(2 * math.pi * 6.5 * t) - 70 * t) * t) * (0.5 + 0.5 * math.sin(2 * math.pi * 6.5 * t))) * (1.0 - t / d)),
        "static_noise": mk(0.6, lambda t, d: rng.uniform(-0.8, 0.8) * env_ad(t, d, 0.01)),
        "save_sound": mk(0.35, lambda t, d: (0.4 * math.sin(2 * math.pi * (520 if t < 0.12 else 780) * t)) * env_ad(t, d, 0.005)),
        "load_sound": mk(0.45, lambda t, d: 0.45 * osc_sq((880 - 620 * (t / d)) * t) * env_ad(t, d, 0.005)),
        "text_beep": mk(0.06, lambda t, d: 0.45 * osc_sq(520 * t) * env_ad(t, d, 0.002)),
        "warning_alarm": mk(0.9, lambda t, d: 0.4 * osc_sq((620 if int(t * 6) % 2 == 0 else 440) * t) * env_ad(t, d, 0.01)),
        "flamethrower": mk(0.8, lambda t, d: (rng.uniform(-0.6, 0.6) + 0.25 * math.sin(2 * math.pi * 80 * t)) * env_ad(t, d, 0.04)),
        "shuriken": mk(0.25, lambda t, d: 0.4 * osc_tri((900 + 400 * t) * t) * env_ad(t, d, 0.005)),
        "pellet": mk(0.2, lambda t, d: 0.35 * math.sin(2 * math.pi * (480 + 260 * t) * t) * env_ad(t, d, 0.005)),
        "nuke_drop": mk(0.9, lambda t, d: 0.4 * math.sin(2 * math.pi * (1200 - 950 * (t / d)) * t) * env_ad(t, d, 0.02)),
        "nuke_explode": mk(1.1, lambda t, d: math.tanh(1.8 * (rng.uniform(-0.9, 0.9) * math.exp(-t * 3.5) + 0.7 * math.sin(2 * math.pi * (90 * math.exp(-t * 4) + 32) * t) * math.exp(-t * 2.5)))),
        "vine_thrust": mk(0.4, lambda t, d: (0.5 * rng.uniform(-0.7, 0.7) * math.exp(-t * 8) + 0.35 * osc_saw((280 - 180 * t) * t)) * env_ad(t, d, 0.01)),
        "flytrap_inhale": mk(0.9, lambda t, d: (0.3 * rng.uniform(-0.6, 0.6) + 0.25 * math.sin(2 * math.pi * (120 + 240 * t) * t)) * env_ad(t, d, 0.05)),
        "finger_gun": mk(0.18, lambda t, d: (0.5 * rng.uniform(-0.8, 0.8) * math.exp(-t * 30) + 0.3 * math.sin(2 * math.pi * (400 * math.exp(-t * 20)) * t))),
        "hyper_laser": mk(1.6, lambda t, d: math.tanh(2.2 * (0.5 * osc_saw((140 + 40 * math.sin(2 * math.pi * 12 * t)) * t) + 0.35 * rng.uniform(-1, 1) + 0.25 * osc_sq(520 * t))) * env_ad(t, d, 0.03)),
        "soul_knife": mk(0.22, lambda t, d: 0.4 * osc_saw((1200 - 700 * t) * t) * env_ad(t, d, 0.004)),
        "soul_glove": mk(0.25, lambda t, d: 0.45 * math.sin(2 * math.pi * (240 - 120 * t) * t) * env_ad(t, d, 0.005)),
        "soul_shoe": mk(0.22, lambda t, d: 0.4 * osc_tri((320 + 240 * math.sin(t * 24)) * t) * env_ad(t, d, 0.005)),
        "soul_note": mk(0.25, lambda t, d: 0.4 * osc_sq((520 + 180 * math.sin(t * 30)) * t) * env_ad(t, d, 0.005)),
        "soul_pan": mk(0.35, lambda t, d: 0.4 * (math.sin(2 * math.pi * 880 * t) + 0.5 * math.sin(2 * math.pi * 1340 * t)) * math.exp(-t * 9.0)),
        "soul_revolver": mk(0.28, lambda t, d: 0.55 * rng.uniform(-1, 1) * math.exp(-t * 18) + 0.35 * math.sin(2 * math.pi * (180 * math.exp(-t * 14)) * t)),
        "act_help": mk(0.75, lambda t, d: 0.42 * math.sin(2 * math.pi * note_freq(72 if t < 0.2 else (76 if t < 0.4 else 79)) * t) * env_ad(t, d, 0.01)),
        "heal_chime": mk(0.35, lambda t, d: 0.38 * math.sin(2 * math.pi * note_freq(84 if t < 0.14 else 88) * t) * env_ad(t, d, 0.008)),
        "fight_slash": mk(0.55, lambda t, d: (0.65 * rng.uniform(-1, 1) * math.exp(-t * 9) + 0.4 * osc_saw((600 - 450 * t) * t)) * env_ad(t, d, 0.005)),
        "soul_revolt": mk(2.2, lambda t, d: math.tanh(1.8 * (0.4 * math.sin(2 * math.pi * (220 + 660 * (t / d)) * t) + 0.3 * osc_sq((330 + 990 * (t / d)) * t) + 0.25 * rng.uniform(-1, 1) * (t / d)))),
    }


def main():
    music_specs = {
        "intro": gen_bgm_intro(),
        "phase_normal": gen_bgm_normal(),
        "soul_minigame": gen_bgm_soul(),
        "finale": gen_bgm_finale(),
        "gameover_mercy": gen_bgm_gameover(),
    }
    sounds_json = {}
    for name, samples in music_specs.items():
        path = SOUNDS_DIR / "music" / f"{name}.ogg"
        write_ogg(samples, path)
        sounds_json[f"music.{name}"] = {
            "category": "record",
            "subtitle": f"subtitles.omega_flowey_boss.music.{name}",
            "sounds": [{"name": f"omega_flowey_boss:music/{name}", "stream": True}],
        }
        print(f"[OK] music/{name}.ogg ({path.stat().st_size} bytes)")

    sfx_map = gen_sfx_map()
    for name, samples in sfx_map.items():
        path = SOUNDS_DIR / "sfx" / f"{name}.ogg"
        write_ogg(samples, path)
        sounds_json[f"sfx.{name}"] = {
            "category": "hostile",
            "subtitle": f"subtitles.omega_flowey_boss.sfx.{name}",
            "sounds": [{"name": f"omega_flowey_boss:sfx/{name}"}],
        }
        print(f"[OK] sfx/{name}.ogg ({path.stat().st_size} bytes)")

    SOUNDS_JSON.write_text(json.dumps(sounds_json, indent=2), encoding="utf-8")
    print(f"[OK] sounds.json ({len(sounds_json)} events)")


if __name__ == "__main__":
    main()
