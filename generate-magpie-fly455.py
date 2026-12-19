# v4.0.55: frame terbang magpie diturunkan dari sprite hinggap
# yang dikunci Wahyu (sprites/magpie.png) supaya SATU model:
# badan/kepala/ekor/perut persis sama, hanya sayap dekat
# berputar di bahu + sayap jauh samar di belakang badan.
# Frame lama (flat, kepala bulat, ekor teal) dibuang.
from PIL import Image, ImageDraw, ImageFilter
import math, os
REPO=os.path.expanduser("~/workspace/sailfish/repo")
src=Image.open(f"{REPO}/app/src/main/assets/sprites/magpie.png").convert("RGBA")
flip=src.transpose(Image.FLIP_LEFT_RIGHT)          # menghadap kanan
base=flip.rotate(28,expand=True,resample=Image.BICUBIC)  # badan horizontal
base=base.crop(base.getbbox())
W,H=1440,1040
bw=1160; bh=int(base.height*bw/base.width)
base=base.resize((bw,bh),Image.LANCZOS)
ox,oy=(W-bw)//2,(H-bh)//2
BODY=(27,47,68,255); FAR=(17,31,46,235); OUT=(8,12,16,255)
WHITE=(242,246,248,255)
wing=[(965,425),(880,455),(760,520),(660,600),(645,618),
      (675,622),(800,608),(930,565),(1015,505),(1045,492),(1010,455)]
shoulder=(950,440)
def rot(pts,ang,c=shoulder):
    a=math.radians(ang); out=[]
    for x,y in pts:
        dx,dy=x-c[0],y-c[1]
        out.append((c[0]+dx*math.cos(a)-dy*math.sin(a),
                    c[1]+dx*math.sin(a)+dy*math.cos(a)))
    return out
def smooth_poly(d,pts,fill,outline=None,width=1):
    # gambar di supersample lalu turunkan: tepi halus
    d.polygon(pts,fill=fill,outline=outline,width=width)
def make(ang):
    SS=2
    im=Image.new("RGBA",(W*SS,H*SS),(0,0,0,0))
    d=ImageDraw.Draw(im)
    def S(pts): return [(x*SS,y*SS) for x,y in pts]
    # sayap jauh di belakang badan
    far=rot([(x-34,y-28) for x,y in wing],ang-14)
    d.polygon(S(far),fill=FAR,outline=OUT,width=6*SS)
    im.paste(base.resize((bw*SS,bh*SS),Image.LANCZOS),(ox*SS,oy*SS),
             base.resize((bw*SS,bh*SS),Image.LANCZOS))
    d=ImageDraw.Draw(im)
    # hapus sayap terlipat: cat ulang badan + perut putih sabit
    d.polygon(S(wing),fill=BODY)
    belly=[(712,598),(800,622),(900,618),(985,572),(1038,508),
           (1052,492),(1032,488),(962,552),(862,588),(756,584)]
    d.polygon(S(belly),fill=WHITE)
    d.line(S([(712,598),(800,622),(900,618),(985,572),(1038,508)]),
           fill=OUT,width=6*SS)
    # sayap dekat berputar di bahu
    d.polygon(S(rot(wing,ang)),fill=BODY,outline=OUT,width=7*SS)
    patch=[(790,532),(700,592),(716,600),(818,560),(905,512),(888,498)]
    d.polygon(S(rot(patch,ang)),fill=WHITE)
    return im.resize((W,H),Image.LANCZOS)
# 12 frame: sudut sayap sinus, naik lebih lambat dari turun
for i in range(12):
    ph=i/12*2*math.pi
    ang=-8+52*math.sin(ph)          # -60 (bawah) .. +44 (atas)
    im=make(ang)
    out=f"{REPO}/app/src/main/assets/sprites/magpie-fly-{i}.png"
    im.save(out,optimize=True)
    print(i,round(ang),os.path.getsize(out))
