#!/usr/bin/env python3
"""Generate high-poly GeckoLib 4 Bedrock geometry and animation files for Omega Flowey Boss."""

import json
import math
import os
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
GEO_DIR = ROOT / "src/main/resources/assets/omega_flowey_boss/geo"
ANIM_DIR = ROOT / "src/main/resources/assets/omega_flowey_boss/animations"

# UV regions on the 512x512 omega_flowey.png atlas: (u, v, w, h)
UV_TV_METAL   = (0, 0, 128, 128)
UV_TV_SCREEN  = (128, 0, 128, 96)
UV_TV_BEZEL   = (128, 96, 128, 32)
UV_PIPE       = (256, 0, 128, 128)
UV_VINE       = (384, 0, 128, 128)
UV_PINK_FLESH = (0, 128, 128, 128)
UV_TEETH      = (128, 128, 64, 64)
UV_CLAW       = (192, 128, 64, 64)
UV_MOUTH_DARK = (128, 192, 128, 64)
UV_EYE_SCLERA = (256, 128, 128, 128)
UV_LEAF       = (384, 128, 128, 64)
UV_FLYTRAP_IN = (384, 192, 128, 64)
UV_THORN      = (0, 256, 64, 64)
UV_CABLE      = (64, 256, 64, 64)
UV_EYELID     = (128, 256, 128, 64)
UV_IRIS       = (256, 256, 64, 64)
UV_TV_DIAL    = (320, 256, 64, 64)
UV_NOSE_DARK  = (384, 256, 64, 64)


def make_face_uv(region, sub_u=0.0, sub_v=0.0, sub_w=1.0, sub_h=1.0):
    ru, rv, rw, rh = region
    u = round(ru + rw * sub_u, 2)
    v = round(rv + rh * sub_v, 2)
    w = max(1.0, round(rw * sub_w, 2))
    h = max(1.0, round(rh * sub_h, 2))
    return {"uv": [u, v], "uv_size": [w, h]}


def cube(origin, size, region, pivot=None, rotation=None, face_overrides=None, inflate=0.0):
    """Build a Bedrock per-face UV cube dict."""
    faces = {
        "north": make_face_uv(region),
        "south": make_face_uv(region),
        "east":  make_face_uv(region),
        "west":  make_face_uv(region),
        "up":    make_face_uv(region),
        "down":  make_face_uv(region),
    }
    if face_overrides:
        for k, v in face_overrides.items():
            faces[k] = make_face_uv(*v) if isinstance(v, tuple) else v
    c = {
        "origin": [round(origin[0], 3), round(origin[1], 3), round(origin[2], 3)],
        "size":   [round(size[0], 3), round(size[1], 3), round(size[2], 3)],
        "uv":     faces,
    }
    if inflate != 0.0:
        c["inflate"] = round(inflate, 3)
    if pivot is not None:
        c["pivot"] = [round(pivot[0], 3), round(pivot[1], 3), round(pivot[2], 3)]
    if rotation is not None:
        c["rotation"] = [round(rotation[0], 3), round(rotation[1], 3), round(rotation[2], 3)]
    return c


def centered_cube(cx, cy, cz, sx, sy, sz, region, rotation=None, face_overrides=None, inflate=0.0):
    return cube(
        [cx - sx / 2, cy - sy / 2, cz - sz / 2],
        [sx, sy, sz],
        region,
        pivot=[cx, cy, cz] if rotation else None,
        rotation=rotation,
        face_overrides=face_overrides,
        inflate=inflate,
    )


def bone(name, pivot, cubes=None, parent=None, rotation=None):
    b = {"name": name, "pivot": [round(x, 3) for x in pivot]}
    if parent:
        b["parent"] = parent
    if rotation:
        b["rotation"] = [round(x, 3) for x in rotation]
    if cubes:
        b["cubes"] = cubes
    return b


def sample_cubic_bezier(p0, p1, p2, p3, t):
    u = 1 - t
    return tuple(
        u**3 * p0[i] + 3 * u**2 * t * p1[i] + 3 * u * t**2 * p2[i] + t**3 * p3[i]
        for i in range(3)
    )


def tangent_to_rot(dx, dy, dz):
    """Return rough Euler rotation (deg) aligning local +Y or +Z along tangent."""
    horiz = math.sqrt(dx * dx + dz * dz)
    pitch = -math.degrees(math.atan2(dy, max(1e-5, horiz)))
    yaw = math.degrees(math.atan2(dx, dz))
    return [pitch, yaw, 0.0]


def build_pipe_loop(name, parent, p0, p1, p2, p3, segments, radius):
    """Generate a ribbed accordion metallic pipe using alternating wide/narrow segments."""
    cubes = []
    pts = [sample_cubic_bezier(p0, p1, p2, p3, i / segments) for i in range(segments + 1)]
    for i in range(segments):
        a = pts[i]
        b = pts[i + 1]
        mid = [(a[k] + b[k]) / 2 for k in range(3)]
        dx, dy, dz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
        seg_len = max(2.0, math.sqrt(dx * dx + dy * dy + dz * dz) * 1.18)
        r = radius * (1.16 if i % 2 == 0 else 0.90)
        rot = tangent_to_rot(dx, dy, dz)
        sub_v = 0.0 if i % 2 == 0 else 0.5
        fo = {k: (UV_PIPE, 0.0, sub_v, 1.0, 0.5) for k in ("north", "south", "east", "west", "up", "down")}
        cubes.append(centered_cube(mid[0], mid[1], mid[2], r * 2, r * 2, seg_len, UV_PIPE, rotation=rot, face_overrides=fo))
    start = pts[0]
    return bone(name, list(start), cubes, parent=parent)


