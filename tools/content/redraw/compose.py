"""Builds content/img-hd/<picture>.webp from vector.txt: every question picture listed there is drawn
again entirely from the app's own road-sign artwork (core:art RoadSigns: official ДСТУ 4100 vectors).

vector.txt: `<picture> <W>x<H> <item> <item> ...` (W×H = size of the webp), an item is `<sign code>@x0,y0,x1,y1` (the sign's box in the
original ГСЦ picture) or `L<n>@x0,y0,x1,y1` (a circled answer number ①②③). Nothing is traced: signs are
rendered from vectors at 800 px and scaled into their box, numbers are drawn as text. Pictures not listed
(photos, scenes, place names, signs with other numbers or text) are shown as the untouched ГСЦ original.

    # 1. render every sign of core:art to /tmp/allsigns/<code>.png (800 px): any Kotlin JVM project that
    #    compiles core/art/src/main + core/art/src/test/.../Java2DCanvas.kt and runs DumpSigns.kt
    # 2. pip install pillow cairosvg
    python3 tools/content/redraw/compose.py
"""
import io,os,cairosvg
from PIL import Image
C='core/data/src/main/assets/content/'
cache={}
def sign(c):
    if c not in cache:
        im=Image.open(f'/tmp/allsigns/{c}.png').convert('RGBA'); cache[c]=im.crop(im.getbbox())
    return cache[c]
for line in open('tools/content/redraw/vector.txt'):
    n,size,*items=line.split(); W,H=map(int,size.split('x'))
    src=[f for f in os.listdir(C+'img') if f.rsplit('.',1)[0]==n][0]
    f=W/Image.open(C+'img/'+src).size[0]
    svg=[f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}"><rect width="100%" height="100%" fill="#fff"/>']
    pastes=[]
    for it in items:
        what,box=it.split('@'); x0,y0,x1,y1=map(int,box.split(','))
        X,Y,w,h=(x0-0.5)*f,(y0-0.5)*f,(x1-x0+1)*f,(y1-y0+1)*f
        if what.startswith('L'):
            r=min(w,h)/2; cx,cy=X+w/2,Y+h/2; sw=max(1.5,r*0.13)
            svg.append(f'<circle cx="{cx:.1f}" cy="{cy:.1f}" r="{r-sw/2:.1f}" fill="#fff" stroke="#000" stroke-width="{sw:.1f}"/>'
                       f'<text x="{cx:.1f}" y="{cy+r*0.42:.1f}" font-family="DejaVu Sans" font-size="{r*1.2:.1f}" font-weight="bold" text-anchor="middle">{what[1:]}</text>')
        else: pastes.append((what,X,Y,w,h))
    svg.append('</svg>')
    out=Image.open(io.BytesIO(cairosvg.svg2png(bytestring=''.join(svg).encode()))).convert('RGB')
    for c,X,Y,w,h in pastes:
        s=sign(c); k=min(w/s.size[0],h/s.size[1]); sw,sh=max(1,round(s.size[0]*k)),max(1,round(s.size[1]*k))
        r=s.resize((sw,sh),Image.LANCZOS); out.paste(r,(round(X+(w-sw)/2),round(Y+(h-sh)/2)),r)
    out.save(f'{C}img-hd/{n}.webp',lossless=True,method=4)
