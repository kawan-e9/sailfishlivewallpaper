#!/usr/bin/env python3
"""Lanskap khas tiap negara PENUH satu layar (v2.0), 1440x3200.
Pengguna: lanskap berubah tidak apa-apa, tidak harus gunung danau.
Tiap negara foreground transparan sendiri (langit digambar renderer:
matahari/bulan/bintang/awan tipis bergerak asli di belakangnya),
gaya flat elegan Sailfish, detail: landmark, pohon, lampu jendela,
air/tanah khas. Ukuran besar boleh."""
import math, os, random
from PIL import Image, ImageDraw, ImageFilter

W,H=1440,3200
OUT=os.path.join(os.path.dirname(__file__),"..","app","src","main","assets","landscapes")
os.makedirs(OUT,exist_ok=True)
FAR=(58,104,114,255); MID=(36,84,80,255); NEAR=(18,52,52,255); DARK=(12,36,42,255)
ROOF=(34,54,72,255); WALL=(238,226,198,255); WOOD=(84,58,36,255); WIN=(255,201,92,255)
WATER=(26,78,96,255); GROUND=(24,64,58,255)

class Scene:
    def __init__(self,seed):
        self.rng=random.Random(seed)
        self.img=Image.new("RGBA",(W,H),(0,0,0,0))
        self.d=ImageDraw.Draw(self.img,"RGBA")
    def ridge(self,base,amp,color,seed,bottom=H,snow=False):
        r=random.Random(seed); pts=[]; x=-80; y=base+r.uniform(-amp,amp)
        while x<=W+80:
            pts.append((x,y)); x+=r.uniform(150,320); y=base+r.uniform(-amp,amp)
        self.d.polygon(pts+[(W+80,bottom),(-80,bottom)],fill=color)
        if snow:
            for (x,y) in pts[1:-1]:
                self.d.polygon([(x-52,y+44),(x,y-4),(x+58,y+50),(x+24,y+32),(x,y+52),(x-26,y+30)],fill=(208,230,234,96))
        return pts
    def water(self,top,color=WATER):
        d=self.d
        for yy in range(top,H):
            t=(yy-top)/(H-top)
            d.line([(0,yy),(W,yy)],fill=(int(color[0]*(1-t*.45)),int(color[1]*(1-t*.4)),int(color[2]*(1-t*.35)),255))
        d.line([(0,top),(W,top)],fill=(184,218,218,120),width=5)
        for i in range(420):
            y=self.rng.uniform(top+26,H-30); dep=(y-top)/(H-top)
            ln=self.rng.uniform(30,210)*(.45+dep); x=self.rng.uniform(-40,W)
            d.line([(x,y),(x+ln,y)],fill=(198,232,238,self.rng.randint(24,96)),width=self.rng.randint(3,6))
    def ground(self,top,color=GROUND):
        d=self.d
        d.polygon([(-80,top+60),(360,top-30),(820,top+40),(1180,top-20),(1520,top+70),(1520,H),(-80,H)],fill=color)
        for i in range(300):
            x=self.rng.uniform(0,W); y=self.rng.uniform(top+40,H-20)
            d.line([(x,y),(x+self.rng.uniform(-10,10),y-self.rng.uniform(14,44))],
                   fill=self.rng.choice([(52,112,88,110),(70,134,100,90),(40,96,80,110)]),width=4)
    def pine(self,x,y,s,color=DARK):
        d=self.d
        d.rectangle([x-s*.03,y-s*.14,x+s*.03,y],fill=color)
        for i,(wf,yf) in enumerate([(.44,0),(.37,.24),(.29,.47),(.20,.68)]):
            top=y-s*(.52+i*.24); base=y-s*yf
            d.polygon([(x-s*wf,base),(x+s*wf,base),(x,top)],fill=color)
    def pines(self,n,y0,y1,s0,s1,color=DARK,x0=0,x1=W,skip=None):
        for i in range(n):
            x=self.rng.uniform(x0,x1); y=self.rng.uniform(y0,y1)
            if skip and skip[0]<x<skip[1]: continue
            self.pine(x,y,self.rng.uniform(s0,s1),color)
    def palm(self,x,y,s,color=DARK):
        d=self.d
        pts=[(x+math.sin(t*1.2)*s*.06,y-t*s*.62) for t in [i/12 for i in range(13)]]
        d.line(pts,fill=color,width=max(7,int(s*.05)))
        tx,ty=pts[-1]
        for i in range(9):
            ang=math.pi*(0.02+0.12*i)
            ex=tx+math.cos(ang)*s*.58; ey=ty-math.sin(ang)*s*.26+s*.30
            curve=[]
            for k in range(13):
                t=k/12
                cx=tx+(ex-tx)*t
                cy=ty+(ey-ty)*t-math.sin(t*math.pi)*s*.20
                curve.append((cx,cy))
            d.line(curve,fill=color,width=max(5,int(s*.032)))
        for dx in [-16,0,16]:
            d.ellipse([tx+dx-13,ty+2,tx+dx+13,ty+28],fill=(92,64,38,255))
    def round_tree(self,x,y,s,leaf=(30,92,66,255),pink=False):
        d=self.d
        d.line([(x,y),(x+s*.04,y-s*.5)],fill=(52,38,28,255),width=max(6,int(s*.05)))
        cols=[(244,183,205,235),(238,160,192,225),(250,205,222,220)] if pink else [leaf,(38,110,78,235),(26,80,60,235)]
        for i in range(16):
            cx=x+self.rng.uniform(-s*.42,s*.42); cy=y-s*.62+self.rng.uniform(-s*.22,s*.20); r=self.rng.uniform(s*.14,s*.27)
            d.ellipse([cx-r,cy-r*.72,cx+r,cy+r*.72],fill=self.rng.choice(cols))
    def windows(self,x,y,w,h,n=26):
        for i in range(n):
            wx=self.rng.uniform(x+8,x+w-18); wy=self.rng.uniform(y+10,y+h-24)
            self.d.rectangle([wx,wy,wx+9,wy+13],fill=(255,201,92,self.rng.randint(120,235)))
    def building(self,x,base,w,h,color,win=26):
        self.d.rectangle([x,base-h,x+w,base],fill=color)
        self.windows(x,base-h,w,h,win)
    def skyline(self,base,color,seed,hmin=260,hmax=760):
        r=random.Random(seed); x=-20
        while x<W+20:
            w=r.uniform(90,190); h=r.uniform(hmin,hmax)
            self.building(x,base,w,h,color,int(h/28))
            if r.random()<.3: self.d.rectangle([x+w*.42,base-h-54,x+w*.58,base-h],fill=color)
            x+=w+r.uniform(6,34)
    def roof_tier(self,cx,y,w,color=ROOF):
        d=self.d
        pts=[]
        for i in range(17):
            fx=i/16; pts.append((cx-w/2+fx*w,y-46*math.sin(math.pi*fx)**.8))
        for i in range(16,-1,-1):
            fx=i/16; pts.append((cx-w/2+fx*w,y-18*math.sin(math.pi*fx)**.9))
        d.polygon(pts,fill=color)
    def hanok(self,cx,base,w=520):
        d=self.d; x0=cx-w/2; x1=cx+w/2; wall_h=w*.24
        d.ellipse([x0-70,base-8,x1+70,base+26],fill=(6,18,30,70))
        d.rectangle([x0+16,base-30,x1-16,base],fill=(132,146,152,255))
        d.rectangle([x0+34,base-wall_h,x1-34,base-24],fill=WALL)
        d.rectangle([x0+20,base-wall_h-18,x1-20,base-wall_h+8],fill=WOOD)
        for i in range(5):
            px=x0+34+i*(w-68)/4
            d.rectangle([px,base-wall_h,px+18,base-24],fill=WOOD)
        for i in range(4):
            wx=x0+62+i*(w-124)/4; ww=(w-124)/4-34
            if i==2:
                d.rectangle([wx,base-wall_h+22,wx+ww+16,base-24],fill=(104,72,44,255))
                d.rectangle([wx+10,base-wall_h+34,wx+ww+6,base-wall_h+78],fill=(247,235,203,255))
            else:
                d.rectangle([wx,base-wall_h+26,wx+ww,base-52],fill=(247,235,203,255))
                d.line([(wx+ww/2,base-wall_h+26),(wx+ww/2,base-52)],fill=WOOD,width=5)
                d.line([(wx,base-wall_h+62),(wx+ww,base-wall_h+62)],fill=WOOD,width=5)
        # atap giwa besar melengkung
        pts=[]
        for i in range(25):
            fx=i/24; pts.append((cx-w*.62+fx*w*1.24,base-wall_h-26-118*math.sin(math.pi*fx)**.82))
        for i in range(24,-1,-1):
            fx=i/24; pts.append((cx-w*.62+fx*w*1.24,base-wall_h-26-52*math.sin(math.pi*fx)**.9))
        d.polygon(pts,fill=ROOF)
        for i in range(11):
            fx=.08+i*.084; x=cx-w*.62+fx*w*1.24
            d.line([(x,base-wall_h-30-104*math.sin(math.pi*fx)**.82),(x+( -26 if fx<.5 else 26),base-wall_h-34)],fill=(185,210,222,64),width=3)
        d.line([(cx-w*.34,base-wall_h-138),(cx,base-wall_h-148),(cx+w*.34,base-wall_h-138)],fill=(66,89,107,255),width=13)
    def torii(self,cx,base,w=430,h=520,color=(178,64,52,255)):
        d=self.d
        d.rectangle([cx-w*.34,base-h,cx-w*.34+42,base],fill=color)
        d.rectangle([cx+w*.34-42,base-h,cx+w*.34,base],fill=color)
        d.polygon([(cx-w/2,base-h-58),(cx+w/2,base-h-58),(cx+w*.44,base-h-6),(cx-w*.44,base-h-6)],fill=color)
        d.rectangle([cx-w*.42,base-h+92,cx+w*.42,base-h+130],fill=color)
        d.rectangle([cx-17,base-h-58,cx+17,base-h+92],fill=color)
    def pagoda(self,cx,base,w=300,tiers=5,color=DARK):
        d=self.d; y=base
        for i in range(tiers):
            ww=w*(1-i*.13); hh=118
            d.rectangle([cx-ww*.30,y-hh,cx+ww*.30,y],fill=color)
            for k in range(3):
                d.rectangle([cx-ww*.18+k*ww*.15,y-hh+34,cx-ww*.18+k*ww*.15+22,y-hh+72],fill=WIN)
            self.roof_tier(cx,y-hh+8,ww*1.25)
            y-=hh+34
        d.line([(cx,y+30),(cx,y-70)],fill=color,width=9)
    def temple_towers(self,cx,base,scale=1.0,color=DARK):
        d=self.d
        d.rectangle([cx-430*scale,base-90*scale,cx+430*scale,base],fill=color)
        d.rectangle([cx-360*scale,base-160*scale,cx+360*scale,base-84*scale],fill=color)
        for dx,hh in [(-270,430),(0,560),(270,430)]:
            x=cx+dx*scale; top=base-hh*scale
            pts=[(x-86*scale,base-140*scale),(x-58*scale,top+150*scale),(x,top),(x+58*scale,top+150*scale),(x+86*scale,base-140*scale)]
            d.polygon(pts,fill=color)
            for i in range(4):
                yy=top+(120+i*86)*scale; ww=(30+i*13)*scale
                d.line([(x-ww,yy),(x+ww,yy)],fill=(150,190,196,80),width=5)
    def finish(self,name):
        noise=Image.effect_noise((W,H),18).convert("L")
        grain=Image.merge("RGBA",(noise,noise,noise,Image.new("L",(W,H),11)))
        self.img.alpha_composite(grain)
        path=os.path.join(OUT,name+".webp")
        self.img.save(path,"WEBP",quality=90,method=4)
        print(name,self.img.size,os.path.getsize(path))

