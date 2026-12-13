import sys,glob,os,json,numpy as np
from PIL import Image, ImageFilter
A='/home/claude/Znaky/core/data/src/main/assets/content/img/'
res={}
files={os.path.splitext(f)[0]:f for f in os.listdir(A)}
for p in sorted(glob.glob('/tmp/hd/png/*.png')):
  stem=os.path.basename(p)[:-4]; o=Image.open(A+files[stem]).convert('RGB')
  r=Image.open(p).convert('RGB').resize(o.size,Image.LANCZOS)
  a=np.asarray(o.filter(ImageFilter.GaussianBlur(0.6))).astype(float); b=np.asarray(r.filter(ImageFilter.GaussianBlur(0.6))).astype(float)
  d=np.abs(a-b).mean(-1)
  res[stem]=dict(mean=round(float(d.mean()),2),bad=round(float((d>70).mean()*100),2))
json.dump(res,open('/tmp/hd/qa.json','w'))
for k,v in res.items(): print(k,v)
# photo gate: share of original pixels far from the vector palette
import re
for stem in res:
  svg=open(f'/tmp/hd/svg/{stem}.svg').read()
  pal=np.array([[int(h[i:i+2],16) for i in (0,2,4)] for h in set(re.findall(r'fill="#([0-9a-f]{6})"',svg))],float)
  a=np.asarray(Image.open(A+files[stem]).convert('RGB').filter(ImageFilter.GaussianBlur(0.8))).astype(float).reshape(-1,3)
  d=np.sqrt(((a[:,None]-pal[None])**2).sum(-1)).min(1)
  res[stem]['off']=round(float((d>45).mean()*100),2)
json.dump(res,open('/tmp/hd/qa.json','w'))
