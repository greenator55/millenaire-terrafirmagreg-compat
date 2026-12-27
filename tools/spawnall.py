import sys,time; sys.path.insert(0,'tools'); import rcon
q=lambda c,t=110: rcon.run([c],timeout=t)[0].strip()
want=[('inuits/religiousvillage',[(3300,-1500),(2600,-1200),(4000,-1200),(4400,-900),(2300,-900)])]
pool=[(3196,5304),(3600,4900),(2100,4900),(3140,6300),(4100,5400),(3600,3900),(2600,4400),(3100,2900),(4600,4400),(4100,4900),(5200,5400),(5700,5400),(5200,4900),(5700,4600),(5200,4100),(2600,2900),(2100,3900),(4600,2400),(5200,3400),(5700,3400),(6300,5400),(6300,4900),(6300,4300),(6900,4900),(6900,5500),(6300,3700)]
log=open('ref/spawnall.log','w'); t0=time.time()
for v,sites in want:
    for s in list(sites)+([] if v.startswith('inuits') else list(pool)):
        x,z=s; q(f'forceload add {x-112} {z-112} {x+112} {z+112}')
        for _ in range(20):
            time.sleep(2); o=[q(f'tfcv site {x+a} {z+b}') for a,b in((0,0),(-105,-105),(105,105),(-105,105),(105,-105))]
            if all('void_air' not in i for i in o): break
        o=[q(f'tfcv site {x} {z}')]
        m=__import__('re').search(r'y=(-?\d+)',o[0])
        if not m: print('no reading',s,o[0][:80],file=log,flush=True); continue
        y=int(m[1]); r=q(f'millenaire spawn at {x} {y} {z} "{v}" 100')
        print(round(time.time()-t0),v,s,o[0][:70],r[:110],file=log,flush=True)
        if 'spawned' in r:
            if s in pool: pool.remove(s)
            break
        q(f'forceload remove {x-112} {z-112} {x+112} {z+112}')
print('END',file=log,flush=True)
