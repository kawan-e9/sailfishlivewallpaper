#!/usr/bin/env python3
"""Contact sheet preview v2.5: 17 lanskap siang (lampu mati) + 6 malam (lampu nyala).
Hanya pratinjau komposit; interaktif asli tetap di renderer existing."""
import os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..")
KEYS = ["KR", "JP", "ID-JTG", "ID-JKT", "ID-JBR", "ID-YGY", "ID-JTM", "ID",
        "SG", "VN", "KH", "TH", "MY", "HK", "CN", "TW", "PH"]
NIGHT = ["KR", "JP", "ID-JKT", "SG", "HK", "CN"]
TW, TH = 360, 800

def tile(key, night):
    img = Image.new("RGB", (TW, TH))
    d = ImageDraw.Draw(img)
    for y in range(TH):
        t = y / TH
        c = (int(10 + 26 * t), int(24 + 38 * t), int(64 + 42 * t)) if night else \
            (int(38 + 72 * t), int(128 + 62 * t), int(172 + 42 * t))
        d.line([(0, y), (TW, y)], fill=c)
    d.ellipse([TW // 2 - 38, 56, TW // 2 + 38, 132],
              fill=(240, 244, 248) if night else (255, 238, 180))
    fg = Image.open(os.path.join(ROOT, "app/src/main/assets/landscapes", key + ".webp"))
    fg = fg.resize((TW, TH))
    img.paste(fg, (0, 0), fg)
    if night:
        lm = Image.open(os.path.join(ROOT, "app/src/main/assets/landscapes", key + "-lamps.webp"))
        lm = lm.resize((TW, TH))
        img.paste(lm, (0, 0), lm)
    d = ImageDraw.Draw(img)
    d.rectangle([0, TH - 26, TW, TH], fill=(8, 16, 24))
    d.text((8, TH - 19), key + (" malam lampu nyala" if night else " siang lampu mati"),
           fill=(255, 255, 255))
    return img

tiles = [tile(k, False) for k in KEYS] + [tile(k, True) for k in NIGHT]
cols = 6
rows = (len(tiles) + cols - 1) // cols
sheet = Image.new("RGB", (TW * cols, TH * rows), (8, 16, 24))
for i, t in enumerate(tiles):
    sheet.paste(t, ((i % cols) * TW, (i // cols) * TH))
out = os.path.join(ROOT, "preview-v2.5.jpg")
sheet.save(out, quality=88)
print(out, sheet.size, os.path.getsize(out))
