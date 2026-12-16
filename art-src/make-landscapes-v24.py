#!/usr/bin/env python3
"""Lanskap negara v2.4: berbasis gambar v2.2 (flat Sailfish), diperhalus.

Pengguna: v2.3 painterly jatuhnya bukan Sailfish wallpaper, seperti gambar
web diedit. Minta kembali ala Sailfish seperti v2.2 tapi dibenarkan:
gunung jangan kotak/aneh, Tembok China jangan aneh, gambar elegan.

Perhalusan dari v2.2:
- Bukit/gunung: kurva sinus berlapis mulus (tanpa segitiga lancip/kotak),
  isian gradasi vertikal lembut, pita kabut tipis antar lapisan.
- Gunung api/Fuji/Merapi/Mayon: lereng cekung melengkung, puncak membulat,
  tudung salju mengikuti kontur, bayangan sisi halus.
- Tembok Besar: mengalir mengikuti punggung bukit dengan menara jaga
  beratap proporsional dan dinding berketebalan mengikuti terrain.
- Borobudur: undakan menapak, stupa lonceng duduk di undakan (tidak
  melayang), stupa utama di tengah.
- Kelapa: pelepah melengkung rimbun berdaun, bukan laba-laba.
- Marina Bay: tiga menara meruncing + skypark melengkung, Supertree wajar.
- Semua digambar supersample 2x lalu diperkecil: tepi anti-alias halus.
Langit tetap transparan: matahari/bulan/bintang/awan renderer di belakang.
"""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter

S = 2                      # supersample
W, H = 1440, 3200
OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main",
                   "assets", "landscapes")
os.makedirs(OUT, exist_ok=True)

# Palet Sailfish lembut
FAR   = (96, 140, 150)
FAR2  = (74, 120, 128)
MID   = (46, 96, 96)
NEAR  = (26, 68, 68)
DARK  = (16, 48, 54)
DEEP  = (12, 38, 46)
ROOF  = (40, 64, 84)
WALL  = (240, 228, 202)
WOOD  = (96, 66, 42)
WIN   = (255, 205, 110)
CREAM = (248, 240, 218)
RED   = (176, 72, 58)
PINK  = (240, 178, 198)

def lerp(a, b, t): return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))
def shade(c, f): return tuple(max(0, min(255, int(v * f))) for v in c)

