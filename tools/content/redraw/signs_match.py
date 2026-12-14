import os,sys,json,numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage
IMG='/home/claude/repo/core/data/src/main/assets/content/img'
names=[l.strip() for l in open('/home/claude/repo/tools/content/redraw/accepted.txt') if l.strip()]
# sign renders cropped to alpha bbox, composited on white
signs={}
for f in os.listdir('/tmp/ours'):
    c=f[:-4]; im=Image.open('/tmp/ours/'+f).convert('RGBA'); bb=im.getbbox(); im=im.crop(bb)
    bg=Image.new('RGBA',im.size,(255,255,255,255)); signs[c]=Image.alpha_composite(bg,im).convert('RGB')
def score(region,sig):
    a=np.asarray(region.resize((48,48),Image.BILINEAR).filter(ImageFilter.GaussianBlur(1)),dtype=np.int16)
    b=np.asarray(sig.resize((48,48),Image.BILINEAR).filter(ImageFilter.GaussianBlur(1)),dtype=np.int16)
    return float(np.abs(a-b).mean())
out={}
for n in names:
    p=f'{IMG}/{n}.jpeg'
    if not os.path.exists(p):
        alts=[x for x in os.listdir(IMG) if x.startswith(n+'.')]; p=f'{IMG}/{alts[0]}'
    im=Image.open(p).convert('RGB'); A=np.asarray(im,dtype=np.int16)
    mask=(np.abs(A-255).max(axis=2)>40)
    mask=ndimage.binary_closing(mask,iterations=2)
    mask=ndimage.binary_fill_holes(mask)
    lab,k=ndimage.label(mask)
    blobs=[]
    for i,sl in enumerate(ndimage.find_objects(lab)):
        y0,y1=sl[0].start,sl[0].stop; x0,x1=sl[1].start,sl[1].stop
        if (y1-y0)*(x1-x0)<200: continue
        reg=im.crop((x0,y0,x1,y1)); asp=(x1-x0)/(y1-y0)
        res=[]
        for c,s in signs.items():
            sa=s.size[0]/s.size[1]
            if abs(np.log(asp/sa))>0.2: continue
            res.append((score(reg,s),c))
        res.sort()
        blobs.append({'bbox':[x0,y0,x1,y1],'best':res[:3]})
    out[n]={'size':im.size,'file':os.path.basename(p),'blobs':blobs}
json.dump(out,open('/tmp/qmatch.json','w'))
# summary
import collections
good=0
for n,v in out.items():
    ok=all(b['best'] and b['best'][0][0]<22 for b in v['blobs']) and v['blobs']
    good+=bool(ok)
print('images',len(out),'all-blobs-good',good)