# KR — desa hanok, Menara Namsan Seoul, gerbang istana, pinus, bukit, kolam
s=Scene(101); s.ridge(2050,170,FAR,11,bottom=2700,snow=True); s.ridge(2380,130,MID,23,bottom=2850)
# Menara Namsan di bukit jauh (tahap 3): tiang ramping, dek observasi, antena
d=s.d; tx=1150; tbase=2380
d.polygon([(tx-16,tbase),(tx-7,1760),(tx+7,1760),(tx+16,tbase)],fill=(24,52,64,235))
d.polygon([(tx-58,1760),(tx+58,1760),(tx+40,1852),(tx-40,1852)],fill=(24,52,64,235))
d.rectangle([tx-46,1688,tx+46,1762],fill=(24,52,64,235))
for wx in range(tx-34,tx+30,17): d.rectangle([wx,1712,wx+9,1742],fill=WIN)
d.line([(tx,1688),(tx,1510)],fill=(24,52,64,235),width=8)
d.ellipse([tx-10,1492,tx+10,1512],fill=(255,120,100,255))
s.pines(70,2420,2720,150,300,(22,64,62,235)); s.ground(2620,(26,70,60,255))
s.pines(10,2700,2900,220,340,DARK,skip=(80,1260))
s.hanok(400,2790,560); s.hanok(1010,2860,440)
d=s.d; d.rectangle([1246,2640,1406,2820],fill=(150,62,50,255)); s.roof_tier(1326,2650,300,(38,74,86,255))
d.rectangle([1292,2700,1360,2820],fill=(24,40,48,255))
s.water(2920,(30,84,96,255)); s.finish("KR")

