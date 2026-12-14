"""Flattens the official Ukrainian road-sign SVGs into core/art's ua-signs.txt.

Source: Wikimedia Commons «SVG road signs in Ukraine» (ДСТУ 4100:2021, public domain as
official symbols), as packaged in npm `@road-signs/ua` (MIT). Usage:

    npm pack @road-signs/ua && tar xzf road-signs-ua-*.tgz
    python3 tools/signs/extract.py package/dist/esm/signs.generated.js /tmp/ua-svg
    python3 tools/signs/convert.py /tmp/ua-svg core/art/src/main/resources/com/znaky/core/art/ua-signs.txt

Needs `pip install svgelements`. Every sign is fitted into the 100 x 100 box (98 on the long side).
"""
import sys,os,re,glob
from svgelements import SVG,Shape,Path,Group,Matrix,Color,Use
S=98.0
def num(v): 
    s=f"{v:.2f}".rstrip('0').rstrip('.'); return '0' if s in('-0','') else s
def dstr(p):
    out=[]
    for seg in p.segments():
        n=type(seg).__name__
        if n=='Move': out.append(f"M{num(seg.end.x)} {num(seg.end.y)}")
        elif n=='Line': out.append(f"L{num(seg.end.x)} {num(seg.end.y)}")
        elif n=='Close': out.append("Z")
        elif n=='CubicBezier': out.append("C"+" ".join(f"{num(q.x)} {num(q.y)}" for q in (seg.control1,seg.control2,seg.end)))
        elif n=='QuadraticBezier': out.append("Q"+" ".join(f"{num(q.x)} {num(q.y)}" for q in (seg.control,seg.end)))
        elif n=='Arc':
            for c in seg.as_cubic_curves(): out.append("C"+" ".join(f"{num(q.x)} {num(q.y)}" for q in (c.control1,c.control2,c.end)))
    return "".join(out)
def argb(c):
    if c is None or c.value is None: return None
    a=c.alpha
    if a==0: return None
    return f"{a:02X}{c.red:02X}{c.green:02X}{c.blue:02X}"
lines=[]
for f in sorted(glob.glob(sys.argv[1]+'/*.svg')):
    code=os.path.basename(f)[:-4]; code=re.sub(r'_\(.*\)','',code); code=re.sub(r'-0?50$','',code)
    raw=open(f).read()
    vb=re.search(r'viewBox="([^"]+)"',raw).group(1).split(); mx,my,w,h=map(float,vb)
    k=S/max(w,h); tx=(100-w*k)/2-mx*k; ty=(100-h*k)/2-my*k
    # clip paths: id -> svg d (in viewBox coords; clipPaths here are untransformed)
    clips={}
    for m in re.finditer(r'<clipPath id="([^"]+)"([^>]*)>(.*?)</clipPath>',raw,re.S):
        ds=[]; tm=re.search(r'transform="([^"]+)"',m.group(2)); CT=Matrix(tm.group(1)) if tm else Matrix()
        for e in re.finditer(r'<(path|rect|circle|ellipse)\b[^>]*/?>',m.group(3)):
            sv=SVG.parse(__import__('io').StringIO(f'<svg xmlns="http://www.w3.org/2000/svg">{e.group(0)}</svg>'))
            for el in sv.elements():
                if isinstance(el,Shape): ds.append(Path(el)*CT)
        clips[m.group(1)]=ds
    import xml.etree.ElementTree as ET, io
    ET.register_namespace('','http://www.w3.org/2000/svg'); ET.register_namespace('xlink','http://www.w3.org/1999/xlink')
    root=ET.fromstring(raw)
    def walk(e,cl):
        a=e.get('clip-path') or ''
        m2=re.search(r'clip-path:\s*url\(#([^)]+)\)',e.get('style','')) or re.search(r'url\(#([^)]+)\)',a)
        if m2: cl=m2.group(1)
        if cl and not e.tag.endswith('clipPath'): e.set('data-clip',cl)
        if e.tag.endswith('clipPath'): return
        for ch in e: walk(ch,cl)
    walk(root,None)
    svg=SVG.parse(io.StringIO(ET.tostring(root,encoding='unicode')),reify=True)
    lines.append(f"# {code} {num(w*k)} {num(h*k)}")
    M=Matrix(f"translate({tx},{ty}) scale({k})")
    for el in svg.elements():
        if not isinstance(el,Shape): continue
        anc=el
        # skip shapes inside clipPath defs
        p=Path(el)*M
        if len(list(p.segments()))<2: continue
        d=dstr(p)
        cm=re.search(r'(.+)',str(el.values.get('data-clip') or ''))
        clip=''
        if cm and cm.group(1)!='None' and cm.group(1) in clips:
            clip=''.join(dstr(Path(q)*M) for q in clips[cm.group(1)])
        eo='1' if str(el.values.get('fill-rule',''))=='evenodd' else '0'
        fc=argb(el.fill); sc=argb(el.stroke)
        if fc: lines.append(f"F {fc} {eo} {d}" + (f" | {clip}" if clip else ''))
        if sc:
            sw=el.stroke_width*k if el.stroke_width else 1*k
            cap={'round':'R','square':'S'}.get(str(el.values.get('stroke-linecap','')),'B')
            join='R' if str(el.values.get('stroke-linejoin',''))=='round' else 'M'
            lines.append(f"S {sc} {num(sw)} {cap}{join} {d}" + (f" | {clip}" if clip else ''))
