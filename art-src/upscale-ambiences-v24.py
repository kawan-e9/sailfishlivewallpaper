#!/usr/bin/env python3
"""v2.4: 24 ambience 1440x3200 JPEG q90 -> 2160x4800 JPEG q91.

Batas jujur: sumber ambience tertinggi yang ada adalah aset v2.3
1440x3200 (sendiri hasil upscale 1080x2400 di v2.0; aslinya sudah
tidak ada). Jadi ini bukan detail lukisan baru: denoise grain lama
sangat ringan (blur 0,8) agar artefak JPEG lama tidak ikut membesar,
Lanczos 1,5x, unsharp detail, grain sangat halus khas ambience
Sailfish di resolusi penuh, encode q91 progressive. Hasilnya tepi
dan tekstur lebih tajam saat diturunkan ke layar HP, tanpa padding.
Skrip membaca dari salinan v2.3 agar tidak meng-upscale hasil sendiri
bila dijalankan ulang: set env AMBIENCE_SRC ke folder sumber.
"""
import glob, os
from PIL import Image, ImageFilter

ROOT = os.path.dirname(os.path.abspath(__file__))
SRC = os.environ.get("AMBIENCE_SRC",
                     os.path.join(ROOT, "..", "app", "src", "main",
                                  "assets", "ambiences"))
OUT = os.path.join(ROOT, "..", "app", "src", "main", "assets", "ambiences")
W, H = 2160, 4800

for f in sorted(glob.glob(os.path.join(SRC, "*.jpg"))):
    name = os.path.basename(f)
    im = Image.open(f).convert("RGB")
    if im.size == (W, H):
        print("skip (sudah 2160x4800)", name, flush=True); continue
    im = im.filter(ImageFilter.GaussianBlur(0.8))
    im = im.resize((W, H), Image.LANCZOS)
    im = im.filter(ImageFilter.UnsharpMask(radius=3.0, percent=88, threshold=2))
    im = im.filter(ImageFilter.UnsharpMask(radius=7.0, percent=24, threshold=3))
    noise = Image.effect_noise((W, H), 11).convert("L")
    grain = Image.merge("RGB", (noise, noise, noise))
    im = Image.blend(im, grain, 0.018)
    out = os.path.join(OUT, name)
    im.save(out, "JPEG", quality=91, optimize=True, progressive=True)
    print(name, im.size, os.path.getsize(out)//1024, "KB", flush=True)
