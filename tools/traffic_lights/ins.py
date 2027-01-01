# new lights in the callouts of the road scenes: the old box is covered one to one
import sys,pathlib
from PIL import Image,ImageDraw,ImageFilter
import subprocess,io
A=str(pathlib.Path(__file__).resolve().parents[2])+'/feature/learn/src/main/assets/pdr/ill/'
J={'8.3':[('g',16,240)],'8.7.3a':[('g',18,236),('r',650,26)],'8.7.3b':[('rs',16,238)],'8.7.3c':[('gl',16,238)],'8.7.4':[('rev',18,300)],'8.7.6':[('rail',590,18)],'8.7.7':[('ped',14,30)],'8.10':[('r',650,26)],'8.11':[('y',650,26)],
 '18.2':[('g',650,26)],'20.3':[('rail',590,18)],'16.1':[('y',650,26)],'16.9':[('rt',16,240)],'11.12':[('rev',16,330)],'16.7':[('g',16,240)],'16.8':[('r',650,26)],'16.10':[('rs',16,238)]}
for f,l in J.items():
    for t in 'LD':
        raw=subprocess.run(['git','-C',str(pathlib.Path(__file__).resolve().parents[2]),'show',f'7ad4b08:feature/learn/src/main/assets/pdr/ill/{f}_{t}.webp'],capture_output=True).stdout
        im=Image.open(io.BytesIO(raw)).convert('RGB')
        for k,x,y in l:
            i=Image.open(f'out/i-{k}_{t}.png').convert('RGB');w,h=round(i.width/3)+4,round(i.height/3)+4;i=i.resize((w*4,h*4),1)
            m=Image.new('L',i.size,0);ImageDraw.Draw(m).rounded_rectangle((0,0,w*4-1,h*4-1),92,fill=255)
            ImageDraw.Draw(i).rounded_rectangle((0,0,w*4-1,h*4-1),92,outline='#FFFFFF' if t=='L' else '#56606E',width=14)
            im.paste(i.resize((w,h),1),(round(x*1.5)-2,round(y*1.5)-2),m.resize((w,h),1))
        im.save(f'{A}{f}_{t}.webp','WEBP',quality=86,method=6)
S=Image.new('RGB',(570*4,330*9))
for n,(f,t) in enumerate([(f,t) for f in J for t in 'LD']):S.paste(Image.open(f'{A}{f}_{t}.webp').resize((570,330),1),(n%4*570,n//4*330))
S.save('out/inset-check.png')
