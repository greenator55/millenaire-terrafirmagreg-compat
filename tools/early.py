"""Items a building may need before anyone living there from the start can make them. usage: early.py paths.json"""
import sys
src=open('tools/deadends.py',encoding='utf8').read().split("print('MADE BUT")[0]; exec(src)
import re
W=json.load(open('src/resources/tfcvillages/cottage.json',encoding='utf8'))
def early():
    out={}
    for c in sorted(os.listdir(R+'cultures')):
        V=villagers(c,True); B={}
        for f in glob.glob(R+f'cultures/{c}/buildings/**/*.json',recursive=True):
            d=json.load(open(f,encoding='utf8')); B[d.get('building_id')]=d
        lackc=collections.defaultdict(list)
        for f in sorted(glob.glob(R+f'cultures/{c}/villages/*.json')):
            d=json.load(open(f,encoding='utf8')); t=os.path.basename(f)[:-5]
            if d.get('lone_building') or t=='notredame': continue
            st=[s['plan'].split('/')[-1] for s in d['layout'] if s['role'] in('centre','start')]
            res={r.split(':')[-1] for s in st for r in B.get(s,{}).get('male',[])+B.get(s,{}).get('female',[])}
            goals={g.split(':')[-1] for r in res for g in V.get(r,{}).get('goals',[])}
            have=reach([g for g in goals if g in D['jobs'] and not g.startswith('cottage')],D['jobs'],True,logs([p for p in D['types'][f'{c}/{t}']['plans'] if p.split('/')[-1] in st],True))
            for g in goals: have|={T(i) for i in CODE.get(g,[])}
            for i in D['types'][f'{c}/{t}']['need']:
                if i not in have and 'anywood' not in i: lackc[i].append(t)
        done={x for x in W[c]['deliver']}
        out[c]={i:(len(v),max(D['types'][f'{c}/{t}']['most'].get(i,0) for t in v)) for i,v in lackc.items() if i not in done}
    return out
if __name__=='__main__':
    for c,v in early().items(): print(c,{k.split(':',1)[1]:x for k,x in sorted(v.items())})