def build_omega_flowey_geo():
    bones = []
    bones.append(bone("root", [0, 100, 0]))
    bones.append(bone("body", [0, 118, 0], parent="root"))

    # 1. CRT TV UNIT (positioned prominently at top center: y=148..214, z=-18..36)
    tv_cubes = []
    # Main dark steel casing shell
    tv_cubes.append(centered_cube(0, 181, 10, 74, 58, 42, UV_TV_METAL))
    # Rear CRT tube hump
    tv_cubes.append(centered_cube(0, 182, 37, 56, 44, 18, UV_TV_METAL))
    tv_cubes.append(centered_cube(0, 182, 48, 34, 28, 10, UV_TV_METAL))
    tv_cubes.append(centered_cube(0, 182, 54, 18, 16, 6, UV_CABLE))
    # Outer CRT front frame bezel (segmented ring for sculpt depth)
    for bx in range(-36, 37, 12):
        tv_cubes.append(centered_cube(bx, 209, -12, 12.5, 8, 8, UV_TV_BEZEL))
        tv_cubes.append(centered_cube(bx, 153, -12, 12.5, 8, 8, UV_TV_BEZEL))
    for by in range(159, 206, 11):
        tv_cubes.append(centered_cube(-36, by, -12, 8, 12, 8, UV_TV_BEZEL))
        tv_cubes.append(centered_cube(36, by, -12, 8, 12, 8, UV_TV_BEZEL))
    # Control panel strip on bottom/right bezel + rotary dials + buttons
    tv_cubes.append(centered_cube(0, 148, -11, 66, 4.5, 6, UV_TV_BEZEL))
    for i, dx in enumerate([-26, -16, -6, 6, 16, 26]):
        tv_cubes.append(centered_cube(dx, 148, -15, 4.2, 3.2, 2.5, UV_TV_DIAL))
    # Corner screws & rivets
    for sx in (-33, 33):
        for sy in (156, 206):
            tv_cubes.append(centered_cube(sx, sy, -16.2, 3, 3, 1.5, UV_TV_DIAL))
    # Side cooling vent louvers (left & right)
    for side in (-1, 1):
        for vy in range(160, 204, 6):
            tv_cubes.append(centered_cube(side * 37.8, vy, 8, 1.8, 2.2, 28, UV_CABLE))
        # Metal side brackets holding the upper pipes
        tv_cubes.append(centered_cube(side * 38.5, 194, -2, 6, 16, 16, UV_TV_DIAL))
        tv_cubes.append(centered_cube(side * 38.5, 168, -2, 6, 16, 16, UV_TV_DIAL))
    # Top reinforcement ribs & steel neck collar
    for rx in (-26, -13, 0, 13, 26):
        tv_cubes.append(centered_cube(rx, 211.5, 10, 4, 3, 38, UV_TV_BEZEL))
    tv_cubes.append(centered_cube(0, 146, 8, 36, 8, 26, UV_CABLE))
    tv_cubes.append(centered_cube(0, 142, 4, 28, 6, 20, UV_TV_DIAL))
    # Rear cooling fan grille
    for fy in range(166, 200, 7):
        tv_cubes.append(centered_cube(0, fy, 57.5, 22, 2, 1.5, UV_TV_DIAL))
    # Glowing indicator LEDs
    tv_cubes.append(centered_cube(-31, 148, -16, 2.4, 2.4, 1.0, UV_THORN))
    tv_cubes.append(centered_cube(31, 148, -16, 2.4, 2.4, 1.0, UV_THORN))
    # Side handle rails
    for side in (-1, 1):
        tv_cubes.append(centered_cube(side * 40, 181, 20, 3, 24, 4, UV_TV_DIAL))
        tv_cubes.append(centered_cube(side * 38, 192, 20, 5, 3, 4, UV_TV_DIAL))
        tv_cubes.append(centered_cube(side * 38, 170, 20, 5, 3, 4, UV_TV_DIAL))
    # Corner bumpers
    for sx in (-37, 37):
        for sy in (152, 210):
            for sz in (-10, 30):
                tv_cubes.append(centered_cube(sx, sy, sz, 4.5, 4.5, 4.5, UV_CABLE))
    # Bottom vent bars
    for vx in range(-22, 23, 11):
        tv_cubes.append(centered_cube(vx, 151, 14, 7, 2, 18, UV_CABLE))
    # Extra side cable sockets
    for side in (-1, 1):
        for sy in (162, 175, 188, 200):
            tv_cubes.append(centered_cube(side * 38.5, sy, 26, 4, 4, 4, UV_TV_DIAL))
    bones.append(bone("tv_unit", [0, 152, 8], tv_cubes, parent="body"))

    # TV screen plate (dedicated bone for dynamic expression texture swap!)
    tv_screen_cubes = [
        centered_cube(0, 181, -13.6, 62, 48, 1.6, UV_TV_SCREEN,
                      face_overrides={"north": (UV_TV_SCREEN, 0.0, 0.0, 1.0, 1.0)}),
        centered_cube(0, 181, -12.4, 64, 50, 1.2, UV_CABLE),
    ]
    bones.append(bone("tv_screen", [0, 181, -13], tv_screen_cubes, parent="tv_unit"))

    # TV V-antenna (rabbit ears)
    ant_cubes = []
    ant_cubes.append(centered_cube(0, 213, 6, 14, 6, 10, UV_TV_DIAL))
    for side in (-1, 1):
        for s in range(6):
            ax = side * (4 + s * 4.5)
            ay = 216 + s * 6.2
            ant_cubes.append(centered_cube(ax, ay, 6, 2.2, 8.0, 2.2, UV_PIPE, rotation=[0, 0, -side * 35]))
        ant_cubes.append(centered_cube(side * 30, 250, 6, 4.5, 4.5, 4.5, UV_THORN))
    bones.append(bone("tv_antenna", [0, 213, 6], ant_cubes, parent="tv_unit"))

    # 2. UPPER DARK CABLES / WIRES fanning behind TV like Photoshop Flowey backdrop
    for side in (-1, 1):
        w_cubes = []
        for idx, (x_end, y_end, r) in enumerate([
            (side * 125, 224, 5.2),
            (side * 112, 206, 4.6),
            (side * 138, 184, 5.0),
            (side * 96,  234, 4.2),
        ]):
            pts = [
                sample_cubic_bezier(
                    (side * 24, 178 - idx * 8, 28),
                    (side * (55 + idx * 8), 215 - idx * 6, 42),
                    (side * (90 + idx * 6), y_end + 10, 38),
                    (x_end, y_end - 8, 26),
                    t / 6.0,
                )
                for t in range(7)
            ]
            for j in range(6):
                a, b = pts[j], pts[j + 1]
                mid = [(a[k] + b[k]) / 2 for k in range(3)]
                dx, dy, dz = b[0] - a[0], b[1] - a[1], b[2] - a[2]
                ln = max(4.0, math.sqrt(dx * dx + dy * dy + dz * dz) * 1.15)
                w_cubes.append(centered_cube(mid[0], mid[1], mid[2], r * 2, r * 2, ln, UV_CABLE, rotation=tangent_to_rot(dx, dy, dz)))
        bones.append(bone(f"upper_wires_{'left' if side < 0 else 'right'}", [side * 28, 178, 28], w_cubes, parent="body"))

    # 3. SIX RIBBED METALLIC ACCORDION PIPES (3 left, 3 right = 6 x 34 = 204 cubes)
    for side_name, s in (("left", -1), ("right", 1)):
        # Upper arch curling from behind TV down to outer eye
        bones.append(build_pipe_loop(
            f"pipe_upper_{side_name}", "body",
            (s * 34, 186, 12),
            (s * 78, 212, 6),
            (s * 102, 168, 2),
            (s * 68, 152, -4),
            segments=34, radius=7.0,
        ))
        # Middle loop wrapping outer realistic eye
        bones.append(build_pipe_loop(
            f"pipe_mid_{side_name}", "body",
            (s * 36, 166, 6),
            (s * 98, 170, -6),
            (s * 98, 122, -6),
            (s * 42, 132, -2),
            segments=34, radius=7.6,
        ))
        # Lower dramatic loop curling beneath the pink jaw
        bones.append(build_pipe_loop(
            f"pipe_lower_{side_name}", "body",
            (s * 38, 130, 0),
            (s * 88, 92, -6),
            (s * 64, 52, -6),
            (s * 22, 72, -2),
            segments=34, radius=7.2,
        ))

    # 4. MASSIVE HORIZONTAL THORNY GREEN TRUNK (x=-156..+156, y≈118..146)
    trunk_cubes = []
    for i in range(28):
        t = i / 27.0
        tx = -152 + t * 304
        # Slight menacing arc curving slightly down near center and up near shoulders
        ty = 122 + abs(t - 0.5) * 28.0 + math.sin(t * math.pi * 2) * 3.0
        tz = 10 + abs(t - 0.5) * 14.0
        rad = 13.5 + math.sin(t * math.pi) * 4.5
        trunk_cubes.append(centered_cube(tx, ty, tz, 14.5, rad * 1.9, rad * 1.7, UV_VINE, rotation=[0, 0, (t - 0.5) * 12]))
        # Red crimson thorns sprouting along top and bottom
        if i % 2 == 0:
            trunk_cubes.append(centered_cube(tx, ty + rad + 4.5, tz - 4, 3.6, 11.0, 4.0, UV_THORN, rotation=[-18, 0, (t - 0.5) * 40]))
            trunk_cubes.append(centered_cube(tx, ty - rad - 4.0, tz - 5, 3.8, 10.5, 4.0, UV_THORN, rotation=[18, 0, -(t - 0.5) * 35]))
        # Hanging green foliage clusters along bottom edge
        if i % 3 == 1:
            trunk_cubes.append(centered_cube(tx + 2, ty - rad - 10, tz - 2, 10, 14, 2.5, UV_LEAF, rotation=[10, 18 * (1 if i % 2 else -1), 0]))
        if i % 4 == 0:
            trunk_cubes.append(centered_cube(tx - 3, ty - rad - 16, tz + 3, 8, 12, 2.2, UV_LEAF, rotation=[-8, -15, 10]))
        # Extra gnarly vine bark ridges
        if i % 3 == 0:
            trunk_cubes.append(centered_cube(tx, ty + 2, tz - rad * 0.9, 10, 7, 5, UV_VINE))
    bones.append(bone("trunk_horizontal", [0, 124, 12], trunk_cubes, parent="body"))

    # 5. LEFT & RIGHT GIANT VINE ARMS + CLAWS + VENUS FLYTRAP JAWS (106 cubes each)
    for side_name, s in (("left", -1), ("right", 1)):
        arm_root_x = s * 114
        arm_cubes = []
        # Thick downward curved organic vine arm (14 segments)
        for seg in range(14):
            t = seg / 13.0
            ax = arm_root_x + s * math.sin(t * math.pi) * 18.0 - s * t * 14.0
            ay = 122 - t * 88.0
            az = 6 - math.sin(t * math.pi * 0.8) * 18.0
            w = 22.0 + math.sin(t * math.pi) * 8.0
            arm_cubes.append(centered_cube(ax, ay, az, w, 11.0, w * 0.92, UV_VINE, rotation=[12 * t, 0, s * (1 - t) * 16]))
            # Knobby green warts & bumps
            arm_cubes.append(centered_cube(ax + s * (w * 0.45), ay + 1, az - 4, 6.5, 6.0, 6.0, UV_VINE))
            arm_cubes.append(centered_cube(ax - s * (w * 0.42), ay - 1, az - 5, 5.5, 5.0, 5.5, UV_VINE))
            # Thorns jutting outward
            if seg % 2 == 0:
                arm_cubes.append(centered_cube(ax + s * (w * 0.62), ay, az - 2, 9.5, 3.8, 3.8, UV_THORN, rotation=[0, 0, s * -22]))
                arm_cubes.append(centered_cube(ax, ay, az - w * 0.56, 3.8, 3.8, 9.5, UV_THORN, rotation=[25, 0, 0]))
            # Hanging trailing vine leaves
            if seg < 9:
                arm_cubes.append(centered_cube(ax - s * (w * 0.55), ay - 4, az + 2, 9.0, 12.0, 2.2, UV_LEAF, rotation=[0, 18 * s, s * 12]))
            if seg % 3 == 0:
                arm_cubes.append(centered_cube(ax + s * 4, ay - 6, az + w * 0.46, 8.5, 11.0, 2.2, UV_LEAF, rotation=[15, 0, -s * 8]))
        bones.append(bone(f"{side_name}_arm_vine", [arm_root_x, 120, 6], arm_cubes, parent="trunk_horizontal"))

        # Giant hand wrist & 3 crimson segmented claws pointing forward/inward
        hand_x = arm_root_x - s * 12.0
        hand_y = 32.0
        hand_z = -12.0
        claw_cubes = [
            centered_cube(hand_x, hand_y + 4, hand_z, 26, 14, 22, UV_VINE),
            centered_cube(hand_x, hand_y - 2, hand_z - 6, 24, 10, 16, UV_VINE),
        ]
        for ci, ox in enumerate((-9.5, 0.0, 9.5)):
            len_mul = 1.15 if ci == 1 else 0.92
            cx = hand_x + ox - s * (2.5 if ci == 1 else 0)
            claw_cubes.append(centered_cube(cx, hand_y - 7, hand_z - 14 * len_mul, 6.8, 7.5, 12.0 * len_mul, UV_CLAW, rotation=[22, -s * 12, 0]))
            claw_cubes.append(centered_cube(cx - s * 1.5, hand_y - 11, hand_z - 23 * len_mul, 5.2, 5.5, 11.0 * len_mul, UV_CLAW, rotation=[34, -s * 18, 0]))
            claw_cubes.append(centered_cube(cx - s * 3.0, hand_y - 16, hand_z - 31 * len_mul, 3.4, 3.6, 9.5 * len_mul, UV_THORN, rotation=[45, -s * 22, 0]))
        bones.append(bone(f"{side_name}_claws", [hand_x, hand_y + 4, hand_z], claw_cubes, parent=f"{side_name}_arm_vine"))

        # Venus Flytrap jaws (scaled/hidden in idle, opened wide during flytrap_inhale attack!)
        upper_jaw = [
            centered_cube(hand_x, hand_y + 12, hand_z - 18, 30, 6, 28, UV_FLYTRAP_IN),
            centered_cube(hand_x, hand_y + 15, hand_z - 18, 32, 4, 30, UV_VINE),
        ]
        lower_jaw = [
            centered_cube(hand_x, hand_y - 12, hand_z - 18, 30, 6, 28, UV_FLYTRAP_IN),
            centered_cube(hand_x, hand_y - 15, hand_z - 18, 32, 4, 30, UV_VINE),
        ]
        for tx in range(-12, 13, 6):
            upper_jaw.append(centered_cube(hand_x + tx, hand_y + 6, hand_z - 30, 2.2, 8.5, 2.2, UV_TEETH, rotation=[-20, 0, 0]))
            lower_jaw.append(centered_cube(hand_x + tx, hand_y - 6, hand_z - 30, 2.2, 8.5, 2.2, UV_TEETH, rotation=[20, 0, 0]))
        for tz in (-26, -18, -10):
            upper_jaw.append(centered_cube(hand_x - 14, hand_y + 6, hand_z + tz + 18 - 18, 2.2, 7.5, 2.2, UV_TEETH))
            upper_jaw.append(centered_cube(hand_x + 14, hand_y + 6, hand_z + tz + 18 - 18, 2.2, 7.5, 2.2, UV_TEETH))
            lower_jaw.append(centered_cube(hand_x - 14, hand_y - 6, hand_z + tz + 18 - 18, 2.2, 7.5, 2.2, UV_TEETH))
            lower_jaw.append(centered_cube(hand_x + 14, hand_y - 6, hand_z + tz + 18 - 18, 2.2, 7.5, 2.2, UV_TEETH))
        bones.append(bone(f"{side_name}_flytrap_upper", [hand_x, hand_y + 2, hand_z - 4], upper_jaw, parent=f"{side_name}_arm_vine"))
        bones.append(bone(f"{side_name}_flytrap_lower", [hand_x, hand_y - 2, hand_z - 4], lower_jaw, parent=f"{side_name}_arm_vine"))

    # 6. CENTRAL FLESHY PINK JAW / NOSE / TEETH MAW (78 cubes)
    jaw_base_cubes = [
        # Upper fleshy nose bridge and cheeks
        centered_cube(0, 128, -2, 34, 24, 26, UV_PINK_FLESH),
        centered_cube(0, 138, -8, 26, 16, 20, UV_PINK_FLESH),
        centered_cube(0, 122, -13, 20, 14, 14, UV_PINK_FLESH),
        # Dark nostrils
        centered_cube(-6, 133, -17, 5.5, 11, 5, UV_NOSE_DARK, rotation=[0, 0, -24]),
        centered_cube(6, 133, -17, 5.5, 11, 5, UV_NOSE_DARK, rotation=[0, 0, 24]),
        # Deep dark vertical throat cavity
        centered_cube(0, 86, 6, 18, 66, 16, UV_MOUTH_DARK),
        centered_cube(0, 112, 0, 24, 18, 16, UV_MOUTH_DARK),
        # Cheek/temple fleshy folds flanking inner eyes
        centered_cube(-22, 122, -4, 14, 22, 20, UV_PINK_FLESH, rotation=[0, 14, 10]),
        centered_cube(22, 122, -4, 14, 22, 20, UV_PINK_FLESH, rotation=[0, -14, -10]),
        # Inner upper gums
        centered_cube(-12, 108, -10, 10, 10, 12, UV_PINK_FLESH),
        centered_cube(12, 108, -10, 10, 10, 12, UV_PINK_FLESH),
        # Organic backing bulge
        centered_cube(0, 104, 18, 42, 54, 20, UV_PINK_FLESH),
        centered_cube(0, 132, 18, 48, 26, 20, UV_PINK_FLESH),
        centered_cube(0, 74, 14, 30, 24, 18, UV_PINK_FLESH),
        # Upper fleshy lip folds
        centered_cube(-15, 118, -14, 12, 10, 8, UV_PINK_FLESH, rotation=[0, 0, 18]),
        centered_cube(15, 118, -14, 12, 10, 8, UV_PINK_FLESH, rotation=[0, 0, -18]),
        centered_cube(0, 116, -15, 14, 8, 8, UV_PINK_FLESH),
        # Neck flesh roots
        centered_cube(-10, 140, 10, 10, 16, 14, UV_PINK_FLESH),
        centered_cube(10, 140, 10, 10, 16, 14, UV_PINK_FLESH),
        centered_cube(0, 143, 4, 14, 12, 12, UV_PINK_FLESH),
        # Extra cheek muscle ridges
        centered_cube(-28, 114, -2, 8, 18, 14, UV_PINK_FLESH),
        centered_cube(28, 114, -2, 8, 18, 14, UV_PINK_FLESH),
    ]
    bones.append(bone("center_jaw_face", [0, 126, 2], jaw_base_cubes, parent="body"))

    # Left & Right vertical mandible pincers (iconic split pink maw with sharp teeth!)
    for side_name, s in (("left", -1), ("right", 1)):
        m_cubes = []
        # Tapered fleshy vertical jaw segments
        for seg in range(7):
            t = seg / 6.0
            mx = s * (16.5 - t * 4.5)
            my = 104 - t * 56.0
            mz = -8 + t * 2.0
            mw = 12.5 - t * 4.5
            m_cubes.append(centered_cube(mx, my, mz, mw, 10.5, 18.0 - t * 5.0, UV_PINK_FLESH, rotation=[0, s * -10, s * 6]))
            # Flesh outer bevel
            m_cubes.append(centered_cube(mx + s * (mw * 0.42), my, mz + 3, 5.0, 9.5, 12.0 - t * 3.0, UV_PINK_FLESH))
            # White jagged teeth lining the INNER edge of the vertical maw!
            if seg < 6:
                m_cubes.append(centered_cube(mx - s * (mw * 0.55), my + 1.5, mz - 3.5, 6.2, 4.2, 4.2, UV_TEETH, rotation=[0, 0, s * 8]))
                m_cubes.append(centered_cube(mx - s * (mw * 0.52), my - 3.0, mz - 2.0, 5.5, 3.8, 3.8, UV_TEETH, rotation=[0, 0, -s * 6]))
        # Sharp fleshy fang tip at bottom
        m_cubes.append(centered_cube(s * 11.5, 41, -7, 5.2, 10.0, 6.5, UV_PINK_FLESH, rotation=[0, 0, -s * 14]))
        bones.append(bone(f"jaw_{side_name}", [s * 18, 108, -6], m_cubes, parent="center_jaw_face"))

    # 7. FOUR REALISTIC BLOODSHOT EYES (2 outer big eyes, 2 inner jaw eyes = 4 x 14 = 56 cubes)
    eye_specs = [
        ("eye_outer_left",  -54, 152, -10, 26, 18, 14),
        ("eye_outer_right",  54, 152, -10, 26, 18, 14),
        ("eye_inner_left",  -25, 118, -14, 15, 20, 12),
        ("eye_inner_right",  25, 118, -14, 15, 20, 12),
    ]
    for ename, ex, ey, ez, ew, eh, ed in eye_specs:
        ec = [
            # Eyeball sclera main mass
            centered_cube(ex, ey, ez, ew * 0.88, eh * 0.86, ed * 0.85, UV_EYE_SCLERA,
                          face_overrides={"north": (UV_EYE_SCLERA, 0.0, 0.0, 1.0, 1.0)}),
            # Forward iris/pupil disc (flat relief so it can look scary & sharp)
            centered_cube(ex, ey, ez - ed * 0.45, ew * 0.36, eh * 0.46, 1.4, UV_IRIS,
                          face_overrides={"north": (UV_IRIS, 0.0, 0.0, 1.0, 1.0)}),
            # Upper/lower/left/right fleshy eyelid frame (12 cubes)
            centered_cube(ex, ey + eh * 0.46, ez - 1, ew * 1.04, eh * 0.18, ed * 0.92, UV_EYELID),
            centered_cube(ex, ey - eh * 0.46, ez - 1, ew * 1.04, eh * 0.18, ed * 0.92, UV_EYELID),
            centered_cube(ex - ew * 0.48, ey, ez - 1, ew * 0.16, eh * 0.82, ed * 0.9, UV_EYELID),
            centered_cube(ex + ew * 0.48, ey, ez - 1, ew * 0.16, eh * 0.82, ed * 0.9, UV_EYELID),
            # Corner folds
            centered_cube(ex - ew * 0.42, ey + eh * 0.38, ez - 1.5, ew * 0.22, eh * 0.22, ed * 0.85, UV_PINK_FLESH),
            centered_cube(ex + ew * 0.42, ey + eh * 0.38, ez - 1.5, ew * 0.22, eh * 0.22, ed * 0.85, UV_PINK_FLESH),
            centered_cube(ex - ew * 0.42, ey - eh * 0.38, ez - 1.5, ew * 0.22, eh * 0.22, ed * 0.85, UV_PINK_FLESH),
            centered_cube(ex + ew * 0.42, ey - eh * 0.38, ez - 1.5, ew * 0.22, eh * 0.22, ed * 0.85, UV_PINK_FLESH),
            # Eye socket backing
            centered_cube(ex, ey, ez + ed * 0.45, ew * 1.05, eh * 1.02, 4.0, UV_CABLE),
            # Outer rim bevels
            centered_cube(ex, ey + eh * 0.56, ez + 1, ew * 0.72, 3.0, ed * 0.72, UV_PINK_FLESH),
            centered_cube(ex, ey - eh * 0.56, ez + 1, ew * 0.72, 3.0, ed * 0.72, UV_PINK_FLESH),
            # Creepy under-eye shadow bar
            centered_cube(ex, ey - eh * 0.36, ez - ed * 0.42, ew * 0.76, 2.0, 1.5, UV_MOUTH_DARK),
        ]
        bones.append(bone(ename, [ex, ey, ez], ec, parent="body"))

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.omega_flowey",
                "texture_width": 512,
                "texture_height": 512,
                "visible_bounds_width": 24,
                "visible_bounds_height": 18,
                "visible_bounds_offset": [0, 8, 0],
            },
            "bones": bones,
        }],
    }


