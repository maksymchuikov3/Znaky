"""Faithful vector redraw of a flat official picture: palette from the original, potrace per colour region."""
import numpy as np, potrace
from PIL import Image, ImageFilter
def kmeans(X,k,it=12,seed=0):
  rng=np.random.default_rng(seed); C=X[rng.choice(len(X),k,replace=False)].astype(float)
  for _ in range(it):
    l=((X[:,None]-C[None])**2).sum(-1).argmin(1)
    for j in range(k):
      if (l==j).any(): C[j]=X[l==j].mean(0)
  return C,l
def palette(im,kmax=10):
  a=np.asarray(im).astype(float); H,W,_=a.shape
  # flat pixels only: small local gradient -> avoids antialias/JPEG fringe colours
  g=np.zeros((H,W)); g[1:-1,1:-1]=np.abs(a[2:,1:-1]-a[:-2,1:-1]).sum(-1)+np.abs(a[1:-1,2:]-a[1:-1,:-2]).sum(-1)
  X=a[g<40] if (g<40).sum()>50 else a.reshape(-1,3)
  if len(X)>20000: X=X[np.random.default_rng(0).choice(len(X),20000,replace=False)]
  C,l=kmeans(X,min(kmax,len(X)))
  cnt=np.bincount(l,minlength=len(C))
  keep=[(cnt[j],C[j]) for j in range(len(C)) if cnt[j]>len(X)*0.0008]
  keep.sort(key=lambda t:-t[0]); out=[]
  for n,c in keep:
    if all(((c-o)**2).sum()>45**2 for o in out): out.append(c)
  allp=a.reshape(-1,3)
  # saturated colours of thin borders/pictograms have few flat pixels: seed them by hue
  hsv=np.asarray(im.convert('HSV')).reshape(-1,3).astype(float)
  strong=(hsv[:,1]>120)&(hsv[:,2]>120)
  for lo,hi in [(0,12),(12,28),(28,50),(50,120),(120,185),(235,256)]:
    m=strong&(hsv[:,0]>=lo)&(hsv[:,0]<hi)
    if m.mean()>0.001:
      c=np.median(allp[m],0)
      near=[i for i,o in enumerate(out) if ((c-o)**2).sum()<=45**2]
      if near: out[near[0]]=c
      else: out.append(c)
  for need,mask in [(np.array([20.,20,20]),allp.max(-1)<70),(np.array([255.,255,255]),allp.min(-1)>225)]:
    if mask.mean()>0.002:
      c=allp[mask].mean(0) if need[0]<100 else need
      if all(((c-o)**2).sum()>45**2 for o in out): out.append(c)
  gm=((allp.max(-1)-allp.min(-1))<22)&(allp.mean(-1)>95)&(allp.mean(-1)<205)
  if gm.mean()>0.003:
    c=np.median(allp[gm],0)
    if all(((c-o)**2).sum()>35**2 for o in out): out.append(c)
  snap=[]
  for c in out:
    if c.min()>225: c=np.array([255,255,255.])
    snap.append(c)
  return np.array(snap)
def label(a,P):
  d=((a[:,:,None,:]-P[None,None])**2).sum(-1)
  chroma=a.max(-1)-a.min(-1); pc=P.max(-1)-P.min(-1)
  d[(chroma<55)[:,:,None]&(pc>80)[None,None,:]]+=1e9
  return d.argmin(-1)
def tpath(m,s):
  pl=potrace.Bitmap(~m).trace(turdsize=max(2,int(2*s)),alphamax=1.0,opticurve=True,opttolerance=0.3);dd=[]
  for c in pl:
    dd.append(f'M{c.start_point.x:.1f},{c.start_point.y:.1f}')
    for g in c.segments:
      dd.append(f'L{g.c.x:.1f},{g.c.y:.1f}L{g.end_point.x:.1f},{g.end_point.y:.1f}' if g.is_corner else f'C{g.c1.x:.1f},{g.c1.y:.1f} {g.c2.x:.1f},{g.c2.y:.1f} {g.end_point.x:.1f},{g.end_point.y:.1f}')
    dd.append('Z')
  return ''.join(dd)
def vectorize(path,target=1200):
  im=Image.open(path).convert('RGB'); w,h=im.size
  s=min(8.0,target/max(w,h)); W,H=round(w*s),round(h*s)
  P=palette(im)
  big=np.asarray(im.resize((W,H),Image.LANCZOS).filter(ImageFilter.GaussianBlur(max(0.5,s*0.35)))).astype(float)
  L=label(big,P)
  area=[(L==i).sum() for i in range(len(P))]; order=sorted(range(len(P)),key=lambda i:-area[i])
  hexc=lambda c:'#%02x%02x%02x'%tuple(int(round(x)) for x in c)
  body=[f'<rect width="{W}" height="{H}" fill="{hexc(P[order[0]])}"/>']
  for i in order[1:]:
    m=L==i
    if m.sum()<4: continue
    col=hexc(P[i]); body.append(f'<path d="{tpath(m,s)}" fill="{col}" fill-rule="evenodd" stroke="{col}" stroke-width="{0.35*s:.2f}" stroke-linejoin="round"/>')
  return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">{"".join(body)}</svg>',(w,h),(W,H),len(P)
