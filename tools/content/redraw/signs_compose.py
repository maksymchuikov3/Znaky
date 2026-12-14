import json,os
from PIL import Image
d=json.load(open('/tmp/qmatch.json')); acc=json.load(open('/tmp/acc.json'))
C='/home/claude/repo/core/data/src/main/assets/content/'
os.makedirs('/tmp/newhd',exist_ok=True)
hi={}
def sign(code):
    if code not in hi:
        im=Image.open(f'/tmp/hi/{code}.png').convert('RGBA'); hi[code]=im.crop(im.getbbox())
    return hi[code]
by={}
for n,i,c,s,s2 in acc: by.setdefault(n,[]).append((i,c))
for n,lst in by.items():
    hd=Image.open(f'{C}img-hd/{n}.webp').convert('RGB'); ow,oh=d[n]['size']; f=hd.size[0]/ow
    for i,c in lst:
        x0,y0,x1,y1=d[n]['blobs'][i]['bbox']
        X0,Y0,X1,Y1=[round(v*f) for v in (x0-0.5,y0-0.5,x1+0.5,y1+0.5)]
        hd.paste((255,255,255),(X0-1,Y0-1,X1+1,Y1+1))
        sg=sign(c).resize((X1-X0,Y1-Y0),Image.LANCZOS)
        hd.paste(sg,(X0,Y0),sg)
    hd.save(f'/tmp/newhd/{n}.webp',quality=92)
print(len(by))
