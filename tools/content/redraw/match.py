import cv2,numpy as np,json,sys
A='/home/claude/Znaky/core/data/src/main/assets/content/img/'
import os
files={os.path.splitext(f)[0]:f for f in os.listdir(A)}
src=open('/tmp/hd/accepted1.txt').read().split()
S={s:cv2.imread(A+files[s]) for s in src}
tiny=open('/tmp/hd/tiny.txt').read().split()
part=int(sys.argv[1]); n=int(sys.argv[2]); tiny=tiny[part::n]
out={}
for t in tiny:
  T=cv2.imread(A+t); h,w=T.shape[:2]; best=(-1,)
  for s,B in S.items():
    H,W=B.shape[:2]
    for f in np.geomspace(1.0,8.0,26):
      tw,th=int(round(w*f)),int(round(h*f))
      if tw>W or th>H or tw<8: continue
      Tf=cv2.resize(T,(tw,th),interpolation=cv2.INTER_CUBIC)
      r=cv2.matchTemplate(B,Tf,cv2.TM_CCOEFF_NORMED); _,mv,_,ml=cv2.minMaxLoc(r)
      if mv>best[0]: best=(mv,s,ml[0],ml[1],tw,th)
  if best[0]>0:
    mv,s,x,y,tw,th=best
    crop=cv2.resize(S[s][y:y+th,x:x+tw],(w,h),interpolation=cv2.INTER_AREA)
    d=float(np.abs(crop.astype(int)-T.astype(int)).mean())
    out[t]=dict(score=round(float(mv),3),src=s,x=int(x),y=int(y),w=tw,h=th,diff=round(d,1))
json.dump(out,open(f'/tmp/hd/match_{part}.json','w'))
