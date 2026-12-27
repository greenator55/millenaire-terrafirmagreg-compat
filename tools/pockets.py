"""Villagers who collect something and have no job that ever puts it down. usage: pockets.py paths.json"""
import sys
src=open('tools/deadends.py',encoding='utf8').read().split("print('MADE BUT")[0]; exec(src)
POCKET=('mining','harvesting','paddy_harvesting','cocoa_harvesting','slaughter','shearing','fishing','fishing_inuit','fruit_harvesting','chopping')
CODE2={**CODE}; tot={}
for c in sorted(os.listdir(R+'cultures')):
    vs=villagers(c,True)
    for n,v in sorted(vs.items()):
        G=[g.split(':')[-1] for g in v.get('goals',[])]
        if 'deliver_resources_shop' in G: continue
        bring={x for x in v.get('bring_back_home_goods',[])} if 'bring_back_home' in G else set()
        got={}
        for g in G:
            j=RAW.get(g)
            if j and j['handler'] in POCKET:
                p=j.get('handlerParams') or {}
                for k in('loot','harvestItems','bonusItems'):
                    for e in p.get(k,[]): got.setdefault(e['item'],g)
                if j['handler']=='shearing': got['minecraft:white_wool']=g
                if j['handler']=='slaughter':
                    for x in MEAT.get(p.get('animalType','').split(':')[-1],()): got['minecraft:'+x]=g
                if j['handler']=='chopping': got['minecraft:oak_log']=g
            for i in CODE.get(g,[]): got[i]=g
        seeds={(RAW[g].get('handlerParams') or {}).get('seedItem') for g in G if g in RAW}
        left={i:g for i,g in got.items() if i not in bring and i not in seeds and 'sapling' not in i}
        if left: tot[(c,n)]=left
if __name__=='__main__':
    for (c,n),l in tot.items(): print(c,n,{k.split(':')[1]:g for k,g in l.items()},'| has bring_back_home' if 'millenaire:bring_back_home' in villagers(c,True)[n]['goals'] else '')
    print(len(tot),'villager types')
    print('--- deliverers holding goods no shop takes and that never go home:')
    for c in sorted(os.listdir(R+'cultures')):
        dt=set()
        for f in glob.glob(R+f'cultures/{c}/shops/*.json'): dt|=set(json.load(open(f,encoding='utf8')).get('deliver_to',[]))
        for n,v in sorted(villagers(c,True).items()):
            G=[g.split(':')[-1] for g in v.get('goals',[])]
            if 'deliver_resources_shop' not in G: continue
            bring=set(v.get('bring_back_home_goods',[])) if 'bring_back_home' in G else set(); got={}
            for g in G:
                j=RAW.get(g)
                if j and j['handler'] in POCKET:
                    for k in('loot','harvestItems','bonusItems'):
                        for e in (j.get('handlerParams') or {}).get(k,[]): got.setdefault(e['item'],g)
                    if j['handler']=='slaughter':
                        for x in MEAT.get((j['handlerParams']).get('animalType','').split(':')[-1],()): got['minecraft:'+x]=g
                for i in CODE.get(g,[]): got[i]=g
            seeds={(RAW[g].get('handlerParams') or {}).get('seedItem') for g in G if g in RAW}
            usedup={i['item'] for g in G if g in RAW for i in (RAW[g].get('handlerParams') or {}).get('inputs',[])}
            left={i:g for i,g in got.items() if i not in bring and i not in dt and i not in seeds and 'sapling' not in i}
            if left: print(c,n,{k.split(':')[1]+('(uses some)' if k in usedup else ''):g for k,g in left.items()})
