# starts one new village of each given type and lets them all grow, hands off: cultures.py <days> <log> <type@x,z> ...
import sys,time,re; sys.path.insert(0,'tools'); import rcon
D=int(sys.argv[1]); L=open(sys.argv[2],'a',encoding='utf8'); T=sys.argv[3:]
def q(c):
    for i in range(4):
        try: return rcon.run([c],timeout=110)[0].strip()
        except Exception as e: r='ERR '+str(e); time.sleep(2)
    return r
def w(*a): print(*a,file=L,flush=True)
def day(): m=re.search(r'(\d+)',q('time query daytime')); return int(m[1])%24000 if m else 0
if T: q('forceload remove all')
for t in T:
    v,p=t.split('@'); x,z=map(int,p.split(',')); ok=False
    for dx,dz in ((0,0),(350,0),(0,350),(-350,0),(0,-350),(350,350),(-350,-350),(700,0),(0,700),(-700,0),(700,350),(350,700)):
        a,b=x+dx,z+dz; q(f'forceload add {a-112} {b-112} {a+112} {b}'); q(f'forceload add {a-112} {b+1} {a+112} {b+112}')
        for _ in range(12):
            time.sleep(2); o=[q(f'tfcv site {a+i} {b+j}') for i,j in((0,0),(-105,-105),(105,105))]
            if all('void_air' not in i for i in o): break
        m=re.search(r'y=(-?\d+)',o[0])
        r=q(f'millenaire spawn at {a} {m[1]} {b} "{v}" 0') if m else 'no ground'
        if 'spawned' in r: w('SPAWN',v,a,b,o[0][:90]); ok=True; break
        q(f'forceload remove {a-112} {b-112} {a+112} {b+112}')
    if not ok: w('NOSITE',v,r[:120])
time.sleep(5); q('time set 0'); w('START',q('tfcv grown'))
if 'true' not in q('tfcv watch'): q('tfcv watch')
if 'true' not in q('tfcv fast'): q('tfcv fast')
for d in range(D):
    t=time.time(); a=day(); seen=False
    while time.time()-t<1500:
        time.sleep(4); b=day()
        if 15500<=b<22500: q('tfcv days %.4f'%((23300-b)/24000)); b=23300
        if b<a: seen=True
        a=b
        if seen: break
    w(f'=== DAY {d+1} took {time.time()-t:.0f}s'); w(q('tfcv grown')); w('HERD',q('tfcv herd')[:900]); w('STOCK',q('tfcv stock'))
q('tfcv seen'); q('tfcv fast'); q('tfcv watch'); w('END')