def build_wild_flowey_geo():
    """Cute Flowey modeled after flowey_fig.png (~68 cubes, 128x128 texture)."""
    # Regions on 128x128 wild_flowey.png
    U_PETAL = (0, 0, 32, 32)
    U_FACE  = (32, 0, 32, 32)
    U_HEAD  = (64, 0, 32, 32)
    U_STEM  = (96, 0, 32, 32)
    U_LEAF  = (0, 32, 32, 32)
    U_GRASS = (32, 32, 32, 32)
    U_DIRT  = (64, 32, 32, 32)

    bones = [bone("root", [0, 0, 0])]
    # Mound base (dirt + grass tuft rings)
    base_cubes = [
        centered_cube(0, 1.5, 0, 14, 3, 14, U_DIRT),
        centered_cube(0, 2.8, 0, 10, 1.6, 10, U_GRASS),
    ]
    for a in range(8):
        ang = a * math.pi / 4
        base_cubes.append(centered_cube(math.cos(ang) * 5.2, 3.2, math.sin(ang) * 5.2, 2.4, 2.2, 2.4, U_GRASS, rotation=[0, math.degrees(ang), 0]))
    bones.append(bone("base", [0, 0, 0], base_cubes, parent="root"))

    # Curved green stem (10 segments)
    stem_cubes = []
    for i in range(10):
        t = i / 9.0
        sx = math.sin(t * math.pi * 1.1) * 1.4
        sy = 3.5 + t * 13.0
        stem_cubes.append(centered_cube(sx, sy, 0, 2.4, 2.0, 2.4, U_STEM))
    # Two leaves
    for side in (-1, 1):
        for seg in range(4):
            stem_cubes.append(centered_cube(side * (2.2 + seg * 1.3), 7.5 + seg * 0.4, 0, 1.6, 0.8, 2.8 - seg * 0.4, U_LEAF, rotation=[0, 0, side * 12]))
    bones.append(bone("stem", [0, 3, 0], stem_cubes, parent="root"))

    # Head disc + 6 rounded yellow petals (6 cubes per petal = 36 cubes!)
    head_cubes = [
        centered_cube(0, 20.5, 0, 10.5, 8.8, 3.4, U_HEAD),
        centered_cube(0, 20.5, 0, 9.0, 9.6, 3.0, U_HEAD),
        centered_cube(0, 20.5, 0, 11.4, 7.2, 2.8, U_HEAD),
    ]
    for p in range(6):
        ang = math.radians(p * 60 + 30)
        for step, (dist, pw, ph) in enumerate([(5.2, 5.2, 5.0), (7.6, 6.2, 5.6), (9.6, 4.6, 4.4)]):
            px = math.cos(ang) * dist
            py = 20.5 + math.sin(ang) * dist * 0.92
            head_cubes.append(centered_cube(px, py, 0.3, pw, ph, 2.2, U_PETAL, rotation=[0, 0, math.degrees(ang)]))
            head_cubes.append(centered_cube(px, py, -0.1, pw * 0.85, ph * 0.85, 1.8, U_PETAL, rotation=[0, 0, math.degrees(ang)]))
    bones.append(bone("head", [0, 16.5, 0], head_cubes, parent="stem"))

    # Dynamic expression face plate
    face_cubes = [
        centered_cube(0, 20.5, -1.9, 9.6, 7.8, 0.6, U_FACE,
                      face_overrides={"north": (U_FACE, 0.0, 0.0, 1.0, 1.0)})
    ]
    bones.append(bone("wild_face", [0, 20.5, -1.9], face_cubes, parent="head"))

    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.wild_flowey",
                "texture_width": 128,
                "texture_height": 128,
                "visible_bounds_width": 3,
                "visible_bounds_height": 3,
                "visible_bounds_offset": [0, 1.2, 0],
            },
            "bones": bones,
        }],
    }


