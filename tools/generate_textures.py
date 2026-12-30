#!/usr/bin/env python3
"""Generate upgraded high-detail textures, 17 video-faithful CRT TV expressions,
6 Wild Flowey faces, 3D Flowey Pot textures, armor, items, and ALL video-faithful danmaku/Soul sprites."""

import math
import random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "src/main/resources"
TEX = RES / "assets/omega_flowey_boss/textures"


def clamp(v):
    return max(0, min(255, int(v)))


def draw_heart(draw, cx, cy, size, color, outline=(0, 0, 0, 255)):
    pts = []
    for i in range(44):
        t = (i / 44.0) * 2 * math.pi
        x = 16 * (math.sin(t) ** 3)
        y = -(13 * math.cos(t) - 5 * math.cos(2 * t) - 2 * math.cos(3 * t) - math.cos(4 * t))
        pts.append((cx + x * size / 18.0, cy + y * size / 18.0))
    draw.polygon(pts, fill=color, outline=outline)


def noise_fill(img, box, base_rgb, variance, seed=0, streaks=False):
    rng = random.Random(seed)
    x0, y0, x1, y1 = box
    px = img.load()
    for y in range(y0, y1):
        row_shift = rng.randint(-variance // 2, variance // 2) if streaks else 0
        for x in range(x0, x1):
            n = rng.randint(-variance, variance) + row_shift
            px[x, y] = (clamp(base_rgb[0] + n), clamp(base_rgb[1] + n), clamp(base_rgb[2] + n), 255)


def make_omega_atlas():
    rng = random.Random(42)
    img = Image.new("RGBA", (512, 512), (20, 20, 20, 255))
    glow = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    gd = ImageDraw.Draw(glow)

    # (0,0,128,128) CRT TV Metal Casing (brushed vintage gunmetal + rivets + scratches)
    noise_fill(img, (0, 0, 128, 128), (58, 52, 52), 14, seed=1, streaks=True)
    for y in range(0, 128, 16):
        d.line([(0, y), (128, y)], fill=(30, 26, 26, 255), width=2)
        d.line([(0, y + 2), (128, y + 2)], fill=(78, 72, 70, 180), width=1)
    for sx, sy in [(8, 8), (118, 8), (8, 118), (118, 118)]:
        d.ellipse((sx - 5, sy - 5, sx + 5, sy + 5), fill=(104, 98, 94, 255), outline=(20, 18, 18, 255))
        d.line([(sx - 3, sy), (sx + 3, sy)], fill=(25, 22, 22, 255), width=1)
    for _ in range(38):
        x, y = rng.randint(0, 120), rng.randint(0, 120)
        d.line([(x, y), (x + rng.randint(-14, 14), y + rng.randint(-4, 4))], fill=(96, 68, 54, 170), width=1)

    # (128,0,128,96) CRT backing dark glass (real dynamic face rendered on tv_screen bone!)
    d.rectangle((128, 0, 256, 96), fill=(16, 18, 20, 255))
    for y in range(0, 96, 3):
        d.line([(128, y), (255, y)], fill=(28, 30, 34, 255), width=1)

    # (128,96,128,32) TV Bezel
    noise_fill(img, (128, 96, 256, 128), (42, 36, 36), 10, seed=2)
    d.rectangle((128, 96, 255, 100), fill=(96, 90, 88, 255))
    d.rectangle((128, 123, 255, 127), fill=(18, 14, 14, 255))

    # (256,0,128,128) Ribbed metallic accordion pipes (Photoshop Flowey shiny silver corrugation)
    for y in range(0, 128):
        wave = math.sin((y % 16) / 16.0 * math.pi)
        spec = (wave ** 4) * 65.0
        base = 46 + 130 * wave + spec
        for x in range(256, 384):
            cyl = math.sin((x - 256) / 128.0 * math.pi)
            shade = clamp(base * (0.38 + 0.72 * cyl) + rng.randint(-5, 5))
            img.putpixel((x, y), (shade, clamp(shade + 2), clamp(shade + 9), 255))
    for y in range(0, 128, 16):
        d.line([(256, y), (384, y)], fill=(18, 20, 24, 255), width=2)

    # (384,0,128,128) Giant fleshy green cactus/vine stem (organic mottled shading + speckles)
    noise_fill(img, (384, 0, 512, 128), (88, 144, 34), 24, seed=3)
    for _ in range(130):
        bx, by = rng.randint(384, 508), rng.randint(0, 124)
        br = rng.randint(3, 13)
        col = rng.choice([(138, 196, 58, 190), (54, 96, 20, 210), (174, 214, 88, 160), (42, 74, 16, 190)])
        d.ellipse((bx - br, by - br, bx + br, by + br), fill=col)
    for _ in range(40):
        bx, by = rng.randint(388, 504), rng.randint(4, 120)
        d.ellipse((bx - 2, by - 2, bx + 2, by + 2), fill=(215, 224, 140, 220))

    # (0,128,128,128) Pink fleshy jaw & nose tissue (photoreal organic skin creases & veins)
    noise_fill(img, (0, 128, 128, 256), (206, 124, 118), 18, seed=4)
    for _ in range(60):
        x0, y0 = rng.randint(0, 124), rng.randint(128, 252)
        d.line([(x0, y0), (x0 + rng.randint(-20, 20), y0 + rng.randint(-16, 16))], fill=(144, 56, 58, 145), width=2)
    for _ in range(36):
        x0, y0 = rng.randint(0, 120), rng.randint(128, 248)
        d.ellipse((x0, y0, x0 + 12, y0 + 8), fill=(236, 168, 162, 110))
    for y in range(132, 254, 14):
        d.line([(0, y), (127, y + rng.randint(-3, 3))], fill=(172, 92, 88, 95), width=1)

    # (128,128,64,64) Ivory bone-white teeth (vertical serrated ridges + pink gum top)
    noise_fill(img, (128, 128, 192, 192), (238, 230, 212), 11, seed=5)
    for x in range(128, 192, 8):
        d.line([(x, 128), (x, 192)], fill=(154, 134, 118, 210), width=2)
        d.line([(x + 3, 136), (x + 3, 190)], fill=(252, 250, 242, 180), width=2)
    d.rectangle((128, 128, 192, 138), fill=(192, 116, 112, 220))

    # (192,128,64,64) Bloody red/orange claws
    for y in range(128, 192):
        t = (y - 128) / 64.0
        r = clamp(244 - 28 * t)
        g = clamp(54 + 122 * t)
        b = clamp(32 + 64 * t)
        d.line([(192, y), (255, y)], fill=(r, g, b, 255))
    gd.rectangle((196, 130, 252, 162), fill=(255, 50, 24, 110))

    # (128,192,128,64) Dark throat mouth cavity
    noise_fill(img, (128, 192, 256, 256), (12, 5, 7), 5, seed=6)

    # (256,128,128,128) Realistic bloodshot human eye sclera (like images_1.jpeg!)
    d.rectangle((256, 128, 384, 256), fill=(238, 224, 212, 255))
    cx, cy = 320, 192
    for r in range(62, 34, -2):
        a = int((r - 34) / 28.0 * 110)
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(194, 96, 90, a), width=2)
    for _ in range(64):
        ang = rng.uniform(0, 2 * math.pi)
        r0 = rng.randint(44, 63)
        r1 = rng.randint(18, 42)
        x1, y1 = cx + math.cos(ang) * r0, cy + math.sin(ang) * r0
        x2, y2 = cx + math.cos(ang + rng.uniform(-0.14, 0.14)) * r1, cy + math.sin(ang + rng.uniform(-0.14, 0.14)) * r1
        d.line([(x1, y1), (x2, y2)], fill=(198, 40, 38, 190), width=rng.randint(1, 2))
    d.ellipse((286, 158, 354, 226), fill=(122, 132, 98, 255), outline=(32, 36, 28, 255), width=4)
    for i in range(28):
        ang = i * (2 * math.pi / 28)
        d.line([(cx + math.cos(ang) * 14, cy + math.sin(ang) * 14),
                (cx + math.cos(ang) * 32, cy + math.sin(ang) * 32)], fill=(78, 86, 62, 190), width=1)
    d.ellipse((306, 178, 334, 206), fill=(10, 10, 12, 255))
    d.ellipse((311, 181, 319, 189), fill=(255, 255, 255, 220))

    # (384,128,128,64) Leaves
    noise_fill(img, (384, 128, 512, 192), (44, 88, 24), 18, seed=7)
    for x in range(384, 512, 16):
        d.line([(x, 128), (x + 12, 192)], fill=(88, 152, 46, 210), width=2)

    # (384,192,128,64) Venus Flytrap fleshy red mouth interior
    noise_fill(img, (384, 192, 512, 256), (176, 30, 44), 20, seed=8)
    for _ in range(26):
        bx, by = rng.randint(390, 504), rng.randint(198, 248)
        d.ellipse((bx - 6, by - 4, bx + 6, by + 4), fill=(228, 76, 86, 175))

    # (0,256,64,64) Crimson thorn
    noise_fill(img, (0, 256, 64, 320), (196, 32, 24), 18, seed=9)
    gd.rectangle((4, 260, 60, 316), fill=(255, 42, 28, 130))

    # (64,256,64,64) Dark rubber cable bundle
    noise_fill(img, (64, 256, 128, 320), (32, 30, 36), 10, seed=10, streaks=True)
    for y in range(256, 320, 8):
        d.line([(64, y), (128, y)], fill=(14, 14, 18, 255), width=2)

    # (128,256,128,64) Eyelid skin
    noise_fill(img, (128, 256, 256, 320), (186, 106, 98), 16, seed=11)

    # (256,256,64,64) Iris & dilated glowing pupil
    d.rectangle((256, 256, 320, 320), fill=(230, 218, 206, 255))
    d.ellipse((258, 258, 318, 318), fill=(116, 134, 88, 255), outline=(22, 26, 20, 255), width=3)
    for i in range(20):
        ang = i * (2 * math.pi / 20)
        d.line([(288 + math.cos(ang) * 10, 288 + math.sin(ang) * 10),
                (288 + math.cos(ang) * 28, 288 + math.sin(ang) * 28)], fill=(70, 82, 54, 180), width=1)
    d.ellipse((273, 273, 303, 303), fill=(10, 8, 10, 255))
    d.ellipse((279, 277, 287, 285), fill=(255, 255, 255, 240))
    gd.ellipse((274, 274, 302, 302), fill=(255, 45, 45, 115))

    # (320,256,64,64) TV metallic dial
    noise_fill(img, (320, 256, 384, 320), (138, 132, 128), 12, seed=12)
    d.ellipse((328, 264, 376, 312), fill=(66, 62, 60, 255), outline=(188, 182, 176, 255), width=3)

    # (384,256,64,64) Nostril cavity dark
    noise_fill(img, (384, 256, 448, 320), (18, 8, 10), 6, seed=13)

    out_dir = TEX / "entity"
    out_dir.mkdir(parents=True, exist_ok=True)
    img.save(out_dir / "omega_flowey.png")
    glow.save(out_dir / "omega_flowey_glowmask.png")
    print("[OK] upgraded omega_flowey.png & glowmask (512x512)")


