#!/usr/bin/env python3
"""Lanskap negara v2.5: berbasis gambar v2.2 (flat Sailfish), diperhalus.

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
            ts = (1 - snow * 0.62) ** (1 / 1.55)      # titik lereng di garis salju
            cap = []
            for i in range(21):                        # lereng kiri naik ke puncak
                t = ts + (1 - ts) * i / 20
                cap.append((cx - w / 2 + (w / 2 - w * 0.045) * t, base - h * t ** 1.55 - 2))
            for i in range(1, 10):
                a = math.pi * (1 - i / 10)
                cap.append((cx + math.cos(a) * w * 0.045, base - h - math.sin(a) * h * 0.012))
            for i in range(20, -1, -1):
                t = ts + (1 - ts) * i / 20
                cap.append((cx + w / 2 - (w / 2 - w * 0.045) * t, base - h * t ** 1.55 - 2))
            y_snow = base - h * ts ** 1.55
            x_l, x_r = cap[0][0], cap[-1][0]
            for i in range(1, 16):                     # tepi bawah salju berombak
                t = i / 16
                cap.append((x_r + (x_l - x_r) * t,
                            y_snow + h * 0.035 * math.sin(t * math.pi) + 12 * math.sin(t * 17)))
            self.poly(cap, (240, 247, 249, 238))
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
        self.line(pts, shade(color, 0.75) + (255,), max(9, s * 0.05))
        for i in range(4):  # ruas batang
            t=0.25+i*0.2; px,py=pts[int(t*14)]
            self.line([(px-s*0.035,py),(px+s*0.035,py)],shade(color,1.25)+(160,),4)
        tx, ty = pts[-1]
        for i in range(12):
            ang = math.radians(-168 + i * 15.5)   # kipas penuh dua sisi
            L = s * (0.46 + 0.14*abs(math.cos(ang)))
            ex = tx + math.cos(ang)*L
            ey = ty + math.sin(ang)*L*0.62 + s*0.20*abs(math.cos(ang))
            curve=[]
            for k in range(13):
                t=k/12
                curve.append((tx+(ex-tx)*t, ty+(ey-ty)*t-math.sin(t*math.pi)*s*0.13))
            # daun terisi: lebar di tengah, runcing di ujung
            left=[];right=[]
            for k,(px,py) in enumerate(curve):
                t=k/12; wdt=s*0.045*math.sin(math.pi*min(1,t*1.15))*(1-t*0.55)
                left.append((px,py-wdt)); right.append((px,py+wdt))
            self.poly(left+list(reversed(right)), shade(color,0.92+0.16*(i%3)/2)+(255,))
            self.line(curve, shade(color,1.3)+(120,), max(3,s*0.012))
        for dx in (-18, 0, 18):
            self.ell([tx + dx - 15, ty + 6, tx + dx + 15, ty + 36], (116, 82, 48, 255))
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
        # grid jendela rapi (v2.5): kolom/baris teratur, lampu subset
        cols=max(1,int(w//38)); rows=max(1,int(h//52))
        for c in range(cols):
            for r in range(rows):
                if self.rng.random()<0.22: continue
                wx=x+14+c*(w-28)/max(1,cols-1)-7 if cols>1 else x+w/2-7
                wy=y+18+r*(h-36)/max(1,rows-1)-10 if rows>1 else y+h/2-10
                self.rrect([wx,wy,wx+14,wy+20],3,(198,222,230,135))
                if warm and self.rng.random()<0.62:
                    self.lamps.append((wx,wy,14,20))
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
    def roof_curve(self, cx, y, w, rise, color=ROOF, thick=0.64):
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
    # ---- v2.5: landmark detail flat ----
    def flag(self, x, y, s=90, color=(196, 84, 62)):
        self.line([(x, y), (x, y - s)], (52, 62, 66, 255), 6)
        pts = [(x, y - s), (x + s * 0.72, y - s * 0.88), (x + s * 0.58, y - s * 0.72),
               (x + s * 0.72, y - s * 0.56), (x, y - s * 0.46)]
        self.poly(pts, color + (255,))
    def street_lamp(self, x, base, h=300):
        self.line([(x, base), (x, base - h)], DEEP + (255,), 9)
        self.line([(x - 34, base - h + 26), (x + 34, base - h + 26)], DEEP + (255,), 7)
        for dx in (-34, 34):
            self.ell([x + dx - 19, base - h - 12, x + dx + 19, base - h + 26],
                     (232, 240, 240, 225)); self.lamps.append((x + dx - 19, base - h - 12, 38, 38))
    def tiered_prang(self, cx, base, w, h, color=(48, 90, 100)):
        """Prang Wat Arun: undakan, badan beruas cincin, porselen, puncak runcing."""
        for i in range(3):
            ww = w * (0.78 - i * 0.13); yb = base - i * 44
            self.grad_poly([(cx - ww / 2, yb), (cx + ww / 2, yb),
                            (cx + ww / 2 - 22, yb - 44), (cx - ww / 2 + 22, yb - 44)],
                           shade(color, 1.28), shade(color, 0.9))
        top = base - 132; bh = h - 132
        def half(t): return w / 2 * (1 - t) ** 0.62 * (1 - 0.18 * t)
        pts = [(cx - half(i / 28), top - bh * i / 28) for i in range(29)]
        pts += [(cx + half(i / 28), top - bh * i / 28) for i in range(28, -1, -1)]
        self.grad_poly(pts, shade(color, 1.42), shade(color, 0.82))
        for i in range(1, 15):
            t = i / 15; yy = top - bh * t; hw = half(t)
            self.line([(cx - hw, yy), (cx + hw, yy)], (214, 232, 228, 96), 6)
            for fx in (-0.62, -0.3, 0, 0.3, 0.62):
                self.ell([cx + fx * hw - 7, yy - 26, cx + fx * hw + 7, yy - 12],
                         (240, 226, 196, 150))
        self.line([(cx, top - bh), (cx, top - bh - 92)], shade(color, 1.3) + (255,), 9)
        self.ell([cx - 14, top - bh - 118, cx + 14, top - bh - 90], (255, 214, 140, 255))
        self.lamps.append((cx - 14, top - bh - 118, 28, 28))
    def lotus_tower(self, cx, base, w, h, color=(34, 78, 82)):
        """Menara Angkor/Prambanan bentuk kuncup teratai beruas."""
        def half(t):
            return w / 2 * (0.66 + 0.42 * math.sin(math.pi * min(1.0, t * 1.12))) * (1 - t) ** 0.52
        pts = [(cx - half(i / 30), base - h * i / 30) for i in range(31)]
        pts += [(cx + half(i / 30), base - h * i / 30) for i in range(30, -1, -1)]
        self.grad_poly(pts, shade(color, 1.5), shade(color, 0.85))
        for i in range(1, 11):
            t = i / 11; yy = base - h * t; hw = half(t)
            self.line([(cx - hw, yy), (cx + hw, yy)], (206, 228, 224, 44), 6)
        self.ell([cx - 11, base - h - 22, cx + 11, base - h], shade(color, 1.5) + (255,))
    def gwanghwamun(self, cx, base, w=660):
        """Gerbang Gwanghwamun: alas batu 3 lengkung, paviliun kayu atap 2 tingkat."""
        x0, x1 = cx - w / 2, cx + w / 2
        self.grad_poly([(x0, base), (x0 + 26, base - 210), (x1 - 26, base - 210), (x1, base)],
                       (148, 158, 156), (104, 118, 118))
        for i, fx in enumerate((-0.30, 0, 0.30)):
            aw = 96 if i == 1 else 76; ah = 168 if i == 1 else 138
            self.rrect([cx + fx * w - aw / 2, base - ah, cx + fx * w + aw / 2, base + 4],
                       aw // 2, DEEP + (255,))
            self.rrect([cx + fx * w - aw / 2 + 12, base - ah + 16,
                        cx + fx * w + aw / 2 - 12, base + 4], aw // 2 - 8, (24, 52, 58, 255))
        for i in range(9):
            x = x0 + 40 + i * (w - 80) / 8
            self.line([(x, base - 196), (x, base - 14)], (90, 104, 104, 110), 4)
        self.rect([x0 + 18, base - 238, x1 - 18, base - 208], (122, 134, 132, 255))
        # paviliun bawah
        self.rect([cx - w * 0.40, base - 368, cx + w * 0.40, base - 238], (146, 84, 58, 255))
        for i in range(7):
            x = cx - w * 0.40 + i * w * 0.80 / 6
            self.rect([x - 11, base - 368, x + 11, base - 238], (110, 58, 42, 255))
            if i < 6:
                wx = x + w * 0.80 / 12
                self.rrect([wx - 26, base - 338, wx + 26, base - 268], 6, CREAM + (235,))
                self.lamps.append((wx - 26, base - 338, 52, 70))
        self.roof_curve(cx, base - 352, w * 1.04, 138, (38, 66, 80))
        # paviliun atas
        self.rect([cx - w * 0.27, base - 512, cx + w * 0.27, base - 428], (146, 84, 58, 255))
        for i in range(5):
            x = cx - w * 0.27 + i * w * 0.54 / 4
            self.rect([x - 10, base - 512, x + 10, base - 428], (110, 58, 42, 255))
        self.rrect([cx - 74, base - 500, cx + 74, base - 446], 8, (36, 62, 76, 255))
        for i in range(3):
            self.rrect([cx - 52 + i * 40, base - 488, cx - 28 + i * 40, base - 458], 4,
                       (240, 228, 196, 255))
        self.roof_curve(cx, base - 494, w * 0.78, 148, (38, 66, 80))
        for dx in (-w * 0.30, w * 0.30):
            self.ell([cx + dx - 13, base - 470, cx + dx + 13, base - 444], (255, 196, 110, 255))
            self.lamps.append((cx + dx - 13, base - 470, 26, 26))
    def skytree(self, cx, base, h=1280):
        """Tokyo Skytree: kisi meruncing, 2 dek observasi, antena."""
        def half(t): return 118 * (1 - t) ** 0.72 + 16
        pts = [(cx - half(i / 24), base - h * 0.86 * i / 24) for i in range(25)]
        pts += [(cx + half(i / 24), base - h * 0.86 * i / 24) for i in range(24, -1, -1)]
        self.grad_poly(pts, (168, 196, 204), (104, 142, 156))
        for i in range(11):
            t0, t1 = i / 11, (i + 1) / 11
            y0, y1 = base - h * 0.86 * t0, base - h * 0.86 * t1
            self.line([(cx - half(t0), y0), (cx + half(t1), y1)], (226, 240, 242, 120), 5)
            self.line([(cx + half(t0), y0), (cx - half(t1), y1)], (226, 240, 242, 120), 5)
            self.line([(cx - half(t0), y0), (cx + half(t0), y0)], (226, 240, 242, 100), 5)
        for t, dw, dh in [(0.66, 150, 74), (0.82, 112, 62)]:
            yy = base - h * 0.86 * t
            self.rrect([cx - dw / 2, yy - dh / 2, cx + dw / 2, yy + dh / 2], 18,
                       (66, 104, 122, 255))
            for wx in range(int(cx - dw / 2 + 16), int(cx + dw / 2 - 20), 26):
                self.rect([wx, yy - 16, wx + 13, yy + 16], (204, 228, 234, 200))
                self.lamps.append((wx, yy - 16, 13, 32))
        self.line([(cx, base - h * 0.86), (cx, base - h)], (104, 142, 156, 255), 11)
        self.ell([cx - 12, base - h - 24, cx + 12, base - h], (255, 140, 110, 255))
        self.lamps.append((cx - 12, base - h - 24, 24, 24))
    def dirgantara(self, cx, base, s=620):
        """Patung Dirgantara Pancoran: sosok perunggu di tugu, tangan menunjuk langit."""
        bronze = (46, 92, 94)
        self.grad_poly([(cx - 58, base), (cx - 34, base - s * 0.52),
                        (cx + 34, base - s * 0.52), (cx + 58, base)],
                       shade(bronze, 1.2), shade(bronze, 0.75))
        self.rrect([cx - 86, base - 26, cx + 86, base], 8, shade(bronze, 0.8) + (255,))
        hip = (cx, base - s * 0.52 - s * 0.20); sho = (cx + s * 0.03, base - s * 0.52 - s * 0.38)
        wdt = max(18, s * 0.072)
        self.line([(cx - 6, base - s * 0.52), hip], bronze + (255,), wdt)                    # kaki tumpu
        self.line([hip, (cx + s * 0.13, base - s * 0.52 - s * 0.10),
                   (cx + s * 0.16, base - s * 0.52 - s * 0.01)], bronze + (255,), wdt * 0.9)  # kaki melangkah
        self.line([hip, sho], bronze + (255,), wdt * 1.25)                                   # torso
        self.line([sho, (cx + s * 0.20, sho[1] - s * 0.16),
                   (cx + s * 0.30, sho[1] - s * 0.30)], bronze + (255,), wdt * 0.85)         # tangan ke langit
        self.line([sho, (cx - s * 0.17, sho[1] + s * 0.05),
                   (cx - s * 0.26, sho[1] + s * 0.16)], bronze + (255,), wdt * 0.85)         # tangan lain
        self.ell([sho[0] - s * 0.045, sho[1] - s * 0.13, sho[0] + s * 0.045, sho[1] - s * 0.04],
                 bronze + (255,))
        self.lamps.append((cx - 22, base - 70, 44, 30))
    def suro_boyo(self, cx, base, s=1.0):
        """Patung Suro & Boyo Surabaya: hiu melengkung di atas, buaya di bawah, melingkar."""
        # alas + gelombang
        self.rrect([cx - 430 * s, base - 54 * s, cx + 430 * s, base], int(16 * s), (36, 72, 80, 255))
        for i in range(7):
            x = cx - 380 * s + i * 126 * s
            self.ell([x, base - 108 * s, x + 150 * s, base - 44 * s], (52, 118, 128, 235))
        def bez(p0, p1, p2, t):
            return ((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0],
                    (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1])
        def body(p0, p1, p2, wmax, color, belly=None):
            top, bot = [], []
            for i in range(31):
                t = i / 30; x, y = bez(p0, p1, p2, t)
                wdt = wmax * s * (math.sin(math.pi * (0.08 + 0.84 * t)) ** 0.8) * (1 - t * 0.25)
                top.append((x, y - wdt / 2)); bot.append((x, y + wdt / 2))
            self.poly(top + list(reversed(bot)), color + (255,))
            if belly:
                self.poly([(x, y - 6 * s) for x, y in bot] +
                          [(x, y + 14 * s) for x, y in reversed(bot)], belly + (200,))
            return top, bot
        # --- HIU (suro): ekor kiri bawah, kepala kanan menunduk ---
        shark = (74, 128, 142)
        top, bot = body((cx - 360 * s, base - 300 * s), (cx - 60 * s, base - 640 * s),
                        (cx + 330 * s, base - 430 * s), 190, shark, (214, 232, 232))
        self.poly([(cx - 360 * s, base - 300 * s), (cx - 470 * s, base - 430 * s),
                   (cx - 420 * s, base - 290 * s), (cx - 478 * s, base - 176 * s)],
                  shade(shark, 0.85) + (255,))                                    # ekor bercabang
        self.poly([(cx - 40 * s, base - 548 * s), (cx + 44 * s, base - 700 * s),
                   (cx + 96 * s, base - 540 * s)], shade(shark, 0.9) + (255,))   # sirip punggung
        self.poly([(cx + 120 * s, base - 452 * s), (cx + 216 * s, base - 356 * s),
                   (cx + 76 * s, base - 392 * s)], shade(shark, 0.82) + (255,))  # sirip dada
        self.ell([cx + 238 * s, base - 478 * s, cx + 264 * s, base - 452 * s], (18, 38, 46, 255))
        for i in range(5):                                                          # gigi
            x = cx + (268 + i * 15) * s
            self.poly([(x, base - 404 * s), (x + 13 * s, base - 404 * s),
                       (x + 6 * s, base - 378 * s)], (246, 248, 246, 255))
        for i in range(3):                                                          # insang
            x = cx + (196 + i * 20) * s
            self.line([(x, base - 500 * s), (x - 12 * s, base - 420 * s)],
                      shade(shark, 0.7) + (200,), max(4, 6 * s))
        # --- BUAYA (boyo): ekor kanan, kepala kiri menengadah ---
        croc = (52, 112, 84)
        top2, bot2 = body((cx + 370 * s, base - 250 * s), (cx + 40 * s, base - 150 * s),
                          (cx - 300 * s, base - 230 * s), 190, croc)
        self.poly([(cx + 370 * s, base - 250 * s), (cx + 478 * s, base - 330 * s),
                   (cx + 452 * s, base - 196 * s)], shade(croc, 0.85) + (255,))  # ekor
        for i in range(2, 29, 3):                                                   # sisik punggung
            x, y = top2[i]
            self.poly([(x - 20 * s, y + 8 * s), (x, y - 30 * s), (x + 20 * s, y + 8 * s)],
                      shade(croc, 0.78) + (255,))
        # moncong panjang ke kiri + gigi + mata menonjol
        self.poly([(cx - 300 * s, base - 268 * s), (cx - 470 * s, base - 238 * s),
                   (cx - 478 * s, base - 202 * s), (cx - 310 * s, base - 186 * s)],
                  shade(croc, 1.08) + (255,))
        for i in range(6):
            x = cx - (452 - i * 26) * s
            self.poly([(x, base - 206 * s), (x + 15 * s, base - 206 * s),
                       (x + 7 * s, base - 182 * s)], (246, 248, 246, 255))
        self.ell([cx - 322 * s, base - 300 * s, cx - 288 * s, base - 266 * s], shade(croc, 1.1) + (255,))
        self.ell([cx - 314 * s, base - 292 * s, cx - 296 * s, base - 274 * s], (18, 38, 46, 255))
        for lx in (-170, 150):                                                      # kaki
            self.line([(cx + lx * s, base - 130 * s), (cx + (lx - 26) * s, base - 66 * s)],
                      shade(croc, 0.85) + (255,), max(10, 26 * s))
        for dx in (-380, 380):
            self.ell([cx + dx * s - 17, base - 96 * s, cx + dx * s + 17, base - 62 * s],
                     (232, 240, 240, 225)); self.lamps.append((cx + dx * s - 17, base - 96 * s, 34, 34))
    def tugu_jogja(self, cx, base, h=1080):
        """Tugu Yogyakarta: alas berundak, tiang beruas, kerucut + bola emas, pagar."""
        for i, (ww, hh) in enumerate([(430, 54), (340, 54), (258, 60)]):
            yb = base - i * 54
            self.grad_poly([(cx - ww / 2, yb), (cx + ww / 2, yb),
                            (cx + ww / 2 - 20, yb - hh), (cx - ww / 2 + 20, yb - hh)],
                           (226, 222, 208), (176, 178, 170))
        top = base - 162 - h
        def half(t): return 74 * (1 - t) ** 0.55 + 20
        pts = [(cx - half(i / 24), base - 162 - h * i / 24) for i in range(25)]
        pts += [(cx + half(i / 24), base - 162 - h * i / 24) for i in range(24, -1, -1)]
        self.grad_poly(pts, (248, 244, 232), (198, 202, 196))
        self.poly([(cx, top), (cx + half(1), base - 162), (cx, base - 162)], (170, 178, 176, 90))
        for i in range(1, 6):
            t = i / 6; yy = base - 162 - h * t
            self.rrect([cx - half(t) - 9, yy - 13, cx + half(t) + 9, yy + 13], 8,
                       (188, 194, 190, 255))
        self.poly([(cx - 52, top + 6), (cx, top - 150), (cx + 52, top + 6)], (232, 228, 214, 255))
        self.ell([cx - 24, top - 196, cx + 24, top - 148], (255, 198, 92, 255))
        self.lamps.append((cx - 24, top - 196, 48, 48))
        for x in range(int(cx - 330), int(cx + 331), 55):                           # pagar
            if abs(x - cx) < 120: continue
            self.line([(x, base + 6), (x, base - 92)], DEEP + (255,), 7)
            self.ell([x - 8, base - 108, x + 8, base - 92], DEEP + (255,))
        self.line([(cx - 330, base - 66), (cx - 120, base - 66)], DEEP + (200,), 6)
        self.line([(cx + 120, base - 66), (cx + 330, base - 66)], DEEP + (200,), 6)
    def monas(self, cx, base, h=1180):
        """Monas: alas museum, tugu meruncing, cawan, lidah api emas."""
        self.rrect([cx - 270, base - 96, cx + 270, base], 12, (54, 84, 96, 255))
        self.rrect([cx - 320, base - 34, cx + 320, base], 10, (40, 68, 80, 255))
        for x in range(int(cx - 220), int(cx + 221), 62):
            self.rrect([x, base - 74, x + 30, base - 36], 5, (196, 220, 228, 170))
            self.lamps.append((x, base - 74, 30, 38))
        top = base - 96 - h
        self.grad_poly([(cx - 86, base - 96), (cx - 34, top + 130),
                        (cx + 34, top + 130), (cx + 86, base - 96)],
                       (240, 242, 238), (182, 194, 196))
        self.poly([(cx, top + 130), (cx + 34, top + 130), (cx + 86, base - 96), (cx, base - 96)],
                  (158, 174, 178, 100))
        self.grad_poly([(cx - 96, top + 138), (cx + 96, top + 138),
                        (cx + 62, top + 66), (cx - 62, top + 66)],
                       (226, 230, 226), (176, 188, 190))                            # cawan
        flame = [(cx, top - 150), (cx + 44, top - 44), (cx + 58, top + 30),
                 (cx + 26, top + 72), (cx - 6, top + 40), (cx - 40, top + 70),
                 (cx - 54, top - 6), (cx - 28, top - 76)]
        self.poly(flame, (255, 186, 72, 255))
        self.poly([(cx, top - 92), (cx + 26, top - 16), (cx + 12, top + 44), (cx - 16, top + 20)],
                  (255, 216, 120, 255))
        self.lamps.append((cx - 30, top - 80, 60, 110))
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

# ================= 17 lanskap v2.5 =================
# KR — Gwanghwamun + hanok + Namsan (lampu malam menyala, siang mati)
s = Scene(101)
s.hills(2060, 150, (110, 152, 158), (70, 116, 122), 11, bottom=2680, mist=46)
tx, tbase = 1185, 2540
s.hills(2320, 80, (62, 110, 106), (40, 86, 84), 19, bottom=2580)
s.grad_poly([(tx - 66, tbase), (tx - 30, 1760), (tx + 30, 1760), (tx + 66, tbase)],
            (58, 94, 106), (30, 60, 72))
s.rrect([tx - 82, 1696, tx + 82, 1784], 16, (36, 68, 82, 255))
s.rrect([tx - 62, 1596, tx + 62, 1704], 14, (44, 80, 94, 255))
for wx in range(tx - 46, tx + 38, 23):
    s.rect([wx, 1630, wx + 12, 1674], (196, 220, 228, 190)); s.lamps.append((wx, 1630, 12, 44))
s.poly([(tx - 32, 1596), (tx + 32, 1596), (tx + 13, 1532), (tx - 13, 1532)], (36, 68, 82, 255))
s.line([(tx, 1532), (tx, 1360)], (36, 68, 82, 255), 9)
s.ell([tx - 12, 1340, tx + 12, 1364], (255, 128, 106, 255)); s.lamps.append((tx - 12, 1340, 24, 24))
s.hills(2440, 100, (52, 104, 102), (30, 76, 76), 23, bottom=2840, mist=30)
s.pines(44, 2460, 2720, 150, 280, (24, 68, 66), skip=(820, 1440))
s.ground(2620, (32, 84, 70))
s.gwanghwamun(500, 2900, 700)
s.hanok(1120, 2940, 530)
for i in range(6):
    s.ell([180 + i * 118, 2946 + (i % 2) * 30, 268 + i * 118, 2976 + (i % 2) * 30],
          (150, 162, 158, 170))
s.street_lamp(855, 3000, 320)
s.water(3040, (36, 94, 104)); s.finish("KR")

# JP — Fuji + Skytree + torii + pagoda + jalan sakura
s = Scene(102)
s.volcano(430, 2620, 1180, 900, (92, 134, 152), (52, 96, 112), snow=0.36)
s.mist(2540, 40)
s.hills(2500, 100, (52, 104, 100), (30, 76, 76), 31, bottom=2840)
s.skyline(2860, (70, 108, 120), 32, 160, 420)
s.skytree(1160, 2880, 1420)
s.water(2880, (34, 96, 118))
s.grad_poly([(-80, 2760), (520, 2820), (600, 2910), (470, 3010), (-80, 3050)],
            (52, 106, 88), (28, 72, 66))
s.grad_poly([(980, 2810), (1520, 2770), (1520, 3030), (1080, 2990), (940, 2890)],
            (52, 106, 88), (28, 72, 66))
s.pagoda(1330, 2870, 240, 5); s.torii(760, 3010, 480, 580)
s.round_tree(180, 2890, 430, pink=True); s.round_tree(400, 2940, 310, pink=True)
s.round_tree(1010, 2930, 280, pink=True)
for i in range(46):
    x = s.rng.uniform(10, 1420); y = s.rng.uniform(2380, 3040)
    s.ell([x, y, x + 15, y + 9], (246, 196, 214, 140))
s.finish("JP")

# ID-JTG — Borobudur besar + Prambanan + Merapi + sawah
s = Scene(103)
s.volcano(330, 2520, 880, 660, (96, 134, 130), (56, 100, 100), snow=0.10)
s.mist(2460, 38)
s.hills(2420, 100, (54, 106, 98), (32, 78, 72), 41, bottom=2800)
for cx, hh in [(120, 380), (225, 500), (330, 380)]:
    s.lotus_tower(cx, 2820, 150, hh, (38, 76, 76))
for i in range(6):
    inset = i * 72; yb = 2840 - i * 82
    s.grad_poly([(520 + inset, yb), (1400 - inset, yb),
                 (1372 - inset, yb - 82), (548 + inset, yb - 82)],
                (74, 118, 116), (42, 84, 86))
    s.line([(548 + inset, yb - 82), (1372 - inset, yb - 82)], (206, 228, 224, 70), 5)
for sx, sy in [(760, 2510), (1160, 2510)]:
    s.stupa(sx, sy, 190, 210, (52, 96, 96))
s.stupa(960, 2370, 250, 300, (52, 96, 96))
s.terraces(2860)
for x in [420, 620, 1300]:
    s.street_lamp(x, 3000, 260)
s.palm(1360, 2930, 420); s.finish("ID-JTG")

# ID-JKT — Monas + Patung Dirgantara + skyline
s = Scene(104)
s.hills(2500, 90, (104, 146, 152), (72, 116, 122), 50, bottom=2820, mist=36)
s.skyline(2850, (56, 92, 108), 51, 240, 640)
s.monas(470, 2920, 1120)
s.dirgantara(1085, 2960, 780)
s.ground(2920, (26, 66, 60))
for x in [120, 800, 1330]:
    s.street_lamp(x, 3030, 300); s.round_tree(x + 105, 3050, 290)
s.finish("ID-JKT")

# ID-JBR — Gedung Sate detail + Parahyangan + kebun teh
s = Scene(105)
s.hills(2240, 170, (104, 148, 146), (68, 114, 112), 61, bottom=2800, mist=42)
s.hills(2520, 110, (54, 106, 96), (32, 78, 72), 62, bottom=2900)
s.rrect([250, 2480, 1190, 2880], 12, WALL + (255,))
s.poly([(190, 2506), (720, 2260), (1250, 2506), (1150, 2506), (720, 2356), (290, 2506)],
       ROOF + (255,))
s.rrect([600, 2080, 840, 2320], 10, WALL + (255,))
s.poly([(548, 2108), (720, 1920), (892, 2108), (808, 2108), (720, 2010), (632, 2108)],
       ROOF + (255,))
s.line([(720, 1920), (720, 1690)], DEEP + (255,), 12)
for yy, r in [(1806, 40), (1742, 33), (1686, 26)]:
    s.ell([720 - r, yy - r, 720 + r, yy + r], DEEP + (255,))
for x in range(322, 1090, 94):
    s.rrect([x, 2620, x + 52, 2760], 18, (76, 100, 112, 255))
    s.lamps.append((x + 6, 2632, 40, 116))
    s.line([(x + 26, 2620), (x + 26, 2760)], WALL + (160,), 5)
s.rrect([640, 2620, 800, 2880], 10, (96, 66, 42, 255))
s.terraces(2900)
s.pines(14, 2560, 2900, 240, 420, DEEP, skip=(180, 1260)); s.finish("ID-JBR")

# ID-YGY — Tugu Yogyakarta + Merapi + lampu Malioboro
s = Scene(106)
s.volcano(1150, 2500, 800, 580, (104, 142, 140), (64, 108, 106), snow=0.08)
s.mist(2460, 34)
s.skyline(2850, (60, 98, 110), 71, 150, 400)
s.tugu_jogja(660, 2930, 940)
s.ground(2930, (30, 70, 62))
for x in [150, 1180, 1330]:
    s.street_lamp(x, 3040, 330); s.round_tree(x + 100, 3050, 320)
s.finish("ID-YGY")

# ID-JTM — Bromo + Semeru + Suro-Boyo Surabaya
s = Scene(107)
s.volcano(1180, 2540, 740, 720, (102, 140, 144), (62, 104, 108), snow=0.12)
s.mist(2480, 36)
pts = [(x, 2600 - 320 * math.exp(-((x - 430) / 500) ** 2)
        + 56 * math.sin(x * 0.004)) for x in range(-120, W + 121, 40)]
s.grad_poly(pts + [(W + 120, 2900), (-120, 2900)], (84, 104, 104), (44, 66, 70))
s.ell([250, 2306, 630, 2388], (60, 78, 80, 255))
s.ell([318, 2328, 562, 2380], (74, 92, 94, 255))
for i in range(56):
    x = s.rng.uniform(40, 1400); y = s.rng.uniform(2540, 2880)
    s.line([(x, y), (x + s.rng.uniform(30, 90), y)], (210, 224, 218, 52), 4)
s.ground(2900, (40, 80, 72))
s.suro_boyo(720, 3070, 1.06)
s.pines(6, 2840, 3030, 200, 330, DEEP, skip=(120, 1320)); s.finish("ID-JTM")

# ID — gunung api, kelapa, sawah, joglo
s = Scene(108)
s.volcano(640, 2580, 1150, 800, (98, 140, 138), (54, 102, 100), snow=0.0)
s.mist(2520, 40)
s.hills(2520, 110, (52, 106, 94), (30, 78, 70), 81, bottom=2860)
s.rrect([560, 2720, 880, 2880], 10, WALL + (255,))
s.poly([(500, 2740), (720, 2560), (940, 2740), (850, 2740), (720, 2640), (590, 2740)],
       (122, 76, 50, 255))
s.rrect([680, 2780, 760, 2880], 8, WOOD + (255,)); s.lamps.append((688, 2790, 64, 60))
s.terraces(2880)
s.palm(205, 2940, 520); s.palm(420, 3000, 410)
s.street_lamp(330, 3030, 270); s.street_lamp(1080, 3030, 270)
s.palm(1185, 2960, 490); s.palm(1345, 3020, 390); s.finish("ID")

# SG — Marina Bay Sands + ArtScience + Supertree + Merlion
s = Scene(109)
s.hills(2520, 80, (106, 148, 154), (74, 118, 124), 90, bottom=2840, mist=34)
s.skyline(2860, (58, 94, 110), 91, 220, 580)
for cx in [500, 720, 940]:
    s.grad_poly([(cx - 82, 2870), (cx - 56, 1960), (cx + 56, 1960), (cx + 82, 2870)],
                (104, 142, 154), (48, 86, 102))
    s.line([(cx, 2000), (cx, 2840)], (214, 236, 240, 70), 5)
    s.windows(cx - 62, 2020, 124, 800, 44)
pts = [(300 + i / 24 * 840, 1946 - 74 * math.sin(math.pi * i / 24) ** 0.7
        + 30 * (i / 24)) for i in range(25)]
pts += [(1140 - i / 24 * 840, 2010 - 46 * math.sin(math.pi * i / 24) ** 0.7
         + 30 * (1 - i / 24)) for i in range(25)]
s.poly(pts, (38, 70, 86, 255))
for x in range(360, 1100, 74):
    s.lamps.append((x, 1936 - 40 * math.sin(math.pi * (x - 300) / 840), 16, 16))
for i in range(7):  # ArtScience lotus
    a = math.radians(-72 + i * 24)
    ex, ey = 215 + math.sin(a) * 118, 2870 - 190 - math.cos(a) * 52
    s.poly([(215, 2870), (ex - 26, ey + 60), (ex, ey), (ex + 26, ey + 60)],
           (238, 242, 240, 242))
s.water(2870, (36, 96, 112))
s.grad_poly([(1040, 2920), (1520, 2880), (1520, 3060), (1100, 3040)], (44, 96, 82), (26, 66, 60))
for cx in [1180, 1310]:
    s.line([(cx, 3000), (cx, 2660)], (26, 66, 62, 255), 14)
    for dx in (-72, -36, 0, 36, 72):
        s.line([(cx, 2740), (cx + dx, 2610)], (26, 66, 62, 255), 8)
    s.ell([cx - 122, 2552, cx + 122, 2656], (44, 112, 88, 238))
    s.ell([cx - 86, 2532, cx + 86, 2616], (62, 134, 102, 238))
    for dx in (-56, 0, 56): s.lamps.append((cx + dx - 9, 2586, 18, 18))
s.finish("SG")

# VN — Ha Long karst (jung bergerak digambar SceneRenderer, bukan statis di aset)
s = Scene(110)
for cx, w, h in [(240, 440, 660), (620, 540, 830), (1020, 470, 720), (1340, 390, 570)]:
    pts = [(cx - w / 2 + w * i / 30, 2840 - h * math.sin(math.pi * i / 30) ** 0.62)
           for i in range(31)]
    s.grad_poly(pts + [(cx + w / 2, 2860), (cx - w / 2, 2860)],
                (86, 132, 130), (38, 84, 84))
    for i in range(9):
        x = cx + s.rng.uniform(-w * 0.32, w * 0.32)
        y = 2840 - h * s.rng.uniform(0.55, 0.92)
        s.ell([x - 44, y - 26, x + 44, y + 26], (52, 116, 88, 170))
    s.mist(2840 - h * 0.55, 24, 70)
s.water(2840, (36, 104, 110))
s.palm(130, 2940, 430); s.palm(1320, 2960, 410); s.finish("VN")

# KH — Angkor Wat kuncup teratai + causeway + parit teratai
s = Scene(111)
s.hills(2360, 130, (104, 146, 142), (68, 112, 108), 111, bottom=2820, mist=40)
s.hills(2600, 90, (52, 104, 94), (30, 76, 70), 112, bottom=2860)
s.rrect([210, 2740, 1230, 2860], 12, DEEP + (255,))
s.rrect([300, 2650, 1140, 2750], 12, shade(DEEP, 1.18) + (255,))
for x in range(340, 1120, 78):
    s.rrect([x, 2686, x + 34, 2736], 6, (196, 220, 228, 130))
    s.lamps.append((x, 2686, 34, 50))
for cx, hh, ww in [(410, 620, 285), (720, 860, 350), (1030, 620, 285),
                   (565, 470, 215), (875, 470, 215)]:
    s.lotus_tower(cx, 2680, ww, hh, (34, 78, 82))
s.water(2880, (38, 98, 102))
s.grad_poly([(600, 2880), (840, 2880), (980, 3200), (460, 3200)],
            (120, 134, 130), (84, 100, 98))                       # causeway
for i in range(6):
    y = 2920 + i * 48; ww = 120 + i * 26
    s.line([(720 - ww, y), (720 + ww, y)], (60, 76, 76, 130), 6)
    for dx in (-ww - 26, ww + 26):
        s.ell([720 + dx - 13, y - 34, 720 + dx + 13, y - 8], (232, 240, 240, 220))
        s.lamps.append((720 + dx - 13, y - 34, 26, 26))
for i in range(24):
    x = s.rng.choice([s.rng.uniform(50, 430), s.rng.uniform(1010, 1390)])
    y = s.rng.uniform(2940, 3140)
    s.ell([x - 27, y - 9, x + 27, y + 9], (52, 122, 88, 190))
    if i % 4 == 0: s.ell([x - 11, y - 23, x + 11, y - 2], (246, 178, 200, 240))
s.palm(140, 2930, 470); s.palm(1310, 2950, 440); s.finish("KH")

# TH — Wat Arun prang beruas di Chao Phraya (longtail bergerak digambar SceneRenderer)
s = Scene(112)
s.hills(2480, 90, (106, 148, 150), (72, 116, 120), 121, bottom=2840, mist=34)
s.skyline(2860, (62, 98, 112), 122, 170, 440)
s.rrect([250, 2760, 1190, 2870], 12, (36, 72, 82, 255))
s.tiered_prang(720, 2800, 390, 1180, (52, 96, 106))
s.tiered_prang(405, 2800, 240, 740, (44, 86, 98))
s.tiered_prang(1035, 2800, 240, 740, (44, 86, 98))
s.tiered_prang(562, 2800, 165, 520, (40, 80, 92))
s.tiered_prang(878, 2800, 165, 520, (40, 80, 92))
s.water(2870, (36, 98, 112))
s.finish("TH")

# MY — Petronas berfaset + skybridge berkaki
s = Scene(113)
s.hills(2500, 100, (104, 148, 150), (70, 116, 120), 131, bottom=2840, mist=36)
s.skyline(2860, (58, 96, 110), 132, 220, 600)
for cx in (545, 895):
    pts = [(cx - 124, 2870)]
    for i in range(25):
        t = i / 24; pts.append((cx - 124 * (1 - t) ** 0.52, 2870 - 1020 * t))
    for i in range(24, -1, -1):
        t = i / 24; pts.append((cx + 124 * (1 - t) ** 0.52, 2870 - 1020 * t))
    pts.append((cx + 124, 2870))
    s.grad_poly(pts, (126, 162, 174), (54, 94, 108))
    for fx in (-0.55, 0, 0.55):
        s.line([(cx + fx * 92, 2840), (cx + fx * 30, 1900)], (224, 242, 246, 84), 5)
    for i in range(11):
        yy = 2800 - i * 92; ww = 116 * (1 - i / 13) ** 0.52
        s.line([(cx - ww, yy), (cx + ww, yy)], (224, 242, 246, 92), 6)
    s.poly([(cx - 26, 1850), (cx, 1700), (cx + 26, 1850)], (120, 156, 168, 255))
    s.line([(cx, 1700), (cx, 1560)], (120, 156, 168, 255), 9)
    s.ell([cx - 11, 1540, cx + 11, 1562], (255, 140, 110, 255)); s.lamps.append((cx - 11, 1540, 22, 22))
    s.windows(cx - 78, 1960, 156, 860, 44)
s.rrect([545, 2286, 895, 2332], 16, (104, 140, 152, 255))
for x in range(580, 880, 48): s.lamps.append((x, 2298, 22, 20))
s.line([(640, 2332), (720, 2470)], (104, 140, 152, 255), 13)
s.line([(800, 2332), (720, 2470)], (104, 140, 152, 255), 13)
s.ground(2880, (28, 72, 64))
for x in [150, 300, 1150, 1300]: s.round_tree(x, 3010, 360)
s.finish("MY")

# HK — Victoria Harbour + Peak (jung merah bergerak digambar SceneRenderer)
s = Scene(114)
s.hills(2320, 180, (100, 144, 150), (64, 110, 116), 141, bottom=2840, mist=42)
s.skyline(2860, (52, 90, 106), 142, 300, 820)
# Bank of China: segitiga silang
s.grad_poly([(1010, 2860), (1062, 2080), (1114, 2860)], (120, 158, 170), (66, 106, 122))
for i in range(5):
    y0 = 2860 - i * 156; y1 = y0 - 156
    s.line([(1010 + i * 10, y0), (1114 - i * 10, y0)], (226, 242, 246, 110), 5)
    s.line([(1010 + i * 10, y0), (1104 - i * 10, y1)], (226, 242, 246, 90), 5)
    s.line([(1114 - i * 10, y0), (1020 + i * 10, y1)], (226, 242, 246, 90), 5)
s.skyline(2900, (28, 60, 76), 143, 200, 560)
s.water(2900, (34, 94, 110))
s.finish("HK")

# CN — Tembok Besar: menara beratap, bendera, bukit berlapis
s = Scene(115)
s.hills(2180, 180, (108, 150, 150), (72, 118, 120), 151, bottom=2720, mist=44)
s.hills(2460, 150, (60, 112, 106), (36, 84, 80), 152, bottom=2900, mist=32)
def wall_y(x):
    return 2540 - 340 * math.exp(-((x - 290) / 440) ** 2) \
               - 450 * math.exp(-((x - 1030) / 490) ** 2) \
               + 86 * math.sin(x * 0.0038 + 0.6)
path = [(x, wall_y(x)) for x in range(-80, W + 81, 28)]
s.poly(path + [(x, y + 136) for x, y in reversed(path)], (104, 124, 128, 255))
s.poly([(x, y + 52) for x, y in path] + [(x, y + 136) for x, y in reversed(path)],
       (84, 104, 108, 255))
s.line(path, (168, 186, 188, 255), 12)
for _i, x in enumerate(range(-60, W + 60, 72)):
    y = wall_y(x); s.rrect([x, y - 30, x + 38, y + 2], 5, (128, 148, 152, 255))
    if _i % 4 == 2: s.lamps.append((x + 6, y - 24, 26, 26))
for cx in (290, 700, 1080):
    y = wall_y(cx)
    s.grad_poly([(cx - 112, y + 230), (cx - 88, y - 150), (cx + 88, y - 150),
                 (cx + 112, y + 230)], (120, 140, 144), (76, 98, 102))
    s.roof_curve(cx, y - 140, 262, 96, (44, 74, 84))
    s.rrect([cx - 32, y - 84, cx + 32, y + 4], 28, DEEP + (255,))
    s.lamps.append((cx - 20, y - 66, 40, 52))
    s.windows(cx - 56, y + 30, 112, 110, 4)
    s.flag(cx + 70, y - 206, 110, (196, 84, 62))
s.hills(2820, 90, (36, 88, 82), (20, 60, 60), 153, bottom=H)
s.pines(46, 2760, 3080, 170, 340, DEEP)
s.finish("CN")

# TW — Taipei 101 ruas melebar + koin + pegunungan
s = Scene(116)
s.hills(2320, 180, (104, 148, 148), (68, 114, 114), 161, bottom=2820, mist=42)
s.hills(2580, 110, (54, 106, 100), (32, 78, 76), 162, bottom=2880)
s.skyline(2880, (56, 94, 108), 163, 180, 500)
cx = 740
s.rrect([cx - 190, 2760, cx + 190, 2890], 14, (66, 106, 118, 255))
for i in range(8):
    yb = 2780 - i * 118; ww = 128 - i * 8
    s.grad_poly([(cx - ww * 0.80, yb), (cx - ww, yb - 118),
                 (cx + ww, yb - 118), (cx + ww * 0.80, yb)],
                (116, 156, 164), (60, 102, 114))
    s.line([(cx - ww, yb - 118), (cx + ww, yb - 118)], (222, 240, 244, 110), 6)
    for dx in (-ww - 4, ww + 4):
        s.ell([cx + dx - 13, yb - 84, cx + dx + 13, yb - 58], (214, 234, 238, 130))
        s.lamps.append((cx + dx - 12, yb - 82, 24, 24))
s.grad_poly([(cx - 62, 1836), (cx + 62, 1836), (cx + 34, 1720), (cx - 34, 1720)],
            (104, 144, 152), (66, 108, 120))
s.line([(cx, 1720), (cx, 1540)], (104, 144, 152, 255), 11)
s.ell([cx - 12, 1518, cx + 12, 1542], (255, 140, 110, 255)); s.lamps.append((cx - 12, 1518, 24, 24))
s.windows(cx - 88, 1900, 176, 820, 44)
s.water(2900, (36, 96, 106)); s.finish("TW")

# PH — Mayon kerucut sempurna + Chocolate Hills + kelapa + nipa
s = Scene(117)
s.volcano(720, 2620, 1100, 860, (98, 140, 136), (52, 100, 98), snow=0.0)
s.mist(2540, 38)
for cx, w, h in [(185, 470, 310), (520, 550, 370), (925, 570, 390), (1285, 490, 330)]:
    pts = [(cx - w / 2 + w * i / 24, 2920 - h * math.sin(math.pi * i / 24) ** 0.8)
           for i in range(25)]
    s.grad_poly(pts + [(cx + w / 2, 2940), (cx - w / 2, 2940)],
                (92, 146, 102), (48, 104, 72))
s.rrect([600, 2790, 840, 2910], 10, WALL + (255,))
s.poly([(552, 2806), (720, 2666), (888, 2806), (812, 2806), (720, 2730), (628, 2806)],
       (150, 106, 62, 255))
s.lamps.append((688, 2826, 64, 56))
s.terraces(2940)
s.street_lamp(430, 3040, 270); s.street_lamp(1020, 3040, 270)
s.palm(200, 2990, 490); s.palm(1245, 3010, 460); s.finish("PH")
print("selesai 17 lanskap v2.5")
