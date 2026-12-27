"""Proof that a village can build everything: from its first residents, what can they make, what does that let them build, who moves in, repeat.
usage: reachable.py paths.json [nocottage]"""
import sys
NO=len(sys.argv)>2; A=sys.argv[1]
src=open('tools/deadends.py',encoding='utf8').read().split("print('MADE BUT")[0]; exec(src)
COST=D['costs']; W=json.load(open('src/resources/tfcvillages/cottage.json',encoding='utf8')); bad=0; stuck=collections.defaultdict(list)
for vt,o in sorted(D['types'].items()):
    if o['lone'] or vt=='norman/notredame': continue
    c,t=vt.split('/'); V=CULT[c][1]; d=json.load(open(R+f'cultures/{c}/villages/{t}.json',encoding='utf8'))
    todo={p for p in o['plans'] if p in COST}; built={}
    def res(p,l):
        for v in COST[p]['variants']:
            if l<len(v): yield from (r.split(':')[-1].split('/')[-1] for r in v[l]['residents'])
    people=set()
    first=[s['plan'] for s in d['layout'] if s['role'] in('centre','start')]
    full=lambda s,base: s if ':' in s else base.split('/')[0]+'/'+s
    q=list(first)
    while q:
        p=q.pop()
        if p in COST and p not in built: built[p]=0; people|=set(res(p,0)); q+=[full(s,p) for s in COST[p]['subs']]+[full(s,p) for v in COST[p]['variants'] for s in v[0]['subs']]
    while True:
        goals={g.split(':')[-1] for r in people for g in V.get(r,{}).get('goals',[])}
        if not NO and W[c]['villager'] in people: goals|={g.split(':')[1] for g in W[c]['goals']}
        have=reach([g for g in goals if g in D['jobs']],D['jobs'],True,logs(list(built),True)|{T(i) for g in goals for i in CODE.get(g,[])})
        ok=lambda cost: all(i in have or 'anywood' in i for i in cost); ch=False
        for p in list(todo):
            n=max(len(v) for v in COST[p]['variants']); l=built.get(p,-1)
            while l+1<n and any(l+1<len(v) and ok(v[l+1]['cost']) for v in COST[p]['variants']):
                l+=1; built[p]=l; people|=set(res(p,l)); ch=True
        if not ch: break
    left={}
    for p in todo:
        n=max(len(v) for v in COST[p]['variants'])
        if built.get(p,-1)<n-1: left[p.split('/')[-1]]=sorted({i.split(':',1)[1] for v in COST[p]['variants'] if built.get(p,-1)+1<len(v) for i in v[built.get(p,-1)+1]['cost'] if i not in have and 'anywood' not in i})
    if left:
        bad+=1
        for k,m in left.items(): stuck[(c,tuple(m))].append(f'{t}:{k}')
print('village types',sum(not o['lone'] for o in D['types'].values()),'that cannot finish everything:',bad)
for (c,m),w in sorted(stuck.items(),key=lambda e:(e[0][0],-len(e[1]))): print(' ',c,'lacks',list(m),'blocks',len(w),'e.g.',w[:3])