def build_flowey_nuke_geo():
    """Atomic bomb with Flowey grin (~36 cubes)."""
    U_BODY = (0, 0, 32, 32)
    U_FACE = (32, 0, 32, 32)
    U_FIN  = (0, 32, 32, 32)
    cubes = [
        centered_cube(0, 14, 0, 10, 16, 10, U_BODY),
        centered_cube(0, 14, 0, 12, 11, 12, U_BODY),
        centered_cube(0, 22, 0, 8, 5, 8, U_BODY),
        centered_cube(0, 25, 0, 5, 4, 5, U_FIN),
        centered_cube(0, 6, 0, 8, 5, 8, U_BODY),
        centered_cube(0, 3, 0, 6, 4, 6, U_FIN),
        centered_cube(0, 1.5, 0, 3.5, 3, 3.5, U_FIN),
        centered_cube(0, 14, -6.2, 8.5, 8.5, 0.8, U_FACE,
                      face_overrides={"north": (U_FACE, 0.0, 0.0, 1.0, 1.0)}),
    ]
    for a in range(4):
        ang = a * math.pi / 2
        fx, fz = math.cos(ang) * 5.2, math.sin(ang) * 5.2
        cubes.append(centered_cube(fx, 26, fz, 1.5, 9, 5.5, U_FIN, rotation=[0, math.degrees(ang) + 90, 0]))
        cubes.append(centered_cube(fx * 1.15, 29.5, fz * 1.15, 1.5, 4, 6.5, U_FIN, rotation=[0, math.degrees(ang) + 90, 0]))
    for r in range(8):
        ang = r * math.pi / 4
        cubes.append(centered_cube(math.cos(ang) * 5.6, 18.5, math.sin(ang) * 5.6, 2.0, 1.6, 2.0, U_FIN))
        cubes.append(centered_cube(math.cos(ang) * 5.6, 9.5, math.sin(ang) * 5.6, 2.0, 1.6, 2.0, U_FIN))
        cubes.append(centered_cube(math.cos(ang) * 4.2, 23.0, math.sin(ang) * 4.2, 1.5, 1.2, 1.5, U_BODY))
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.flowey_nuke",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2,
                "visible_bounds_height": 3,
                "visible_bounds_offset": [0, 1.0, 0],
            },
            "bones": [bone("root", [0, 14, 0], cubes)],
        }],
    }