# The Rules number these without a sub-variant; the left-hand variants are mirrors.
RENAME={'4.18.1':'4.18','5.57.1':'5.57','5.61.1':'5.61'}
DROP={'4.18.2'}
MIRROR=[('5.40.1','5.40.2'),('5.41.1','5.41.2')]
blocks={};order=[];cur=None
for l in lines:
    if l.startswith('# '):
        p=l.split(); p[1]=RENAME.get(p[1],p[1]); cur=p[1]; l=' '.join(p)
        blocks[cur]=[l]; order.append(cur)
    else: blocks[cur].append(l)
def mir_d(d):
    out=[]
    for cmd,args in re.findall(r'([MLCQZ])([^MLCQZ]*)',d):
        nums=[(num(100-float(n)) if i%2==0 else n) for i,n in enumerate(args.split())]
        out.append(cmd+' '.join(nums))
    return ''.join(out)
def mir(line):
    body,_,clip=line.partition(' | ')
    parts=body.split(' ',4 if body[0]=='S' else 3); parts[-1]=mir_d(parts[-1])
    return ' '.join(parts)+(' | '+mir_d(clip) if clip else '')
for src,dst in MIRROR:
    h=blocks[src][0].split(); blocks[dst]=[f"# {dst} {h[2]} {h[3]}"]+[mir(l) for l in blocks[src][1:]]
    order.insert(order.index(src)+1,dst)
order=[c for c in order if c not in DROP]
# 1.7: the official course (pdr.infotech.gov.ua) shows «12%»; the Commons file says «10%».
# Swap the «0» for the «2» of 3.17 (same typeface), scaled and turned to the slope.
import math
def xf(d,fn):
    out=[]
    for cmd,args in re.findall(r'([MLCQZ])([^MLCQZ]*)',d):
        v=list(map(float,args.split())); pts=[fn(v[i],v[i+1]) for i in range(0,len(v),2)]
        out.append(cmd+' '.join(f"{num(x)} {num(y)}" for x,y in pts))
    return ''.join(out)
def subpaths(d): return ['M'+q for q in d.split('M') if q]
two=[subpaths(l.split(' ',3)[3]) for l in blocks['3.17'] if l.startswith('F FF000000') and len(subpaths(l.split(' ',3)[3]))>=6][0][2]
k=0.53; a=math.radians(20.1); ca,sa=math.cos(a),math.sin(a)
def tf(x,y):
    x=(x-37.2)*k; y=(y-42.5)*k
    return 50.4+x*ca-y*sa, 59.4+x*sa+y*ca
b=blocks['1.7']
for j,l in enumerate(b):
    if l.startswith('F FF000000') and len(subpaths(l.split(' ',3)[3]))==9:
        h,dd=l.rsplit(' ',1)[0], l.split(' ',3)[3]
        sp=subpaths(dd); sp[2]=xf(two,tf); del sp[3]
        b[j]=' '.join(l.split(' ',3)[:3])+' '+''.join(sp)
open(sys.argv[2],'w').write("\n".join(l for c in order for l in blocks[c])+"\n")
print(len(order), 'signs,', os.path.getsize(sys.argv[2]), 'bytes')
