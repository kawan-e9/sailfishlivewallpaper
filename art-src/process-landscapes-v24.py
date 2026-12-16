#!/usr/bin/env python3
"""v2.4: lanskap negara resolusi tinggi nyata dari raw v2.3.

Pengguna: file besar tidak apa-apa; v2.3 mengecil karena 17 lukisan
flat prosedural v2.2 diganti lukisan painterly yang dikompres WebP
q92 di 1440x3200. v2.4 memproses ulang raw asli 1080x2400
(art-src/landscapes-v23-raw, ~1,6-2,3 MB/file) ke 2160x4800:
Lanczos 2x + unsharp mask detail, alpha langit hybrid yang sama
persis metodenya dengan v2.3 tapi parameter diskalakan x1,5 dan
dihitung di resolusi penuh, encode WebP q96 method 6. Bukan
padding: piksel dan kualitas encode benar-benar naik; batas
jujurnya sumber lukisan tetap 1080x2400, jadi detail di atas itu
hasil peningkatan ketajaman, bukan detail lukisan baru.
"""
import os, sys, glob
import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

ROOT = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(ROOT, "landscapes-v23-raw")
OUT = os.path.join(ROOT, "..", "app", "src", "main", "assets", "landscapes")
W, H = 2160, 4800
KEYS = ["KR","JP","ID-JTG","ID-JKT","ID-JBR","ID-YGY","ID-JTM","ID",
        "SG","VN","KH","TH","MY","HK","CN","TW","PH"]

def find_raw(key):
    cands = []
    for ext in ("webp","png","jpg","jpeg"):
        cands += glob.glob(os.path.join(RAW, key + "." + ext))
    return cands[0] if cands else None

def sky_alpha(rgb):
    # Sama seperti v2.3, parameter spasial x1,5 (1440->2160).
    a = rgb.astype(np.float32); h, w, _ = a.shape
    top = int(h*0.30)
    med = np.median(a[:top], axis=1)
    ys = np.arange(top, dtype=np.float32)
    model = np.zeros((h, 3), np.float32)
    for c in range(3):
        coef = np.polyfit(ys, med[:, c], 2)
        model[:, c] = np.clip(np.polyval(coef, np.arange(h, dtype=np.float32)), 0, 255)
    dist = np.sqrt(((a - model[:, None, :])**2).sum(axis=2))
    mx = a.max(axis=2); mn = a.min(axis=2)
    blur = np.array(Image.fromarray(rgb).filter(ImageFilter.GaussianBlur(9))).astype(np.float32)
    detail = np.abs(a - blur).mean(axis=2)
    land = (dist > 34) | ((mx-mn) > 62) | (mx < 118) | (detail > 7)
    land[int(h*0.62):, :] = True
    win = 90
    cs = np.vstack([np.zeros((1, w)), np.cumsum(land.astype(np.float32), axis=0)])
    frac = (cs[win:] - cs[:-win]) / win
    horizon = np.full(w, int(h*0.62), dtype=np.float32)
    for x in range(w):
        idx = int(np.argmax(frac[:, x] > 0.55))
        if frac[idx, x] > 0.55:
            horizon[x] = idx
    horizon = ndimage.median_filter(horizon, size=121, mode='nearest')
    horizon = ndimage.gaussian_filter1d(horizon, 27, mode='nearest')
    model_mx = model.max(axis=1)[:, None]
    cand = (dist < 58) & ((mx-mn) < 72) & (mx > 88) & (mx <= model_mx+30) & (a[:,:,2] >= a[:,:,0]-42)
    cand[int(h*0.62):, :] = False
    lab, _ = ndimage.label(cand)
    top_labels = set(np.unique(lab[0, :])) - {0}
    sky = np.isin(lab, list(top_labels)) if top_labels else np.zeros_like(cand)
    yy = np.arange(h)[:, None]
    sky = sky & (yy < horizon[None, :] + 15)
    solid_lab, n = ndimage.label(~sky)
    if n:
        sizes = ndimage.sum(~sky, solid_lab, range(1, n+1))
        bottom = set(np.unique(solid_lab[-1, :])) - {0}
        kill = [i+1 for i, sz in enumerate(sizes)
                if sz < 0.0012*h*w and (i+1) not in bottom]
        if kill:
            sky = sky | np.isin(solid_lab, kill)
    alpha = np.where(sky, 0, 255).astype(np.uint8)
    solid = ndimage.binary_erosion(alpha > 0, iterations=2)
    alpha = np.where(solid, 255, 0).astype(np.uint8)
    alpha = np.array(Image.fromarray(alpha).filter(ImageFilter.GaussianBlur(2.4)))
    return alpha, float(sky.mean())

def main():
    os.makedirs(OUT, exist_ok=True)
    for key in (sys.argv[1:] or KEYS):
        src = find_raw(key)
        if not src:
            print(key, "RAW TIDAK ADA", flush=True); continue
        img = Image.open(src).convert("RGB").resize((W, H), Image.LANCZOS)
        alpha, sky_frac = sky_alpha(np.array(img))
        # Peningkatan ketajaman/detail jujur di atas sumber 1080x2400:
        # unsharp dua skala halus, tanpa halo keras.
        img = img.filter(ImageFilter.UnsharpMask(radius=2.2, percent=58, threshold=2))
        img = img.filter(ImageFilter.UnsharpMask(radius=6.0, percent=26, threshold=3))
        out = img.convert("RGBA"); out.putalpha(Image.fromarray(alpha))
        path = os.path.join(OUT, key + ".webp")
        out.save(path, "WEBP", quality=96, method=6)
        print(key, "sky=%.1f%%" % (sky_frac*100), os.path.getsize(path)//1024, "KB", flush=True)

if __name__ == "__main__":
    main()
