#!/usr/bin/env python3
"""Satu pemandangan Sailfish yang sama untuk siang & malam (v2.4).

v2.4: gambar prosedural yang sama persis (seed sama) digenerate
ulang native 2160x4800 dan disimpan WebP lossless (v2.3: q92),
karena pengguna mengizinkan file besar. Bukan upscale.

Foreground transparan native 2160x4800 detail elegan: pegunungan jauh
berlapis + salju tipis, hutan pinus ratusan pohon berlapis, lahan
terbuka tepi danau kiri (tempat hanok/landmark negara digambar
SceneRenderer), mercusuar detail di tanjung berbatu kanan, danau
berkilau. Langit + matahari/bulan digambar SceneRenderer mengikuti
jam setempat, jadi gambarnya tidak berganti; yang bergerak hanya
matahari/bulan, awan tipis, dan cahayanya. Pengguna v2.0: file
menggembung besar tidak apa-apa, pakai aset resolusi tinggi detail.
Komposisi dipertahankan dari v1.7 (danau mulai 0.7875H, sumbu
mercusuar 0.785W, lampu 0.4925H) agar overlay tetap selaras.
"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter

W, H = 2160, 4800
S = W / 1440.0
rng = random.Random(805)
img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
d = ImageDraw.Draw(img, "RGBA")

def ridge(base_y, amp, seed, color, bottom):
    r = random.Random(seed)
    pts = []
    x = -120
    y = base_y + r.uniform(-amp, amp)
    while x <= W + 120:
        pts.append((x, y))
        x += r.uniform(140, 330)
        y = base_y + r.uniform(-amp, amp)
    d.polygon(pts + [(W + 120, bottom), (-120, bottom)], fill=color)
    return pts

def pine(x, y, s, color, hi):
    """Pinus berlapis: batang + 4 tingkat dahan bergerigi + sorotan."""
    d.rectangle([x - s * 0.030, y - s * 0.14, x + s * 0.030, y], fill=color)
    for i, (wf, yf) in enumerate([(0.44, 0.0), (0.37, 0.24), (0.29, 0.47), (0.20, 0.68)]):
        top = y - s * (0.52 + i * 0.24)
        base = y - s * yf
        jag = []
        steps = 7
        for k in range(steps + 1):
            fx = -wf + 2 * wf * k / steps
            fy = base - abs(fx) / wf * (base - top) * 0.82
            if 0 < k < steps:
                fy += s * 0.035 * (1 if k % 2 else -0.4)
            jag.append((x + fx * s, fy))
        d.polygon(jag + [(x, top)], fill=color)
        # sorotan tipis sisi kiri tingkat
        if i >= 2:  # sorotan hanya tingkat atas, sangat halus
            d.line([(x - s * wf * 0.55, base - s * 0.10), (x, top + s * 0.03)],
                   fill=hi, width=max(2, int(s * 0.008)))

# --- pegunungan jauh berlapis ---
far = ridge(2640, 195, 11, (52, 102, 116, 255), bottom=3780)
# salju/terang tipis di punggung jauh + tekstur lereng
d.line(far, fill=(178, 212, 216, 110), width=7)
for (x, y) in far[1:-1]:
    if rng.random() < 0.75:
        d.polygon([(x - 70, y + 58), (x, y - 6), (x + 78, y + 66),
                   (x + 34, y + 44), (x, y + 70), (x - 36, y + 42)],
                  fill=(205, 228, 232, 88))
    for _ in range(5):
        sx = x + rng.uniform(-160, 160); sy = y + rng.uniform(70, 330)
        d.line([(sx, sy), (sx + rng.uniform(40, 120), sy + rng.uniform(24, 70))],
               fill=(120, 168, 176, 46), width=5)
mid = ridge(3090, 165, 23, (34, 86, 82, 255), bottom=3840)
d.line(mid, fill=(130, 180, 168, 62), width=6)
# kabut tipis di antara punggung (lapisan terpisah diburamkan)
mist = Image.new("RGBA", (W, H), (0, 0, 0, 0))
md = ImageDraw.Draw(mist)
for yy, a in [(2920, 34), (3060, 26), (3320, 20)]:
    md.rectangle([0, yy, W, yy + 90], fill=(205, 226, 232, a))
img.alpha_composite(mist.filter(ImageFilter.GaussianBlur(38)))
d = ImageDraw.Draw(img, "RGBA")

# --- hutan pinus baris belakang & tengah ---
for i in range(120):
    x = rng.uniform(-40, W + 40); y = rng.uniform(3120, 3450)
    c = rng.choice([(22, 64, 62, 235), (26, 74, 68, 235), (18, 56, 56, 235)])
    pine(x, y, rng.uniform(170, 330), c, (110, 160, 148, 13))
for i in range(80):
    x = rng.uniform(-40, W + 40); y = rng.uniform(3400, 3680)
    if x < W * 0.60 and y > 3520:
        continue  # lahan terbuka kiri untuk hanok/landmark
    c = rng.choice([(16, 52, 52, 245), (20, 62, 58, 245), (13, 44, 46, 245)])
    pine(x, y, rng.uniform(260, 470), c, (96, 148, 134, 14))

# --- tanah dekat / tepi danau ---
d.polygon([(-120, 3480), (540, 3360), (1140, 3540), (1620, 3450),
           (2280, 3600), (2280, 3930), (-120, 3930)], fill=(20, 56, 54, 255))
# tekstur tanah: rumput/semak kecil di lahan terbuka kiri
for i in range(260):
    x = rng.uniform(0, W * 0.62); y = rng.uniform(3560, 3770)
    ln = rng.uniform(18, 52)
    d.line([(x, y), (x + rng.uniform(-14, 14), y - ln)],
           fill=rng.choice([(46, 104, 84, 130), (64, 128, 96, 110), (34, 88, 76, 130)]),
           width=4)
for i in range(46):  # semak bulat halus
    x = rng.uniform(0, W * 0.64); y = rng.uniform(3600, 3760); r = rng.uniform(22, 58)
    d.ellipse([x - r, y - r * 0.55, x + r, y + r * 0.55],
              fill=rng.choice([(24, 70, 62, 190), (30, 82, 68, 180)]))
# jalan setapak batu menuju lahan hanok
for i in range(9):
    x = 180 + i * 118 + rng.uniform(-22, 22); y = 3768 - i * 7
    d.ellipse([x - 52, y - 13, x + 52, y + 13], fill=(112, 130, 132, 120))
# pinus besar baris depan (kanan & tengah-kanan saja, kiri terbuka)
for (x, y, s) in [(1330, 3740, 560), (1500, 3760, 640), (1960, 3720, 600),
                  (2110, 3750, 720), (1240, 3700, 470)]:
    pine(x, y, s, (12, 42, 42, 255), (88, 140, 126, 15))
for i in range(34):
    x = rng.uniform(W * 0.58, W + 30)
    if 1470 < x < 1860:
        continue  # jangan menutup mercusuar
    pine(x, rng.uniform(3570, 3780), rng.uniform(300, 510),
         (14, 48, 48, 248), (92, 144, 130, 14))

# --- danau ---
lake_top = 3780
for yy in range(lake_top, H):
    t = (yy - lake_top) / (H - lake_top)
    col = (int(31 + (12 - 31) * t), int(84 + (44 - 84) * t),
           int(102 + (64 - 102) * t), 255)
    d.line([(0, yy), (W, yy)], fill=col)
d.line([(0, lake_top), (W, lake_top)], fill=(184, 218, 218, 130), width=6)
# kilau air detail: garis pendek berlapis + riak busur halus
for i in range(620):
    y = rng.uniform(lake_top + 34, H - 36)
    depth = (y - lake_top) / (H - lake_top)
    ln = rng.uniform(36, 260) * (0.45 + depth)
    x = rng.uniform(-60, W)
    a = rng.randint(26, 108)
    d.line([(x, y), (x + ln, y)], fill=(198, 232, 238, a),
           width=rng.randint(3, 7))
for i in range(90):
    x = rng.uniform(0, W); y = rng.uniform(lake_top + 60, H - 60)
    r = rng.uniform(26, 92)
    d.arc([x - r, y - r * 0.16, x + r, y + r * 0.16], 15, 165,
          fill=(190, 224, 232, rng.randint(22, 54)), width=3)

# --- batu tanjung detail + mercusuar ---
def rock(cx, cy, rx, ry, base_col, hi_col):
    pts = []
    for k in range(14):
        ang = 2 * math.pi * k / 14
        rr = rng.uniform(0.78, 1.05)
        pts.append((cx + math.cos(ang) * rx * rr, cy + math.sin(ang) * ry * rr))
    d.polygon(pts, fill=base_col)
    for _ in range(16):
        x = cx + rng.uniform(-rx * 0.8, rx * 0.8)
        y = cy + rng.uniform(-ry * 0.7, ry * 0.7)
        d.line([(x, y), (x + rng.uniform(30, 110), y + rng.uniform(-12, 16))],
               fill=hi_col, width=5)
rock(1695, 3760, 330, 150, (16, 38, 44, 255), (96, 132, 140, 90))
rock(2040, 3880, 300, 130, (13, 33, 39, 255), (84, 118, 128, 80))
rock(1400, 3870, 190, 92, (14, 35, 41, 255), (88, 124, 132, 76))
# buih tipis di kaki batu
for i in range(46):
    x = rng.uniform(1280, W); y = rng.uniform(3860, 3990)
    d.line([(x, y), (x + rng.uniform(40, 130), y)], fill=(210, 236, 240, 72), width=4)

lx = 1695  # sumbu mercusuar 0.785W
# badan menara meruncing + tekstur batu halus
d.polygon([(lx - 112, 3720), (lx + 112, 3720), (lx + 66, 2490), (lx - 66, 2490)],
          fill=(20, 42, 51, 255))
for yy in range(2560, 3700, 92):
    hw = 66 + (yy - 2490) / (3720 - 2490) * 46
    d.line([(lx - hw + 8, yy), (lx + hw - 8, yy)], fill=(70, 104, 116, 54), width=4)
# pita terang badan
for yy, hw in [(3390, 99), (3030, 87), (2700, 75)]:
    d.polygon([(lx - hw, yy), (lx + hw, yy), (lx + hw - 6, yy - 70),
               (lx - hw + 6, yy - 70)], fill=(58, 92, 104, 175))
    d.line([(lx - hw, yy - 70), (lx + hw - 6, yy - 70)], fill=(150, 186, 194, 110), width=5)
# sorotan sisi kiri menara
d.polygon([(lx - 112, 3720), (lx - 66, 2490), (lx - 46, 2490), (lx - 76, 3720)],
          fill=(86, 126, 138, 24))
# pintu dasar + jendela kecil berbingkai
d.rounded_rectangle([lx - 34, 3560, lx + 34, 3720], radius=26, fill=(12, 28, 34, 255))
d.ellipse([lx + 14, 3636, lx + 26, 3648], fill=(255, 201, 92, 220))
for wy, a in [(2850, 205), (3240, 165)]:
    d.rounded_rectangle([lx - 24, wy, lx + 24, wy + 84], radius=10,
                        fill=(14, 32, 40, 255))
    d.rounded_rectangle([lx - 17, wy + 7, lx + 17, wy + 77], radius=7,
                        fill=(255, 201, 92, a))
    d.line([(lx, wy + 7), (lx, wy + 77)], fill=(14, 32, 40, 200), width=5)
# galeri + pagar
d.rectangle([lx - 102, 2426, lx + 102, 2494], fill=(14, 33, 41, 255))
for px in range(lx - 96, lx + 97, 24):
    d.line([(px, 2426), (px, 2378)], fill=(16, 36, 44, 255), width=7)
d.line([(lx - 102, 2378), (lx + 102, 2378)], fill=(16, 36, 44, 255), width=8)
# ruang lampu: bingkai + kaca hangat berpendar (pusat 0.4925H)
d.rectangle([lx - 62, 2292, lx + 62, 2430], fill=(17, 37, 45, 255))
d.rectangle([lx - 38, 2322, lx + 38, 2406], fill=(255, 205, 98, 255))
d.rectangle([lx - 38, 2322, lx + 38, 2406], outline=(20, 42, 50, 255), width=7)
d.line([(lx, 2322), (lx, 2406)], fill=(20, 42, 50, 255), width=7)
d.line([(lx - 38, 2364), (lx + 38, 2364)], fill=(20, 42, 50, 160), width=5)
# atap + finial
d.polygon([(lx - 90, 2298), (lx + 90, 2298), (lx, 2154)], fill=(12, 30, 37, 255))
d.line([(lx - 90, 2298), (lx, 2154)], fill=(110, 152, 162, 90), width=6)
d.rectangle([lx - 8, 2094, lx + 8, 2162], fill=(12, 30, 37, 255))
d.ellipse([lx - 15, 2072, lx + 15, 2102], fill=(12, 30, 37, 255))

# --- grain halus khas ambience Sailfish ---
noise = Image.effect_noise((W, H), 20).convert("L")
grain = Image.merge("RGBA", (noise, noise, noise, Image.new("L", (W, H), 12)))
img.alpha_composite(grain)

out = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main",
                   "assets", "scene-foreground.webp")
os.makedirs(os.path.dirname(out), exist_ok=True)
img.save(out, "WEBP", lossless=True, method=6)  # v2.4: native prosedural, lossless
print(out, os.path.getsize(out), "bytes", img.size)
prev = Image.new("RGBA", (W, H), (96, 164, 194, 255))
prev.alpha_composite(img)
prev.convert("RGB").resize((540, 1200)).save("/tmp/scene-foreground-preview.jpg", quality=90)
print("preview /tmp/scene-foreground-preview.jpg")
