"""Goods that had a use inside a village type in original Millenaire and have none after the conversion."""
import sys
src=open('tools/deadends.py',encoding='utf8').read().split("print('MADE BUT")[0]; exec(src)
n=0
for vt,o in sorted(D['types'].items()):
    if o['lone']: continue
    G=[g for g in o['goals'] if g in RAW and g in D['jobs']]
    for i in sorted({x for g in G for x in makes(RAW[g],False)}):
        olduse={g for g in G if i in wants(RAW[g])}
        if not olduse: continue
        new=T(i); fam=next((f for f in FAM if new in f),[new])
        newuse={g for g in G if set(fam)&wants(D['jobs'][g]) or (new.split('/')[-1] and any(w.startswith('#') for w in wants(D['jobs'][g])) and any(w.startswith('#') for w in wants(RAW[g])) )}
        lost=olduse-{g for g in G if set(fam)&wants(D['jobs'][g])}
        if lost==olduse: print(vt,i,'->',new,'was used by',sorted(lost)[:4],[sorted(wants(D['jobs'][g])) for g in sorted(lost)[:1]]); n+=1
print('lost uses:',n)