def build_chomper_head_geo():
    """Serrated vine chomper ball head (video 03:18, ~44 cubes)."""
    U_VINE = (0, 0, 32, 32)
    U_MOUTH = (32, 0, 32, 32)
    U_TEETH = (0, 32, 32, 32)
    upper = [centered_cube(0, 12, 0, 16, 8, 16, U_VINE), centered_cube(0, 16, 0, 12, 4, 12, U_VINE), centered_cube(0, 8.2, -1, 14, 1.5, 14, U_MOUTH)]
    lower = [centered_cube(0, 4, 0, 16, 8, 16, U_VINE), centered_cube(0, 0.5, 0, 12, 3, 12, U_VINE), centered_cube(0, 7.8, -1, 14, 1.5, 14, U_MOUTH)]
    for x in range(-6, 7, 3):
        upper.append(centered_cube(x, 6.8, -7.2, 1.8, 3.0, 1.6, U_TEETH))
        lower.append(centered_cube(x, 9.2, -7.2, 1.8, 3.0, 1.6, U_TEETH))
        upper.append(centered_cube(x, 12.5, 8.2, 2.5, 2.5, 2.5, U_VINE))
        lower.append(centered_cube(x, 3.5, 8.2, 2.5, 2.5, 2.5, U_VINE))
    for i in range(4):
        s = -1 if i % 2 == 0 else 1
        y_off = 12 if i < 2 else 4
        (upper if i < 2 else lower).append(centered_cube(s * 9.0, y_off, -2, 3.0, 3.0, 8.0, U_VINE))
        (upper if i < 2 else lower).append(centered_cube(s * 9.0, y_off, 4, 2.6, 2.6, 3.5, U_TEETH))
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.chomper_head",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2,
                "visible_bounds_height": 2,
                "visible_bounds_offset": [0, 0.5, 0],
            },
            "bones": [
                bone("root", [0, 8, 0]),
                bone("jaw_top", [0, 8, 6], upper, parent="root"),
                bone("jaw_bottom", [0, 8, 6], lower, parent="root"),
            ],
        }],
    }


