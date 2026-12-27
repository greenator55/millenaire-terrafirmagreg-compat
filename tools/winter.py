# full days run flat out for the villages near the test player: winter.py <log> <days> <calendar days to skip first>
import sys,time,re; sys.path.insert(0,'tools'); import rcon
P,D,K=sys.argv[1],int(sys.argv[2]),float(sys.argv[3]); L=open(P,'w',encoding='utf8')
def q(c):
    for i in range(3):
        try: return rcon.run([c],timeout=100)[0].strip()
        except Exception as e: r='ERR '+str(e); time.sleep(2)
    return r
def w(*a): print(*a,file=L,flush=True)
def day(): m=re.search(r'(\d+)',q('time query daytime')); return int(m[1])%24000 if m else 0
if K: q('tfcv days %.2f'%K)
q('time set 0'); w('START',q('tfcv farm')[:900]); w(q('tfcv stock')); w(q('tfcv herd'))
if 'true' not in q('tfcv watch'): q('tfcv watch')
if 'true' not in q('tfcv fast'): q('tfcv fast')
for d in range(D):
    q('time set 0'); t=time.time()
    while time.time()-t<560:
        time.sleep(4)
        if day()>=14400: break
    w('=== DAY',d+1,'took',round(time.time()-t),'s'); w(q('tfcv farm')[:1400]); w(q('tfcv stock')); w(q('tfcv herd')); w(q('tfcv people')); w(q('tfcv seen'))
    q('tfcv days 0.4')
q('tfcv fast'); q('tfcv watch'); w('END')