# JP — Fuji, torii di laut, sakura, pagoda
s=Scene(102); d=s.d
d.polygon([(-80,2620),(520,1780),(1120,2620)],fill=(62,104,122,255))
d.polygon([(392,1962),(520,1780),(652,1968),(580,1918),(520,1986),(458,1918)],fill=(238,246,248,245))
s.ridge(2480,120,MID,31,bottom=2850)
s.pines(10,2600,2820,220,360,DARK,x0=560,skip=(760,1280))
s.water(2780,(28,86,108,255)); s.pagoda(1240,2800,250,5); s.torii(920,2940,500,600)
s.round_tree(190,2840,400,pink=True); s.round_tree(400,2890,300,pink=True)
s.finish("JP")

# ID-JTG — Borobudur, Merapi, sawah terasering
s=Scene(103); d=s.d
d.polygon([(-80,2520),(360,1900),(760,2520)],fill=(66,104,104,255)); d.polygon([(300,2010),(360,1900),(424,2016),(360,2060)],fill=(220,232,230,180))
s.ridge(2400,120,MID,41,bottom=2800)
for i in range(5):
    inset=i*62; d.rectangle([620+inset,2720-i*74,1260-inset,2794-i*74],fill=DARK)
for sx in [760,940,1120]:
    d.pieslice([sx-72,2280,sx+72,2460],180,360,fill=DARK); d.rectangle([sx-72,2368,sx+72,2400],fill=DARK)
    d.line([(sx,2280),(sx,2210)],fill=DARK,width=8)