def make_omega_animations():
    def loop(length, bones):
        return {"loop": True, "animation_length": length, "bones": bones}

    def once(length, bones):
        return {"loop": "hold_on_last_frame", "animation_length": length, "bones": bones}

    idle = loop(4.0, {
        "body": {
            "position": {"0.0": [0, 0, 0], "1.0": [0, 6, 0], "2.0": [0, 0, 0], "3.0": [0, -5, 0], "4.0": [0, 0, 0]},
            "rotation": {"0.0": [0, 0, -1.5], "2.0": [0, 0, 1.5], "4.0": [0, 0, -1.5]},
        },
        "tv_unit": {
            "rotation": {"0.0": [0, 0, -2], "1.0": [2, 0, 0], "2.0": [0, 0, 2], "3.0": [-2, 0, 0], "4.0": [0, 0, -2]},
        },
        "left_arm_vine": {
            "rotation": {"0.0": [0, 0, -4], "2.0": [4, 0, 4], "4.0": [0, 0, -4]},
        },
        "right_arm_vine": {
            "rotation": {"0.0": [4, 0, 4], "2.0": [0, 0, -4], "4.0": [4, 0, 4]},
        },
        "left_flytrap_upper": {"scale": {"0.0": [0, 0, 0]}},
        "left_flytrap_lower": {"scale": {"0.0": [0, 0, 0]}},
        "right_flytrap_upper": {"scale": {"0.0": [0, 0, 0]}},
        "right_flytrap_lower": {"scale": {"0.0": [0, 0, 0]}},
        "jaw_left": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, 5], "4.0": [0, 0, 0]}},
        "jaw_right": {"rotation": {"0.0": [0, 0, 0], "2.0": [0, 0, -5], "4.0": [0, 0, 0]}},
    })
    laugh = loop(0.5, {
        "tv_unit": {"position": {"0.0": [0, 0, 0], "0.12": [0, 5, -3], "0.25": [0, -3, 0], "0.37": [0, 6, -3], "0.5": [0, 0, 0]},
                    "rotation": {"0.0": [-6, 0, -5], "0.25": [6, 0, 5], "0.5": [-6, 0, -5]}},
        "jaw_left": {"rotation": {"0.0": [0, 0, 18], "0.25": [0, 0, 4], "0.5": [0, 0, 18]}},
        "jaw_right": {"rotation": {"0.0": [0, 0, -18], "0.25": [0, 0, -4], "0.5": [0, 0, -18]}},
        "left_arm_vine": {"rotation": {"0.0": [-10, 0, -12], "0.25": [6, 0, 4], "0.5": [-10, 0, -12]}},
        "right_arm_vine": {"rotation": {"0.0": [-10, 0, 12], "0.25": [6, 0, -4], "0.5": [-10, 0, 12]}},
    })
    flamethrower = loop(1.0, {
        "center_jaw_face": {"rotation": {"0.0": [0, -12, 0], "0.5": [0, 12, 0], "1.0": [0, -12, 0]}},
        "jaw_left": {"rotation": {"0.0": [0, 0, 26], "0.5": [0, 0, 32], "1.0": [0, 0, 26]}},
        "jaw_right": {"rotation": {"0.0": [0, 0, -26], "0.5": [0, 0, -32], "1.0": [0, 0, -26]}},
        "tv_unit": {"rotation": {"0.0": [-4, -8, 0], "0.5": [-4, 8, 0], "1.0": [-4, -8, 0]}},
    })
    shuriken_burst = loop(0.8, {
        "eye_inner_left": {"scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.3, 1.2], "0.8": [1, 1, 1]}},
        "eye_inner_right": {"scale": {"0.0": [1, 1, 1], "0.2": [1.3, 1.3, 1.2], "0.8": [1, 1, 1]}},
        "jaw_left": {"rotation": {"0.0": [0, 0, 14], "0.4": [0, 0, 24], "0.8": [0, 0, 14]}},
        "jaw_right": {"rotation": {"0.0": [0, 0, -14], "0.4": [0, 0, -24], "0.8": [0, 0, -14]}},
    })
    pellet_ring = loop(1.2, {
        "body": {"position": {"0.0": [0, 0, 0], "0.6": [0, 10, 0], "1.2": [0, 0, 0]}},
        "left_arm_vine": {"rotation": {"0.0": [-22, 0, -18], "0.6": [-32, 0, -28], "1.2": [-22, 0, -18]}},
        "right_arm_vine": {"rotation": {"0.0": [-22, 0, 18], "0.6": [-32, 0, 28], "1.2": [-22, 0, 18]}},
    })
    nuke_drop = loop(1.0, {
        "body": {"position": {"0.0": [0, 8, 0], "0.2": [0, 14, 0], "0.6": [0, 4, 0], "1.0": [0, 8, 0]}},
        "tv_unit": {"rotation": {"0.0": [-10, 0, 0], "0.5": [8, 0, 0], "1.0": [-10, 0, 0]}},
    })
    vine_thrust = loop(0.9, {
        "left_arm_vine": {"rotation": {"0.0": [-35, 10, -8], "0.45": [-55, -10, 8], "0.9": [-35, 10, -8]}},
        "right_arm_vine": {"rotation": {"0.0": [-55, 10, -8], "0.45": [-35, -10, 8], "0.9": [-55, 10, -8]}},
    })
    flytrap_inhale = loop(0.9, {
        "left_claws": {"scale": {"0.0": [0, 0, 0]}},
        "right_claws": {"scale": {"0.0": [0, 0, 0]}},
        "left_flytrap_upper": {"scale": {"0.0": [1.1, 1.1, 1.1]}, "rotation": {"0.0": [-38, 0, 0], "0.45": [-14, 0, 0], "0.9": [-38, 0, 0]}},
        "left_flytrap_lower": {"scale": {"0.0": [1.1, 1.1, 1.1]}, "rotation": {"0.0": [38, 0, 0], "0.45": [14, 0, 0], "0.9": [38, 0, 0]}},
        "right_flytrap_upper": {"scale": {"0.0": [1.1, 1.1, 1.1]}, "rotation": {"0.0": [-38, 0, 0], "0.45": [-14, 0, 0], "0.9": [-38, 0, 0]}},
        "right_flytrap_lower": {"scale": {"0.0": [1.1, 1.1, 1.1]}, "rotation": {"0.0": [38, 0, 0], "0.45": [14, 0, 0], "0.9": [38, 0, 0]}},
        "left_arm_vine": {"rotation": {"0.0": [-18, 22, 0]}},
        "right_arm_vine": {"rotation": {"0.0": [-18, -22, 0]}},
    })
    chomper_launch = loop(0.8, {
        "left_arm_vine": {"rotation": {"0.0": [-24, 0, -14], "0.4": [10, 0, 6], "0.8": [-24, 0, -14]}},
        "right_arm_vine": {"rotation": {"0.0": [10, 0, -6], "0.4": [-24, 0, 14], "0.8": [10, 0, -6]}},
    })
    finger_gun = loop(0.6, {
        "left_arm_vine": {"rotation": {"0.0": [-10, 0, -40], "0.3": [-10, 0, -46], "0.6": [-10, 0, -40]}},
        "right_arm_vine": {"rotation": {"0.0": [-10, 0, 40], "0.3": [-10, 0, 46], "0.6": [-10, 0, 40]}},
    })
    hyper_laser = loop(0.4, {
        "jaw_left": {"rotation": {"0.0": [0, 0, 38], "0.2": [0, 0, 42], "0.4": [0, 0, 38]}},
        "jaw_right": {"rotation": {"0.0": [0, 0, -38], "0.2": [0, 0, -42], "0.4": [0, 0, -38]}},
        "tv_unit": {"position": {"0.0": [0, 2, -2], "0.1": [2, -2, -2], "0.2": [-2, 1, -2], "0.3": [1, -1, -2], "0.4": [0, 2, -2]}},
        "body": {"position": {"0.0": [0, 0, 0], "0.2": [0, 0, 4], "0.4": [0, 0, 0]}},
    })
    soul_barrier = loop(2.0, {
        "body": {"position": {"0.0": [0, 16, 0], "1.0": [0, 22, 0], "2.0": [0, 16, 0]}},
        "left_arm_vine": {"rotation": {"0.0": [15, 0, -28], "1.0": [22, 0, -34], "2.0": [15, 0, -28]}},
        "right_arm_vine": {"rotation": {"0.0": [15, 0, 28], "1.0": [22, 0, 34], "2.0": [15, 0, 28]}},
        "tv_unit": {"rotation": {"0.0": [12, 0, 0], "1.0": [16, 0, 0], "2.0": [12, 0, 0]}},
    })
    pain_damage = once(0.45, {
        "body": {"position": {"0.0": [0, 0, 0], "0.1": [6, -5, 10], "0.25": [-5, 2, 5], "0.45": [0, 0, 0]}},
        "tv_unit": {"rotation": {"0.0": [0, 0, 0], "0.1": [-14, 10, 12], "0.3": [8, -8, -8], "0.45": [0, 0, 0]}},
        "jaw_left": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, 30], "0.45": [0, 0, 0]}},
        "jaw_right": {"rotation": {"0.0": [0, 0, 0], "0.1": [0, 0, -30], "0.45": [0, 0, 0]}},
    })
    panic_revolt = loop(0.3, {
        "body": {"position": {"0.0": [4, 2, 0], "0.1": [-4, -3, 2], "0.2": [3, -2, -2], "0.3": [4, 2, 0]}},
        "tv_unit": {"rotation": {"0.0": [-10, -10, 12], "0.15": [10, 10, -12], "0.3": [-10, -10, 12]}},
        "left_arm_vine": {"rotation": {"0.0": [-20, 0, -30], "0.15": [20, 0, 10], "0.3": [-20, 0, -30]}},
        "right_arm_vine": {"rotation": {"0.0": [20, 0, -10], "0.15": [-20, 0, 30], "0.3": [20, 0, -10]}},
    })
    death_whiteout = once(3.0, {
        "body": {"position": {"0.0": [0, 0, 0], "1.5": [0, -16, 0], "3.0": [0, -34, 0]},
                 "scale": {"0.0": [1, 1, 1], "2.2": [1.12, 1.12, 1.12], "3.0": [0.01, 0.01, 0.01]}},
        "tv_unit": {"rotation": {"0.0": [0, 0, 0], "1.5": [-20, 15, 18], "3.0": [-45, -25, -35]}},
    })
    return {
        "format_version": "1.8.0",
        "animations": {
            "idle_hover": idle,
            "laugh": laugh,
            "flamethrower": flamethrower,
            "shuriken_burst": shuriken_burst,
            "pellet_ring": pellet_ring,
            "nuke_drop": nuke_drop,
            "vine_thrust": vine_thrust,
            "flytrap_inhale": flytrap_inhale,
            "chomper_launch": chomper_launch,
            "finger_gun": finger_gun,
            "hyper_laser": hyper_laser,
            "soul_barrier": soul_barrier,
            "pain_damage": pain_damage,
            "panic_revolt": panic_revolt,
            "death_whiteout": death_whiteout,
        },
    }


