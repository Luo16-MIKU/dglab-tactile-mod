# -*- coding: utf-8 -*-
"""为 dglab_tactile 模组批量生成物品贴图(PNG)与 item model(JSON)。
每件物品一张 32x32 图标, 按类别配色 + 图案区分。"""
import os
import math
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
TEX = os.path.join(ROOT, "assets", "dglab_tactile", "textures", "item")
MODEL = os.path.join(ROOT, "assets", "dglab_tactile", "models", "item")
SS = 4            # 超采样倍率(抗锯齿)
SIZE = 32
for d in (TEX, MODEL):
    os.makedirs(d, exist_ok=True)

def hsv(h, s, v):
    """PIL 处理 HSV 用 0-255 区间, 这里自写转换方便。"""
    import colorsys
    r, g, b = colorsys.hsv_to_rgb((h % 360) / 360.0, s, v)
    return (int(r * 255), int(g * 255), int(b * 255))

def lerp(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))

def chip(draw, x0, y0, x1, y1, rim_color, bg_a, bg_b):
    r = 7
    for y in range(y0, y1 + 1):
        t = (y - y0) / (y1 - y0)
        color = lerp(bg_a, bg_b, t)
        draw.rounded_rectangle([x0, y, x1, y], radius=r, fill=color)
        # 修正圆角处被逐行填充盖掉的边
    draw.rounded_rectangle([x0, y0, x1, y1], radius=r, outline=rim_color, width=SS)

