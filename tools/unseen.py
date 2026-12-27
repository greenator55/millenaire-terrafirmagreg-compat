import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
import json,glob,re,collections,sys
S=WORK+'/'; R=S+'feas/mill/millenaire/'
seen=collections.defaultdict(set)
for f in ['ref/seen_old.txt',S+'srv/run/seen.txt']:
    try:
        for l in open(f): a=l.split(); seen[a[0]].add(a[1])
    except FileNotFoundError: pass
info=open(S+'srv/run/present.txt').read() if len(sys.argv)>1 else ''
present=collections.defaultdict(set)
for l in info.splitlines(): a=l.split(); present[a[0]].add(a[1])
skip=re.compile('drink|chat|pray|play|child_|defend|raid|hide|hostile|hunt|keep_stall|visit|service|patrol|puja|class|speech|perform|idle|rest|sleep|socialise|inspect|seller|escort|attack|merchant|engage|study|watch|remove_flower|go_|war')
tot=0
for c in sorted(seen):
    exp=collections.defaultdict(set)
    for f in glob.glob(R+f'cultures/{c}/villagers/**/*.json',recursive=True):
        n=f.replace('\\','/').split('/')[-1][:-5]
        if present and n not in present[c]: continue
        for g in json.load(open(f,encoding='utf8')).get('goals',[]): exp[g.split(':')[-1]].add(n)
    miss={g:sorted(v)[:2] for g,v in exp.items() if g not in seen[c] and not skip.search(g)}; tot+=len(miss)
    print(c,'seen',len([g for g in seen[c] if g in exp]),'of',len(exp),'| work not seen:',dict(sorted(miss.items())))
print(tot)
