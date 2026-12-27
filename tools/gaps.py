import json,glob,os,sys,collections
src=open('tools/deadends.py',encoding='utf8').read().split("print('MADE BUT")[0]; exec(src)
# was a dead end already dead in the original?
print('DEAD ENDS THE CONVERSION CAUSED:')
for (i,g,s),(cs,ts) in sorted(dead.items()):
    olds=[k for k in back.get(i,set())|{i}]
    for c in cs:
        hit=set()
        for vt,o in D['types'].items():
            if o['lone'] or not vt.startswith(c+'/'): continue
            for x in o['goals']:
                r=RAW.get(x)
                if r and set(olds)&wants(r) and any(set(olds)&makes(RAW[y],False) for y in o['goals'] if y in RAW): hit.add(x)
        if hit: print('  ',c,i,'used in the original by',sorted(hit)[:4])
print('LIVES IN EVERY VILLAGE TYPE FROM THE START:')
for c in sorted(os.listdir(R+'cultures')):
    V=villagers(c,True); B={}
    for f in glob.glob(R+f'cultures/{c}/buildings/**/*.json',recursive=True):
        d=json.load(open(f,encoding='utf8')); B[d.get('building_id')]=d
    sets={}
    for f in sorted(glob.glob(R+f'cultures/{c}/villages/*.json')):
        d=json.load(open(f,encoding='utf8'))
        if d.get('lone_building'): continue
        th=[s['plan'].split('/')[-1] for s in d['layout'] if s['role']=='centre']
        sets[os.path.basename(f)[:-5]]=collections.Counter(r.split(':')[-1] for s in d['layout'] if s['role'] in('centre','start') for r in B.get(s['plan'].split('/')[-1],{}).get('male',[])+B.get(s['plan'].split('/')[-1],{}).get('female',[]))
    al=set.intersection(*[set(x) for x in sets.values()]); cnt=collections.Counter(r for x in sets.values() for r in x)
    print(' ',c,len(sets),'types; in all:',{r:sum(1 for _ in [0]) and [('haul' if 'millenaire:get_goods_for_household' in V.get(r,{}).get('goals',[]) else ''),('deliver' if 'millenaire:deliver_resources_shop' in V.get(r,{}).get('goals',[]) else '')] for r in al},'| most:',cnt.most_common(6))
    dt=set()
    for f in glob.glob(R+f'cultures/{c}/shops/*.json'):
        d=json.load(open(f,encoding='utf8'))
        if any(k in f for k in('townhall','thorth','thstrat','themp')): dt|={T(x) for x in d.get('deliver_to',[])}
    print('     needed, not made, and town hall does NOT accept:',[i for i in lack[c] if i not in dt])
