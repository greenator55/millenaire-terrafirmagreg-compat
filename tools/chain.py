import sys,os; sys.path.insert(0,os.path.dirname(os.path.abspath(sys.argv[0])) if os.path.basename(sys.argv[0]).endswith(".py") else "tools"); from paths import WORK,PACK,INSTALL
# For each culture: what do its buildings cost, and does any villager job (after translation) produce it? Compared with unmodified Millenaire.
import json,glob,os,re,sys,gzip,collections
sys.path.insert(0,'tools')
R=WORK+'/feas/mill/millenaire/'
M=json.load(open('src/resources/tfcvillages/map.json')); IT,BL,DROP=M['items'],M['blocks'],set(M['drop'])
ov={}
jobs={}
for f in glob.glob(R+'gathering_type/**/*.json',recursive=True):
    n=os.path.basename(f); jobs[n[:-5]]=(json.load(open(f,encoding='utf8')),ov.get(n))
tr=lambda i: IT.get(i,i)
def outs(d,t):
    p=d.get('handlerParams',{}); o=[]
    for k in('outputs','loot','harvestItems','bonusItems'): o+=[x['item'] for x in p.get(k,[]) if isinstance(x,dict)]
    if p.get('harvestItem'): o.append(p['harvestItem'])
    return set(tr(i) if t else i for i in o)
def ins(d): return [x['item'] for x in d.get('handlerParams',{}).get('inputs',[])]
print('handlers:',collections.Counter(j[0]['handler'] for j in jobs.values()))
sm=[n for n,(d,o) in jobs.items() if d['handler']=='smelting' and not o]
print('\nSMELTING jobs with no TFC version:'); 
use=collections.defaultdict(set); goals={}
for c in os.listdir(R+'cultures'):
    if not os.path.isdir(R+'cultures/'+c+'/villagers'): continue
    g=set()
    for f in glob.glob(R+f'cultures/{c}/villagers/**/*.json',recursive=True): g|=set(re.sub('^millenaire:','',str(x)) for x in json.load(open(f,encoding='utf8')).get('goals',[]))
    goals[c]=g
    for x in g: use[x].add(c)
for n in sorted(sm): d=jobs[n][0]; print('  ',n,sorted(use[n]) or 'unused',[(i,tr(i)) for i in ins(d)],'->',[x['item'] for x in d['handlerParams'].get('outputs',[])])
print('\ncrops:'); 
for n,(d,o) in sorted(jobs.items()):
    if d['handler'] in('planting','harvesting') and use[n]:
        p=(o or d)['handlerParams']; b=p.get('cropBlock') or p.get('targetBlock'); print('  ',n,sorted(use[n]),b,'=>',BL.get(b,b),p.get('targetState'),'seed',tr(p.get('seedItem')) if p.get('seedItem') else None)
print('\nother code-driven goals:',sorted(x for x in use if x not in jobs))
json.dump({k:sorted(v) for k,v in goals.items()},open('ref/goals.json','w'))
