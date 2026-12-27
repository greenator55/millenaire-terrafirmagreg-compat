import re,sys,collections
def rd(p):
    r={}
    for l in open(p,encoding='utf8'):
        n=l.split()[0]; m=re.search(r'gone \d+ \{(.*?)\}',l); r[n]=(collections.Counter({k.rsplit('=',1)[0]:int(k.rsplit('=',1)[1]) for k in m[1].split(', ')}) if m else collections.Counter(),l)
    return r
a,b=rd(sys.argv[1]),rd(sys.argv[2]); E=('dirt','gravel','sand ','clay','grass_block')
isE=lambda x: any(e in x.split(' ')[0]+' ' for e in E)
print('designs',len(b),'earth lost before',sum(n for k in b for x,n in a[k][0].items() if isE(x)),'now',sum(n for k in b for x,n in b[k][0].items() if isE(x)),'| FALLING before',sum(' FALLING' in a[k][1] for k in b),'now',sum(' FALLING' in b[k][1] for k in b))
for k,(c,l) in b.items():
    if any(isE(x) for x in c) or 'FALLING' in l or 'BAD' in l or 'ERROR' in l or 'NOTPLACED' in l: print(l[:260].strip())
t=collections.Counter()
for c,l in b.values():
    for x,n in c.items(): t[x.split(' ')[0]]+=n
print('all missing',t.most_common(40)); print('designs with nothing missing',sum(not c for c,l in b.values()))
