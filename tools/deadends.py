"""For every village type: goods a job makes that nothing uses, and goods that are needed but nobody makes. usage: deadends.py paths.json"""
import json,glob,os,sys,collections
sys.argv=[sys.argv[0],sys.argv[1]]
import io,contextlib
src=open('tools/trace.py',encoding='utf8').read().split('worse=collections')[0]
exec(src)
CODE={'gather_brick':['millenaire:mud_brick'],'gather_silk':['millenaire:silk'],'gather_snails':['minecraft:purple_dye']}
T=lambda x: it.get(x,x)
def villagers(c,new):
    o={}
    for f in glob.glob(R+f'cultures/{c}/villagers/**/*.json',recursive=True): o[os.path.basename(f)[:-5]]=json.load(open(f,encoding='utf8'))
    return o
cfg=json.load(open(R+'villager_config/default.json',encoding='utf8')); FOOD={T(k) for k in list(cfg['food_growth'])+list(cfg['food_conception']) if ':' in k}
FAM=[['tfc:food/'+x for x in g] for g in (('wheat','barley','rye','oat','maize'),('carrot','onion','beet'),('potato','cabbage','garlic'))]+[['tfc:food/'+x+'_bread' for x in ('wheat','barley','rye','oat','maize')]]
CULT={}
for c in os.listdir(R+'cultures'):
    sells=set(); vs=villagers(c,True); goods={g['id']:g['item'] for g in (lambda d: d if isinstance(d,list) else d.get('goods',[]))(json.load(open(R+f'cultures/{c}/traded_goods.json',encoding='utf8'))) if 'item' in g}
    for f in glob.glob(R+f'cultures/{c}/shops/*.json'):
        d=json.load(open(f,encoding='utf8')); sells|={T(goods[x]) for x in d.get('sells',[]) if x in goods}
    CULT[c]=(sells,vs)
dead=collections.defaultdict(lambda:[set(),set()]); lack=collections.defaultdict(lambda: collections.defaultdict(list)); n=collections.Counter()
for vt,o in D['types'].items():
    if o['lone']: continue
    c,t=vt.split('/'); n[c]+=1; goals=o['goals']; J=D['jobs']; sells,vs=CULT[c]
    made=collections.defaultdict(set)
    for g in goals:
        if g in J:
            for i in makes(J[g],True): made[i].add(g)
        for i in CODE.get(g,[]): made[T(i)].add(g)
    for i in logs(o['plans'],True): made[i].add('chop_trees')
    build=set(o['need']); jobs=set(); homes=set()
    for g in goals:
        if g in J: jobs|=wants(J[g])
    for v in vs.values():
        if set(x.split(':')[-1] for x in v.get('goals',[]))<=set(goals): homes|={T(k) for k in v.get('required_goods',{})}|{T(k) for k in v.get('items_needed',[])}
    def used(i):
        fam=next((f for f in FAM if i in f),[i])
        for k in fam:
            if k in build: return 'building'
        if '/log/' in i or '_log' in i: return 'building'
        for k in fam:
            if k in jobs: return 'job'
            if k in FOOD: return 'food'
            if k in homes: return 'home'
        return None
    for i,g in made.items():
        if not used(i): dead[(i,tuple(sorted(g))[:2],i in sells)][0].add(c); dead[(i,tuple(sorted(g))[:2],i in sells)][1].add(t)
    have=set(made)
    for i in o['need']:
        if i not in have and 'anywood' not in i: lack[c][i].append(t)
print('MADE BUT USED BY NOTHING IN THE VILLAGE, AND NOT SOLD EITHER:')
for (i,g,s),(cs,ts) in sorted(dead.items()):
    if not s: print('  ',i,'by',g,sorted(cs),len(ts),'types')
print('ONLY SOLD TO PLAYERS:',sorted({i.split(':')[-1] for (i,g,s) in dead if s}))
print('NEEDED FOR BUILDINGS, MADE BY NOBODY THERE:')
for c in lack: print('  ',c,'of',n[c],{k.split(':',1)[1]:len(v) for k,v in sorted(lack[c].items(),key=lambda e:-len(e[1]))})