for i in range(6):
    y=2820+i*62; d.polygon([(-80,y),(500,y-46),(980,y+10),(1520,y-36),(1520,y+58),(-80,y+58)],
                           fill=[(52,128,84,255),(66,146,92,255),(42,112,76,255)][i%3])
    d.line([(-80,y),(500,y-46),(980,y+10),(1520,y-36)],fill=(190,230,200,110),width=5)
# Prambanan kecil di kiri jauh (tahap 3: Borobudur/Prambanan)
for cx,hh in [(150,330),(250,430),(350,330)]:
    d.polygon([(cx-62,2820),(cx-34,2820-hh+120),(cx,2820-hh),(cx+34,2820-hh+120),(cx+62,2820)],fill=(30,62,62,225))
    for i in range(3):
        yy=2820-hh+130+i*86; ww=24+i*12
        d.line([(cx-ww,yy),(cx+ww,yy)],fill=(170,205,195,90),width=5)
s.palm(180,2860,420); s.palm(1320,2900,380); s.finish("ID-JTG")

# ID-JKT — Monas + skyline Jakarta
s=Scene(104); s.skyline(2820,(44,78,96,255),51,300,820); s.skyline(2880,(24,52,68,255),52,220,620)
d=s.d; d.polygon([(640,2880),(706,2060),(734,2060),(800,2880)],fill=(206,214,210,255))
d.polygon([(720,1880),(772,2000),(736,2072),(700,2064),(682,1988)],fill=(255,176,64,255))
d.rectangle([560,2810,880,2880],fill=(30,58,72,255)); s.ground(2880,(22,58,54,255))
for x in range(90,1400,180):
    d.line([(x,3000),(x,2860)],fill=DARK,width=8); d.ellipse([x-17,2828,x+17,2862],fill=WIN)
