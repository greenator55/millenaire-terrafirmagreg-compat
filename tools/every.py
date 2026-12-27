import sys,time,os; sys.path.insert(0,'tools'); import rcon
def q(c): return rcon.run([c],timeout=110)[0].strip()
q('gamerule doTileDrops true')
for x in range(9000,9440,220): 
    for z in range(9000,9352,176): q(f'forceload add {x} {z} {x+219} {z+175}')
time.sleep(12)
a,b=int(sys.argv[1]),int(sys.argv[2])
for n in range(a,b):
    r=q(f'tfcv every place {n}'); print(n,r[:80],flush=True)
    if r.startswith('placed 0'): break
    time.sleep(6); print(q('tfcv every check')[:80],flush=True)
print('END',flush=True)
