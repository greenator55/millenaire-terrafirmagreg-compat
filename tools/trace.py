"""For every village type: which items its buildings and jobs need, whether anyone there makes them, and whether the original could.
usage: trace.py paths.json     (paths.json comes from /tfcv paths)"""
import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
import json,glob,os,sys,collections,gzip
sys.path.insert(0,'tools'); import nbtlib
R=WORK+'/feas/mill/millenaire/'
D=json.load(open(sys.argv[1],encoding='utf8')); M=json.load(open('src/resources/tfcvillages/map.json',encoding='utf8'))
for f in glob.glob('src/resources/tfcvillages/gathering/*.json',recursive=True): D['jobs'].setdefault(os.path.basename(f)[:-5],json.load(open(f,encoding='utf8')))
RAW={os.path.basename(f)[:-5]:json.load(open(f,encoding='utf8')) for f in glob.glob(R+'gathering_type/**/*.json',recursive=True)}
it=M['items']; back=collections.defaultdict(set)
for k,v in list(it.items())+list(M['pay'].items()): back[v].add(k)
MEAT={'cow':('beef','leather','bone'),'pig':('porkchop',),'sheep':('mutton','white_wool'),'chicken':('chicken','feather','egg'),'squid':('ink_sac',)}
VANILLA={'oak':'oak','pine':'spruce','birch':'birch','jungle':'jungle','acacia':'acacia','darkoak':'dark_oak','dark_oak':'dark_oak','spruce':'spruce'}
def makes(j,new):
    p=j.get('handlerParams') or {}; h=j['handler']; o=set()
    if h=='take_from_building': return o
    for k in('outputs','loot','harvestItems','bonusItems'):
        for e in p.get(k,[]): o.add(e['item'])
    if h=='shearing': o.add('minecraft:white_wool')
    if h=='slaughter':
        a=p.get('animalType','').split(':')[-1]; o|={it.get('minecraft:'+x,'minecraft:'+x) if new else 'minecraft:'+x for x in MEAT.get(a,())}
    return o
def wants(j):
    p=j.get('handlerParams') or {}; o=set(e['item'] for e in p.get('inputs',[]))
    return o|{e if isinstance(e,str) else e['item'] for e in p.get('foodItems',[])}
def reach(goals,jobs,new,seed):
    have=set(seed); ch=True
    while ch:
        ch=False
        for g in goals:
            j=jobs.get(g)
            if j and all(w.startswith('#') or w in have for w in wants(j)):
                n=makes(j,new)-have
                if n: have|=n; ch=True
    return have
C={}
def trees(f):
    if f not in C:
        t=nbtlib.parse(gzip.decompress(open(f,'rb').read())); C[f]={(p.get('Properties') or {}).get('tree') for p in t['palette'] if 'mock_tree_spawn' in p['Name']}-{None}
    return C[f]
FILES=collections.defaultdict(list)
for f in glob.glob(R+'cultures/*/buildings/**/*_0.nbt',recursive=True):
    c=f[len(R):].replace('\\','/').split('/')[1]; FILES[(c,os.path.basename(f)[:-4].rsplit('_',2)[0])].append(f)
def logs(plans,new):
    o=set()
    for p in plans:
        c,b=p.split(':')[1].split('/',1)
        for f in FILES[(c,b)]: o|=trees(f)
    r={'minecraft:'+VANILLA[t]+'_log' for t in o if t in VANILLA}
    return {it.get(x,x) for x in r} if new else r
worse=collections.defaultdict(list); trade=collections.defaultdict(lambda: collections.defaultdict(list)); nt=0
for vt,o in D['types'].items():
    if o['lone']: continue
    nt+=1; goals=o['goals']; c,t=vt.split('/')
    N=reach(goals,D['jobs'],True,logs(o['plans'],True)); O=reach(goals,RAW,False,logs(o['plans'],False))
    for i,who in o['need'].items():
        if i in N or 'anywood' in i: continue
        was=sorted(s for s in back.get(i,set())|{i} if s in O)
        if was: worse[i+' <- '+','.join(was)].append(vt)
        trade[c][i].append(t)
    for g in goals:
        j,r=D['jobs'].get(g),RAW.get(g)
        if not j or not r: continue
        a=[w for w in wants(j) if not w.startswith('#') and w not in N]; b=[w for w in wants(r) if not w.startswith('#') and w not in O]
        if a and not b: worse['job '+g+' lacks '+','.join(a)].append(vt)
print('village types',nt); print('WORSE THAN ORIGINAL:',len(worse))
for k,v in worse.items(): print('  ',k,'|',len(v),'types e.g.',v[:4])
print('NOT MADE THERE, SAME AS ORIGINAL (item: number of village types):')
for c in trade: print('  ',c,{k:len(v) for k,v in sorted(trade[c].items())})
