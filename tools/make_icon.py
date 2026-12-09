#!/usr/bin/env python3
"""يولّد أيقونة التطبيق: ملفات vector (Adaptive Icon) + صورة 512 لمتجر Google Play.
التشغيل (اختياري، الملفات جاهزة أصلًا):  python tools/make_icon.py   (يحتاج Pillow)"""
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageChops, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'

BG1, BG2 = (0x0B, 0x4A, 0x52), (0x2B, 0x8C, 0x8F)
GOLD, LGOLD, PALE = (0xF4, 0xB6, 0x3F), (0xFF, 0xD3, 0x6E), (0xFF, 0xE0, 0x8A)

# ---------- الهندسة (إحداثيات 108×108) ----------
def star_pts(cx, cy, R, r, n=5):
    pts = []
    for i in range(n * 2):
        a = -math.pi / 2 + i * math.pi / n
        rad = R if i % 2 == 0 else r
        pts.append((cx + rad * math.cos(a), cy + rad * math.sin(a)))
    return pts

STAR = star_pts(62, 31, 4.8, 2.0)
STAR_PATH = "M" + " L".join(f"{x:.2f},{y:.2f}" for x, y in STAR) + " Z"
CRESCENT = "M50,24 A10,10 0 1 0 50,40 A9,9 0 0 1 50,24 Z"
ALIF = ((69, 47), (69, 79))                 # خط بنهايات دائرية
BA = ((22, 60), (24, 78), (54, 78), (56, 60))  # منحنى بيزيه
DOT = (39, 83, 3.6)
SW_ALIF, SW_BA = 6.4, 6.6
SCALE = 0.92

def hexc(c, a=0xFF):
    return "#%02X%02X%02X%02X" % (a, *c)

# ---------- ملفات الأندرويد ----------
def write(path, text):
    p = RES / path
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(text, encoding="utf-8")

def background_xml():
    star8a = "M54,6 L102,54 L54,102 L6,54 Z"
    star8b = "M17,17 L91,17 L91,91 L17,91 Z"
    line = '<path android:pathData="%s" android:fillColor="#00000000" android:strokeColor="#1FFFFFFF" android:strokeWidth="1.2"/>'
    return f'''<?xml version="1.0" encoding="utf-8"?>
<vector {NS}
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient android:startX="0" android:startY="0" android:endX="108" android:endY="108" android:type="linear">
                <item android:offset="0" android:color="{hexc(BG1)}"/>
                <item android:offset="1" android:color="{hexc(BG2)}"/>
            </gradient>
        </aapt:attr>
    </path>
    {line % star8a}
    {line % star8b}
</vector>
'''

def foreground_xml(mono=False):
    g = (lambda c, a=0xFF: "#FF000000") if mono else hexc
    glow = "" if mono else f'<path android:pathData="M24,56 a30,30 0 1,0 60,0 a30,30 0 1,0 -60,0" android:fillColor="#14FFFFFF"/>\n        '
    bx = BA
    ba = f"M{bx[0][0]},{bx[0][1]} C{bx[1][0]},{bx[1][1]} {bx[2][0]},{bx[2][1]} {bx[3][0]},{bx[3][1]}"
    dx, dy, dr = DOT
    dot = f"M{dx-dr},{dy} a{dr},{dr} 0 1,0 {2*dr},0 a{dr},{dr} 0 1,0 {-2*dr},0"
    return f'''<?xml version="1.0" encoding="utf-8"?>
<vector {NS}
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <group android:scaleX="{SCALE}" android:scaleY="{SCALE}" android:pivotX="54" android:pivotY="54">
        {glow}<path android:pathData="{CRESCENT}" android:fillColor="{g(GOLD)}"/>
        <path android:pathData="{STAR_PATH}" android:fillColor="{g(PALE)}"/>
        <path android:pathData="M{ALIF[0][0]},{ALIF[0][1]} L{ALIF[1][0]},{ALIF[1][1]}" android:strokeColor="{g(LGOLD)}" android:strokeWidth="{SW_ALIF}" android:strokeLineCap="round"/>
        <path android:pathData="{ba}" android:fillColor="#00000000" android:strokeColor="{g(LGOLD)}" android:strokeWidth="{SW_BA}" android:strokeLineCap="round"/>
        <path android:pathData="{dot}" android:fillColor="{g(LGOLD)}"/>
    </group>
</vector>
'''

def adaptive_xml():
    return f'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon {NS}>
    <background android:drawable="@drawable/ic_launcher_background"/>
    <foreground android:drawable="@drawable/ic_launcher_foreground"/>
    <monochrome android:drawable="@drawable/ic_launcher_monochrome"/>