s.finish("ID-JKT")

# ID-JBR — Gedung Sate, bukit Parahyangan, kebun teh
s=Scene(105); s.ridge(2220,190,FAR,61,bottom=2800); s.ridge(2520,130,MID,62,bottom=2900)
d=s.d; d.rectangle([330,2560,1110,2860],fill=WALL); d.polygon([(280,2580),(720,2380),(1160,2580)],fill=ROOF)
d.rectangle([630,2240,810,2420],fill=WALL); d.polygon([(600,2260),(720,2130),(840,2260)],fill=ROOF)
d.line([(720,2130),(720,1980)],fill=DARK,width=10)
for yy,r in [(2060,30),(2014,24),(1974,18)]: d.ellipse([720-r,yy-r,720+r,yy+r],fill=DARK)
for x in range(390,1060,92): d.rectangle([x,2640,x+48,2760],fill=(70,92,104,255))
for i in range(5):
    y=2880+i*64; d.polygon([(-80,y),(480,y-52),(980,y+8),(1520,y-44),(1520,y+60),(-80,y+60)],
                           fill=[(44,122,78,255),(58,140,88,255),(38,108,70,255)][i%3])
s.pines(18,2580,2900,240,420,DARK,skip=(260,1180)); s.finish("ID-JBR")

# ID-YGY — Tugu, Malioboro, Merapi jauh
s=Scene(106); d=s.d
d.polygon([(760,2480),(1120,1920),(1480,2480)],fill=(70,108,108,170))
s.skyline(2820,(52,88,100,255),71,180,460)
d.polygon([(612,2820),(692,2020),(748,2020),(828,2820)],fill=(232,228,216,255))
d.rectangle([540,2820,900,2900],fill=(40,64,76,255)); d.rectangle([470,2900,970,2970],fill=(28,50,62,255))
d.ellipse([692,1940,748,1996],fill=(255,190,84,255))
s.ground(2900,(26,62,56,255))
for x in [140,300,1140,1300]:
    d.line([(x,3020),(x,2820)],fill=DARK,width=9); d.ellipse([x-24,2780,x+24,2828],fill=WIN)
    s.round_tree(x+90,3020,330)
s.finish("ID-YGY")

# ID-JTM — Bromo caldera, Semeru, lautan pasir
s=Scene(107); d=s.d
d.polygon([(820,2520),(1180,1840),(1520,2520)],fill=(74,106,110,255))
d.polygon([(1110,1960),(1180,1840),(1254,1966),(1180,2010)],fill=(224,234,232,190))
d.polygon([(-80,2860),(300,2380),(520,2320),(860,2320),(1080,2400),(1520,2860)],fill=(58,72,76,255))
d.polygon([(430,2340),(950,2340),(860,2460),(520,2460)],fill=(34,46,52,255))
for i in range(60):
    x=s.rng.uniform(80,1360); y=s.rng.uniform(2500,2860)
    d.line([(x,y),(x+s.rng.uniform(30,110),y+s.rng.uniform(8,30))],fill=(150,164,160,70),width=5)
s.ground(2860,(76,82,78,255))
for i in range(90):
    x=s.rng.uniform(0,W); y=s.rng.uniform(2920,3160)
    d.ellipse([x,y,x+s.rng.uniform(18,64),y+12],fill=(112,118,112,120))
s.pines(10,2720,2960,220,380,(20,48,46,255)); s.finish("ID-JTM")

# ID — gunung api, kelapa, sawah, laut
s=Scene(108); d=s.d
d.polygon([(-80,2660),(480,1900),(1040,2660)],fill=(52,102,96,255))
d.polygon([(402,2018),(480,1900),(562,2024),(480,2080)],fill=(226,236,232,200))
s.ridge(2520,120,MID,81,bottom=2900); s.water(2900,(26,96,110,255))
for x,y,ss in [(160,2920,520),(330,2960,420),(1180,2940,500),(1340,2980,400)]: s.palm(x,y,ss)
s.finish("ID")

