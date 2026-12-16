#!/usr/bin/env python3
"""Ambience v2.0: 1080x2400 -> 1440x3200 (Lanczos + unsharp halus +
grain sangat tipis, JPEG q90). File besar tidak apa-apa kata pengguna;
yang penting tajam di layar vivo. Nama file tetap agar mode lama jalan."""
import glob, os, random
from PIL import Image, ImageFilter

root = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main",
                    "assets", "ambiences")
for f in sorted(glob.glob(os.path.join(root, "*.jpg"))):
    im = Image.open(f).convert("RGB")
    if im.size == (1440, 3200):
        print("skip", os.path.basename(f)); continue
    im = im.resize((1440, 3200), Image.LANCZOS)
    im = im.filter(ImageFilter.UnsharpMask(radius=2.2, percent=64, threshold=2))
    noise = Image.effect_noise((1440, 3200), 14).convert("L")
    grain = Image.merge("RGB", (noise, noise, noise))
    im = Image.blend(im, grain, 0.028)
    im.save(f, "JPEG", quality=90, optimize=True, progressive=True)
    print(os.path.basename(f), im.size, os.path.getsize(f))