</adaptive-icon>
'''

def legacy_xml():
    return f'''<?xml version="1.0" encoding="utf-8"?>
<layer-list {NS}>
    <item android:drawable="@drawable/ic_launcher_background"/>
    <item android:drawable="@drawable/ic_launcher_foreground"/>
</layer-list>
'''

write("drawable/ic_launcher_background.xml", background_xml())
write("drawable/ic_launcher_foreground.xml", foreground_xml())
write("drawable/ic_launcher_monochrome.xml", foreground_xml(mono=True))
for n in ("ic_launcher", "ic_launcher_round"):
    write(f"mipmap-anydpi-v26/{n}.xml", adaptive_xml())
    write(f"mipmap-anydpi-v24/{n}.xml", legacy_xml())

# ---------- صورة 512 لمتجر Google Play ----------
def render(size=512, fg_scale=1.38, rounded=False):
    S = size * 2  # تنعيم
    k = S / 108.0
    base = Image.new("RGB", (S, S))
    px = base.load()
    for y in range(S):
        for x in range(S):
            t = (x + y) / (2 * S)
            px[x, y] = tuple(int(BG1[i] + (BG2[i] - BG1[i]) * t) for i in range(3))
    base = base.convert("RGBA")
    ov = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    line = (255, 255, 255, 40)
    d.polygon([(54 * k, 6 * k), (102 * k, 54 * k), (54 * k, 102 * k), (6 * k, 54 * k)], outline=line, width=max(2, int(1.2 * k)))
    d.rectangle([17 * k, 17 * k, 91 * k, 91 * k], outline=line, width=max(2, int(1.2 * k)))
    base = Image.alpha_composite(base, ov)

    s = SCALE * fg_scale
    T = lambda x, y: ((54 + (x - 54) * s) * k, (54 + (y - 54) * s) * k)
    L = lambda v: v * s * k
    fg = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    g = ImageDraw.Draw(fg)
    # وهج
    cx, cy = T(54, 56)
    g.ellipse([cx - L(30), cy - L(30), cx + L(30), cy + L(30)], fill=(255, 255, 255, 20))
    # هلال
    cm = Image.new("L", (S, S), 0)
    m = ImageDraw.Draw(cm)
    ox, oy = T(44, 32); r1 = L(10)
    m.ellipse([ox - r1, oy - r1, ox + r1, oy + r1], fill=255)
    ix, iy = T(54.12, 32); r2 = L(9)
    inner = Image.new("L", (S, S), 0)
    ImageDraw.Draw(inner).ellipse([ix - r2, iy - r2, ix + r2, iy + r2], fill=255)
    cm = ImageChops.subtract(cm, inner)
    gold = Image.new("RGBA", (S, S), GOLD + (255,))
    fg.paste(gold, (0, 0), cm)
    # نجمة
    g.polygon([T(x, y) for x, y in STAR], fill=PALE + (255,))
    # ألف
    (x1, y1), (x2, y2) = ALIF
    w = L(SW_ALIF)
    a1, a2 = T(x1, y1), T(x2, y2)
    g.line([a1, a2], fill=LGOLD + (255,), width=int(w))
    for p in (a1, a2):
        g.ellipse([p[0] - w / 2, p[1] - w / 2, p[0] + w / 2, p[1] + w / 2], fill=LGOLD + (255,))
    # باء
    P = [T(*p) for p in BA]
    pts = []
    for i in range(0, 101):
        t = i / 100
        b = [(1 - t) ** 3, 3 * t * (1 - t) ** 2, 3 * t ** 2 * (1 - t), t ** 3]
        pts.append((sum(b[j] * P[j][0] for j in range(4)), sum(b[j] * P[j][1] for j in range(4))))
    wb = L(SW_BA)
    for (px_, py_) in pts:
        g.ellipse([px_ - wb / 2, py_ - wb / 2, px_ + wb / 2, py_ + wb / 2], fill=LGOLD + (255,))
    # نقطة
    dx, dy = T(DOT[0], DOT[1]); dr = L(DOT[2])
    g.ellipse([dx - dr, dy - dr, dx + dr, dy + dr], fill=LGOLD + (255,))
    out = Image.alpha_composite(base, fg)
    if rounded:
        mask = Image.new("L", (S, S), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, S, S], radius=int(S * 0.22), fill=255)
        out.putalpha(mask)
    return out.resize((size, size), Image.LANCZOS)

(ROOT / "store").mkdir(exist_ok=True)
render(512).convert("RGB").save(ROOT / "store/icon-512.png")
render(512, rounded=True).save(ROOT / "store/icon-preview-rounded.png")
print("تم")
