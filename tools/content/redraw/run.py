import sys,json,os; sys.path.insert(0,'/tmp/hd'); from vec import vectorize
A='/home/claude/Znaky/core/data/src/main/assets/content/img/'
names=sys.argv[1:]
os.makedirs('/tmp/hd/svg',exist_ok=True); meta={}
for n in names:
  svg,o,big,k=vectorize(A+n); stem=n.rsplit('.',1)[0]
  open(f'/tmp/hd/svg/{stem}.svg','w').write(svg); meta[stem]=dict(orig=o,big=big,k=k,file=n)
json.dump(meta,open('/tmp/hd/meta_'+str(os.getpid())+'.json','w'))
print(len(names))