def add_crt_scanlines(im, strength=40):
    W, H = im.size
    overlay = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    for y in range(0, H, 4):
        od.line([(0, y), (W, y)], fill=(0, 0, 0, strength))
    od.rectangle((0, 0, W - 1, H - 1), outline=(24, 20, 20, 255), width=3)
    return Image.alpha_composite(im, overlay)


def make_tv_expressions():
    out = TEX / "entity/tv"
    out.mkdir(parents=True, exist_ok=True)
    W, H = 256, 192  # 2x sharper CRT expressions!
    rng = random.Random(101)

    def base_white():
        im = Image.new("RGBA", (W, H), (248, 248, 244, 255))
        return im, ImageDraw.Draw(im)

    # 1. normal_smile (video 01:36 creepy wide smile)
    im, d = base_white()
    d.rounded_rectangle((62, 22, 92, 78), radius=8, fill=(14, 14, 14, 255))
    d.rounded_rectangle((164, 22, 194, 78), radius=8, fill=(14, 14, 14, 255))
    d.arc((36, 70, 220, 172), 0, 180, fill=(12, 12, 12, 255), width=10)
    d.line([(36, 120), (220, 120)], fill=(12, 12, 12, 255), width=6)
    for tx in range(64, 200, 26):
        d.line([(tx, 120), (tx, 168)], fill=(12, 12, 12, 255), width=5)
    add_crt_scanlines(im, 28).save(out / "normal_smile.png")

    # 2. evil_grin (iconic video 01:41 & images_1.jpeg!)
    im, d = base_white()
    # Dripping jagged black X eyes with glowing green-red pupils
    for cx in (82, 174):
        d.polygon([(cx - 32, 38), (cx - 10, 14), (cx + 10, 14), (cx + 32, 38),
                   (cx + 14, 68), (cx - 14, 68)], fill=(12, 12, 12, 255))
        d.ellipse((cx - 16, 26, cx + 16, 56), fill=(224, 24, 24, 255))
        d.ellipse((cx - 8, 34, cx + 8, 48), fill=(52, 255, 68, 255))
        # Dripping mascara/ink spikes
        d.polygon([(cx - 22, 54), (cx - 12, 54), (cx - 18, 76)], fill=(12, 12, 12, 255))
        d.polygon([(cx + 12, 54), (cx + 22, 54), (cx + 18, 76)], fill=(12, 12, 12, 255))
    # Cheek smile hooks
    d.arc((22, 56, 72, 108), 20, 150, fill=(12, 12, 12, 255), width=7)
    d.arc((184, 56, 234, 108), 30, 160, fill=(12, 12, 12, 255), width=7)
    # Giant gaping black pixel mouth with jagged teeth
    d.polygon([(44, 86), (212, 86), (192, 182), (64, 182)], fill=(10, 10, 10, 255))
    for tx in range(56, 198, 24):
        d.rectangle((tx, 88, tx + 18, 114), fill=(248, 248, 245, 255))
    for tx in range(74, 182, 26):
        d.rectangle((tx, 154, tx + 18, 178), fill=(248, 248, 245, 255))
    add_crt_scanlines(im, 32).save(out / "evil_grin.png")

    # 3. bloody_eyes (video 01:38!)
    im, d = base_white()
    for cx in (80, 176):
        d.ellipse((cx - 28, 24, cx + 28, 80), fill=(18, 14, 14, 255))
        d.ellipse((cx - 18, 34, cx + 18, 70), fill=(228, 24, 24, 255))
        d.ellipse((cx - 6, 46, cx + 6, 58), fill=(14, 14, 14, 255))
        d.rectangle((cx - 9, 72, cx + 9, 134), fill=(192, 16, 18, 255))
        d.rectangle((cx - 20, 76, cx - 12, 116), fill=(160, 12, 14, 255))
    d.polygon([(48, 114), (208, 114), (194, 168), (62, 168)], fill=(12, 12, 12, 255))
    for tx in range(60, 194, 22):
        d.rectangle((tx, 116, tx + 17, 138), fill=(248, 248, 244, 255))
    add_crt_scanlines(im, 32).save(out / "bloody_eyes.png")

    # 4-6. static_noise_0..2
    for idx in range(3):
        im = Image.new("RGBA", (W, H), (0, 0, 0, 255))
        d = ImageDraw.Draw(im)
        rr = random.Random(300 + idx)
        for y in range(0, H, 4):
            for x in range(0, W, 4):
                v = 244 if rr.random() > 0.48 else 14
                if rr.random() > 0.90:
                    v = rr.randint(90, 210)
                d.rectangle((x, y, x + 3, y + 3), fill=(v, v, v, 255))
        im.save(out / f"static_noise_{idx}.png")

    # 7. real_face_laugh (uncanny monochrome high-contrast laughing face from video 01:48!)
    im = Image.new("RGBA", (W, H), (10, 10, 10, 255))
    d = ImageDraw.Draw(im)
    d.ellipse((42, 8, 214, 188), fill=(224, 224, 224, 255))
    # Deep shadowed eye hollows
    d.ellipse((64, 44, 114, 88), fill=(12, 12, 12, 255))
    d.ellipse((142, 44, 192, 88), fill=(12, 12, 12, 255))
    d.ellipse((82, 58, 98, 74), fill=(248, 248, 248, 255))
    d.ellipse((158, 58, 174, 74), fill=(248, 248, 248, 255))
    d.ellipse((87, 63, 93, 69), fill=(10, 10, 10, 255))
    d.ellipse((163, 63, 169, 69), fill=(10, 10, 10, 255))
    # Cheek creases & nose shadow
    d.polygon([(118, 86), (138, 86), (128, 114)], fill=(70, 70, 70, 255))
    d.arc((46, 86, 104, 152), 180, 320, fill=(60, 60, 60, 255), width=5)
    d.arc((152, 86, 210, 152), 220, 360, fill=(60, 60, 60, 255), width=5)
    # Wide laughing mouth
    d.ellipse((62, 112, 194, 176), fill=(8, 8, 8, 255))
    for tx in range(78, 178, 15):
        d.rectangle((tx, 118, tx + 11, 138), fill=(244, 244, 244, 255))
    im = im.filter(ImageFilter.GaussianBlur(1.2))
    add_crt_scanlines(im, 64).save(out / "real_face_laugh.png")

    # 8. troll_idiot (video 09:52!)
    im, d = base_white()
    d.arc((30, 22, 116, 84), 185, 355, fill=(10, 10, 10, 255), width=7)
    d.arc((140, 22, 226, 84), 185, 355, fill=(10, 10, 10, 255), width=7)
    d.ellipse((64, 42, 92, 64), fill=(10, 10, 10, 255))
    d.ellipse((164, 42, 192, 64), fill=(10, 10, 10, 255))
    d.arc((24, 68, 232, 176), 0, 180, fill=(10, 10, 10, 255), width=9)
    d.arc((36, 92, 220, 148), 0, 180, fill=(10, 10, 10, 255), width=6)
    for tx in range(52, 210, 20):
        d.line([(tx, 104), (tx, 166)], fill=(10, 10, 10, 255), width=4)
    add_crt_scanlines(im, 28).save(out / "troll_idiot.png")

    # 9. pain_damage
    im = Image.new("RGBA", (W, H), (218, 20, 22, 255))
    d = ImageDraw.Draw(im)
    for _ in range(30):
        y = rng.randint(0, H - 1)
        d.rectangle((0, y, W, y + rng.randint(2, 9)), fill=(255, 245, 245, 215) if rng.random() > 0.5 else (10, 10, 10, 225))
    d.line([(40, 32), (104, 88)], fill=(10, 10, 10, 255), width=12)
    d.line([(104, 32), (40, 88)], fill=(10, 10, 10, 255), width=12)
    d.line([(152, 32), (216, 88)], fill=(10, 10, 10, 255), width=12)
    d.line([(216, 32), (152, 88)], fill=(10, 10, 10, 255), width=12)
    d.rectangle((56, 112, 200, 168), fill=(10, 10, 10, 255))
    add_crt_scanlines(im, 45).save(out / "pain_damage.png")

    # 10. panic_no
    im, d = base_white()
    d.ellipse((32, 16, 112, 108), fill=(10, 10, 10, 255))
    d.ellipse((144, 16, 224, 108), fill=(10, 10, 10, 255))
    d.ellipse((64, 48, 86, 70), fill=(255, 255, 255, 255))
    d.ellipse((170, 48, 192, 70), fill=(255, 255, 255, 255))
    d.ellipse((68, 112, 188, 184), fill=(10, 10, 10, 255))
    d.rectangle((90, 124, 166, 140), fill=(244, 244, 244, 255))
    add_crt_scanlines(im, 32).save(out / "panic_no.png")

    # 11-16. warning_<color>.png (crisp blocky pixel WARNING + glowing Soul heart!)
    soul_colors = {
        "cyan":   (72, 244, 255, 255),
        "orange": (255, 168, 38, 255),
        "blue":   (42, 92, 255, 255),
        "purple": (212, 72, 255, 255),
        "green":  (64, 242, 82, 255),
        "yellow": (255, 242, 58, 255),
    }
    for name, col in soul_colors.items():
        im = Image.new("RGBA", (W, H), (26, 0, 0, 255))
        d = ImageDraw.Draw(im)
        d.rectangle((8, 8, W - 9, H - 9), outline=(255, 42, 42, 255), width=8)
        d.rectangle((20, 20, W - 21, 74), fill=(224, 20, 20, 255))
        # Draw bold centered "WARNING" scaled cleanly
        banner = Image.new("RGBA", (64, 16), (0, 0, 0, 0))
        bd = ImageDraw.Draw(banner)
        bd.text((10, 3), "WARNING", fill=(255, 255, 255, 255))
        banner_big = banner.resize((216, 54), Image.NEAREST)
        im.alpha_composite(banner_big, (20, 20))
        draw_heart(d, W // 2, 128, 44, col, outline=(255, 255, 255, 255))
        add_crt_scanlines(im, 36).save(out / f"warning_{name}.png")

    # 17. white_out
    Image.new("RGBA", (W, H), (255, 255, 255, 255)).save(out / "white_out.png")
    print("[OK] 17 upgraded CRT TV expressions (256x192) generated")


def make_wild_flowey_textures():
    out = TEX / "entity"
    face_out = out / "wild_face"
    face_out.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    noise_fill(img, (0, 0, 32, 32), (248, 214, 34), 10, seed=21)
    d.rectangle((0, 0, 31, 31), outline=(218, 174, 18, 255), width=2)
    d.rectangle((32, 0, 64, 32), fill=(252, 252, 248, 255))
    noise_fill(img, (64, 0, 96, 32), (244, 244, 238), 6, seed=22)
    noise_fill(img, (96, 0, 128, 32), (52, 168, 44), 12, seed=23)
    noise_fill(img, (0, 32, 32, 64), (44, 150, 38), 12, seed=24)
    noise_fill(img, (32, 32, 64, 64), (82, 194, 64), 16, seed=25)
    noise_fill(img, (64, 32, 96, 64), (118, 82, 52), 14, seed=26)
    img.save(out / "wild_flowey.png")

    def wf():
        im = Image.new("RGBA", (128, 128), (252, 252, 248, 255))
        return im, ImageDraw.Draw(im)

    # smile (exact match to flowey_fig.png!)
    im, d = wf()
    d.rounded_rectangle((36, 22, 52, 58), radius=6, fill=(14, 14, 14, 255))
    d.rounded_rectangle((76, 22, 92, 58), radius=6, fill=(14, 14, 14, 255))
    d.arc((22, 54, 106, 108), 0, 180, fill=(14, 14, 14, 255), width=7)
    d.line([(22, 81), (106, 81)], fill=(14, 14, 14, 255), width=5)
    im.save(face_out / "smile.png")

    # wink
    im, d = wf()
    d.rounded_rectangle((36, 22, 52, 58), radius=6, fill=(14, 14, 14, 255))
    d.line([(72, 42), (98, 42)], fill=(14, 14, 14, 255), width=7)
    d.arc((22, 54, 106, 108), 0, 180, fill=(14, 14, 14, 255), width=7)
    im.save(face_out / "wink.png")

    # serious
    im, d = wf()
    d.ellipse((30, 26, 56, 54), fill=(14, 14, 14, 255))
    d.ellipse((72, 26, 98, 54), fill=(14, 14, 14, 255))
    d.ellipse((40, 36, 48, 44), fill=(255, 255, 255, 255))
    d.ellipse((82, 36, 90, 44), fill=(255, 255, 255, 255))
    d.line([(38, 86), (90, 86)], fill=(14, 14, 14, 255), width=7)
    im.save(face_out / "serious.png")

    # evil
    im, d = wf()
    d.line([(20, 22), (56, 42)], fill=(14, 14, 14, 255), width=7)
    d.line([(108, 22), (72, 42)], fill=(14, 14, 14, 255), width=7)
    d.ellipse((34, 40, 52, 58), fill=(14, 14, 14, 255))
    d.ellipse((76, 40, 94, 58), fill=(14, 14, 14, 255))
    d.polygon([(22, 68), (106, 68), (94, 112), (34, 112)], fill=(14, 14, 14, 255))
    for tx in range(34, 96, 16):
        d.polygon([(tx, 68), (tx + 12, 68), (tx + 6, 86)], fill=(255, 255, 255, 255))
    im.save(face_out / "evil.png")

    # terrified
    im, d = wf()
    d.ellipse((26, 20, 60, 62), fill=(14, 14, 14, 255))
    d.ellipse((68, 20, 102, 62), fill=(14, 14, 14, 255))
    d.ellipse((40, 36, 48, 44), fill=(255, 255, 255, 255))
    d.ellipse((82, 36, 90, 44), fill=(255, 255, 255, 255))
    d.ellipse((42, 74, 86, 108), fill=(14, 14, 14, 255))
    im.save(face_out / "terrified.png")

    # weakened
    im, d = wf()
    for y in range(0, 128, 10):
        d.line([(0, y), (128, y)], fill=(228, 220, 220, 255), width=3)
    d.line([(28, 30), (54, 52)], fill=(20, 20, 20, 255), width=6)
    d.line([(100, 30), (74, 52)], fill=(20, 20, 20, 255), width=6)
    d.arc((32, 80, 96, 114), 180, 360, fill=(20, 20, 20, 255), width=6)
    im.save(face_out / "weakened.png")
    print("[OK] upgraded wild_flowey.png + 6 crisp 128x128 faces")


def make_sub_entities_and_video_sprites():
    out = TEX / "entity"
    # flowey_nuke.png (64x64)
    im = Image.new("RGBA", (64, 64), (46, 48, 52, 255))
    noise_fill(im, (0, 0, 32, 32), (56, 58, 64), 14, seed=51)
    d = ImageDraw.Draw(im)
    d.rectangle((32, 0, 64, 32), fill=(246, 246, 240, 255))
    d.ellipse((38, 6, 45, 14), fill=(10, 10, 10, 255))
    d.ellipse((51, 6, 58, 14), fill=(10, 10, 10, 255))
    d.arc((36, 14, 60, 28), 0, 180, fill=(10, 10, 10, 255), width=2)
    noise_fill(im, (0, 32, 32, 64), (174, 34, 28), 14, seed=52)
    im.save(out / "flowey_nuke.png")

    # chomper_head.png (64x64)
    im = Image.new("RGBA", (64, 64), (68, 128, 36, 255))
    noise_fill(im, (0, 0, 32, 32), (76, 142, 38), 20, seed=53)
    noise_fill(im, (32, 0, 64, 32), (178, 30, 40), 16, seed=54)
    noise_fill(im, (0, 32, 32, 64), (244, 238, 222), 10, seed=55)
    im.save(out / "chomper_head.png")

    pdir = out / "proj"
    pdir.mkdir(parents=True, exist_ok=True)

    def icon(size=64):
        im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        return im, ImageDraw.Draw(im)

    # Friendliness Pellet (white teardrop/seed)
    im, d = icon()
    d.ellipse((16, 12, 48, 52), fill=(255, 255, 255, 255), outline=(210, 210, 210, 255), width=2)
    d.ellipse((24, 18, 40, 34), fill=(255, 255, 240, 255))
    im.save(pdir / "pellet.png")

    # X-Shuriken (video 01:51 bold white 4-pointed cross star!)
    im, d = icon()
    d.polygon([(8, 8), (32, 22), (56, 8), (42, 32), (56, 56), (32, 42), (8, 56), (22, 32)],
              fill=(255, 255, 255, 255), outline=(140, 140, 140, 255))
    im.save(pdir / "shuriken.png")

    # Soul heart
    im, d = icon()
    draw_heart(d, 32, 32, 26, (255, 255, 255, 255), outline=(16, 16, 16, 255))
    im.save(pdir / "soul_heart.png")

    # Fly (video 02:52 buzzing fly sucked into Venus Flytrap!)
    im, d = icon()
    d.ellipse((10, 14, 30, 34), fill=(220, 235, 245, 210), outline=(80, 90, 100, 255), width=2)
    d.ellipse((34, 14, 54, 34), fill=(220, 235, 245, 210), outline=(80, 90, 100, 255), width=2)
    d.ellipse((22, 22, 42, 52), fill=(36, 36, 40, 255), outline=(12, 12, 14, 255), width=2)
    d.ellipse((24, 18, 31, 25), fill=(210, 30, 30, 255))
    d.ellipse((33, 18, 40, 25), fill=(210, 30, 30, 255))
    im.save(pdir / "fly.png")

    # Daisy flower bullet (video 03:34 white daisy fired by finger guns!)
    im, d = icon()
    for a in range(8):
        ang = math.radians(a * 45)
        px, py = 32 + math.cos(ang) * 16, 32 + math.sin(ang) * 16
        d.ellipse((px - 10, py - 10, px + 10, py + 10), fill=(255, 255, 255, 255), outline=(180, 180, 180, 255))
    d.ellipse((22, 22, 42, 42), fill=(252, 212, 36, 255), outline=(184, 130, 14, 255), width=2)
    im.save(pdir / "daisy_petal.png")

    # Finger gun hand (video 03:34 pointing human hand emitter!)
    im, d = icon()
    d.rounded_rectangle((6, 22, 38, 44), radius=6, fill=(238, 192, 166, 255), outline=(136, 84, 62, 255), width=2)
    d.rounded_rectangle((32, 24, 60, 34), radius=4, fill=(238, 192, 166, 255), outline=(136, 84, 62, 255), width=2)
    d.rounded_rectangle((18, 12, 30, 26), radius=4, fill=(238, 192, 166, 255), outline=(136, 84, 62, 255), width=2)
    im.save(pdir / "finger_gun.png")

    # Cyan Soul: Spinning White Knife (video 02:19!)
    im, d = icon()
    d.polygon([(26, 4), (38, 4), (38, 44), (26, 44)], fill=(255, 255, 255, 255), outline=(180, 235, 255, 255))
    d.polygon([(26, 4), (32, 0), (38, 4)], fill=(255, 255, 255, 255))
    d.rectangle((18, 44, 46, 50), fill=(230, 230, 230, 255))
    d.rectangle((28, 50, 36, 62), fill=(200, 200, 200, 255))
    im.save(pdir / "knife.png")

    # Orange Soul: Eyeball White Glove (video 03:45!)
    im, d = icon()
    d.rounded_rectangle((16, 24, 48, 56), radius=10, fill=(255, 255, 255, 255), outline=(30, 30, 30, 255), width=2)
    for fx in (18, 26, 34, 42):
        d.rounded_rectangle((fx - 3, 6, fx + 4, 28), radius=3, fill=(255, 255, 255, 255), outline=(30, 30, 30, 255), width=2)
    d.rounded_rectangle((6, 30, 18, 44), radius=4, fill=(255, 255, 255, 255), outline=(30, 30, 30, 255), width=2)
    # Concentric palm symbol (video 03:45!)
    d.ellipse((23, 31, 41, 49), fill=(18, 18, 18, 255))
    d.ellipse((27, 35, 37, 45), fill=(255, 255, 255, 255))
    d.ellipse((30, 38, 34, 42), fill=(18, 18, 18, 255))
    im.save(pdir / "glove.png")

    # Blue Soul: Ballet Shoe + Star (video 04:32!)
    im, d = icon()
    d.ellipse((14, 8, 50, 58), fill=(255, 255, 255, 255), outline=(22, 22, 22, 255), width=3)
    d.ellipse((22, 14, 42, 44), fill=(12, 12, 16, 255))
    d.line([(20, 44), (44, 52)], fill=(12, 12, 16, 255), width=3)
    d.line([(44, 44), (20, 52)], fill=(12, 12, 16, 255), width=3)
    im.save(pdir / "shoe.png")

    im, d = icon()
    pts = []
    for i in range(10):
        ang = math.radians(i * 36 - 90)
        r = 26 if i % 2 == 0 else 11
        pts.append((32 + math.cos(ang) * r, 32 + math.sin(ang) * r))
    d.polygon(pts, fill=(255, 255, 255, 255), outline=(140, 180, 255, 255))
    im.save(pdir / "soul_star.png")

    # Purple Soul: Notebook Wall + Negative Words (video 05:29!)
    im, d = icon()
    d.rectangle((6, 4, 58, 60), fill=(248, 248, 248, 255), outline=(20, 20, 20, 255), width=3)
    for sy in range(8, 58, 7):
        d.rectangle((2, sy, 10, sy + 3), fill=(18, 18, 18, 255))
    d.ellipse((24, 14, 42, 26), fill=(255, 255, 255, 255), outline=(20, 20, 20, 255), width=2)
    d.ellipse((30, 17, 36, 23), fill=(20, 20, 20, 255))
    for ly in range(32, 54, 6):
        d.line([(16, ly), (50, ly)], fill=(40, 40, 40, 255), width=2)
    im.save(pdir / "soul_notebook.png")

    # Negative Word bullet ("RUIN" / "SADNESS")
    im = Image.new("RGBA", (128, 48), (12, 10, 16, 230))
    d = ImageDraw.Draw(im)
    d.rectangle((2, 2, 125, 45), outline=(212, 72, 255, 255), width=3)
    txt = Image.new("RGBA", (60, 16), (0, 0, 0, 0))
    ImageDraw.Draw(txt).text((6, 3), "NIGHTMARE", fill=(255, 255, 255, 255))
    im.alpha_composite(txt.resize((116, 32), Image.NEAREST), (6, 8))
    im.save(pdir / "word_bad.png")

    # Positive Word heal ("HOPE" / "LOVE")
    im = Image.new("RGBA", (128, 48), (8, 36, 12, 230))
    d = ImageDraw.Draw(im)
    d.rectangle((2, 2, 125, 45), outline=(64, 255, 92, 255), width=3)
    txt = Image.new("RGBA", (40, 16), (0, 0, 0, 0))
    ImageDraw.Draw(txt).text((6, 3), "HOPE", fill=(86, 255, 112, 255))
    im.alpha_composite(txt.resize((112, 32), Image.NEAREST), (8, 8))
    im.save(pdir / "word_good.png")

    # Green Soul: Detailed Giant Glowing Frying Pan + White Flame Drop (video 06:16!)
    im = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # Fiery underside glow rim
    d.rounded_rectangle((4, 34, 90, 52), radius=10, fill=(255, 118, 22, 165))
    # Deep iron skillet body
    d.rounded_rectangle((6, 16, 88, 46), radius=10, fill=(26, 26, 32, 255), outline=(255, 255, 255, 255), width=4)
    d.rectangle((12, 22, 82, 30), fill=(72, 74, 86, 255))
    d.line([(12, 20), (82, 20)], fill=(255, 220, 140, 255), width=2)
    # Chunky skillet handle with hanging ring
    d.rounded_rectangle((86, 22, 124, 34), radius=4, fill=(22, 22, 28, 255), outline=(255, 255, 255, 255), width=3)
    d.ellipse((112, 25, 119, 31), fill=(0, 0, 0, 0), outline=(255, 255, 255, 255), width=2)
    im.save(pdir / "pan.png")

    im, d = icon()
    d.polygon([(32, 4), (54, 36), (32, 60), (10, 36)], fill=(255, 255, 255, 255), outline=(255, 180, 70, 255))
    d.ellipse((22, 30, 42, 52), fill=(36, 22, 18, 255))
    im.save(pdir / "soul_fire_drop.png")

    # Yellow Soul: Giant Revolver + Reticle + Bullet (video 07:08!)
    im = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    d.rectangle((14, 20, 82, 40), fill=(12, 12, 14, 255), outline=(255, 255, 255, 255), width=3)
    d.rectangle((28, 36, 56, 58), fill=(12, 12, 14, 255), outline=(255, 255, 255, 255), width=3)
    d.polygon([(14, 40), (34, 40), (24, 82), (8, 82)], fill=(12, 12, 14, 255), outline=(255, 255, 255, 255))
    im.save(pdir / "soul_revolver_big.png")

    im, d = icon()
    d.rounded_rectangle((8, 20, 56, 44), radius=10, fill=(255, 255, 240, 255), outline=(255, 232, 58, 255), width=3)
    im.save(pdir / "bullet.png")

    im, d = icon()
    d.ellipse((8, 8, 56, 56), outline=(255, 32, 32, 255), width=4)
    d.line([(32, 2), (32, 62)], fill=(255, 32, 32, 255), width=3)
    d.line([(2, 32), (62, 32)], fill=(255, 32, 32, 255), width=3)
    im.save(pdir / "reticle.png")

    # Red telegraph ring for Pellet convergence
    im, d = icon()
    d.ellipse((4, 4, 60, 60), outline=(255, 38, 38, 255), width=5)
    im.save(pdir / "red_circle.png")

    # Soft radial glow halo for double-layer danmaku bloom aura
    halo = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    hp = halo.load()
    for y in range(64):
        for x in range(64):
            dist = math.hypot((x - 31.5) / 31.5, (y - 31.5) / 31.5)
            if dist < 1.0:
                a = int(255 * ((1.0 - dist) ** 1.85))
                hp[x, y] = (255, 255, 255, a)
    halo.save(pdir / "glow_halo.png")

    # Crisp radial energy shockwave ring for nukes, hyper laser, vine slams, and ACT bursts
    ring = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    rp = ring.load()
    for y in range(128):
        for x in range(128):
            dist = math.hypot((x - 63.5) / 63.5, (y - 63.5) / 63.5)
            band = abs(dist - 0.80)
            if band < 0.19:
                t = 1.0 - (band / 0.19)
                a = int(255 * (t ** 1.35))
                rp[x, y] = (255, 255, 255, a)
    ring.save(pdir / "shockwave_ring.png")

    # ACT button (orange Undertale style!)
    im = Image.new("RGBA", (96, 48), (18, 10, 0, 245))
    d = ImageDraw.Draw(im)
    d.rectangle((2, 2, 93, 45), outline=(255, 168, 24, 255), width=4)
    txt = Image.new("RGBA", (32, 16), (0, 0, 0, 0))
    ImageDraw.Draw(txt).text((6, 3), "ACT", fill=(255, 196, 36, 255))
    im.alpha_composite(txt.resize((78, 34), Image.NEAREST), (10, 7))
    im.save(pdir / "act_button.png")

    # 6 Iconic Green Heal Sprites (video 02:36, 04:03, 04:51, 05:47, 06:33, 07:27!)
    # 1) Green Band-Aid (Cyan)
    im, d = icon()
    d.rounded_rectangle((6, 20, 58, 44), radius=8, fill=(48, 242, 64, 255), outline=(14, 96, 20, 255), width=3)
    d.rectangle((24, 22, 40, 42), fill=(160, 255, 170, 255))
    im.save(pdir / "heal_bandage.png")

    # 2) Green Thumbs-Up (Orange)
    im, d = icon()
    d.rounded_rectangle((16, 26, 52, 54), radius=8, fill=(48, 242, 64, 255), outline=(14, 96, 20, 255), width=3)
    d.rounded_rectangle((22, 8, 34, 30), radius=5, fill=(48, 242, 64, 255), outline=(14, 96, 20, 255), width=3)
    im.save(pdir / "heal_thumbsup.png")

    # 3) Green Musical Note (Blue)
    im, d = icon()
    d.ellipse((14, 38, 34, 56), fill=(48, 242, 64, 255), outline=(14, 96, 20, 255), width=3)
    d.rectangle((28, 12, 35, 44), fill=(48, 242, 64, 255))
    d.polygon([(34, 12), (54, 18), (54, 28), (34, 22)], fill=(48, 242, 64, 255))
    im.save(pdir / "heal_note.png")

    # 4) Green Donut/Ring (Green)
    im, d = icon()
    d.ellipse((10, 10, 54, 54), fill=(48, 242, 64, 255), outline=(14, 96, 20, 255), width=3)
    d.ellipse((24, 24, 40, 40), fill=(0, 0, 0, 0), outline=(14, 96, 20, 255), width=2)
    im.save(pdir / "heal_donut.png")

    # 5) Green 4-Leaf Clover (Yellow)
    im, d = icon()
    for ox, oy in [(22, 22), (42, 22), (22, 42), (42, 42)]:
        d.ellipse((ox - 11, oy - 11, ox + 11, oy + 11), fill=(48, 242, 64, 255), outline=(14, 96, 20, 255), width=2)
    d.line([(32, 40), (32, 60)], fill=(34, 192, 46, 255), width=5)
    im.save(pdir / "heal_clover.png")

    # Fallback heal orb
    im, d = icon()
    d.ellipse((10, 10, 54, 54), fill=(64, 255, 88, 255), outline=(255, 255, 255, 255), width=3)
    d.rectangle((28, 18, 36, 46), fill=(255, 255, 255, 255))
    d.rectangle((18, 28, 46, 36), fill=(255, 255, 255, 255))
    im.save(pdir / "heal_orb.png")

    # Vine segment ball (for Chomper stalk & 3D vines)
    im, d = icon()
    d.ellipse((10, 10, 54, 54), fill=(72, 146, 34, 255), outline=(32, 68, 14, 255), width=3)
    d.polygon([(32, 2), (38, 14), (26, 14)], fill=(198, 36, 28, 255))
    d.polygon([(32, 62), (38, 50), (26, 50)], fill=(198, 36, 28, 255))
    im.save(pdir / "vine_segment.png")
    print("[OK] all video-faithful projectile, prop, and 6-Soul heal sprites generated")


def make_items_blocks_armor_logo():
    idir = TEX / "item"
    bdir = TEX / "block"
    adir = TEX / "models/armor"
    idir.mkdir(parents=True, exist_ok=True)
    bdir.mkdir(parents=True, exist_ok=True)
    adir.mkdir(parents=True, exist_ok=True)

    def item():
        im = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        return im, ImageDraw.Draw(im)

    im, d = item()
    d.polygon([(4, 22), (26, 2), (30, 6), (10, 26)], fill=(255, 64, 64, 255), outline=(120, 10, 10, 255))
    d.polygon([(8, 20), (24, 6), (26, 8), (10, 22)], fill=(255, 210, 210, 255))
    d.rectangle((2, 22, 10, 30), fill=(52, 28, 24, 255), outline=(255, 212, 64, 255))
    im.save(idir / "determination_knife.png")

    im, d = item()
    d.rectangle((6, 10, 28, 16), fill=(242, 212, 58, 255), outline=(92, 62, 12, 255))
    d.rectangle((10, 14, 18, 22), fill=(180, 142, 38, 255), outline=(62, 42, 12, 255))
    d.polygon([(6, 16), (12, 16), (9, 28), (3, 28)], fill=(122, 72, 36, 255), outline=(52, 28, 12, 255))
    im.save(idir / "justice_revolver.png")

    im, d = item()
    d.ellipse((6, 6, 26, 26), fill=(56, 168, 48, 255), outline=(22, 64, 18, 255), width=2)
    draw_heart(d, 16, 16, 8, (255, 42, 42, 255), outline=(255, 255, 255, 255))
    im.save(idir / "omega_seed.png")

    im, d = item()
    d.polygon([(16, 2), (20, 12), (30, 16), (20, 20), (16, 30), (12, 20), (2, 16), (12, 12)],
              fill=(255, 244, 72, 255), outline=(255, 168, 12, 255))
    d.ellipse((13, 13, 19, 19), fill=(255, 255, 240, 255))
    im.save(idir / "save_star.png")

    im, d = item()
    d.rounded_rectangle((4, 10, 28, 22), radius=5, fill=(242, 208, 162, 255), outline=(142, 98, 56, 255), width=2)
    d.rectangle((12, 12, 20, 20), fill=(255, 255, 255, 255))
    d.rectangle((15, 13, 17, 19), fill=(64, 212, 92, 255))
    d.rectangle((13, 15, 19, 17), fill=(64, 212, 92, 255))
    im.save(idir / "soul_bandage.png")

    im, d = item()
    d.ellipse((4, 10, 28, 26), fill=(64, 242, 82, 255), outline=(22, 92, 32, 255), width=2)
    d.ellipse((10, 13, 22, 23), fill=(255, 252, 220, 255))
    d.ellipse((13, 16, 19, 21), fill=(255, 200, 32, 255))
    im.save(idir / "kindness_dish.png")

    im, d = item()
    for ox, oy in [(11, 11), (21, 11), (11, 21), (21, 21)]:
        d.ellipse((ox - 5, oy - 5, ox + 5, oy + 5), fill=(52, 236, 92, 255), outline=(18, 96, 36, 255))
    d.line([(16, 20), (16, 30)], fill=(36, 148, 48, 255), width=3)
    im.save(idir / "hope_clover.png")

    im, d = item()
    d.polygon([(8, 18), (24, 18), (21, 30), (11, 30)], fill=(178, 92, 52, 255), outline=(92, 42, 20, 255))
    d.rectangle((15, 11, 17, 18), fill=(56, 176, 48, 255))
    for a in range(6):
        ang = math.radians(a * 60)
        px, py = 16 + math.cos(ang) * 6, 8 + math.sin(ang) * 5
        d.ellipse((px - 3, py - 3, px + 3, py + 3), fill=(250, 218, 42, 255))
    d.ellipse((11, 4, 21, 12), fill=(255, 255, 255, 255), outline=(20, 20, 20, 255))
    im.save(idir / "flowey_pot.png")

    # Dedicated block textures for 3D Flowey Pot model (terracotta, dirt, stem, face, petal)
    bt = Image.new("RGBA", (32, 32), (178, 92, 52, 255))
    noise_fill(bt, (0, 0, 32, 32), (172, 86, 48), 14, seed=71)
    ImageDraw.Draw(bt).rectangle((0, 0, 31, 6), fill=(198, 108, 62, 255), outline=(92, 42, 20, 255))
    bt.save(bdir / "flowey_pot.png")

    stem = Image.new("RGBA", (16, 16), (52, 168, 44, 255))
    noise_fill(stem, (0, 0, 16, 16), (52, 168, 44), 10, seed=72)
    stem.save(bdir / "flowey_stem.png")

    petal = Image.new("RGBA", (16, 16), (248, 214, 34, 255))
    noise_fill(petal, (0, 0, 16, 16), (248, 214, 34), 8, seed=73)
    petal.save(bdir / "flowey_petal.png")

    face = Image.new("RGBA", (32, 32), (252, 252, 248, 255))
    fd = ImageDraw.Draw(face)
    fd.rounded_rectangle((9, 6, 13, 15), radius=2, fill=(14, 14, 14, 255))
    fd.rounded_rectangle((19, 6, 23, 15), radius=2, fill=(14, 14, 14, 255))
    fd.arc((6, 13, 26, 27), 0, 180, fill=(14, 14, 14, 255), width=2)
    face.save(bdir / "flowey_pot_face.png")

    colors = [(72, 244, 255, 255), (255, 168, 38, 255), (42, 92, 255, 255),
              (212, 72, 255, 255), (64, 242, 82, 255), (255, 242, 58, 255)]
    im, d = item()
    d.polygon([(6, 10), (26, 10), (26, 26), (20, 26), (20, 18), (12, 18), (12, 26), (6, 26)], fill=(42, 38, 52, 255), outline=colors[0], width=2)
    d.rectangle((14, 10, 18, 14), fill=(255, 42, 42, 255))
    im.save(idir / "soul_helmet.png")
    im, d = item()
    d.polygon([(4, 6), (12, 6), (16, 11), (20, 6), (28, 6), (28, 16), (24, 16), (24, 28), (8, 28), (8, 16), (4, 16)], fill=(42, 38, 52, 255), outline=colors[1], width=2)
    for i, c in enumerate(colors):
        d.ellipse((10 + (i % 3) * 5, 16 + (i // 3) * 5, 14 + (i % 3) * 5, 20 + (i // 3) * 5), fill=c)
    im.save(idir / "soul_chestplate.png")
    im, d = item()
    d.polygon([(8, 6), (24, 6), (24, 28), (18, 28), (18, 16), (14, 16), (14, 28), (8, 28)], fill=(42, 38, 52, 255), outline=colors[3], width=2)
    im.save(idir / "soul_leggings.png")
    im, d = item()
    d.rectangle((4, 16, 13, 28), fill=(42, 38, 52, 255), outline=colors[2], width=2)
    d.rectangle((19, 16, 28, 28), fill=(42, 38, 52, 255), outline=colors[5], width=2)
    im.save(idir / "soul_boots.png")

    for layer_idx in (1, 2):
        la = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        ld = ImageDraw.Draw(la)
        ld.rectangle((0, 0, 63, 31), fill=(46, 38, 58, 255))
        for i in range(0, 64, 8):
            ld.line([(i, 0), (i, 31)], fill=colors[(i // 8 + layer_idx) % 6], width=2)
        la.save(adir / f"soul_layer_{layer_idx}.png")

    logo = Image.new("RGBA", (256, 256), (12, 8, 14, 255))
    ld = ImageDraw.Draw(logo)
    ld.rectangle((12, 12, 244, 244), outline=(255, 42, 42, 255), width=6)
    ld.rectangle((42, 24, 214, 144), fill=(52, 48, 48, 255), outline=(140, 136, 132, 255), width=4)
    ld.rectangle((56, 38, 200, 130), fill=(248, 248, 244, 255))
    ld.ellipse((78, 50, 114, 88), fill=(15, 15, 15, 255))
    ld.ellipse((142, 50, 178, 88), fill=(15, 15, 15, 255))
    ld.ellipse((88, 60, 104, 78), fill=(255, 28, 28, 255))
    ld.ellipse((152, 60, 168, 78), fill=(255, 28, 28, 255))
    ld.polygon([(74, 96), (182, 96), (168, 124), (88, 124)], fill=(12, 12, 12, 255))
    for i, c in enumerate(colors):
        ang = math.radians(i * 60 - 90)
        draw_heart(ld, 128 + math.cos(ang) * 76, 194 + math.sin(ang) * 32, 14, c, outline=(255, 255, 255, 255))
    draw_heart(ld, 128, 194, 18, (255, 24, 24, 255), outline=(255, 255, 255, 255))
    logo.save(RES / "logo.png")
    print("[OK] upgraded items, 3D pot block textures, armor layers, and logo.png")


def main():
    make_omega_atlas()
    make_tv_expressions()
    make_wild_flowey_textures()
    make_sub_entities_and_video_sprites()
    make_items_blocks_armor_logo()


if __name__ == "__main__":
    main()