# SG — Marina Bay Sands, Supertree, teluk
s=Scene(109); s.skyline(2760,(48,84,104,255),91,260,700)
d=s.d
for tx in [520,680,840]:
    d.polygon([(tx,2760),(tx+54,2050),(tx+118,2050),(tx+92,2760)],fill=(36,70,90,255)); s.windows(tx,2080,92,640,34)
d.polygon([(430,2070),(720,1990),(1060,2040),(980,2110),(500,2110)],fill=(28,58,76,255))
s.water(2760,(24,82,104,255))
for x in [170,300,1180,1320]:
    d.line([(x,2900),(x,2580)],fill=(30,84,76,255),width=16)
    d.pieslice([x-110,2440,x+110,2660],180,360,fill=(44,128,96,235))
    d.ellipse([x-16,2520,x+16,2552],fill=WIN)
s.finish("SG")

# VN — Ha Long karst, jung layar, laut
s=Scene(110); d=s.d
for cx,top,ww in [(220,2050,430),(620,1880,560),(1040,2000,500),(1360,2180,380)]:
    d.polygon([(cx-ww/2,2820),(cx-ww*.28,top+260),(cx,top),(cx+ww*.30,top+300),(cx+ww/2,2820)],fill=(38,88,88,255))
    for i in range(14):
        x=s.rng.uniform(cx-ww*.30,cx+ww*.30); y=s.rng.uniform(top+320,2760)
        s.pine(x,y,s.rng.uniform(70,140),(22,66,60,200))
s.water(2820,(26,92,104,255))
# jung
d.polygon([(560,2960),(920,2960),(850,3040),(620,3040)],fill=(74,48,32,255))
for mx,ww,hh in [(660,230,430),(800,190,340)]:
    d.line([(mx,2960),(mx,2960-hh)],fill=DARK,width=9)
    d.polygon([(mx,2960-hh),(mx+ww,2960-hh+90),(mx+ww*.8,2960-70),(mx,2960-70)],fill=(238,226,198,235))
    for i in range(4): d.line([(mx,2960-hh+i*82),(mx+ww-i*14,2960-hh+90+i*72)],fill=(150,124,92,150),width=4)
s.finish("VN")

# KH — Angkor Wat, pohon, kolam teratai
s=Scene(111); s.ridge(2400,110,(66,104,96,255),111,bottom=2800)
s.round_tree(130,2900,420); s.round_tree(1310,2900,420); s.temple_towers(720,2840,0.98,(30,58,62,255)); s.water(2880,(34,92,92,255))
d=s.d
for i in range(36):
    x=s.rng.uniform(40,1400); y=s.rng.uniform(2940,3160); r=s.rng.uniform(22,58)
    d.ellipse([x-r,y-r*.3,x+r,y+r*.3],fill=(52,138,96,190))
    if i%5==0: d.ellipse([x-12,y-24,x+12,y],fill=(244,183,205,230))
s.finish("KH")

# TH — Wat Arun, sungai Chao Phraya, perahu
s=Scene(112); s.skyline(2780,(66,96,104,255),121,160,420)
d=s.d
for cx,hh,ww in [(360,620,210),(720,980,300),(1080,620,210)]:
    for i in range(6):
        w2=ww*(1-i*.13); yb=2820-i*(hh/6); yt=2820-(i+1)*(hh/6)
        d.rectangle([cx-w2/2,yt,cx+w2/2,yb],fill=(52,76,84,255))
        d.line([(cx-w2/2,yt),(cx+w2/2,yt)],fill=(214,190,140,170),width=6)
    d.polygon([(cx-28,2820-hh),(cx,2820-hh-150),(cx+28,2820-hh)],fill=(52,76,84,255))
s.water(2820,(30,88,100,255))
d.polygon([(470,3020),(970,3020),(900,3090),(540,3090)],fill=(84,54,36,255))
d.rectangle([640,2940,800,3020],fill=WALL); s.roof_tier(720,2950,280,(150,72,54,255))
s.finish("TH")

