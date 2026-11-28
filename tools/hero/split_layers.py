import re,subprocess,json,sys
sys.path.insert(0,'/mnt/project-files/home-soft-bg/source/scenes-day')
def elems(n):
    s=open(f'C_{n}.svg').read()
    s=re.sub(r'<metadata>.*?</metadata>','',s,flags=re.S)
    head=s[:s.find('</defs>')+7];body=s[len(head):]
    out=[];depth=0;start=None
    for m in re.finditer(r'<(/?)(\w+)[^>]*?(/?)>',body):
        close,tag,selfc=m.groups()
        if tag=='svg':continue
        if depth==0:start=m.start()
        if close:depth-=1
        elif not selfc:depth+=1
        if depth==0:out.append(body[start:m.end()])
    return head,out
def write(name,head,parts):
    open(f'out/{name}.svg','w').write(head+''.join(parts)+'</svg>')
CFG={'car':dict(veh=68,remove=list(range(3,5))+list(range(29,43))+list(range(43,67))),
     'moto':dict(veh=68,remove=list(range(3,5))+list(range(29,43))+list(range(43,67))),
     'boat':dict(veh=58,remove=list(range(3,5))+list(range(27,41)))}
for n,c in CFG.items():
    head,E=elems(n)
    g=E[c['veh']]
    inner=g[g.find('>')+1:g.rfind('</g>')]
    opener=g[:g.find('>')+1]
    items=re.findall(r'<[^>]+/>',inner)
    shadow=[i for i in items if i.startswith('<ellipse') and 'fill="#000"' in i]
    if n=='car': body=[i for i in items if i not in shadow and not i.startswith('<circle cx="-42"') and not i.startswith('<circle cx="42"')]
    elif n=='moto': body=[i for i in items if i not in shadow and not re.match(r'<circle cx="(-44|46)" cy="-17"',i)]
    else: body=items
    bg=[e for k,e in enumerate(E) if k not in c['remove'] and k!=c['veh']]
    # shadow stays in the background, under the vehicle
    bgparts=bg[:c['veh']-len([k for k in c['remove'] if k<c['veh']])]+[opener+''.join(shadow)+'</g>']+bg[c['veh']-len([k for k in c['remove'] if k<c['veh']]):]
    write(f'bg_{n}',head,bgparts)
    write(f'veh_{n}',head.replace('<rect','<!--').replace('fill="url(#q','fill="url(#q') if False else head,[opener+''.join(body)+'</g>'])
    print(n,len(items),len(body))