def make_wild_animations():
    return {
        "format_version": "1.8.0",
        "animations": {
            "idle": {"loop": True, "animation_length": 2.4, "bones": {
                "head": {"rotation": {"0.0": [0, 0, -4], "1.2": [0, 0, 4], "2.4": [0, 0, -4]},
                         "position": {"0.0": [0, 0, 0], "1.2": [0, 0.8, 0], "2.4": [0, 0, 0]}},
            }},
            "talk": {"loop": True, "animation_length": 0.4, "bones": {
                "head": {"scale": {"0.0": [1, 1, 1], "0.2": [1.05, 1.08, 1.0], "0.4": [1, 1, 1]}},
            }},
            "evil_transform": {"loop": "hold_on_last_frame", "animation_length": 1.6, "bones": {
                "head": {"scale": {"0.0": [1, 1, 1], "0.8": [1.35, 1.35, 1.35], "1.6": [2.2, 2.2, 2.2]},
                         "rotation": {"0.0": [0, 0, 0], "0.4": [0, 0, -10], "0.8": [0, 0, 10], "1.2": [0, 0, -18], "1.6": [0, 0, 0]}},
            }},
            "weakened_pant": {"loop": True, "animation_length": 1.2, "bones": {
                "head": {"rotation": {"0.0": [18, 0, -8], "0.6": [24, 0, 8], "1.2": [18, 0, -8]},
                         "position": {"0.0": [0, -2.5, 0], "0.6": [0, -3.2, 0], "1.2": [0, -2.5, 0]}},
            }},
            "run_away": {"loop": "hold_on_last_frame", "animation_length": 1.0, "bones": {
                "root": {"position": {"0.0": [0, 0, 0], "0.5": [0, -4, 0], "1.0": [0, -26, 0]},
                         "scale": {"0.0": [1, 1, 1], "1.0": [0.1, 0.1, 0.1]}},
            }},
        },
    }