# MY — Petronas, skyline KL, bukit
s=Scene(113); s.ridge(2500,130,(54,96,96,255),131,bottom=2900); s.skyline(2880,(40,74,92,255),132,220,620)
d=s.d
for cx in [560,880]:
    d.polygon([(cx-92,2880),(cx-34,1980),(cx+34,1980),(cx+92,2880)],fill=(92,132,148,255))
    d.line([(cx,1980),(cx,1830)],fill=(92,132,148,255),width=10); s.windows(cx-58,2040,116,780,44)
d.rectangle([560,2440,880,2484],fill=(92,132,148,255))
s.ground(2880,(24,64,58,255)); s.pines(8,2880,3060,170,260,DARK,skip=(420,1020)); s.finish("MY")

# HK — Victoria Harbour, skyline, Peak
s=Scene(114); d=s.d
d.polygon([(760,2820),(1160,2160),(1520,2820)],fill=(40,82,82,255))
s.skyline(2820,(36,70,92,255),141,320,900); s.water(2820,(22,76,102,255))
# feri
d.polygon([(440,3010),(1000,3010),(920,3100),(520,3100)],fill=(238,240,238,255))
d.rectangle([560,2900,880,3010],fill=(44,92,116,255)); s.windows(575,2912,290,84,16)
s.finish("HK")

# CN — Tembok Besar punggung bukit, menara jaga, pinus
s=Scene(115); s.ridge(2140,210,FAR,151,bottom=2900,snow=True); s.ridge(2540,160,MID,152,bottom=3100)
d=s.d
wall=[(-80,2820),(300,2560),(650,2660),(980,2380),(1520,2540)]
d.line(wall,fill=(96,110,112,255),width=54)
d.line([(x,y-34) for x,y in wall],fill=(150,166,168,255),width=12)
for x,y in [(300,2560),(650,2660),(980,2380)]:
    d.rectangle([x-72,y-150,x+72,y+30],fill=(82,98,102,255)); s.roof_tier(x,y-140,220,(34,54,66,255))
    d.rectangle([x-24,y-92,x+24,y-30],fill=(20,36,44,255))
s.pines(34,2760,3080,150,280,DARK); s.ground(3020,(26,64,58,255))
d.line(wall,fill=(104,120,122,255),width=54)
d.line([(x,y-34) for x,y in wall],fill=(164,180,182,255),width=12)
for x,y in [(300,2560),(650,2660),(980,2380)]:
    d.rectangle([x-72,y-150,x+72,y+30],fill=(88,104,108,255)); s.roof_tier(x,y-140,220,(34,54,66,255))
    d.rectangle([x-24,y-92,x+24,y-30],fill=(20,36,44,255))
s.finish("CN")

# TW — Taipei 101, gunung Alishan, kota
s=Scene(116); s.ridge(2320,200,FAR,161,bottom=2900); s.skyline(2880,(44,78,94,255),162,180,520)
d=s.d
for i in range(8):
    ww=190-i*13; yb=2880-i*104
    d.polygon([(720-ww,yb),(720-ww*.72,yb-104),(720+ww*.72,yb-104),(720+ww,yb)],fill=(52,110,118,255))
    d.line([(720-ww*.72,yb-104),(720+ww*.72,yb-104)],fill=(170,220,220,150),width=6)
d.line([(720,2048),(720,1880)],fill=(52,110,118,255),width=12)
s.windows(650,2120,140,700,36); s.ground(2880,(24,64,58,255)); s.pines(8,2880,3060,170,260,DARK,skip=(480,960)); s.finish("TW")

# PH — Mayon, Chocolate Hills, teras sawah, kelapa
s=Scene(117); d=s.d
d.polygon([(240,2720),(760,1820),(1280,2720)],fill=(54,102,96,255))
d.polygon([(686,1946),(760,1820),(838,1952),(760,2010)],fill=(226,236,232,190))
for cx in [150,380,1060,1300]:
    d.pieslice([cx-230,2520,cx+230,2920],180,360,fill=(74,126,82,255))
for i in range(5):
    y=2840+i*66; d.polygon([(-80,y),(480,y-50),(980,y+8),(1520,y-42),(1520,y+62),(-80,y+62)],
                           fill=[(62,148,92,255),(78,164,102,255),(52,132,84,255)][i%3])
for x,y,ss in [(170,2960,500),(1270,2960,500)]: s.palm(x,y,ss)
s.finish("PH")