class Scene:
    def __init__(self, seed):
        self.rng = random.Random(seed)
        self.img = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img, "RGBA")
        self.lamps = []  # (x,y,w,h) jendela/lampu: siang kaca pucat, malam menyala

    # ---- primitif (koordinat logis 1440x3200) ----
    def poly(self, pts, fill):
        a = fill[3] if len(fill) > 3 else 255
        self.d.polygon([(x * S, y * S) for x, y in pts], fill=fill[:3] + (a,))
    def rect(self, box, fill):
        self.d.rectangle([v * S for v in box], fill=fill)
    def rrect(self, box, r, fill):
        self.d.rounded_rectangle([v * S for v in box], radius=r * S, fill=fill)
    def ell(self, box, fill):
        self.d.ellipse([v * S for v in box], fill=fill)
    def line(self, pts, fill, w=4):
        self.d.line([(x * S, y * S) for x, y in pts], fill=fill,
                    width=max(1, int(w * S)), joint="curve")
    def grad_poly(self, pts, top, bot, alpha=255):
        """Poligon isian gradasi vertikal lembut."""
        mask = Image.new("L", (W * S, H * S), 0)
        ImageDraw.Draw(mask).polygon([(x * S, y * S) for x, y in pts], fill=alpha)
        ys = [y for _, y in pts]; y0, y1 = min(ys), max(ys)
        by0, by1 = max(0, int(y0 * S)), min(H * S, int(y1 * S) + 1)
        if by1 <= by0: return
        grad = Image.new("RGBA", (1, max(1, by1 - by0)))
        gd = ImageDraw.Draw(grad)
        for yy in range(by1 - by0):
            t = ((yy + by0) / S - y0) / max(1.0, y1 - y0)
            gd.point((0, yy), fill=lerp(top, bot, max(0.0, min(1.0, t))) + (255,))
        grad = grad.resize((W * S, max(1, by1 - by0)))
        self.img.paste(grad, (0, by0), mask.crop((0, by0, W * S, by1)))
        self.d = ImageDraw.Draw(self.img, "RGBA")

    # ---- bukit & gunung mulus ----
    def hill_pts(self, base, amp, seed, bottom=H):
        r = random.Random(seed)
        ph = [r.uniform(0, 6.28) for _ in range(3)]
        fr = [r.uniform(0.0016, 0.0026), r.uniform(0.004, 0.006), r.uniform(0.009, 0.013)]
        pts = []
        for x in range(-120, W + 121, 24):
            y = base + amp * (0.62 * math.sin(x * fr[0] + ph[0])
                              + 0.28 * math.sin(x * fr[1] + ph[1])
                              + 0.10 * math.sin(x * fr[2] + ph[2]))
            pts.append((x, y))
        return pts + [(W + 120, bottom), (-120, bottom)]
    def hills(self, base, amp, top, bot, seed, bottom=H, mist=0):
        self.grad_poly(self.hill_pts(base, amp, seed, bottom), top, bot)
        if mist:
            self.mist(base + amp * 0.4, mist)
    def mist(self, y, alpha=42, thick=90):
        layer = Image.new("RGBA", (W * S, H * S), (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        for i in range(5):
            yy = (y + (i - 2) * thick * 0.32) * S
            ld.ellipse([-200 * S, yy - thick * S * 0.5, (W + 200) * S, yy + thick * S * 0.5],
                       fill=(225, 240, 242, alpha // 3))
        layer = layer.filter(ImageFilter.GaussianBlur(38 * S))
        self.img.alpha_composite(layer)
        self.d = ImageDraw.Draw(self.img, "RGBA")
    def volcano(self, cx, base, w, h, top, bot, snow=0.0, crater=False):
        """Gunung lereng cekung mulus, puncak membulat."""
        pts = []
        for i in range(41):                     # lereng kiri naik
            t = i / 40
            x = cx - w / 2 + (w / 2 - w * 0.045) * t
            y = base - h * (t ** 1.55)
            pts.append((x, y))
        for i in range(1, 10):                  # puncak membulat
            a = math.pi * (1 - i / 10)
            pts.append((cx + math.cos(a) * w * 0.045,
                        base - h - math.sin(a) * h * 0.012 + (1 - math.sin(a)) * h * 0.01))
        for i in range(40, -1, -1):             # lereng kanan turun
            t = i / 40
            x = cx + w / 2 - (w / 2 - w * 0.045) * t
            y = base - h * (t ** 1.55)
            pts.append((x, y))
        self.grad_poly(pts + [(cx + w / 2, base + 4), (cx - w / 2, base + 4)], top, bot)
        # bayangan sisi kanan halus
        sh = [(x, y) for x, y in pts if x >= cx - 2]
        self.poly(sh + [(cx, base)], shade(bot, 0.82) + (70,))
        if snow > 0:
            sp = []
            for i in range(25):
                t = i / 24
                x = cx - w * snow / 2 + w * snow * t
                y = base - h + h * 0.16 * (abs(t - 0.5) * 2) ** 1.6 + 14 * math.sin(t * 19)
                sp.append((x, y))
            cap = []
            for i in range(41):
                t = i / 40
                x = cx - w * snow / 2 + w * snow * t
                # ikuti lereng: tinggi di x
                fx = abs(x - cx) / (w / 2)
                y = base - h * ((1 - fx) ** 1.55) - 2
                cap.append((x, y))
            self.poly(cap + list(reversed(sp)), (238, 246, 248, 235))
        if crater:
            self.ell([cx - w * 0.09, base - h - 16, cx + w * 0.09, base - h + 30],
                     shade(bot, 0.7) + (255,))

    # ---- air & tanah ----
    def water(self, top, color=(34, 96, 112)):
        pts = []
        for x in range(-120, W + 121, 60):
            pts.append((x, top + 16 * math.sin(x * 0.004 + 1.2)))
        self.grad_poly(pts + [(W + 120, H), (-120, H)],
                       shade(color, 1.18), shade(color, 0.55))
        self.line(pts, (200, 232, 234, 110), 4)
        for i in range(340):
            y = self.rng.uniform(top + 40, H - 26)
            dep = (y - top) / (H - top)
            ln = self.rng.uniform(36, 200) * (0.4 + dep)
            x = self.rng.uniform(-40, W)
            self.line([(x, y), (x + ln, y)],
                      (205, 236, 240, self.rng.randint(20, 82)), self.rng.randint(3, 5))
    def ground(self, top, color=(30, 82, 70)):
        self.hills(top, 46, shade(color, 1.15), shade(color, 0.62), self.rng.randint(1, 9999))
        for i in range(240):
            x = self.rng.uniform(0, W); y = self.rng.uniform(top + 60, H - 16)
            self.line([(x, y), (x + self.rng.uniform(-9, 9), y - self.rng.uniform(16, 46))],
                      self.rng.choice([(74, 140, 102, 100), (96, 160, 116, 84),
                                       (58, 122, 92, 100)]), 4)
    def terraces(self, top, cols=((64, 140, 92), (80, 158, 102), (52, 124, 84))):
        for i in range(6):
            y = top + i * 66
            pts = [(x, y + 30 * math.sin(x * 0.0032 + i * 1.7)) for x in range(-120, W + 121, 60)]
            self.grad_poly(pts + [(W + 120, y + 90), (-120, y + 90)],
                           shade(cols[i % 3], 1.12), shade(cols[i % 3], 0.8))
            self.line(pts, (205, 238, 208, 105), 4)

    # ---- pohon ----
    def pine(self, x, y, s, color=DEEP):
        self.line([(x, y), (x, y - s * 0.16)], color + (255,), max(5, s * 0.035))
        for i, (wf, yf) in enumerate([(.40, .02), (.34, .26), (.27, .48), (.19, .68)]):
            top = y - s * (0.50 + i * 0.22); base = y - s * yf
            pts = [(x - s * wf, base),
                   (x - s * wf * 0.55, base - (base - top) * 0.45),
                   (x, top),
                   (x + s * wf * 0.55, base - (base - top) * 0.45),
                   (x + s * wf, base),
                   (x + s * wf * 0.4, base + s * 0.035),
                   (x, base + s * 0.01),
                   (x - s * wf * 0.4, base + s * 0.035)]
            self.poly(pts, shade(color, 1 + i * 0.07) + (255,))
    def pines(self, n, y0, y1, s0, s1, color=DEEP, x0=0, x1=W, skip=None):
        items = []
        for i in range(n):
            x = self.rng.uniform(x0, x1); y = self.rng.uniform(y0, y1)
            if skip and skip[0] < x < skip[1]:
                continue
            items.append((y, x))
        for y, x in sorted(items):
            self.pine(x, y, self.rng.uniform(s0, s1) * (0.7 + 0.5 * (y - y0) / max(1, y1 - y0)), color)
    def palm(self, x, y, s, color=(18, 58, 54)):
        pts = [(x + math.sin(t * 1.15) * s * 0.07, y - t * s * 0.66) for t in
               [i / 14 for i in range(15)]]
        self.line(pts, shade(color, 0.8) + (255,), max(8, s * 0.045))
        tx, ty = pts[-1]
        for i in range(11):
            ang = math.radians(8 + i * 16.5)          # menyebar ke dua sisi
            side = 1 if i % 2 == 0 else -1
            spread = 0.35 + 0.65 * abs(math.sin(ang))
            ex = tx + side * s * 0.54 * spread
            ey = ty - s * 0.30 * math.cos(ang) + s * 0.30 * spread
            curve = []
            for k in range(15):
                t = k / 14
                curve.append((tx + (ex - tx) * t,
                              ty + (ey - ty) * t - math.sin(t * math.pi) * s * 0.17))
            self.line(curve, color + (255,), max(9, s * 0.042))
            for k in range(3, 14, 2):                  # anak daun halus
                px, py = curve[k]
                self.line([(px, py), (px + side * s * 0.07, py + s * 0.075)],
                          color + (170,), max(3, s * 0.014))
        for dx in (-17, 0, 17):
            self.ell([tx + dx - 14, ty + 4, tx + dx + 14, ty + 32], (104, 74, 44, 255))
    def round_tree(self, x, y, s, pink=False, leaf=(34, 100, 72)):
        self.line([(x, y), (x + s * 0.05, y - s * 0.48)], (62, 46, 34, 255),
                  max(7, s * 0.045))
        self.line([(x + s * 0.03, y - s * 0.34), (x - s * 0.24, y - s * 0.56)],
                  (62, 46, 34, 255), max(5, s * 0.028))
        self.line([(x + s * 0.04, y - s * 0.40), (x + s * 0.28, y - s * 0.60)],
                  (62, 46, 34, 255), max(5, s * 0.028))
        cols = [(246, 190, 210), (240, 168, 196), (252, 214, 228)] if pink else \
               [leaf, shade(leaf, 1.22), shade(leaf, 0.82)]
        for i in range(20):
            cx = x + self.rng.uniform(-s * 0.44, s * 0.44)
            cy = y - s * 0.66 + self.rng.uniform(-s * 0.20, s * 0.18)
            r = self.rng.uniform(s * 0.15, s * 0.28)
            self.ell([cx - r, cy - r * 0.74, cx + r, cy + r * 0.74],
                     self.rng.choice(cols) + (232,))

    # ---- bangunan ----
    def windows(self, x, y, w, h, n=24, warm=True):
        for i in range(n):
            wx = self.rng.uniform(x + 10, x + w - 20)
            wy = self.rng.uniform(y + 12, y + h - 26)
            self.rrect([wx, wy, wx + 10, wy + 14], 3, (196, 220, 228, 150))
            if warm: self.lamps.append((wx, wy, 10, 14))
    def building(self, x, base, w, h, color, win=22, taper=0.0):
        tw = w * taper
        self.grad_poly([(x + tw, base - h), (x + w - tw, base - h),
                        (x + w, base), (x, base)],
                       shade(color, 1.16), shade(color, 0.78))
        self.windows(x + tw, base - h, w - 2 * tw, h, win)
    def skyline(self, base, color, seed, hmin=280, hmax=780):
        r = random.Random(seed); x = -30
        while x < W + 30:
            w = r.uniform(105, 205); h = r.uniform(hmin, hmax)
            self.building(x, base, w, h, color, int(h / 30), taper=r.uniform(0, 0.10))
            if r.random() < 0.35:
                self.rrect([x + w * 0.40, base - h - 46, x + w * 0.60, base - h + 4],
                           8, shade(color, 1.05) + (255,))
            x += w + r.uniform(8, 38)
    def roof_curve(self, cx, y, w, rise, color=ROOF, thick=0.42):
        pts = []
        for i in range(25):
            fx = i / 24
            pts.append((cx - w / 2 + fx * w, y - rise * math.sin(math.pi * fx) ** 0.8))
        for i in range(24, -1, -1):
            fx = i / 24
            pts.append((cx - w / 2 + fx * w, y - rise * thick * math.sin(math.pi * fx) ** 0.9))
        self.poly(pts, color + (255,))
        self.line([(cx - w * 0.30, y - rise * 0.97), (cx, y - rise * 1.04),
                   (cx + w * 0.30, y - rise * 0.97)], shade(color, 1.35) + (255,), 9)
    def hanok(self, cx, base, w=540):
        x0, x1 = cx - w / 2, cx + w / 2; wall_h = w * 0.25
        self.ell([x0 - 80, base - 14, x1 + 80, base + 30], (6, 20, 30, 66))
        self.rrect([x0 + 14, base - 34, x1 - 14, base], 8, (140, 152, 156, 255))
        self.rect([x0 + 36, base - wall_h, x1 - 36, base - 28], WALL + (255,))
        self.rect([x0 + 22, base - wall_h - 16, x1 - 22, base - wall_h + 10], WOOD + (255,))
        for i in range(5):
            px = x0 + 36 + i * (w - 72) / 4
            self.rect([px, base - wall_h, px + 19, base - 28], WOOD + (255,))
        for i in range(4):
            wx = x0 + 66 + i * (w - 132) / 4; ww = (w - 132) / 4 - 36
            if i == 2:
                self.rrect([wx, base - wall_h + 20, wx + ww + 18, base - 28], 6,
                           (110, 78, 48, 255))
                self.rect([wx + 11, base - wall_h + 34, wx + ww + 7, base - wall_h + 80],
                          CREAM + (255,)); self.lamps.append((wx + 11, base - wall_h + 34, ww - 4, 46))
            else:
                self.rect([wx, base - wall_h + 28, wx + ww, base - 56], CREAM + (255,)); self.lamps.append((wx, base - wall_h + 28, ww, wall_h - 84))
                self.line([(wx + ww / 2, base - wall_h + 28), (wx + ww / 2, base - 56)],
                          WOOD + (255,), 5)
                self.line([(wx, base - wall_h + 66), (wx + ww, base - wall_h + 66)],
                          WOOD + (255,), 5)
        self.roof_curve(cx, base - wall_h - 22, w * 1.26, w * 0.24)
        for i in range(11):
            fx = 0.08 + i * 0.084; x = cx - w * 0.63 + fx * w * 1.26
            self.line([(x, base - wall_h - 28 - w * 0.21 * math.sin(math.pi * fx) ** 0.82),
                       (x + (-24 if fx < 0.5 else 24), base - wall_h - 32)],
                      (190, 214, 226, 58), 3)
    def torii(self, cx, base, w=460, h=560, color=RED):
        for sx in (-1, 1):
            px = cx + sx * w * 0.33
            self.grad_poly([(px - 21, base - h), (px + 21, base - h),
                            (px + 26, base), (px - 26, base)],
                           shade(color, 1.12), shade(color, 0.8))
        pts = [(cx - w / 2 + i / 20 * w,
                base - h - 66 + 30 * (abs(i / 20 - 0.5) * 2) ** 2) for i in range(21)]
        pts += [(cx + w / 2 - i / 20 * w,
                 base - h - 8 + 22 * (abs(i / 20 - 0.5) * 2) ** 2) for i in range(21)]
        self.poly(pts, shade(color, 1.05) + (255,))
        self.rrect([cx - w * 0.43, base - h + 96, cx + w * 0.43, base - h + 136], 10,
                   color + (255,))
        self.rect([cx - 17, base - h - 60, cx + 17, base - h + 96], shade(color, 0.92) + (255,))
    def pagoda(self, cx, base, w=290, tiers=5, color=DEEP):
        y = base
        for i in range(tiers):
            ww = w * (1 - i * 0.12); hh = 116
            self.grad_poly([(cx - ww * 0.30, y - hh), (cx + ww * 0.30, y - hh),
                            (cx + ww * 0.34, y), (cx - ww * 0.34, y)],
                           shade(color, 1.25), shade(color, 0.85))
            for k in range(3):
                self.rrect([cx - ww * 0.18 + k * ww * 0.15, y - hh + 36,
                            cx - ww * 0.18 + k * ww * 0.15 + 23, y - hh + 74], 4, (196, 220, 228, 170))
                self.lamps.append((cx - ww * 0.18 + k * ww * 0.15, y - hh + 36, 23, 38))
            self.roof_curve(cx, y - hh + 10, ww * 1.30, 52)
            y -= hh + 30
        self.line([(cx, y + 26), (cx, y - 74)], color + (255,), 9)
        self.ell([cx - 13, y - 92, cx + 13, y - 66], (220, 232, 236, 200)); self.lamps.append((cx - 13, y - 92, 26, 26))
    def stupa(self, cx, base, w, h, color=DEEP):
        pts = [(cx - w / 2, base)]
        for i in range(21):
            a = math.pi * (1 - i / 20)
            pts.append((cx + math.cos(a) * w / 2, base - math.sin(a) * h * 0.82))
        pts.append((cx + w / 2, base))
        self.grad_poly(pts, shade(color, 1.5), shade(color, 0.85))
        self.line([(cx, base - h * 0.80), (cx, base - h)], shade(color, 1.3) + (255,), 8)
        for i in range(5):
            yy = base - h * 0.16 - i * h * 0.15
            ww = w * 0.46 * math.cos(i * 0.32)
            self.line([(cx - ww, yy), (cx + ww, yy)], (190, 216, 214, 46), 4)
    def prang(self, cx, base, w, h, color=(44, 82, 92)):
        pts = [(cx - w / 2, base)]
        for i in range(21):
            t = i / 20
            pts.append((cx - w / 2 * (1 - t) ** 0.72, base - h * t))
        for i in range(20, -1, -1):
            t = i / 20
            pts.append((cx + w / 2 * (1 - t) ** 0.72, base - h * t))
        self.grad_poly(pts, shade(color, 1.35), shade(color, 0.8))
        for i in range(1, 7):
            t = i / 7; yy = base - h * t; ww = w / 2 * (1 - t) ** 0.72
            self.line([(cx - ww, yy), (cx + ww, yy)], (196, 222, 220, 66), 5)
    def finish(self, name):
        if os.environ.get('ONLY') and name not in os.environ['ONLY'].split(','): return
        img = self.img.resize((2160, 4800), Image.LANCZOS)  # aset resolusi tinggi
        noise = Image.effect_noise((2160, 4800), 16).convert("L")
        grain = Image.merge("RGBA", (noise, noise, noise, Image.new("L", (2160, 4800), 9)))
        img.alpha_composite(grain)
        path = os.path.join(OUT, name + ".webp")
        img.save(path, "WEBP", quality=96, method=4)
        # lapisan lampu terpisah: renderer menyalakannya malam, mati siang
        lamp = Image.new("RGBA", (2160, 4800), (0, 0, 0, 0))
        ld = ImageDraw.Draw(lamp, "RGBA")
        for (lx, ly, lw, lh) in self.lamps:
            lx, ly, lw, lh = lx * 1.5, ly * 1.5, lw * 1.5, lh * 1.5
            ld.ellipse([lx - lw * 0.9, ly - lh * 0.9, lx + lw * 1.9, ly + lh * 1.9],
                       fill=(255, 196, 96, 74))
        lamp = lamp.filter(ImageFilter.GaussianBlur(20))
        ld = ImageDraw.Draw(lamp, "RGBA")
        for (lx, ly, lw, lh) in self.lamps:
            lx, ly, lw, lh = lx * 1.5, ly * 1.5, lw * 1.5, lh * 1.5
            ld.rounded_rectangle([lx, ly, lx + lw, ly + lh], radius=5,
                                 fill=(255, 214, 128, 255))
        lpath = os.path.join(OUT, name + "-lamps.webp")
        lamp.save(lpath, "WEBP", quality=90, method=4)
        print(name, img.size, os.path.getsize(path), "lamps", len(self.lamps),
              os.path.getsize(lpath))

# ================= 17 lanskap =================
# KR — desa hanok menapak tanah, Menara Namsan kokoh, gerbang, kolam
s = Scene(101)
s.hills(2130, 150, (110, 152, 158), (70, 116, 122), 11, bottom=2720, mist=46)
tx, tbase = 1160, 2430
s.hills(2380, 80, (62, 110, 106), (40, 86, 84), 19, bottom=2620)
# Namsan: badan menara meruncing lebar, dek observasi, antena (bukan tiang)
s.grad_poly([(tx - 72, tbase), (tx - 34, 1870), (tx + 34, 1870), (tx + 72, tbase)],
            (58, 94, 106), (30, 60, 72))
s.rrect([tx - 78, 1816, tx + 78, 1896], 16, (36, 68, 82, 255))
s.rrect([tx - 58, 1726, tx + 58, 1824], 14, (44, 80, 94, 255))
for wx in range(tx - 42, tx + 34, 21):
    s.rect([wx, 1756, wx + 11, 1796], (196, 220, 228, 180))
    s.lamps.append((wx, 1756, 11, 40))
s.poly([(tx - 30, 1726), (tx + 30, 1726), (tx + 12, 1666), (tx - 12, 1666)], (36, 68, 82, 255))
s.line([(tx, 1666), (tx, 1510)], (36, 68, 82, 255), 9)
s.ell([tx - 11, 1492, tx + 11, 1514], (255, 128, 106, 255)); s.lamps.append((tx - 11, 1492, 22, 22))
s.hills(2480, 100, (52, 104, 102), (30, 76, 76), 23, bottom=2880, mist=30)
s.pines(56, 2500, 2760, 150, 290, (24, 68, 66))
s.ground(2660, (32, 84, 70))            # tanah desa: hanok menapak di sini
s.hanok(410, 2880, 560); s.hanok(1010, 2940, 440)
for i in range(7):                       # jalan batu di depan hanok
    s.ell([300 + i * 130, 2920 + (i % 2) * 34, 392 + i * 130, 2952 + (i % 2) * 34],
          (150, 162, 158, 170))
s.rect([1252, 2720, 1408, 2900], (156, 70, 56, 255))
s.roof_curve(1330, 2730, 310, 74, (42, 80, 92))
s.rrect([1298, 2780, 1362, 2900], 26, DEEP + (255,))
s.pines(8, 2760, 2960, 220, 330, DEEP, skip=(60, 1240))
s.water(3020, (36, 94, 104)); s.finish("KR")

# JP — Fuji mulus, torii di laut, sakura di darat tepi danau, pagoda
s = Scene(102)
s.volcano(520, 2640, 1240, 880, (92, 134, 152), (52, 96, 112), snow=0.34)
s.mist(2560, 40)
s.hills(2520, 100, (52, 104, 100), (30, 76, 76), 31, bottom=2860)
s.pines(10, 2620, 2820, 220, 350, DEEP, x0=540, skip=(740, 1300))
s.water(2860, (34, 96, 118))
# tepian darat kiri & kanan: sakura dan pagoda menapak tanah, bukan di kolam
s.grad_poly([(-80, 2780), (560, 2830), (640, 2920), (520, 3020), (-80, 3060)],
            (52, 106, 88), (28, 72, 66))
s.grad_poly([(1080, 2820), (1520, 2780), (1520, 3040), (1140, 3000), (1020, 2900)],
            (52, 106, 88), (28, 72, 66))
s.pagoda(1260, 2880, 250, 5); s.torii(880, 3000, 500, 600)
s.round_tree(200, 2900, 410, pink=True); s.round_tree(420, 2950, 300, pink=True)
for i in range(40):                      # kelopak sakura di tepian
    x = s.rng.uniform(20, 560); y = s.rng.uniform(2880, 3030)
    s.ell([x, y, x + 16, y + 9], (246, 196, 214, 150))
s.finish("JP")

# ID-JTG — Borobudur menapak, Merapi, sawah, Prambanan jauh
s = Scene(103)
s.volcano(370, 2540, 900, 640, (96, 134, 130), (56, 100, 100), snow=0.10)
s.mist(2480, 38)
s.hills(2440, 100, (54, 106, 98), (32, 78, 72), 41, bottom=2820)
for cx, hh in [(150, 320), (252, 420), (354, 320)]:      # Prambanan jauh
    s.prang(cx, 2840, 128, hh, (38, 76, 76))
for i in range(5):                                        # undakan Borobudur
    inset = i * 64; yb = 2820 - i * 76
    s.grad_poly([(610 + inset, yb), (1270 - inset, yb),
                 (1246 - inset, yb - 76), (634 + inset, yb - 76)],
                shade(DEEP, 1.55), shade(DEEP, 0.95))
for sx, sy in [(740, 2560), (1140, 2560)]:   # stupa duduk di undakan
    s.stupa(sx, sy, 164, 180)
s.stupa(940, 2446, 210, 250)
s.terraces(2840)
s.palm(185, 2890, 430); s.palm(1325, 2930, 390); s.finish("ID-JTG")

# ID-JKT — Monas + skyline
s = Scene(104)
s.hills(2520, 90, (104, 146, 152), (72, 116, 122), 50, bottom=2840, mist=36)
s.skyline(2840, (56, 92, 108), 51, 300, 820)
s.skyline(2900, (30, 62, 78), 52, 220, 620)
s.grad_poly([(646, 2900), (704, 2080), (736, 2080), (794, 2900)],
            (226, 232, 228), (168, 182, 182))
s.poly([(720, 1896), (770, 2016), (738, 2088), (702, 2080), (684, 2004)],
       (255, 182, 70, 255))
s.rrect([556, 2828, 884, 2900], 14, (36, 66, 80, 255))
s.ground(2900, (26, 66, 60))
for x in range(100, 1400, 185):
    s.line([(x, 3020), (x, 2876)], DEEP + (255,), 8)
    s.ell([x - 17, 2844, x + 17, 2878], (224, 234, 236, 210)); s.lamps.append((x - 17, 2844, 34, 34))
    s.round_tree(x + 88, 3040, 300)
s.finish("ID-JKT")

# ID-JBR — Gedung Sate, bukit Parahyangan, kebun teh
s = Scene(105)
s.hills(2280, 170, (104, 148, 146), (68, 114, 112), 61, bottom=2820, mist=42)
s.hills(2560, 110, (54, 106, 96), (32, 78, 72), 62, bottom=2920)
s.rrect([330, 2570, 1110, 2870], 12, WALL + (255,))
s.poly([(272, 2592), (720, 2392), (1168, 2592), (1080, 2592), (720, 2468), (360, 2592)],
       ROOF + (255,))
s.rrect([632, 2252, 808, 2432], 10, WALL + (255,))
s.poly([(596, 2272), (720, 2142), (844, 2272), (782, 2272), (720, 2196), (658, 2272)],
       ROOF + (255,))
s.line([(720, 2142), (720, 1992)], DEEP + (255,), 10)
for yy, r in [(2072, 31), (2024, 25), (1982, 19)]:
    s.ell([720 - r, yy - r, 720 + r, yy + r], DEEP + (255,))
for x in range(392, 1052, 92):
    s.rrect([x, 2652, x + 48, 2772], 16, (76, 100, 112, 255))
s.terraces(2890)
s.pines(16, 2600, 2920, 240, 420, DEEP, skip=(250, 1190)); s.finish("ID-JBR")

# ID-YGY — Tugu, Malioboro, Merapi jauh
s = Scene(106)
s.volcano(1130, 2500, 820, 560, (104, 142, 140, ), (64, 108, 106), snow=0.08)
s.mist(2460, 34)
s.skyline(2840, (60, 98, 110), 71, 180, 460)
s.grad_poly([(616, 2840), (694, 2040), (746, 2040), (824, 2840)],
            (240, 236, 224), (196, 198, 190))
s.rrect([540, 2840, 900, 2916], 12, (46, 72, 84, 255))
s.rrect([470, 2916, 970, 2984], 12, (32, 56, 68, 255))
s.ell([694, 1958, 746, 2010], (255, 196, 92, 255))
s.ground(2920, (30, 70, 62))
for x in [140, 300, 1140, 1300]:
    s.line([(x, 3040), (x, 2840)], DEEP + (255,), 9)
    s.ell([x - 24, 2800, x + 24, 2848], (224, 234, 236, 210)); s.lamps.append((x - 24, 2800, 48, 48))
    s.round_tree(x + 92, 3040, 330)
s.finish("ID-YGY")

# ID-JTM — Bromo caldera mulus, Semeru, lautan pasir
s = Scene(107)
s.volcano(1190, 2540, 760, 700, (102, 140, 144), (62, 104, 108), snow=0.12)
s.mist(2480, 36)
pts = [(x, 2620 - 300 * math.exp(-((x - 690) / 520) ** 2)
        + 60 * math.sin(x * 0.004)) for x in range(-120, W + 121, 40)]
s.grad_poly(pts + [(W + 120, 2920), (-120, 2920)], (84, 104, 104), (44, 66, 70))
s.ell([470, 2318, 910, 2436], (52, 70, 74, 255))          # kawah Bromo
s.ell([540, 2348, 840, 2428], (66, 84, 86, 255))
for i in range(70):
    x = s.rng.uniform(60, 1380); y = s.rng.uniform(2560, 2900)
    s.line([(x, y), (x + s.rng.uniform(30, 90), y)], (210, 224, 218, 52), 4)
s.ground(2900, (52, 78, 72))
s.pines(12, 2820, 3040, 200, 340, DEEP); s.finish("ID-JTM")

# ID — gunung api, kelapa, sawah
s = Scene(108)
s.volcano(640, 2580, 1150, 760, (98, 140, 138), (54, 102, 100), snow=0.07)
s.mist(2520, 40)
s.hills(2520, 110, (52, 106, 94), (30, 78, 70), 81, bottom=2860)
s.terraces(2860)
s.palm(210, 2920, 500); s.palm(420, 2980, 400)
s.palm(1180, 2940, 470); s.palm(1340, 3000, 380); s.finish("ID")

# SG — Marina Bay Sands proporsional, Supertree
s = Scene(109)
s.hills(2540, 80, (106, 148, 154), (74, 118, 124), 90, bottom=2860, mist=34)
s.skyline(2860, (58, 94, 110), 91, 260, 700)
for i, cx in enumerate([520, 720, 920]):                  # tiga menara meruncing
    s.grad_poly([(cx - 74, 2860), (cx - 52, 2080), (cx + 52, 2080), (cx + 74, 2860)],
                (92, 128, 142), (46, 82, 98))
    s.windows(cx - 56, 2120, 112, 700, 44)
pts = [(330 + i / 24 * 780, 2064 - 66 * math.sin(math.pi * i / 24) ** 0.7
        + 26 * (i / 24)) for i in range(25)]               # skypark melengkung
pts += [(1110 - i / 24 * 780, 2118 - 40 * math.sin(math.pi * i / 24) ** 0.7
         + 26 * (1 - i / 24)) for i in range(25)]
s.poly(pts, (38, 70, 86, 255))
s.water(2860, (36, 96, 112))
for cx in [210, 330, 1120, 1240]:                         # Supertree
    s.line([(cx, 2980), (cx, 2660)], (26, 66, 62, 255), 13)
    for dx in (-70, -34, 0, 34, 70):
        s.line([(cx, 2740), (cx + dx, 2620)], (26, 66, 62, 255), 8)
    s.ell([cx - 118, 2566, cx + 118, 2666], (44, 112, 88, 238))
    s.ell([cx - 84, 2546, cx + 84, 2626], (62, 134, 102, 238))
    for dx in (-56, 0, 56): s.lamps.append((cx + dx - 9, 2596, 18, 18))
s.finish("SG")

# VN — Ha Long karst mulus, jung
s = Scene(110)
for cx, w, h in [(250, 430, 620), (620, 520, 780), (1010, 460, 680), (1330, 380, 540)]:
    pts = []
    for i in range(31):
        t = i / 30
        x = cx - w / 2 + w * t
        y = 2820 - h * math.sin(math.pi * t) ** 0.62
        pts.append((x, y))
    s.grad_poly(pts + [(cx + w / 2, 2840), (cx - w / 2, 2840)],
                (86, 132, 130), (38, 84, 84))
    s.mist(2820 - h * 0.55, 26, 70)
s.water(2820, (36, 104, 110))
s.poly([(560, 2980), (880, 2980), (820, 3050), (620, 3050)], (84, 56, 38, 255))
s.line([(720, 2980), (720, 2720)], (70, 48, 32, 255), 10)
for i, (ww, yy) in enumerate([(210, 2760), (180, 2840), (150, 2920)]):
    s.poly([(720, yy - 70), (720 + ww, yy + 10), (720, yy + 34)], (240, 224, 196, 242))
    s.line([(720, yy - 70), (720 + ww, yy + 10)], (160, 120, 80, 255), 5)
s.palm(140, 2920, 420); s.palm(1310, 2940, 400); s.finish("VN")

# KH — Angkor Wat
s = Scene(111)
s.hills(2380, 130, (104, 146, 142), (68, 112, 108), 111, bottom=2840, mist=40)
s.hills(2620, 90, (52, 104, 94), (30, 76, 70), 112, bottom=2880)
s.rrect([250, 2760, 1190, 2860], 12, DEEP + (255,))
s.rrect([330, 2680, 1110, 2770], 12, shade(DEEP, 1.18) + (255,))
for cx, hh, ww in [(430, 520, 210), (720, 680, 260), (1010, 520, 210),
                   (575, 400, 160), (865, 400, 160)]:
    s.prang(cx, 2700, ww, hh, (34, 78, 82))
s.water(2880, (38, 98, 102))
for i in range(26):
    x = s.rng.uniform(60, 1380); y = s.rng.uniform(2940, 3140)
    s.ell([x - 26, y - 9, x + 26, y + 9], (52, 122, 88, 190))
    if i % 4 == 0:
        s.ell([x - 11, y - 22, x + 11, y - 2], (246, 178, 200, 240))
s.palm(150, 2920, 460); s.palm(1300, 2940, 430); s.finish("KH")

# TH — Wat Arun di Chao Phraya
s = Scene(112)
s.hills(2500, 90, (106, 148, 150), (72, 116, 120), 121, bottom=2860, mist=34)
s.skyline(2860, (62, 98, 112), 122, 200, 520)
s.rrect([300, 2780, 1140, 2870], 12, (36, 72, 82, 255))
s.prang(720, 2800, 330, 820, (48, 90, 100))
s.prang(430, 2800, 210, 560, (42, 82, 94))
s.prang(1010, 2800, 210, 560, (42, 82, 94))
s.prang(575, 2800, 150, 400, (38, 76, 88))
s.prang(865, 2800, 150, 400, (38, 76, 88))
s.water(2870, (36, 98, 112))
s.poly([(520, 3020), (920, 3020), (850, 3080), (590, 3080)], (92, 62, 40, 255))
s.rrect([650, 2956, 790, 3024], 12, (150, 96, 60, 255))
s.finish("TH")

# MY — Petronas
s = Scene(113)
s.hills(2520, 100, (104, 148, 150), (70, 116, 120), 131, bottom=2860, mist=36)
s.skyline(2860, (58, 96, 110), 132, 260, 720)
for cx in (560, 880):
    pts = [(cx - 92, 2860)]
    for i in range(21):
        t = i / 20
        pts.append((cx - 92 * (1 - t) ** 0.55, 2860 - 760 * t))
    for i in range(20, -1, -1):
        t = i / 20
        pts.append((cx + 92 * (1 - t) ** 0.55, 2860 - 760 * t))
    pts.append((cx + 92, 2860))
    s.grad_poly(pts, (128, 162, 172), (62, 102, 116))
    s.line([(cx, 2100), (cx, 1960)], (92, 128, 140, 255), 9)
    for i in range(9):
        yy = 2780 - i * 78; ww = 84 * (1 - i / 11) ** 0.55
        s.line([(cx - ww, yy), (cx + ww, yy)], (220, 240, 244, 74), 5)
    s.windows(cx - 70, 2180, 140, 640, 40)
s.rrect([560, 2406, 880, 2446], 16, (92, 128, 140, 255))   # skybridge
s.ground(2880, (28, 72, 64))
for x in [150, 300, 1150, 1300]:
    s.round_tree(x, 3000, 360)
s.finish("MY")

# HK — Victoria Harbour, Peak
s = Scene(114)
s.hills(2360, 170, (100, 144, 150), (64, 110, 116), 141, bottom=2860, mist=42)
s.skyline(2860, (52, 90, 106), 142, 340, 900)
s.skyline(2900, (28, 60, 76), 143, 240, 660)
s.water(2900, (34, 94, 110))
s.poly([(470, 3040), (970, 3040), (890, 3110), (550, 3110)], (30, 58, 70, 255))
s.rrect([600, 2966, 840, 3044], 12, CREAM + (255,))
for x in range(622, 820, 36):
    s.rrect([x, 2984, x + 22, 3018], 5, (52, 92, 108, 255))
s.finish("HK")

# CN — Tembok Besar mengalir di punggung bukit
s = Scene(115)
s.hills(2220, 170, (108, 150, 150), (72, 118, 120), 151, bottom=2760, mist=44)
s.hills(2500, 140, (60, 112, 106), (36, 84, 80), 152, bottom=2920, mist=32)
# jalur tembok mengikuti kurva bukit (spline sinus), menara di titik tinggi
def wall_y(x):
    return 2560 - 330 * math.exp(-((x - 300) / 430) ** 2) \
               - 430 * math.exp(-((x - 1020) / 480) ** 2) \
               + 90 * math.sin(x * 0.0038 + 0.6)
path = [(x, wall_y(x)) for x in range(-80, W + 81, 32)]
thick = 66
s.poly(path + [(x, y + thick) for x, y in reversed(path)], (96, 116, 120, 255))
s.line(path, (150, 170, 172, 255), 10)
for x in range(-40, W + 40, 74):                            # merlon halus
    y = wall_y(x)
    s.rrect([x, y - 20, x + 34, y + 4], 5, (116, 136, 140, 255))
for cx in (300, 700, 1080):                                 # menara jaga beratap
    y = wall_y(cx)
    s.grad_poly([(cx - 88, y + 140), (cx - 74, y - 132), (cx + 74, y - 132),
                 (cx + 88, y + 140)], (112, 132, 136), (74, 96, 100))
    s.roof_curve(cx, y - 126, 258, 78, (44, 74, 84))
    s.rrect([cx - 30, y - 66, cx + 30, y + 6], 26, DEEP + (255,))
    s.windows(cx - 52, y + 22, 104, 84, 4)
s.hills(2820, 90, (36, 88, 82), (20, 60, 60), 153, bottom=H)
s.pines(46, 2760, 3080, 170, 340, DEEP)
s.finish("CN")

# TW — Taipei 101, pegunungan
s = Scene(116)
s.hills(2340, 180, (104, 148, 148), (68, 114, 114), 161, bottom=2840, mist=42)
s.hills(2600, 110, (54, 106, 100), (32, 78, 76), 162, bottom=2900)
s.skyline(2880, (56, 94, 108), 163, 200, 540)
cx = 760
for i in range(8):                                          # ruas Taipei 101
    yb = 2880 - i * 96; ww = 118 - i * 7
    s.grad_poly([(cx - ww, yb), (cx - ww * 0.82, yb - 96),
                 (cx + ww * 0.82, yb - 96), (cx + ww, yb)],
                (104, 144, 152), (58, 100, 112))
    s.line([(cx - ww * 0.82, yb - 96), (cx + ww * 0.82, yb - 96)],
           (214, 236, 240, 90), 5)
s.line([(cx, 2880 - 8 * 96), (cx, 2880 - 8 * 96 - 150)], (104, 144, 152, 255), 10)
s.windows(cx - 84, 2160, 168, 680, 46)
s.water(2900, (36, 96, 106)); s.finish("TW")

# PH — Mayon kerucut sempurna, Chocolate Hills, kelapa
s = Scene(117)
s.volcano(720, 2620, 1080, 820, (98, 140, 136), (52, 100, 98), snow=0.06)
s.mist(2540, 38)
for cx, w, h in [(190, 460, 300), (520, 540, 360), (920, 560, 380), (1280, 480, 320)]:
    pts = [(cx - w / 2 + w * i / 24, 2920 - h * math.sin(math.pi * i / 24) ** 0.8)
           for i in range(25)]
    s.grad_poly(pts + [(cx + w / 2, 2940), (cx - w / 2, 2940)],
                (92, 146, 102), (48, 104, 72))
s.terraces(2940)
s.palm(205, 2980, 480); s.palm(1240, 3000, 450); s.finish("PH")
print("selesai 17 lanskap v2.4")
