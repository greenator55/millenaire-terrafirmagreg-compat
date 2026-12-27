# full days, flat out, watching the villages near a point: natural.py <x> <z> <days> <log>
import sys,time,re; sys.path.insert(0,'tools'); import rcon
X,Z,D=int(sys.argv[1]),int(sys.argv[2]),int(sys.argv[3]); L=open(sys.argv[4],'a',encoding='utf8')
def q(c):
    for i in range(4):
        try: return rcon.run([c],timeout=100)[0].strip()
        except Exception as e: r='ERR '+str(e); time.sleep(2)
    return r
def w(*a): print(*a,file=L,flush=True)
def day(): m=re.search(r'(\d+)',q('time query daytime')); return int(m[1])%24000 if m else 0
q('forceload remove all'); q(f'millenaire test move {X} 100 {Z}'); q(f'forceload add {X-120} {Z-120} {X+120} {Z}'); q(f'forceload add {X-120} {Z+1} {X+120} {Z+120}'); time.sleep(12)
q('time set 0'); w('START',q('tfcv grown')); w(q('tfcv herd'))
if 'true' not in q('tfcv watch'): q('tfcv watch')
if 'true' not in q('tfcv fast'): q('tfcv fast')
for d in range(D):
    t=time.time(); a=day(); seen=False
    while time.time()-t<900:
        time.sleep(4); b=day()
        if b<a: seen=True
        a=b
        if seen or time.time()-t>40 and b<900: break
    w(f'=== DAY {d+1} took {time.time()-t:.0f}s'); w(q('tfcv grown')); w('STOCK',q('tfcv stock')[:1800]); w('HERD',q('tfcv herd')[:700]); w('FARM',q('tfcv farm')[:1500]); w('SEEN',q('tfcv seen').replace('\n',';')[:1900])
q('tfcv fast'); q('tfcv watch'); w('END')