def make_chomper_animations():
    return {
        "format_version": "1.8.0",
        "animations": {
            "chomp": {"loop": True, "animation_length": 0.45, "bones": {
                "jaw_top": {"rotation": {"0.0": [-35, 0, 0], "0.22": [0, 0, 0], "0.45": [-35, 0, 0]}},
                "jaw_bottom": {"rotation": {"0.0": [35, 0, 0], "0.22": [0, 0, 0], "0.45": [35, 0, 0]}},
            }},
        },
    }


def make_nuke_animations():
    return {
        "format_version": "1.8.0",
        "animations": {
            "fall": {"loop": True, "animation_length": 0.6, "bones": {
                "root": {"rotation": {"0.0": [0, 0, -3], "0.3": [0, 0, 3], "0.6": [0, 0, -3]}},
            }},
        },
    }


def validate_geo(path, min_cubes=None, max_cubes=None):
    data = json.loads(path.read_text(encoding="utf-8"))
    geo = data["minecraft:geometry"][0]
    tw = geo["description"]["texture_width"]
    th = geo["description"]["texture_height"]
    bones = geo["bones"]
    bone_names = {b["name"] for b in bones}
    total_cubes = 0
    for b in bones:
        if "parent" in b and b["parent"] not in bone_names:
            raise ValueError(f"{path.name}: bone '{b['name']}' has missing parent '{b['parent']}'")
        for c in b.get("cubes", []):
            total_cubes += 1
            if isinstance(c["uv"], dict):
                for face, fv in c["uv"].items():
                    u, v = fv["uv"]
                    w, h = fv["uv_size"]
                    if u < 0 or v < 0 or u + w > tw + 0.01 or v + h > th + 0.01:
                        raise ValueError(f"{path.name}: UV out of bounds on {b['name']}.{face}: {fv} vs ({tw},{th})")
    if min_cubes is not None and total_cubes < min_cubes:
        raise ValueError(f"{path.name}: cube count {total_cubes} < min {min_cubes}")
    if max_cubes is not None and total_cubes > max_cubes:
        raise ValueError(f"{path.name}: cube count {total_cubes} > max {max_cubes}")
    print(f"[OK] {path.name}: {len(bones)} bones, {total_cubes} cubes, texture {tw}x{th}")


def main():
    GEO_DIR.mkdir(parents=True, exist_ok=True)
    ANIM_DIR.mkdir(parents=True, exist_ok=True)

    outputs = [
        (GEO_DIR / "omega_flowey.geo.json", build_omega_flowey_geo(), 500, 1000),
        (GEO_DIR / "wild_flowey.geo.json", build_wild_flowey_geo(), 40, 150),
        (GEO_DIR / "flowey_nuke.geo.json", build_flowey_nuke_geo(), 20, 80),
        (GEO_DIR / "chomper_head.geo.json", build_chomper_head_geo(), 20, 80),
    ]
    for path, content, mn, mx in outputs:
        path.write_text(json.dumps(content, indent=2), encoding="utf-8")
        if "--validate" in sys.argv:
            validate_geo(path, mn, mx)

    anims = [
        (ANIM_DIR / "omega_flowey.animation.json", make_omega_animations()),
        (ANIM_DIR / "wild_flowey.animation.json", make_wild_animations()),
        (ANIM_DIR / "chomper_head.animation.json", make_chomper_animations()),
        (ANIM_DIR / "flowey_nuke.animation.json", make_nuke_animations()),
    ]
    for path, content in anims:
        path.write_text(json.dumps(content, indent=2), encoding="utf-8")
        if "--validate" in sys.argv:
            parsed = json.loads(path.read_text(encoding="utf-8"))
            print(f"[OK] {path.name}: {len(parsed['animations'])} animations")


if __name__ == "__main__":
    main()
