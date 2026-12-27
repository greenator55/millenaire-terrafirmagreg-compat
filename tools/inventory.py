import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
import sys,json,glob,re,gzip,collections,os
sys.path.insert(0,'tools'); import nbtlib
I=PACK
d=json.load(open(I+'/config/reliable_remover/minecraft.json',encoding='utf8')); dele=set()
def w(x):
    if isinstance(x,str): dele.add(x)
    elif isinstance(x,list): [w(i) for i in x]
    elif isinstance(x,dict): [w(i) for i in x.values()]
w(d)
R='ref/mill/millenaire/'; R=R if os.path.isdir(R) else WORK+'/feas/mill/millenaire/'
def norm(p): return p.replace('\\','/')
goals=set()
for f in glob.glob(R+'cultures/norman/villagers/**/*.json',recursive=True): goals|=set(re.findall(r'"(?:millenaire:)?([a-z_0-9]+)"',open(f,encoding='utf8').read()))
it=collections.defaultdict(set)
for f in map(norm,glob.glob(R+'**/*.json',recursive=True)):
    r=f[len(R):]
    if r.startswith(('reference','templates','_manifest','docs','encyclopedia','legacy')): continue
    n='/norman/' in r or 'norman' in r.split('/')[1] or (r.startswith('gathering_type') and os.path.basename(r)[:-5] in goals)
    for i in re.findall(r'"(#?minecraft:[a-z_]+)"',open(f,encoding='utf8').read()): it[i].add(('N:' if n else '')+r.split('/')[0])
bl=collections.Counter(); nb=collections.Counter()
for f in map(norm,glob.glob(R+'**/*.nbt',recursive=True)):
    b=open(f,'rb').read(); b=gzip.decompress(b) if b[:2]==b'\x1f\x8b' else b
    t=nbtlib.parse(b); pal=t.get('palette') or (t.get('palettes') or [[]])[0]
    for x in t.get('blocks',[]):
        nm=pal[x['state']]['Name']; bl[nm]+=1
        if '/norman/' in f: nb[nm]+=1
json.dump({'deleted':sorted(dele),'items':{k:sorted(v) for k,v in it.items()},'blocks':bl,'norman_blocks':nb},open('ref/inventory.json','w'),indent=1)
if __name__=='__main__':
    N=lambda k:any(x.startswith('N:') for x in it[k])
    print('NORMAN ITEMS deleted:',sorted(k[10:] for k in it if N(k) and k in dele)); print('NORMAN ITEMS kept:',sorted(k[10:] for k in it if N(k) and k not in dele and k[0]!='#')); print('tags',sorted(k for k in it if k[0]=='#'))
    v=[k for k in nb if k.startswith('minecraft:')]
    print('NORMAN BLOCKS deleted:',[(k[10:],nb[k]) for k in sorted(v,key=lambda k:-nb[k]) if k in dele]); print('NORMAN BLOCKS kept:',[(k[10:],nb[k]) for k in sorted(v,key=lambda k:-nb[k]) if k not in dele])
    print('NORMAN mill blocks',[(k[11:],nb[k]) for k in sorted(nb,key=lambda k:-nb[k]) if k.startswith('millenaire:')])
    print('OTHER CULTURES extra deleted items',sorted(k[10:] for k in it if not N(k) and k in dele)); print('OTHER extra deleted blocks',[(k[10:],bl[k]) for k in bl if k not in nb and k in dele])