def render(name, category, hue=None, glyph=None, humps=2, amp=0.5, level=None, chan=None):
    big = SIZE * SS
    img = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img)
    pad = 1 * SS
    x0, y0, x1, y1 = pad, pad, big - pad, big - pad

    if category == "strength":
        rim = (255, 90, 95, 255)
    elif category == "wave":
        rim = hsv(hue, 0.72, 0.95)
    elif category == "level":
        rim = hsv(hue, 0.75, 0.95)
    elif category == "chan":
        rim = (255, 167, 74, 255) if chan == "A" else (79, 209, 167, 255)
    else:
        rim = (140, 160, 200, 255)

    chip(dr, x0, y0, x1, y1, rim, (18, 21, 30), (42, 50, 68))

    # 中央符号区域
    cx, cy = (x0 + x1) // 2, (y0 + y1) // 2
    w = (x1 - x0 + 1)
    inner = int(w * 0.62) // 2 * 2
    ix0 = cx - inner // 2
    ix1 = cx + inner // 2
    iy0 = cy - inner // 2
    iy1 = cy + inner // 2
    sym_color = lerp(rim, (255, 255, 255), 0.35)

    if category in ("strength", "chan") and (glyph or True):
        # 电池主体
        bx0, bx1 = cx - inner // 3, cx + inner // 3
        by0, by1 = cy - inner // 2, cy + inner // 2
        # 电池头
        dr.rectangle([cx - SS, by0 - 2 * SS, cx + SS, by0], fill=sym_color)
        dr.rounded_rectangle([bx0, by0, bx1, by1], radius=SS, outline=sym_color, width=SS)
        bxw = bx1 - bx0 - 2 * SS
        bxh = by1 - by0 - 2 * SS
        b_in = (bx0 + SS, by0 + SS)
        if glyph == "full":
            dr.rectangle([b_in[0], b_in[1], b_in[0] + bxw, b_in[1] + bxh], fill=sym_color)
        elif glyph == "plus":
            hgt = 0.42 * bxh
            dr.rectangle([b_in[0], cy - (hgt // 2), b_in[0] + bxw, cy + (hgt // 2)], fill=sym_color)
        elif glyph == "minus":
            dr.rectangle([b_in[0], cy - (hgt := int(0.30 * bxh)) // 2, b_in[0] + bxw, cy + hgt // 2], fill=sym_color)
        elif glyph == "clock":
            r2 = min(bxw, bxh) // 2
            cc = (cx, cy + 1 * SS)
            dr.ellipse([cc[0] - r2, cc[1] - r2, cc[0] + r2, cc[1] + r2], outline=sym_color, width=SS)
            dr.line([cc, (cc[0], cc[1] - r2 * 0.7), (cc[0] + r2 * 0.6, cc[1] - r2 * 0.2)], fill=sym_color, width=SS)
        elif glyph == "cross":
            r2 = min(bxw, bxh) * 0.45
            dr.line([cx - r2, cy - r2, cx + r2, cy + r2], fill=sym_color, width=SS * 2)
            dr.line([cx + r2, cy - r2, cx - r2, cy + r2], fill=sym_color, width=SS * 2)
        elif glyph == "empty":
            pass
        return _down(img)

    if category in ("wave", "level") or (category == "chan" and glyph == "wave"):
        peak = inner // 2 - 2 * SS
        amp_px = peak * amp
        if level is not None:
            humps = int(level)          # light=1, medium=2, strong=3
            amp_px = peak * (0.45 + 0.18 * int(level))
        n = humps
        pts = []
        for i in range(inner + 1):
            t = i / inner
            phase = t * n * 2 * math.pi
            y = cy + math.sin(phase) * amp_px + (0 if i == 0 or i == inner else 0)
            pts.append((ix0 + i, y))
        # 用线段连成平滑的波
        step = 2
        for j in range(0, len(pts) - step, step):
            dr.line([pts[j], pts[j + step]], fill=sym_color, width=SS * 2)
        # 描点
        for k in range(n + 1):
            px = ix0 + int(k * inner / n)
            py = cy + math.sin(0) * amp_px
            dr.ellipse([px - SS, py - SS, px + SS, py + SS], fill=(255, 255, 255, 255))
        return _down(img)

    return _down(img)

def _down(img):
    return img.resize((SIZE, SIZE), Image.LANCZOS)

def main():
    strength = [
        ("strength_set", "full"),
        ("strength_add", "plus"),
        ("strength_reduce", "minus"),
        ("strength_temp", "clock"),
        ("strength_reset", "cross"),
    ]
    # 24 种官方波形: (id, humps, amp)
    waves = [
        ("extrustion", 1, 0.55), ("bubble", 1, 0.3), ("rhythm", 2, 0.5),
        ("air_waves", 3, 0.7), ("dance", 2, 0.65), ("climb", 2, 0.45),
        ("shade", 1, 0.22), ("pulse", 4, 0.8), ("breathing", 2, 0.6),
        ("tide", 3, 0.5), ("pulsating", 3, 0.7), ("quick_rub", 3, 0.42),
        ("gradualrub", 2, 0.5), ("heartbeat", 1, 0.8), ("compress", 1, 0.35),
        ("rhythmic", 4, 0.6), ("grainy", 3, 0.3), ("bouncy", 2, 0.75),
        ("ripple", 2, 0.4), ("rainfall", 4, 0.3), ("tempo_tap", 2, 0.6),
        ("signal", 1, 0.9), ("tease_1", 3, 0.5), ("tease_2", 2, 0.5),
    ]
    levels = [("wave_light", 1), ("wave_medium", 2), ("wave_strong", 3)]
    chan = [("strength_set_a", "A"), ("strength_set_b", "B"),
            ("wave_pulse_a", "A"), ("wave_pulse_b", "B")]

    jobs = []
    for wid, glyph in strength:
        jobs.append((wid, {"category": "strength", "glyph": glyph}))
    for i, (wid, humps, amp) in enumerate(waves):
        jobs.append(("wave_" + wid, {"category": "wave", "hue": (183 + i * 11) % 360,
                                     "humps": humps, "amp": amp}))
    for wid, lvl in levels:
        jobs.append((wid, {"category": "level", "hue": (210 - int(lvl) * 28) % 360,
                           "level": lvl, "amp": 0.55}))
    for wid, ch in chan:
        jobs.append((wid, {"category": "chan", "chan": ch,
                           "glyph": "wave" if wid.startswith("wave_") else "full"}))

    assert len(jobs) == 36, f"expect 36 items, got {len(jobs)}"
    for wid, kw in jobs:
        img = render(wid, **kw)
        img.save(os.path.join(TEX, wid + ".png"))
        with open(os.path.join(MODEL, wid + ".json"), "w", encoding="utf-8") as f:
            f.write('{\n  "parent": "item/generated",\n  "textures": {\n'
                    '    "layer0": "dglab_tactile:item/%s"\n  }\n}\n' % wid)
        print("OK", wid)

    print("total:", len(jobs), "textures + models")

if __name__ == "__main__":
    main()